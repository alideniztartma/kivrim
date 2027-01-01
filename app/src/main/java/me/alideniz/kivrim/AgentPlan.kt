package me.alideniz.kivrim

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import org.json.JSONObject

sealed interface AgentDecision {
    data object Chat:AgentDecision
    data object Unsupported:AgentDecision
    data class Review(val plan:TaskPlan):AgentDecision
}

// This prompt is isolated from chat history and user-configured model personality.
// Only a reviewed proposal, never an executable action, can emerge from the model.
fun agentPrompt(now:LocalDateTime):String = """
Sen Kıvrım'ın yerel görev seçicisisin. Şimdi ${now.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))}.
Bugün: ${now.toLocalDate()}. Yarın: ${now.toLocalDate().plusDays(1)}.
Yalnız bir JSON nesnesi yaz. Markdown ve başka metin yok. Açıkça istenen tek telefon işlemi için TASK; bilgi sorusu için CHAT; desteklenmeyen işlem veya birden çok ayrı işlem için UNSUPPORTED.
Sadece ALARM (bir sonraki saat), TIMER (dakika), EVENT (takvim), REMINDER (bildirim).
Tarih YYYY-MM-DD, clock 24 saat HH:mm, minutes tam sayı. Eksikleri uydurma: "". Başlık kısa Türkçe. İşlem yaptığını iddia etme.
Farklı örnekler:
"Bugün saat 21:45 için alarm ayarla" -> {"kind":"TASK","tool":"ALARM","title":"Alarm","date":"${now.toLocalDate()}","clock":"21:45","minutes":""}
"3 dakika say" -> {"kind":"TASK","tool":"TIMER","title":"Sayaç","date":"","clock":"","minutes":3}
"Yarın 11:20'de kitap almayı hatırlat" -> {"kind":"TASK","tool":"REMINDER","title":"Kitap al","date":"${now.toLocalDate().plusDays(1)}","clock":"11:20","minutes":""}
"Yarın 10:15'te 20 dakika matematik çalışmasını takvime ekle" -> {"kind":"TASK","tool":"EVENT","title":"Matematik","date":"${now.toLocalDate().plusDays(1)}","clock":"10:15","minutes":20}
"Felsefe nedir?" -> {"kind":"CHAT"}
"WhatsApp mesajı gönder" -> {"kind":"UNSUPPORTED"}
""".trimIndent()

fun parseAgentDecision(text:String):AgentDecision {
    val body=text.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
    require(body.length<=2048 && body.startsWith("{") && body.endsWith("}"))
    require(body.count { it=='{' }==1 && body.count { it=='}' }==1 && '[' !in body)
    val obj=JSONObject(body)
    val keys=obj.keys().asSequence().toSet()
    require(obj.opt("kind") is String)
    return when(obj.getString("kind")) {
        "CHAT" -> { require(keys==setOf("kind")); AgentDecision.Chat }
        "UNSUPPORTED" -> { require(keys==setOf("kind")); AgentDecision.Unsupported }
        "TASK" -> {
            require(keys.all { it in setOf("kind","tool","title","date","clock","minutes") })
            obj.remove("kind")
            AgentDecision.Review(parseTask(obj.toString()))
        }
        else -> error("agent decision")
    }
}
