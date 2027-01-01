package me.alideniz.kivrim

import java.time.*
import org.junit.Assert.*
import org.junit.Test

class TaskPlanTest {
    private val utc=ZoneOffset.UTC
    private val now=Instant.parse("2027-01-02T12:00:00Z")
    private val event=TaskPlan(Tool.EVENT,"Fizik","2027-01-02","13:00","45")

    @Test fun onlyValidDrafts() {
        assertEquals(event,parseTask("""{"tool":"EVENT","title":"Fizik","date":"2027-01-02","clock":"13:00","minutes":45}"""))
        for(json in listOf("""{"tool":"CALL","title":"X"}""","""{"tool":"EVENT","title":"X","uri":"test"}""",
            """{"tool":"TIMER","title":"X","minutes":-1}""","""{"tool":"ALARM","title":false}""",
            """{"tool":"ALARM","title":"X","clock":"25:80"}""","{}{}", "{}")) {
            assertTrue(runCatching { parseTask(json) }.isFailure)
        }
    }

    @Test fun validateBeforeDispatch() {
        assertNull(event.issue(now,utc))
        assertNotNull(event.copy(clock="12:00").issue(now,utc))
        assertNotNull(event.copy(date="2027-02-29").issue(now,utc))
        assertNotNull(event.copy(date="2099-01-02").issue(now,utc))
        assertNull(TaskPlan(Tool.ALARM,"Kalk",clock="06:30").issue(now,utc))
        assertNull(TaskPlan(Tool.TIMER,"Çay",minutes="4").issue(now,utc))
        assertNotNull(TaskPlan(Tool.TIMER,"Çay",minutes="0").issue(now,utc))
        val zone=ZoneId.of("Europe/Berlin")
        assertNull(event.copy(date="2027-03-28",clock="02:30").start(zone))
        assertNull(event.copy(date="2027-10-31",clock="02:30").start(zone))
    }

    @Test fun overlappingAndSubMinuteIntervals() {
        val hour=Span(0,3600000)
        val busy=listOf(Span(60000,120001),Span(0,100000),Span(780000,1200000))
        assertEquals(180000L,firstFree(hour,10,busy))
        assertEquals(1200000L,firstFree(hour,40,busy))
        assertNull(firstFree(hour,41,busy))
        assertFalse(hour.overlaps(Span(3600000,3660000)))
    }

    @Test fun budgetsAndContext() {
        assertEquals(Thinking.MEDIUM,Thinking.from("ON"))
        assertEquals(Thinking.AUTO,Thinking.from("unknown"))
        assertEquals(listOf(null,null,128,512,1536),Thinking.entries.map { it.budget(2560) })
        assertEquals(256,Thinking.HIGH.budget(512))
        assertEquals("",ModelProfile("").system)
        assertTrue(runCatching { ModelProfile("a".repeat(4001)) }.isFailure)
        val turns=(1..50).map { Turn("q$it",false,"a$it",it%2==0,notes="private") }
        val ctx=contextFor(turns,Turn("new",false,mode=Thinking.HIGH),false)
        assertEquals((40..50 step 2).flatMap { listOf("q$it","a$it") }+"new",ctx)
    }
}
