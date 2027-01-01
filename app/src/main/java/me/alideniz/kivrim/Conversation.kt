package me.alideniz.kivrim

data class Turn(
    val query:String, val code:Boolean, val answer:String="", val complete:Boolean=false,
    val notes:String="", val thinking:Boolean=false, val mode:Thinking=Thinking.AUTO, val model:String=""
) {
    fun prompt(withMode:Boolean=true):String {
        val request=if(code)
            "Çalışan kod üret. Kodu dil etiketi içeren üç ters tırnaklı bir Markdown bloğuna koy. Gerekirse Türkçe kısa bir açıklama ekle.\n\n$query"
        else query
        return if(!withMode || mode==Thinking.AUTO) request else "$request\n${mode.directive}"
    }
    fun render(raw:String,done:Boolean):Turn {
        val parsed=parseReply(raw,!done)
        return copy(answer=parsed.answer,notes=parsed.notes,thinking=parsed.thinking && !done,
            complete=done && !parsed.thinking && parsed.answer.isNotBlank())
    }
}

fun contextFor(history: List<Turn>, current: Turn, withMode:Boolean=true): List<String> =
    history.asReversed().asSequence().filter { it.complete }.take(6).toList().asReversed().flatMap { listOf(it.prompt(false), it.answer) } + current.prompt(withMode)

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
