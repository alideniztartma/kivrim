package me.alideniz.kivrim

import org.junit.Assert.*
import org.junit.Test

class ThinkingTest {
    @Test fun partialTagsNeverFlash() {
        val raw="<think>örnek</think>son"
        for(i in 1..raw.indexOf("son"))
            assertEquals("",parseReply(raw.take(i),true).answer)
        assertEquals(Parsed("son","örnek",false),parseReply(raw,false))
    }
    @Test fun historyContainsOnlyFinalAnswers() {
        val old=Turn("A",false,mode=Thinking.ON).render("<think>örnek</think>yanıt",true)
        val user=Turn("B",false,mode=Thinking.OFF)
        assertEquals(listOf("A","yanıt","B\n/no_think"),contextFor(listOf(old),user))
        assertEquals("A\n/think",old.prompt())
        assertEquals("A",old.copy(mode=Thinking.AUTO).prompt())
    }
    @Test fun interruptedBlockCannotBecomeAnswer() {
        val t=Turn("A",false).render("<think>not",true)
        assertFalse(t.complete)
        assertEquals("",t.answer)
        assertFalse(t.thinking)
    }
    @Test fun preserveLiteralExamplesAndCode() {
        val code="Etiket `<think>`\n```html\n<think>text</think>\n```"
        assertEquals(code,parseReply(code,false).answer)
        assertEquals("a < b",parseReply("a < b",false).answer)
    }
    @Test fun handlesImplicitStartAndRepeatedTags() {
        assertEquals(Parsed("son","abc",false),parseReply("abc</think>\nson",false))
        assertEquals(Parsed("12","a\nb",false),parseReply("<think>a</think>1<THINK>b</THINK>2",false))
    }
}
