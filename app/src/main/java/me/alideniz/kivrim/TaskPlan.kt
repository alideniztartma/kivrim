package me.alideniz.kivrim

import java.time.*
import java.time.format.DateTimeFormatter
import org.json.JSONObject

enum class Tool(val label:String,val action:String) {
    EVENT("Takvim","Takvimde aç"), REMINDER("Hatırlatma","Hatırlatmayı kur"),
    ALARM("Alarm","Saat uygulamasına gönder"), TIMER("Sayaç","Sayacı başlat")
}

data class TaskPlan(val tool:Tool=Tool.EVENT,val title:String="",val date:String="",
                    val clock:String="",val minutes:String="") {
    fun length():Int?=minutes.toIntOrNull()?.takeIf { it in 1..1440 }
    fun day():LocalDate?=runCatching { LocalDate.parse(date) }.getOrNull()
    fun time():LocalTime?=if(clock.matches(Regex("[0-9]{2}:[0-9]{2}")))
        runCatching { LocalTime.parse(clock) }.getOrNull() else null
    fun start(zone:ZoneId):Instant? {
        val local=LocalDateTime.of(day() ?: return null,time() ?: return null)
        // Never silently normalize missing or ambiguous local times.
        val offset=zone.rules.getValidOffsets(local).singleOrNull() ?: return null
        return local.toInstant(offset)
    }
    fun issue(now:Instant,zone:ZoneId):String? {
        if(title.isBlank() || title.length>140) return "Kısa bir başlık yaz."
        if((tool==Tool.EVENT || tool==Tool.TIMER) && length()==null) return "1 ile 1440 dakika arasında bir süre gir."
        if(tool==Tool.TIMER) return null
        if(time()==null) return "Saati 14:30 biçiminde yaz."
        if(tool==Tool.ALARM) {
            val chosen=requireNotNull(time())
            val actual=now.atZone(zone)
            val next=nextAlarmDate(chosen,actual)
            if(date.isNotBlank() && day()!=next) return "Yalnız bir sonraki bu saat için alarm kurulabilir. Günü kontrol et."
            if(zone.rules.getValidOffsets(LocalDateTime.of(next,chosen)).size!=1)
                return "Bu saat zaman değişimi nedeniyle belirsiz. Başka saat seç."
            return null
        }
        val whenAt=start(zone) ?: return "Geçerli bir gün ve saat seç."
        if(!whenAt.isAfter(now)) return "Geçmiş bir saat seçtin."
        if(whenAt.isAfter(now.plusSeconds(366L*86400*5))) return "Önümüzdeki beş yıldan bir tarih seç."
        return null
    }
}

data class Span(val start:Long,val end:Long) {
    init { require(end>start) }
    fun overlaps(other:Span)=start<other.end && other.start<end
}

fun firstFree(window:Span,durationMinutes:Int,busy:List<Span>):Long? {
    require(durationMinutes in 1..1440)
    val length=durationMinutes*60000L
    var candidate=window.start
    for(block in busy.sortedBy { it.start }) {
        if(block.end<=candidate) continue
        if(candidate+length<=minOf(block.start,window.end)) return candidate
        candidate=((block.end+59999)/60000)*60000
        if(candidate>=window.end) return null
    }
    return candidate.takeIf { it+length<=window.end }
}

fun plannerPrompt(now:LocalDateTime):String =
    """Yerel görev taslağı çıkar. Şimdi ${now.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))}.
Yalnız tek JSON nesnesi döndür. Eylem gerçekleştirme. Anahtarlar tool, title, date, clock, minutes.
tool yalnız EVENT (takvim), REMINDER (bildirim), ALARM (saat) veya TIMER (sayaç) olabilir.
title kısa Türkçe başlık. date YYYY-MM-DD, clock HH:mm, minutes tam sayı. Eksik bilgiyi boş bırak. Desteklenmeyen istek için {} döndür."""

fun parseTask(text:String):TaskPlan {
    val body=text.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
    require(body.length<=2048 && body.startsWith("{") && body.endsWith("}"))
    require(body.count { it=='{' }==1 && body.count { it=='}' }==1 && '[' !in body)
    val obj=JSONObject(body)
    val fields=setOf("tool","title","date","clock","minutes")
    require(obj.keys().asSequence().all { it in fields })
    fun field(name:String):String {
        if(obj.isNull(name)) return ""
        val value=obj.get(name)
        require(value is String || (name=="minutes" && value is Int))
        return value.toString().trim()
    }
    val result=TaskPlan(Tool.valueOf(field("tool")),field("title"),field("date"),field("clock"),field("minutes"))
    require(result.title.length in 1..140 && result.title.none { it.isISOControl() })
    require(result.date.isEmpty() || (result.date.length==10 && result.day()!=null))
    require(result.clock.isEmpty() || result.time()!=null)
    require(result.minutes.isEmpty() || result.length()!=null)
    return result
}
