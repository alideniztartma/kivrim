package me.alideniz.kivrim

import org.junit.Assert.*
import org.junit.Test

class PerformanceTest {
    @Test fun optInIsSessionOnly() {
        for(n in Performance.threadOptions) for(c in Performance.contexts) {
            val tuned=Performance(n,c,true)
            assertEquals(tuned.copy(gpu=false),Performance.restore(tuned.stored()))
        }
    }
    @Test fun badSettingsCannotReachNative() {
        listOf(null,"","42/42","4/0","4/8192/1").forEach { assertEquals(Performance(),Performance.restore(it)) }
        assertThrows(IllegalArgumentException::class.java) {Performance(0,2048)}
    }
    @Test fun generationFitsSelectedMemory() {
        assertEquals(512,Performance(2,2048).tokenLimit(1536))
        assertEquals(2560,Performance(6,8192).tokenLimit(1000))
        assertThrows(IllegalArgumentException::class.java) {Performance(4,2048).tokenLimit(1537)}
    }
}
