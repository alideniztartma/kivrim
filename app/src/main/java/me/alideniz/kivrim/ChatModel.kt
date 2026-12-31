package me.alideniz.kivrim

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.File
import java.util.concurrent.Executors

enum class Stage { EMPTY, LOADING, READY, GENERATING }

data class Screen(
    val name: String = "Model seç", val stage: Stage = Stage.EMPTY,
    val turns: List<Turn> = emptyList(), val error: String? = null,
    val stats: Stats? = null, val loadMs: Long? = null, val progress: Float? = null,
    val transfer: String? = null
)

class ChatModel(private val app: Application) : AndroidViewModel(app) {
    private val worker = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    private val engine: Engine = GgufEngine()
    private val data = MutableStateFlow(Screen())
    val state = data.asStateFlow()
    private val saved = File(app.noBackupFilesDir, "current.gguf")
    private val label = File(app.noBackupFilesDir, "model.txt")
    private var job: Job? = null

    init {
        viewModelScope.launch(worker) { File(app.noBackupFilesDir,"incoming.part").delete() }
        if (saved.exists()) load(null)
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

    @OptIn(DelicateCoroutinesApi::class,ExperimentalCoroutinesApi::class)
    fun load(uri: Uri?, remote: Weights? = null) {
        val before=state.value
        if (before.stage !in listOf(Stage.EMPTY, Stage.READY)) return
        val replacing=uri!=null || remote!=null
        val title=when {
            remote!=null -> "Model indiriliyor"
            uri!=null -> "Model kopyalanıyor"
            else -> "Model açılıyor"
        }
        data.value=Screen(name=title,stage=Stage.LOADING,transfer=if(replacing) "Hazırlanıyor…" else null)
        job=viewModelScope.launch(worker,start=CoroutineStart.ATOMIC) {
            val tmp=File(app.noBackupFilesDir,"incoming.part")
            var switched=false
            try {
                tmp.delete()
                ensureActive()
                val name=when {
                    remote!=null -> {
                        Hub.download(remote,tmp,progress())
                        remote.name.dropLast(5)
                    }
                    uri!=null -> importModel(uri,tmp)
                    label.exists() -> label.readText()
                    else -> "Yerel model"
                }
                data.update { it.copy(progress=null,transfer=null,name="Model açılıyor") }
                ensureActive()
                switched=true
                val then=SystemClock.elapsedRealtime()
                engine.load(if(replacing) tmp else saved)
                ensureActive()
                if(replacing) {
                    android.system.Os.rename(tmp.path,saved.path)
                    runCatching { label.writeText(name) }.onFailure { label.delete() }
                }
                data.value=Screen(name,Stage.READY,loadMs=SystemClock.elapsedRealtime()-then)
            } catch(e: Exception) {
                val message=when {
                    !isActive -> "İşlem iptal edildi."
                    e is HubError -> e.message
                    e.message=="space" -> "Model için yeterli boş alan yok."
                    e.message=="gguf" || e is java.io.EOFException -> "Tek dosyalı, eksiksiz bir GGUF modeli seç."
                    !switched && remote!=null -> "İndirme tamamlanamadı. Bağlantını kontrol edip yeniden dene."
                    else -> "Model açılamadı. Sohbet şablonu olan daha küçük bir GGUF dene."
                }
                val restored = !switched || (before.stage==Stage.READY && saved.exists() &&
                    runCatching { engine.load(saved) }.isSuccess)
                data.value=if(restored) before.copy(error=message) else Screen(error=message)
                if(e is CancellationException) throw e
            } finally { tmp.delete() }
        }
    }

    fun forget() {
        if (state.value.stage == Stage.LOADING || state.value.stage == Stage.GENERATING) return
        data.value = Screen()
        viewModelScope.launch(worker) {
            engine.close()
            label.delete()
            if (saved.exists() && !saved.delete()) data.update { it.copy(error="Model silinemedi.") }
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
    fun send(input: String, code: Boolean) {
        val before = data.value
        if (before.stage != Stage.READY || input.isBlank()) return
        val current = Turn(input.trim(),code)
        val history = before.turns
        data.value=before.copy(stage=Stage.GENERATING,turns=history+current,error=null,stats=null)
        job=viewModelScope.launch(worker, start=CoroutineStart.ATOMIC) {
            try {
                ensureActive()
                val stats=engine.reply(contextFor(history,current)) { text ->
                    data.update { it.copy(turns=history+current.copy(answer=text)) }
                }
                ensureActive()
                data.update { it.copy(stats=stats, turns=history+it.turns.last().copy(complete=true),
                    error=if (stats.capped) "Yanıt sınırına ulaşıldı." else null) }
            } catch (e: CancellationException) {
                data.update { it.copy(error="Yanıt durduruldu.") }
                throw e
            } catch (e: Exception) {
                data.update { it.copy(error=when(e.message) {
                    "length" -> "İstek çok uzun. Daha kısa bir parça gönder."
                    "format" -> "Modelin sohbet şablonu desteklenmiyor."
                    else -> "Yanıt üretilemedi. Farklı bir istek veya model dene."
                }) }
            } finally { data.update { it.copy(stage=Stage.READY) } }
        }
    }

    override fun onCleared() {
        job?.cancel()
        worker.executor.execute { engine.close() }
        worker.close()
        super.onCleared()
    }
}
