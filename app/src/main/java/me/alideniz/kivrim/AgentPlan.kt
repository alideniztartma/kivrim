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
Son kullanıcı mesajını değerlendir. Sadece bir JSON nesnesi yaz; yorum ve Markdown yazma.
Bilgi isteyen sohbet veya nasıl yapılır sorusu ise {"kind":"CHAT"}. Rica ya da soru biçiminde doğrudan bir telefon işlemi isteniyorsa TASK seç. Desteklenmeyen bir dış işlem, birden çok ayrı işlem,
silme, iptal, tekrarlı görev, mesaj gönderme veya cihazı genel kontrol etme isteği ise {"kind":"UNSUPPORTED"}.
Açık bir telefon görevi ise {"kind":"TASK","tool":"ALARM","title":"Uyan","date":"YYYY-MM-DD","clock":"07:30","minutes":""}.
tool yalnız ALARM (bir sonraki saat), TIMER (1–1440 dakika), EVENT (takvim etkinliği), REMINDER (yerel bildirim) olabilir.
Başlık kısa Türkçe; kullanıcı başlık vermediyse araç adını kullan. Belirsiz tarih/saat/süreyi uydurma, boş bırak. Tarih açıkça isteniyorsa yaz.
Bir zaman aralığı veya birden çok görev seçildiyse UNSUPPORTED. Hiçbir eylemi çalıştırdığını iddia etme.
Sadece taslak çıkar: kullanıcının ayrıca onaylaması gerekir.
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
