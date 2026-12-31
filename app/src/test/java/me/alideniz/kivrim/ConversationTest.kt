package me.alideniz.kivrim

import org.junit.Assert.*
import org.junit.Test

class ConversationTest {
    @Test fun codeKeepsWhitespaceAndLanguage() {
        val parsed = blocks("Örnek\n```python\nif True:\n    print('ı')\n```\nBitti")
        assertEquals(listOf(Block("Örnek"), Block("if True:\n    print('ı')","python"), Block("Bitti")),parsed)
    }
    @Test fun streamingUnclosedFence() {
        assertEquals(Block("fun main()", "kotlin"), blocks("```kotlin\nfun main()").single())
    }
    @Test fun historyNeverContainsInterruptedTurns() {
        val a = Turn("iptal",false,"yarım")
        val b = Turn("test",false,"tam",true)
        assertEquals(listOf("test","tam","devam"), contextFor(listOf(a,b),Turn("devam",false)))
    }
    @Test fun modeOnlyDecoratesCodeRequests() {
        val request = "Kotlin sayaç"
        assertEquals(request,Turn(request,false).prompt())
        assertTrue(Turn(request,true).prompt().endsWith(request))
        assertTrue(Turn(request,true).prompt().contains("Markdown"))
    }
    @Test fun windowKeepsWholePairs() {
        val list = (1..8).map { Turn("s$it",false,"c$it",true) }
        val input = contextFor(list,Turn("son",false))
        assertEquals(13,input.size)
        assertEquals("s3",input.first())
        assertEquals("son",input.last())
    }
}
