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
    val stats: Stats? = null, val loadMs: Long? = null, val progress: Float? = null
)

class ChatModel(private val app: Application) : AndroidViewModel(app) {
    private val worker = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    private val engine: Engine = GgufEngine()
    private val data = MutableStateFlow(Screen())
    val state = data.asStateFlow()
    private val saved = File(app.noBackupFilesDir, "current.gguf")
    private val label = File(app.noBackupFilesDir, "model.txt")
    private var job: Job? = null

    init { if (saved.exists()) load(null) }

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
        val reserve = 128L * 1024 * 1024
        check(size < saved.parentFile!!.usableSpace - reserve) { "space" }
        val ctx = currentCoroutineContext()
        checkNotNull(resolver.openInputStream(uri)).use { input ->
            tmp.outputStream().buffered().use { out ->
                val magic = ByteArray(4)
                java.io.DataInputStream(input).readFully(magic)
                check(magic.decodeToString()=="GGUF") { "gguf" }
                out.write(magic)
                val buf = ByteArray(1024*1024)
                var total = 4L
                while (true) {
                    ctx.ensureActive()
                    val n = input.read(buf)
                    if (n < 0) break
                    check(tmp.usableSpace > reserve) { "space" }
                    out.write(buf,0,n)
                    total += n
                    if (size > 0) data.update { it.copy(progress = (total.toFloat()/size).coerceIn(0f,1f)) }
                }
                check(size <= 0 || total == size) { "gguf" }
            }
        }
        return name
    }

    fun load(uri: Uri?) {
        if (state.value.stage !in listOf(Stage.EMPTY, Stage.READY)) return
        data.value = Screen(name="Model yükleniyor",stage=Stage.LOADING)
        job = viewModelScope.launch(worker) {
            val tmp = File(app.noBackupFilesDir, "incoming.part")
            try {
                tmp.delete()
                val name = if (uri != null) importModel(uri,tmp)
                    else if (label.exists()) label.readText() else "Yerel model"
                data.update { it.copy(progress=null) }
                ensureActive()
                val then = SystemClock.elapsedRealtime()
                engine.load(if (uri!=null) tmp else saved)
                ensureActive()
                if (uri != null) {
                    android.system.Os.rename(tmp.path,saved.path)
                    label.writeText(name)
                }
                data.value=Screen(name,Stage.READY,loadMs=SystemClock.elapsedRealtime()-then)
            } catch (e: CancellationException) {
                data.value=Screen(error="Yükleme durduruldu.")
                throw e
            } catch (e: Exception) {
                engine.close()
                data.value=Screen(error=when(e.message) {
                    "space" -> "Modeli kopyalamak için yeterli boş alan yok."
                    "gguf" -> "Tek dosyalı, eksiksiz bir GGUF modeli seç."
                    else -> "Model açılamadı. Sohbet şablonu olan daha küçük bir GGUF dene."
                })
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
