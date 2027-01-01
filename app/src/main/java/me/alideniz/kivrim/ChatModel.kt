package me.alideniz.kivrim

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkInfo
import androidx.work.WorkManager
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.File
import java.util.UUID
import java.util.concurrent.Executors

enum class Stage { EMPTY, LOADING, READY, GENERATING }

data class Screen(
    val name: String = "Model seç", val stage: Stage = Stage.EMPTY,
    val turns: List<Turn> = emptyList(), val error: String? = null,
    val stats: Stats? = null, val loadMs: Long? = null, val progress: Float? = null,
    val transfer: String? = null, val active:String?=null
)

class ChatModel(private val app: Application) : AndroidViewModel(app) {
    private val worker = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    private val engine: Engine = GgufEngine()
    private val data = MutableStateFlow(Screen())
    val state = data.asStateFlow()
    private val store=ModelStore(app.noBackupFilesDir)
    private val installed=MutableStateFlow(emptyList<LocalModel>())
    val models=installed.asStateFlow()
    private val tasks=MutableStateFlow(emptyList<Transfer>())
    val transfers=tasks.asStateFlow()
    private val wm=WorkManager.getInstance(app)
    private val prefs=app.getSharedPreferences("library",0)
    private var job: Job? = null
    private var visible=false
    private var initialized=false

    init {
        viewModelScope.launch {
            withContext(worker) {
                runCatching { store.migrate() }.onFailure { data.update { it.copy(error="Eski model taşınamadı.") } }
                installed.value=store.list()
            }
            initialized=true
            val initial=store.selected()
            if(initial!=null && installed.value.any { it.id==initial }) activate(initial)
            else autoOpen()
            wm.getWorkInfosByTagFlow(DOWNLOADS).collect { jobs ->
                val updates=jobs.filter { !it.state.isFinished || it.state==WorkInfo.State.FAILED }
                    .filterNot { prefs.getBoolean("dismissed-"+it.id,false) }
                    .map { it.transfer() }
                    .sortedBy { it.error!=null }
                tasks.value=updates.sortedByDescending { it.status=="İndiriliyor" }
                val snapshot=withContext(Dispatchers.IO) {
                    jobs.filter { it.state==WorkInfo.State.CANCELLED }.forEach { store.partial(it.id).delete() }
                    store.list()
                }
                installed.value=snapshot
                autoOpen()
            }
        }
    }
    fun foreground(value:Boolean) {
        visible=value
        if(value) autoOpen()
    }
    private fun autoOpen() {
        if (!visible || !initialized || data.value.stage!=Stage.EMPTY) return
        val pending=prefs.getString("first",null) ?: return
        if(installed.value.any { it.id==pending }) activate(pending)
    }

    fun download(file:Weights) {
        val id=file.key
        if(installed.value.any { it.id==id }) {
            activate(id)
            return
        }
        tasks.value.filter { it.key==id && it.error!=null }.forEach { dismiss(it) }
        if(data.value.stage==Stage.EMPTY && installed.value.isEmpty() &&
            tasks.value.none { it.error==null }) prefs.edit().putString("first",id).apply()
        try { ModelDownload.enqueue(app,file) }
        catch(e:Exception) { data.update { it.copy(error="İndirme başlatılamadı.") } }
    }
    fun dismiss(t:Transfer) {
        if(t.error==null) wm.cancelWorkById(t.job)
        else prefs.edit().putBoolean("dismissed-"+t.job,true).apply()
        tasks.update { list->list.filterNot { it.job==t.job } }
        if(prefs.getString("first",null)==t.key) prefs.edit().remove("first").apply()
    }
    private fun progress(): (Long, Long) -> Unit {
        var previous = 0L
        return { n, total ->
            val now = SystemClock.elapsedRealtime()
            if (now - previous >= 150 || n == total) {
                previous = now
                val label = if (total>0) "${bytesLabel(n)} / ${bytesLabel(total)}" else bytesLabel(n)
                data.update { it.copy(transfer=label, progress=if(total>0) (n.toFloat()/total).coerceIn(0f,1f) else null) }
            }
        }
    }

