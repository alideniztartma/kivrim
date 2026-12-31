package me.alideniz.kivrim

data class Turn(val query: String, val code: Boolean, val answer: String = "", val complete: Boolean = false) {
    fun prompt() = if (!code) query else
        "Çalışan kod üret. Kodu dil etiketi içeren üç ters tırnaklı bir Markdown bloğuna koy. Gerekirse Türkçe kısa bir açıklama ekle.\n\n$query"
}

fun contextFor(history: List<Turn>, current: Turn): List<String> =
    history.filter { it.complete }.takeLast(6).flatMap { listOf(it.prompt(), it.answer) } + current.prompt()

data class Block(val text: String, val language: String? = null)
fun blocks(text: String): List<Block> {
    val result = mutableListOf<Block>()
    var lang: String? = null
    val lines = mutableListOf<String>()
    fun flush() {
        if (lines.isNotEmpty()) result += Block(lines.joinToString("\n"), lang)
        lines.clear()
    }
    for (line in text.lineSequence()) {
        if (line.startsWith("```") && (lang == null || line.trim() == "```")) {
            flush()
            lang = if (lang == null) line.drop(3).trim().take(30).ifBlank { "Kod" } else null
        } else lines.add(line)
    }
    flush()
    return result
}
