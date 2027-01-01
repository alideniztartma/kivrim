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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged
import java.io.File
import java.util.UUID
import java.util.concurrent.Executors

enum class Stage { EMPTY, LOADING, READY, GENERATING }

data class Screen(
    val name: String = "Model seç", val stage: Stage = Stage.EMPTY,
    val turns: List<Turn> = emptyList(), val error: String? = null,
    val stats: Stats? = null, val loadMs: Long? = null, val progress: Float? = null,
    val transfer: String? = null, val active:String?=null,
    val chatId:String?=null, val title:String="", val template:Template=Template.AUTO,
    val speedReport:String?=null,
    val temporary:Boolean=false, val performance:Performance=Performance(), val profile:ModelProfile=ModelProfile()
)

class ChatModel(private val app: Application) : AndroidViewModel(app) {
    private val worker = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    private val engine: Engine = GgufEngine()
    private val data = MutableStateFlow(Screen())
    val state = data.asStateFlow()
    private val store=ModelStore(app.noBackupFilesDir)
    private val archive=History(app.noBackupFilesDir)
    private val index=MutableStateFlow(emptyList<ChatInfo>())
    val chats=index.asStateFlow()
    private val installed=MutableStateFlow(emptyList<LocalModel>())
    val models=installed.asStateFlow()
    private val tasks=MutableStateFlow(emptyList<Transfer>())
    val transfers=tasks.asStateFlow()
    private val wm=WorkManager.getInstance(app)
    private val prefs=app.getSharedPreferences("library",0)
    private var job: Job? = null
    private var visible=false
    private var initialized=false
    private val lease=Any()
    private var resumeModel:String?=null
    private var sleepTimer:Job?=null
    private var urgentSleep=false

