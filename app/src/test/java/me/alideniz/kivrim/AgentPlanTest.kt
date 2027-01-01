package me.alideniz.kivrim

import java.time.*
import org.junit.Assert.*
import org.junit.Test

class AgentPlanTest {
    @Test fun classifiesOnlyReviewedPlans() {
        assertEquals(AgentDecision.Chat,parseAgentDecision("""{"kind":"CHAT"}"""))
        assertEquals(AgentDecision.Unsupported,parseAgentDecision("""{"kind":"UNSUPPORTED"}"""))
        val r=parseAgentDecision("""{"kind":"TASK","tool":"ALARM","title":"Uyan","date":"2027-01-02","clock":"07:00","minutes":""}""")
        assertEquals(AgentDecision.Review(TaskPlan(Tool.ALARM,"Uyan","2027-01-02","07:00")),r)
        val event=parseAgentDecision("""{"kind":"TASK","tool":"EVENT","title":"Fizik","date":"","clock":"","minutes":45}""")
        assertEquals(AgentDecision.Review(TaskPlan(Tool.EVENT,"Fizik",minutes="45")),event)
        assertEquals(AgentDecision.Review(TaskPlan(Tool.TIMER,"Çay",minutes="5")),
            parseAgentDecision("""{"kind":"TASK","tool":"TIMER","title":"Çay","minutes":5}"""))
        assertEquals(AgentDecision.Review(TaskPlan(Tool.REMINDER,"Tekrar",date="2027-01-02",clock="17:30")),
            parseAgentDecision("""{"kind":"TASK","tool":"REMINDER","title":"Tekrar","date":"2027-01-02","clock":"17:30"}"""))
    }
    @Test fun rejectsMalformedOrUnlistedActions() {
        for(raw in listOf("""{"kind":"CHAT","tool":"ALARM"}""","""{"kind":"TASK","tool":"SMS","title":"x"}""",
            """{"kind":"TASK","tool":"ALARM","title":"x","clock":"25:00"}""",
            """{"kind":"TASK","tool":"TIMER","title":"x","minutes":0}""",
            """{"kind":"TASK","tool":"REMINDER","title":"x","date":"2027-02-29"}""",
            """{"kind":"TASK","tool":"ALARM","title":"x","uri":"content://private"}""",
            """{"kind":"TASK","tool":"ALARM","title":false}""",
            """{"kind":"TASK","tool":"ALARM","title":"x","execute":true}""",
            """{"kind":"TASK","tool":"ALARM","title":"x"}{"kind":"CHAT"}""",
            """[{"kind":"CHAT"}]""","aracı çalıştırdım","{}")) {
            assertTrue(raw,runCatching { parseAgentDecision(raw) }.isFailure)
        }
    }
    @Test fun actualAlarmDateMustMatchNextOccurrence() {
        val zone=ZoneId.of("Europe/Istanbul")
        val now=ZonedDateTime.of(2027,1,1,20,40,0,0,zone).toInstant()
        val task=TaskPlan(Tool.ALARM,"Uyan","2027-01-02","07:00")
        assertNull(task.issue(now,zone))
        assertNotNull(task.copy(date="2027-01-03").issue(now,zone))
        assertNotNull(task.copy(clock="22:00").issue(now,zone))
        assertNull(task.copy(date="").issue(now,zone))
    }
}
