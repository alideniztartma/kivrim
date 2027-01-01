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
    @Test fun failedDevicesAreNotBenchmarkedAsCpu() {
        val opened=mutableListOf<Performance>()
        var clears=0
        val calls=mutableListOf<Int>()
        val fake=object:Engine {
            override fun clearContext() { clears++ }
            override fun close() {}
            override fun load(file:java.io.File,config:Performance):Performance {
                opened+=config
                if(config.gpu && config.npu) error("driver")
                return config.copy(npu=false)
            }
            override suspend fun reply(turns:List<String>,mode:Thinking,template:Template,retry:Boolean,system:String,
                                       maxTokens:Int,onText:(String)->Unit):Stats {
                assertEquals(1,turns.size)
                calls+=maxTokens
                return Stats(20,maxTokens,if(opened.last().gpu) 14.0 else 8.0,false,"plain",0L,false)
            }
        }
        val result=kotlinx.coroutines.runBlocking {
            measureSpeed(fake,java.io.File("test"),Performance(),Template.AUTO,true,true) {}
        }
        assertEquals(4,opened.distinct().size)
        assertEquals(2,result.size)
        assertEquals(listOf(4,32,32,4,32,32),calls)
        assertEquals(calls.size,clears)
        assertEquals(Performance(gpu=true),fastest(result)?.config)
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