    init {
        viewModelScope.launch {
            withContext(worker) {
                runCatching { store.migrate() }.onFailure { data.update { it.copy(error="Eski model taşınamadı.") } }
                installed.value=store.list()
                index.value=archive.list()
            }
            initialized=true
            resumeModel=store.selected()
            autoOpen()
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
        viewModelScope.launch {
            data.map { it.stage }.distinctUntilChanged().collect { stage ->
                if(stage==Stage.READY && !visible) planSleep()
            }
        }
    }
    fun foreground(value:Boolean) {
        visible=value
        modelGate.visible(lease,value)
        if(value) {
            sleepTimer?.cancel(); sleepTimer=null
            urgentSleep=false
            autoOpen()
        } else planSleep()
    }
    fun memoryPressure() {
        if(!visible) { urgentSleep=true; planSleep() }
    }
    private fun planSleep() {
        sleepTimer?.cancel()
        if(visible || data.value.stage!=Stage.READY || data.value.active==null) return
        val conditions=app.deviceRest()
        val delayMs=sleepDelay(urgentSleep,conditions.powerSaving,conditions.lowBattery,conditions.lowMemory)
        sleepTimer=viewModelScope.launch {
            delay(delayMs)
            if(!visible && data.value.stage==Stage.READY) hibernate()
        }
    }
    private fun hibernate() {
        val before=data.value
        val id=before.active ?: return
        if(visible || before.stage!=Stage.READY) return
        data.value=before.copy(stage=Stage.LOADING,name="Model dinleniyor",error=null)
        viewModelScope.launch {
            val closed=withContext(worker) {
                try { engine.close();true } catch(_:Exception) {false} finally { modelGate.release(lease) }
            }
            resumeModel=id
            data.value=before.withoutModel().copy(error=if(closed) null else "Model kapatılırken hata oluştu.")
            urgentSleep=false
            autoOpen()
        }
    }
    private fun autoOpen() {
        if (!visible || !initialized || data.value.stage!=Stage.EMPTY) return
        val pending=resumeModel ?: prefs.getString("first",null) ?: return
        if(installed.value.any { it.id==pending }) {
            resumeModel=null
            activate(pending)
        }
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
        if(id!=data.value.active) { resumeModel=null; open(model,null) }
    }
    fun load(uri:Uri) = open(null,uri)

    fun tune(value:Performance) {
        val before=data.value
        if(before.stage!=Stage.READY || before.performance==value) return
        val model=installed.value.firstOrNull { it.id==before.active } ?: return
        open(model,null,value)
    }

    @OptIn(DelicateCoroutinesApi::class)
    private fun open(model:LocalModel?,uri:Uri?,tuning:Performance?=null) {
        val before=data.value
        if(!initialized || before.stage !in listOf(Stage.READY,Stage.EMPTY)) return
        prefs.edit().remove("first").apply()
        val id=model?.id ?: UUID.randomUUID().toString()
        val config=tuning ?: Performance.restore(prefs.getString("speed-$id",null))
        data.value=before.copy(name=if(uri==null) "Model açılıyor" else "Model kopyalanıyor",
            stats=null,error=null,
            stage=Stage.LOADING,transfer=if(uri!=null) "Hazırlanıyor…" else null)
        job=viewModelScope.launch(worker,start=CoroutineStart.ATOMIC) {
            val tmp=File(app.noBackupFilesDir,"incoming.part")
            var switched=false
            try {
                ensureActive()
                val name=if(uri!=null) importModel(uri,tmp) else requireNotNull(model).name
                data.update { it.copy(progress=null,transfer=null,name="Model açılıyor") }
                ensureActive()
                modelGate.claimUi(lease)
                ensureActive()
                switched=true
                val then=SystemClock.elapsedRealtime()
                val actual=engine.load(if(uri!=null) tmp else store.weights(id),config)
                ensureActive()
                if(uri!=null) {
                    store.install(tmp,id,name,"Cihaz")
                    installed.value=store.list()
                }
                // The selected local model is already indexed. Avoid rewriting its
                // selection record and rescanning the whole library on warm reopen.
                if(store.selected()!=id) store.select(id)
                val key=prefs.getString("template-$id","")
                val format=Template.entries.firstOrNull { it.key==key } ?: Template.AUTO
                if(tuning!=null) prefs.edit().putString("speed-$id",actual.stored()).apply()
                val notice=if(config!=actual) "Seçilen hızlandırma açılamadı. Etkin işlemci grubu · ${actual.device}" else null
                data.value=before.copy(name=name,speedReport=null,stage=Stage.READY,stats=null,error=notice,template=format,
                    performance=actual,profile=ModelProfile(prefs.getString("system-$id",null) ?: DEFAULT_SYSTEM,
                        Thinking.from(prefs.getString("mode-$id",null))),
                    loadMs=SystemClock.elapsedRealtime()-then,active=id)
            } catch(e: Exception) {
                val message=when {
                    !isActive -> "İşlem iptal edildi."
                    e.message=="space" -> "Model için yeterli boş alan yok."
                    e.message=="gguf" || e is java.io.EOFException -> "Tek dosyalı, eksiksiz bir GGUF modeli seç."
                    else -> "Model açılamadı. GGUF dosyasını, model mimarisini ve boş belleği kontrol et."
                }
                val old=before.active
                val restored=if(!switched && old!=null) before.performance else old?.let {
                    runCatching {engine.load(store.weights(it),before.performance)}.getOrNull()
                }
                if(restored==null) { try {engine.close()} finally {modelGate.release(lease)} }
                data.value=if(restored!=null) before.copy(error=message,performance=restored)
                    else before.withoutModel().copy(error=message)
                if(e is CancellationException) throw e
            } finally { tmp.delete() }
        }
    }
    @OptIn(DelicateCoroutinesApi::class)
    fun compareSpeed(choice:Performance) {
        val before=data.value
        val id=before.active ?: return
        if(before.stage!=Stage.READY) return
        data.value=before.copy(stage=Stage.LOADING,name="Hız testi",stats=null,progress=null,
            transfer="Hazırlanıyor",error=null,speedReport=null)
        job=viewModelScope.launch(worker,start=CoroutineStart.ATOMIC) {
            val file=store.weights(id)
            var report="Ölçüm tamamlanamadı."
            var next=before.performance
            try {
                val samples=measureSpeed(engine,file,choice,before.template,choice.gpu,choice.npu && BuildConfig.HTP) { step ->
                    data.update { it.copy(transfer=step) }
                }
                ensureActive()
                val winner=fastest(samples)
                if(winner!=null && samples.any { !it.config.gpu && !it.config.npu }) {
                    next=winner.config
                    report=samples.joinToString("\n") {
                        String.format(java.util.Locale("tr","TR"),"%s   %d ms  ·  %.1f token/sn",it.config.device,it.delayMs,it.rate)
                    }
                    if(samples.size< (if(choice.gpu) 2 else 1)*(if(choice.npu) 2 else 1))
                        report+="\nBazı ayarlar açılamadı veya 32 token üretmedi."
                } else report="CPU ölçümü tamamlanamadı. Önceki ayar korunuyor."
            } catch(e:CancellationException) {
                report="Hız testi iptal edildi."
                throw e
            } catch(_:Exception) {
                report="Hız testi tamamlanamadı."
            } finally {
                // Restore a clean session even after cancellation or a failed driver.
                val selected=if(isActive) next else before.performance
                val restored=runCatching { engine.load(file,selected) }.getOrNull()
                    ?: runCatching { engine.load(file,before.performance.copy(gpu=false,npu=false)) }.getOrNull()
                if(restored==null) {
                    try {engine.close()} finally {modelGate.release(lease)}
                    data.value=before.withoutModel().copy(error="Model yeniden açılamadı.")
                } else {
                    prefs.edit().putString("speed-"+id,restored.stored()).apply()
                    data.value=before.copy(performance=restored,stats=null,loadMs=null,speedReport=report,
                        error=if(selected!=restored) "Etkin işlemci grubu · ${restored.device}" else null)
                }
            }
        }
    }

    fun forget(id:String) {
        val before=data.value
        if (before.stage == Stage.LOADING || before.stage == Stage.GENERATING) return
        val active=before.active==id
        data.value=before.copy(stage=Stage.LOADING,name="Kopya siliniyor")
        viewModelScope.launch(worker) {
            if(active) {try {engine.close()} finally {modelGate.release(lease)}}
            val failed=runCatching { store.remove(id) }.isFailure
            installed.value=store.list()
            if(!failed) prefs.edit().remove("template-$id").remove("speed-$id").remove("system-$id").remove("mode-$id").apply()
            data.value=(if(active) before.withoutModel() else before).copy(error=if(failed) "Model silinemedi." else null)
        }
    }
    fun stop() { job?.cancel() }
    private fun Screen.withoutModel() = Screen(turns=turns,chatId=chatId,title=title,temporary=temporary)
    private fun Screen.idle() = stage==Stage.EMPTY || stage==Stage.READY

    fun profile(value:ModelProfile) {
        val before=data.value
        val id=before.active ?: return
        if(before.stage!=Stage.READY || value==before.profile) return
        prefs.edit().putString("system-$id",value.system).putString("mode-$id",value.mode.name).apply()
        data.value=before.copy(profile=value,stats=null,error=null)
        if(value.system!=before.profile.system) viewModelScope.launch(worker) { engine.clearContext() }
    }

    fun chooseTemplate(value:Template) {
        val before=data.value
        if(before.stage!=Stage.READY || before.active==null) return
        prefs.edit().putString("template-${before.active}",value.key).apply()
        data.value=before.copy(template=value,stats=null,error=null)
        viewModelScope.launch(worker) { engine.clearContext() }
    }

    fun clear(temporary:Boolean=false) {
        if (!data.value.idle()) return
        viewModelScope.launch(worker) { engine.clearContext() }
        data.update { it.copy(chatId=null,title="",temporary=temporary,turns=emptyList(),stats=null,error=null) }
    }

    fun backup(uri:Uri,restore:Boolean) {
        val before=data.value
        if(!before.idle()) return
        data.value=before.copy(stage=Stage.LOADING,name=if(restore) "Yedek okunuyor" else "Yedek hazırlanıyor")
        viewModelScope.launch {
            val message=withContext(worker) {
                try {
                    if(restore) {
                        val n=checkNotNull(app.contentResolver.openInputStream(uri)).use(archive::importFrom)
                        index.value=archive.list()
                        if(n==0) "Eklenecek yeni sohbet yok." else "$n sohbet içe aktarıldı."
                    } else {
                        val n=checkNotNull(app.contentResolver.openOutputStream(uri,"wt")).use(archive::exportTo)
                        "$n sohbet yedeklendi."
                    }
                } catch(e:Exception) {
                    if(e.message=="large") "Yedek boyutu 8 MiB sınırını aşıyor."
                    else if(restore) "Yedek okunamadı. Kıvrım JSON dosyasını kontrol et."
                    else "Yedek yazılamadı. Konumu ve boş alanı kontrol et."
                }
            }
            data.value=before
            android.widget.Toast.makeText(app,message,android.widget.Toast.LENGTH_LONG).show()
        }
    }

    fun openChat(id:String) {
        val before=data.value
        if(!before.idle() || before.chatId==id) return
        data.value=before.copy(stage=Stage.LOADING,name="Sohbet açılıyor")
        viewModelScope.launch(worker) {
            try {
                val saved=archive.read(id)
                engine.clearContext()
                data.value=before.copy(chatId=id,title=saved.info.title,temporary=false,
                    turns=saved.turns,error=null,stats=null)
            } catch(_:Exception) { data.value=before.copy(error="Sohbet okunamadı.") }
        }
    }

    fun deleteChat(id:String) {
        val before=data.value
        if(!before.idle()) return
        data.value=before.copy(stage=Stage.LOADING,name="Sohbet siliniyor")
        viewModelScope.launch(worker) {
            try {
                archive.delete(id)
                index.update { rows -> rows.filterNot { it.id==id } }
                if(before.chatId==id) {
                    engine.clearContext()
                    data.value=before.copy(turns=emptyList(),chatId=null,title="",stats=null,error=null)
                } else data.value=before
            } catch(_:Exception) { data.value=before.copy(error="Sohbet silinemedi.") }
        }
    }

    private fun saveChat(screen:Screen):Boolean {
        val id=screen.chatId ?: return true
        return try {
            val item=archive.save(id,screen.turns,screen.title)
            index.update { rows -> listOf(item)+rows.filterNot { it.id==id } }
            true
        } catch(_:Exception) { false }
    }

    // Planner requests never enter the conversation transcript. Only a validated
    // draft is returned. The UI owns review, permissions and the final action.
    suspend fun propose(request:String):TaskPlan {
        val before=data.value
        require(before.stage==Stage.READY && request.isNotBlank() && request.length<=1000)
        data.value=before.copy(stage=Stage.LOADING,name="Taslak hazırlanıyor",error=null)
        try {
            return withContext(worker) {
                var raw=""
                val system=listOf(before.profile.system,plannerPrompt(java.time.LocalDateTime.now()))
                    .filter { it.isNotBlank() }.joinToString("\n")
                engine.reply(listOf(request),Thinking.OFF,before.template,false,system,maxTokens=320) { raw=it }
                parseTask(parseReply(raw,false).answer)
            }
        } finally {
            data.value=before
        }
    }

    // Independent single-worker model planning: only structured, validated proposals leave this function.
    suspend fun proposeAgent(request:String):AgentDecision {
        val before=data.value
        require(before.stage==Stage.READY && request.isNotBlank() && request.length<=1000)
        data.value=before.copy(stage=Stage.LOADING,name="Ajan görevi inceliyor",error=null)
        try {
            return withContext(worker) {
                var raw=""
                engine.reply(listOf(request),Thinking.OFF,before.template,false,
                    agentPrompt(java.time.LocalDateTime.now()),maxTokens=320) { raw=it }
                ensureActive()
                val parsed=parseReply(raw,false)
                require(!parsed.thinking)
                parseAgentDecision(parsed.answer)
            }
        } finally {
            data.value=before
        }
    }

    fun revise(index:Int, edited:String?=null) {
        val turn=data.value.turns.getOrNull(index) ?: return
        send(edited ?: turn.query,turn.code,data.value.profile.mode,index,edited==null)
    }

    @OptIn(ExperimentalCoroutinesApi::class, DelicateCoroutinesApi::class)
    fun send(input:String,code:Boolean,mode:Thinking,revision:Int?=null,retry:Boolean=false) {
        val before=data.value
        if(before.stage!=Stage.READY || input.isBlank()) return
        val current=Turn(input.trim(),code,mode=mode,model=before.name)
        val history=beforeRevision(before.turns,revision)
        val id=when {
            before.temporary -> null
            revision!=null || before.chatId==null -> UUID.randomUUID().toString()
            else -> before.chatId
        }
        val title=when {
            retry -> "Alternatif · "+chatTitle(current.query)
            revision!=null -> "Düzenlendi · "+chatTitle(current.query)
            before.title.isNotEmpty() -> before.title
            else -> chatTitle(current.query)
        }
        data.value=before.copy(stage=Stage.GENERATING,turns=history+current,
            chatId=id,title=title,error=null,stats=null)
        job=viewModelScope.launch(worker, start=CoroutineStart.ATOMIC) {
            try {
                ensureActive()
                var raw=""
                saveChat(data.value)
                val stats=engine.reply(contextFor(history,current,withMode=false),mode,before.template,retry,before.profile.system) { text ->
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
                    "format" -> "Mesaj hazırlanamadı. Sol menüden sohbet şablonunu değiştirebilirsin."
                    "empty" -> "Model boş yanıt verdi. Sol menüden farklı bir şablon dene."
                    else -> "Yanıt üretilemedi. Farklı bir istek veya model dene."
                }) }
            } finally {
                val last=data.value.turns.last().copy(thinking=false)
                val finished=data.value.copy(turns=history+last)
                val saved=saveChat(finished)
                data.value=finished.copy(stage=Stage.READY,error=if(saved) finished.error
                    else "Sohbet kaydedilemedi. Telefonda boş alanı kontrol et.")
            }
        }
    }

    override fun onCleared() {
        job?.cancel()
        sleepTimer?.cancel()
        modelGate.visible(lease,false)
        worker.executor.execute { try { engine.close() } finally { modelGate.release(lease) } }
        worker.close()
        super.onCleared()
    }
}
