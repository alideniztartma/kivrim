package me.alideniz.kivrim

import org.junit.Assert.*
import org.junit.Test

class PerformanceTest {
    @Test fun compareLatencyAndRate() {
        val cpu=Sample(Performance(),120,10.0)
        val npu=Sample(Performance(npu=true),60,20.0)
        assertEquals(npu,fastest(listOf(cpu,npu)))
        assertEquals(cpu,fastest(listOf(cpu,npu.copy(delayMs=4000))))
        assertEquals(cpu,fastest(listOf(npu.copy(rate=10.1),cpu)))
        assertNull(fastest(listOf(npu.copy(rate=Double.NaN),cpu.copy(rate=0.0))))
        assertEquals(Performance(),Performance.restore(Performance(gpu=true,npu=true).stored()))
    }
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
