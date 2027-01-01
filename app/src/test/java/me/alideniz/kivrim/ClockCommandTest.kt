package me.alideniz.kivrim

import java.time.*
import org.junit.Assert.*
import org.junit.Test

class ClockCommandTest {
    private val zone=ZoneId.of("Europe/Istanbul")
    private val now=ZonedDateTime.of(2027,1,1,20,40,30,0,zone)
    @Test fun naturalDirectCommands() {
        assertEquals(LocalTime.of(7,0),clockCommand("Yarın sabah 7'ye alarm kur")?.clock)
        assertEquals(1,clockCommand("Yarın sabah 7'ye alarm kur")?.dayOffset)
        assertEquals(LocalTime.of(7,30),clockCommand("07.30'a alarm kurabilir misin?")?.clock)
        assertEquals(LocalTime.of(19,15),clockCommand("Akşam 7:15'e alarm ayarla")?.clock)
        assertEquals(LocalTime.of(15,0),clockCommand("Öğleden sonra 3'e alarm ayarla")?.clock)
        assertEquals(LocalTime.of(7,30),clockCommand("sabah 7 buçukta alarm kur")?.clock)
        assertEquals(LocalTime.of(7,0),clockCommand("Yarın sabah 7'de uyandır")?.clock)
        assertEquals(Tool.ALARM,clockCommand("alarm kur")?.tool)
        assertNull(clockCommand("alarm kur")?.clock)
        assertEquals(5,clockCommand("5 dakikalık sayaç başlat")?.minutes)
        assertEquals(10,clockCommand("10 dk zamanlayıcı ayarlayabilir misin")?.minutes)
    }
    @Test fun noSilentGuessOrWrongDate() {
        assertNull(clockCommand("25:80 alarm kur")?.clock)
        assertNull(clockCommand("7 ve 8 alarm kur")?.clock)
        assertTrue(clockCommand("her gün 7'ye alarm kur")!!.unsupported)
        assertTrue(clockCommand("5 dakika sonra alarm kur")!!.unsupported)
        assertTrue(clockCommand("5 dakika alarm kur")!!.unsupported)
        assertTrue(clockCommand("30 saniye sayaç başlat")!!.unsupported)
        assertNull(clockCommand("1441 dakika sayaç kur")?.minutes)
        assertEquals(LocalDate.of(2027,1,2),nextAlarmDate(LocalTime.of(7,0),now))
        assertEquals(LocalDate.of(2027,1,1),nextAlarmDate(LocalTime.of(21,0),now))
        assertNull(clockCommand("yarın 7'ye alarm kur")!!.alarmDateIssue(LocalTime.of(7,0),now))
        assertNotNull(clockCommand("yarın 21'e alarm kur")!!.alarmDateIssue(LocalTime.of(21,0),now))
        assertNotNull(clockCommand("bugün 7'ye alarm kur")!!.alarmDateIssue(LocalTime.of(7,0),now))
        val berlin=ZoneId.of("Europe/Berlin")
        val beforeDst=ZonedDateTime.of(2027,3,27,20,0,0,0,berlin)
        assertNotNull(clockCommand("yarın 02:30 alarm kur")!!.alarmDateIssue(LocalTime.of(2,30),beforeDst))
    }
    @Test fun ordinaryChatNeverRunsClock() {
        listOf("Alarm nasıl kurulur?", "Alarm kurma", "Alarm kur istemiyorum",
            "Alarm kur diye kod yaz", "Alarm kur ve sayaç başlat",
            "Alarm nedir?", "Alarm kur diyince kurmuyor", "Alarmı iptal et",
            "Eğer alarm kur dersen ne olur?", "\"alarm kur\" yaz")
            .forEach { assertNull(it,clockCommand(it)) }
    }
}