    private suspend fun importModel(uri: Uri, tmp: File): String {
        val resolver = app.contentResolver
        var name = "Yerel model"
        var size = -1L
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null,null,null)?.use {
            if (it.moveToFirst()) {
                name = it.getString(0)?.removeSuffix(".gguf")?.take(96) ?: name
                if (!it.isNull(1)) size = it.getLong(1)
            }
        }
        val ctx=currentCoroutineContext()
        val report=progress()
        checkNotNull(resolver.openInputStream(uri)).use { input ->
            copyChecked(input,tmp,size,null) { n -> ctx.ensureActive(); report(n,size) }
        }
        return name
    }

    fun activate(id:String) {
        val model=installed.value.firstOrNull {it.id==id} ?: return
        if(id!=data.value.active) open(model,null)
    }
    fun load(uri:Uri) = open(null,uri)

    @OptIn(DelicateCoroutinesApi::class)
    private fun open(model:LocalModel?,uri:Uri?) {
        val before=data.value
        if(!initialized || before.stage !in listOf(Stage.READY,Stage.EMPTY)) return
        prefs.edit().remove("first").apply()
        val id=model?.id ?: UUID.randomUUID().toString()
        data.value=Screen(name=if(uri==null) "Model açılıyor" else "Model kopyalanıyor",
            stage=Stage.LOADING,transfer=if(uri!=null) "Hazırlanıyor…" else null)
        job=viewModelScope.launch(worker,start=CoroutineStart.ATOMIC) {
            val tmp=File(app.noBackupFilesDir,"incoming.part")
            var switched=false
            try {
                ensureActive()
                val name=if(uri!=null) importModel(uri,tmp) else requireNotNull(model).name
                data.update { it.copy(progress=null,transfer=null,name="Model açılıyor") }
                ensureActive()
                switched=true
                val then=SystemClock.elapsedRealtime()
                engine.load(if(uri!=null) tmp else store.weights(id))
                ensureActive()
                if(uri!=null) store.install(tmp,id,name,"Cihaz")
                store.select(id)
                installed.value=store.list()
                data.value=Screen(name,Stage.READY,turns=before.turns,loadMs=SystemClock.elapsedRealtime()-then,active=id)
            } catch(e: Exception) {
                val message=when {
                    !isActive -> "İşlem iptal edildi."
                    e.message=="space" -> "Model için yeterli boş alan yok."
                    e.message=="gguf" || e is java.io.EOFException -> "Tek dosyalı, eksiksiz bir GGUF modeli seç."
                    else -> "Model açılamadı. Sohbet şablonu olan daha küçük bir GGUF dene."
                }
                val old=before.active
                val restored=!switched || (old!=null && runCatching {engine.load(store.weights(old))}.isSuccess)
                if(!restored) engine.close()
                data.value=if(restored) before.copy(error=message) else Screen(error=message,turns=before.turns)
                if(e is CancellationException) throw e
            } finally { tmp.delete() }
        }
    }
    fun forget(id:String) {
        val before=data.value
        if (before.stage == Stage.LOADING || before.stage == Stage.GENERATING) return
        val active=before.active==id
        data.value=before.copy(stage=Stage.LOADING,name="Kopya siliniyor")
        viewModelScope.launch(worker) {
            if(active) engine.close()
            val failed=runCatching { store.remove(id) }.isFailure
            installed.value=store.list()
            data.value=(if(active) Screen() else before).copy(error=if(failed) "Model silinemedi." else null)
        }
    }
    fun stop() { job?.cancel() }
    fun clear() {
        if (state.value.stage==Stage.READY) {
            viewModelScope.launch(worker) { engine.clearContext() }
            data.update { it.copy(turns=emptyList(),stats=null,error=null) }
        }
    }
    @OptIn(ExperimentalCoroutinesApi::class, DelicateCoroutinesApi::class)
    fun send(input: String, code: Boolean, mode:Thinking) {
        val before = data.value
        if (before.stage != Stage.READY || input.isBlank()) return
        val current = Turn(input.trim(),code,mode=mode,model=before.name)
        val history = before.turns
        data.value=before.copy(stage=Stage.GENERATING,turns=history+current,error=null,stats=null)
        job=viewModelScope.launch(worker, start=CoroutineStart.ATOMIC) {
            try {
                ensureActive()
                var raw=""
                val stats=engine.reply(contextFor(history,current)) { text ->
                    raw=text
                    data.update { it.copy(turns=history+current.render(text,false)) }
                }
                ensureActive()
                val finished=current.render(raw,true)
                data.update { it.copy(stats=stats, turns=history+finished,
                    error=when {
                        !finished.complete -> "Model son yanıtı tamamlamadı. Hızlı modu deneyebilirsin."
                        stats.capped -> "Yanıt sınırına ulaşıldı."
                        else -> null
                    }) }
            } catch (e: CancellationException) {
                data.update { it.copy(error="Yanıt durduruldu.") }
                throw e
            } catch (e: Exception) {
                data.update { it.copy(error=when(e.message) {
                    "length" -> "İstek çok uzun. Daha kısa bir parça gönder."
                    "format" -> "Modelin sohbet şablonu desteklenmiyor."
                    else -> "Yanıt üretilemedi. Farklı bir istek veya model dene."
                }) }
            } finally {
                data.update { it.copy(stage=Stage.READY,turns=history+it.turns.last().copy(thinking=false)) }
            }
        }
    }

    override fun onCleared() {
        job?.cancel()
        worker.executor.execute { engine.close() }
        worker.close()
        super.onCleared()
    }
}
