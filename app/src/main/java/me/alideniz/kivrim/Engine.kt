package me.alideniz.kivrim

import android.os.SystemClock
import java.io.ByteArrayOutputStream
import java.io.File
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal object Native {
    init { System.loadLibrary("kivrim") }
    external fun open(path: ByteArray, threads:Int, context:Int, gpu:Boolean): Long
    external fun gpuActive(handle:Long):Boolean
    external fun prepare(handle: Long, messages: Array<ByteArray>, thinking:Int,
                         preset:ByteArray, retry:Boolean): Int
    external fun templateName(handle:Long):String
    external fun thinkingPrefix(handle: Long): Boolean
    external fun prefill(handle: Long): Boolean
    external fun next(handle: Long): ByteArray?
    external fun reset(handle: Long)
    external fun close(handle: Long)
}

enum class Template(val key:String, val label:String) {
    AUTO("","Otomatik"), GEMMA4("gemma4","Gemma 4"), GEMMA("gemma","Gemma 1–3"),
    CHATML("chatml","ChatML / Qwen"), LLAMA3("llama3","Llama 3"), MISTRAL("mistral-v3","Mistral"),
    PHI3("phi3","Phi 3"), DEEPSEEK("deepseek3","DeepSeek 3"), PLAIN("plain","Düz metin")
}

fun templateLabel(key:String):String = when(key) {
    "jinja" -> "Modelin şablonu (Jinja)"
    "builtin" -> "Yerleşik şablon"
    else -> Template.entries.firstOrNull { it.key==key }?.label ?: "Otomatik"
}

data class Stats(val firstMs: Long, val count: Int, val rate: Double, val capped: Boolean, val format:String, val pssKiB:Long)

interface Engine : AutoCloseable {
    fun clearContext()
    fun load(file:File, config:Performance):Performance
    suspend fun reply(turns: List<String>, mode:Thinking, template:Template, retry:Boolean, onText: (String) -> Unit): Stats
}

// Only accessed on one dedicated dispatcher. Cancellation is polled between batches/tokens.
class GgufEngine : Engine {
    private var handle = 0L
    private var actual=Performance()
    override fun clearContext() { if (handle != 0L) Native.reset(handle) }
    override fun close() {
        if (handle != 0L) Native.close(handle)
        handle = 0L
    }
    override fun load(file:File, config:Performance):Performance {
        close()
        handle=Native.open(file.absolutePath.encodeToByteArray(),config.threads,config.context,config.gpu)
        check(handle!=0L)
        actual=config.copy(gpu=Native.gpuActive(handle))
        return actual
    }
    override suspend fun reply(turns: List<String>, mode:Thinking, template:Template, retry:Boolean, onText: (String) -> Unit): Stats {
        val start = SystemClock.elapsedRealtime()
        val context = currentCoroutineContext()
        val thinking = when(mode) { Thinking.AUTO -> 0; Thinking.ON -> 1; Thinking.OFF -> -1 }
        val size = Native.prepare(handle, turns.map { it.encodeToByteArray() }.toTypedArray(),
            thinking,template.key.encodeToByteArray(),retry)
        do { context.ensureActive() } while (Native.prefill(handle))
        val limit = actual.tokenLimit(size)
        val buffer = ByteArrayOutputStream()
        if (Native.thinkingPrefix(handle)) buffer.write("<think>".encodeToByteArray())
        var first = 0L
        var last = 0L
        var count = 0
        while (count < limit) {
            context.ensureActive()
            val piece = Native.next(handle) ?: break
            buffer.write(piece)
            val now = SystemClock.elapsedRealtime()
            count++
            if (count == 1) first = now
            // One UI change per ~40 ms. Wait for incomplete UTF-8 sequences.
            if (now - last >= 40 || count == 1) {
                val text = buffer.toString("UTF-8")
                if (!text.endsWith('\uFFFD')) {
                    onText(text)
                    last = now
                }
            }
        }
        val elapsed = SystemClock.elapsedRealtime() - first
        val answer = buffer.toString("UTF-8")
        check(answer.isNotBlank()) { "empty" }
        onText(answer)
        return Stats(first-start, count, (count-1)*1000.0/elapsed.coerceAtLeast(1), count==limit,Native.templateName(handle),android.os.Debug.getPss())
    }
}
