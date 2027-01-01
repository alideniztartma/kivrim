package me.alideniz.kivrim

import java.text.Normalizer
import java.time.*
import java.util.Locale

/** Only explicit, single clock commands typed in the composer. Never execute model output. */
data class ClockCommand(val tool:Tool,val clock:LocalTime?=null,val minutes:Int?=null,
                        val dayOffset:Int?=null,val notice:String="",val unsupported:Boolean=false)

private fun normalizedClockText(text:String):String=Normalizer.normalize(
    text.lowercase(Locale.forLanguageTag("tr-TR")),Normalizer.Form.NFD)
    .replace(Regex("\\p{M}+"),"").replace('ı','i').replace('’','\'').trim()

fun clockCommand(text:String):ClockCommand? {
    if(text.length>220 || text.contains('\n') || text.contains('`') || text.contains('"')) return null
    val s=normalizedClockText(text)
    // Questions about how to set an alarm, negation, code, and indirect requests are chat.
    if(Regex("\\b(nasil|neden|nedir|neye|ornek|kod|fonksiyon|kurma|kurmayin|ayarlama|ayarlamayin|baslatma|kurmasin|kurmayacaksin|istemiyorum|istemedim|iptal|kapat|sil|eger|diyelim|diyince|demek|anlat)\\b").containsMatchIn(s)) return null
    val wake=Regex("\\buyandir(?:ir)?(?: misin| misiniz)?\\b").containsMatchIn(s)
    val alarm=wake || Regex("\\balarm(?:i|ini)?\\b").containsMatchIn(s)
    val timer=Regex("\\b(?:sayac(?:i|ini)?|zamanlayici(?:yi)?)\\b").containsMatchIn(s)
    if(alarm==timer || (!wake && !Regex("\\b(?:kur(?:abilir|ar)?|ayarla(?:yabilir|r)?|baslat(?:abilir|ir)?|ekle(?:yebilir|r)?)(?: misin| misiniz)?\\b").containsMatchIn(s))) return null
    val unsupported=Regex("\\b(?:her|tekrar|hafta|haftalik|pazartesi|sali|carsamba|persembe|cuma|cumartesi|pazar|ertesi|obur|sonra)\\b").containsMatchIn(s.replace("ogleden sonra","ogleden")) ||
        Regex("\\d{1,2}[./-]\\d{1,2}[./-]\\d{2,4}").containsMatchIn(s)
    val day=when { Regex("\\byarin\\b").containsMatchIn(s)->1; Regex("\\bbugun\\b").containsMatchIn(s)->0; else->null }
    val numbers=Regex("(?<!\\d)\\d{1,4}(?:(?:[:.])\\d{1,2})?(?!\\d)").findAll(s).map { it.value }.toList()
    if(timer) {
        // Keep the established timer range. Composite/second-based duration isn't inferred.
        val m=Regex("(?<!\\d)(\\d{1,4})\\s*(?:dakika(?:lik)?|dk)\\b").findAll(s).toList()
        val minutes=if(m.size==1 && numbers.size==1) m[0].groupValues[1].toIntOrNull()?.takeIf { it in 1..1440 } else null
        val bad=unsupported || day!=null || Regex("\\b(?:saniye|sn|saat)\\b").containsMatchIn(s)
        return ClockCommand(Tool.TIMER,minutes=minutes,unsupported=bad,
            notice=if(bad) "Şimdilik yalnız tek bir dakika süresi başlatılabilir." else if(minutes==null && numbers.isNotEmpty()) "Tek bir geçerli dakika süresi seç." else "")
    }
    if(unsupported || Regex("\\b(?:dakika|dk|saniye|sn|kadar|gun)\\b").containsMatchIn(s) || (Regex("\\bbugun\\b").containsMatchIn(s) && Regex("\\byarin\\b").containsMatchIn(s)))
        return ClockCommand(Tool.ALARM,unsupported=true,notice="Bu alarm tarihi veya tekrar düzeni desteklenmiyor. Saat uygulamasından ayarla.")
    if(numbers.size!=1) return ClockCommand(Tool.ALARM,dayOffset=day,notice=if(numbers.size>1) "Bir alarm için tek saat seç." else "")
    val parts=numbers.single().split(':','.')
    var hour=parts[0].toIntOrNull() ?: -1
    val half=Regex("\\bbucuk(?:ta)?\\b").containsMatchIn(s)
    val minute=parts.getOrNull(1)?.toIntOrNull() ?: if(half) 30 else 0
    val morning=Regex("\\b(?:sabah|gece)\\b").containsMatchIn(s)
    val evening=Regex("\\b(?:aksam|ogleden sonra|ogle)\\b").containsMatchIn(s)
    if(evening && hour in 1..11) hour+=12
    val contradictory=(morning && evening) || (morning && hour>=12 && !s.contains("gece"))
    // Explicit dates with a clock word, or an unadorned integer hour, are supported.
    val invalid=contradictory || (half && parts.size>1) || Regex("\\bceyrek(?:te)?\\b").containsMatchIn(s) || (parts.size==1 && parts[0].length>2) || hour !in 0..23 || minute !in 0..59
    return ClockCommand(Tool.ALARM,clock=if(invalid) null else LocalTime.of(hour,minute),dayOffset=day,
        notice=if(invalid) "Geçerli bir saat seç." else "")
}

fun nextAlarmDate(clock:LocalTime,now:ZonedDateTime):LocalDate {
    val today=now.toLocalDate()
    return if(clock.isAfter(now.toLocalTime())) today else today.plusDays(1)
}

fun ClockCommand.alarmDateIssue(clock:LocalTime?,now:ZonedDateTime):String? {
    if(unsupported) return notice
    if(clock==null) return "Önce saati seç."
    val day=nextAlarmDate(clock,now)
    if(dayOffset!=null && day!=now.toLocalDate().plusDays(dayOffset.toLong()))
        return "Saat uygulaması yalnız bir sonraki bu saati kurar. İstediğin günle eşleşmiyor."
    if(now.zone.rules.getValidOffsets(LocalDateTime.of(day,clock)).size!=1)
        return "Bu saat zaman değişimi nedeniyle belirsiz. Başka saat seç."
    return null
}
