package me.alideniz.kivrim

import android.os.SystemClock
import java.io.ByteArrayOutputStream
import java.io.File
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal object Native {
    init { System.loadLibrary("kivrim") }
    external fun open(path: ByteArray, threads: Int): Long
    external fun prepare(handle: Long, messages: Array<ByteArray>): Int
    external fun thinkingPrefix(handle: Long): Boolean
    external fun prefill(handle: Long): Boolean
    external fun next(handle: Long): ByteArray?
    external fun reset(handle: Long)
    external fun close(handle: Long)
}

data class Stats(val firstMs: Long, val count: Int, val rate: Double, val capped: Boolean)

interface Engine : AutoCloseable {
    fun clearContext()
    fun load(file: File)
    suspend fun reply(turns: List<String>, onText: (String) -> Unit): Stats
}

// Only accessed on one dedicated dispatcher. Cancellation is polled between batches/tokens.
class GgufEngine : Engine {
    private var handle = 0L
    override fun clearContext() { if (handle != 0L) Native.reset(handle) }
    override fun close() {
        if (handle != 0L) Native.close(handle)
        handle = 0L
    }
    override fun load(file: File) {
        close()
        handle = Native.open(file.absolutePath.encodeToByteArray(), 4)
        check(handle != 0L)
    }
    override suspend fun reply(turns: List<String>, onText: (String) -> Unit): Stats {
        val start = SystemClock.elapsedRealtime()
        val context = currentCoroutineContext()
        val size = Native.prepare(handle, turns.map { it.encodeToByteArray() }.toTypedArray())
        do { context.ensureActive() } while (Native.prefill(handle))
        val limit = minOf(2560, 4096 - size)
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
        return Stats(first-start, count, (count-1)*1000.0/elapsed.coerceAtLeast(1), count==limit)
    }
}
