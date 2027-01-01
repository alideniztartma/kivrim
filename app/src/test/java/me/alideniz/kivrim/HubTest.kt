package me.alideniz.kivrim

import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.Assert.*
import java.io.File
import java.security.MessageDigest

class HubTest {
    private val sha="a".repeat(40)
    @Test fun validateModelPath() {
        assertTrue(Hub.validId("Qwen/Qwen2.5-1.5B-Instruct-GGUF"))
        assertFalse(Hub.validId("../secret"))
        assertFalse(Hub.validId("http://example.org"))
        val w=Weights("a/b",sha,"sub/Model 1.gguf",8,null)
        assertEquals("https://huggingface.co/a/b/resolve/$sha/sub/Model%201.gguf",w.url().toString())
        assertThrows(IllegalArgumentException::class.java){ w.copy(path="../secret.gguf").url() }
    }
    @Test fun singleWeightsOnly() {
        val result=Hub.parse("a/b","""{"sha":"$sha","siblings":[
           {"rfilename":"info.md"},{"rfilename":"foo-00001-of-00002.gguf"},
           {"rfilename":"mmproj-f16.gguf"},{"rfilename":"f16.gguf","size":45},
           {"rfilename":"q4_k_m.GGUF","lfs":{"size":30,"sha256":"${"b".repeat(64)}"}}
        ]}""")
        assertEquals(listOf("q4_k_m.GGUF","f16.gguf"),result.map{it.name})
        assertEquals(30L,result.first().size)
        assertEquals("b".repeat(64),result.first().digest)
    }
    @Test fun copyIntegrity() {
        val tmp=File.createTempFile("kivrim",".part")
        try {
            val data="GGUFtest".toByteArray()
            val sha256=MessageDigest.getInstance("SHA-256").digest(data).joinToString(""){"%02x".format(it)}
            copyChecked(data.inputStream(),tmp,8,sha256){}
            assertArrayEquals(data,tmp.readBytes())
            assertThrows(HubError::class.java) {copyChecked(data.inputStream(),tmp,8,"0".repeat(64)){}}
            assertThrows(IllegalStateException::class.java) {copyChecked(data.inputStream(),tmp,9,null){}}
            assertThrows(IllegalStateException::class.java) {copyChecked("html".byteInputStream(),tmp,4,null){}}
            assertThrows(IllegalStateException::class.java) {copyChecked(data.inputStream(),tmp,Long.MAX_VALUE,null){}}
        } finally { tmp.delete() }
    }
    @Test fun optionalPublicHubCheck() {
        if(System.getenv("KIVRIM_HUB_CHECK")!="1") return
        runBlocking {
            val repos=Hub.search("Qwen2.5-1.5B-Instruct")
            assertTrue(repos.isNotEmpty())
            val file=Hub.files("Qwen/Qwen2.5-1.5B-Instruct-GGUF").first { it.name.contains("q4_k_m",true) }
            assertTrue(file.size>0)
            assertEquals("GGUF",Hub.probe(file))
            println("KIVRIM_HUB_OK ${file.name} ${file.size}")
            if(System.getenv("KIVRIM_RESUME_CHECK")=="1") {
                val test=Hub.files("unsloth/SmolLM2-135M-Instruct-GGUF").first { it.name.contains("q4_k_m",true) }
                require(test.size in 1_000_001..150_000_000L && test.digest!=null)
                val tmp=File.createTempFile("kivrim-hub",".part")
                try {
                    class Interrupted : java.io.IOException()
                    try {
                        Hub.download(test,tmp) { bytes,_ -> if(bytes>=1_000_000) throw Interrupted() }
                        fail("The synthetic interruption should stop the first request")
                    } catch(_:Interrupted) { }
                    val partial=tmp.length()
                    assertTrue(partial in 1_000_000L until test.size)
                    var from=-1L
                    Hub.download(test,tmp) { bytes,_ -> if(from<0) from=bytes }
                    assertEquals(partial,from)
                    assertEquals(test.size,tmp.length())
                    println("KIVRIM_RESUME_OK ${test.name} offset=$from bytes=${test.size}")
                    if(System.getenv("KIVRIM_JNI_CHECK")=="1") {
                        val h=Native.open(tmp.absolutePath.encodeToByteArray(),2,2048,true,true)
                        try {
                            assertFalse(Native.gpuActive(h))
                            assertFalse(Native.npuActive(h))
                            val n=Native.prepare(h,arrayOf("What is 2 + 2?".encodeToByteArray()),0,byteArrayOf(),false,byteArrayOf())
                            assertTrue(n>0)
                            Native.thinkingPrefix(h)
                            while(Native.prefill(h)) { }
                            val answer=java.io.ByteArrayOutputStream()
                            for(i in 1..24) {
                                val piece=Native.next(h) ?: break
                                answer.write(piece)
                            }
                            assertTrue(answer.toString("UTF-8").isNotBlank())
                            val format=Native.templateName(h)
                            assertTrue(format in setOf("jinja","builtin","chatml"))
                            val follow=arrayOf("A","B","C").map { it.encodeToByteArray() }.toTypedArray()
                            assertTrue(Native.prepare(h,follow,0,"chatml".encodeToByteArray(),true,DEFAULT_SYSTEM.encodeToByteArray())>0)
                            assertEquals("chatml",Native.templateName(h))
                            while(Native.prefill(h)) { }
                            Native.next(h)
                            Native.reset(h)
                            println("KIVRIM_JNI_OK ctx=2048 fallback=cpu format=$format promptTokens=$n outputBytes=${answer.size()}")
                        } finally { Native.close(h) }
                    }
                } finally { tmp.delete() }
            }
        }
    }

    @Test fun optionalGemmaCheck() {
        if (System.getenv("KIVRIM_GEMMA_CHECK")!="1") return
        check(System.getenv("KIVRIM_JNI_CHECK")=="1")
        runBlocking {
            val file=Hub.files("sinanelms/Gemma4-E2B-Turkish-Legal-QA-v4-GGUF")
                .single { it.name=="Gemma4-E2B-Turkish-Legal-QA-v4-Q5_K_M.gguf" }
            require(file.size in 3_000_000_000L..4_000_000_000L && file.digest!=null)
            val tmp=File.createTempFile("kivrim-gemma",".part")
            try {
                Hub.download(file,tmp) { _,_ -> }
                println("KIVRIM_GEMMA_FILE revision=${file.revision} bytes=${tmp.length()}")
                val h=Native.open(tmp.absolutePath.encodeToByteArray(),4,4096,false)
                try {
                    val first="Türkçe bir cümle ile selam ver."
                    val input=arrayOf(first.encodeToByteArray())
                    val plain=Native.prepare(h,input,0,byteArrayOf(),false,byteArrayOf())
                    val n=Native.prepare(h,input,0,byteArrayOf(),false,DEFAULT_SYSTEM.encodeToByteArray())
                    assertTrue(n>plain)
                    val format=Native.templateName(h)
                    assertTrue(format in setOf("jinja","gemma4"))
                    assertTrue(n>0)
                    val raw=java.io.ByteArrayOutputStream()
                    if(Native.thinkingPrefix(h)) raw.write("<think>".encodeToByteArray())
                    while(Native.prefill(h)) { }
                    for(i in 1..128) {
                        val piece=Native.next(h) ?: break
                        raw.write(piece)
                        if(i>=20 && parseReply(raw.toString("UTF-8"),true).answer.isNotBlank()) break
                    }
                    val reply=parseReply(raw.toString("UTF-8"),false)
                    assertTrue(reply.answer.isNotBlank())
                    val follow=arrayOf(first,reply.answer,"Kısalt.").map { it.encodeToByteArray() }.toTypedArray()
                    assertTrue(Native.prepare(h,follow,-1,byteArrayOf(),false,DEFAULT_SYSTEM.encodeToByteArray())>n)
                    assertTrue(Native.prepare(h,follow,3,"gemma4".encodeToByteArray(),true,DEFAULT_SYSTEM.encodeToByteArray())>n)
                    assertTrue(Native.thinkingPrefix(h))
                    assertEquals("gemma4",Native.templateName(h))
                    assertTrue(Native.gemmaPrefix(h))
                    while(Native.prefill(h)) { }
                    val boundary=Native.endThought(h,true)
                    assertTrue(boundary in 1..32)
                    assertNotNull(Native.next(h))
                    println("KIVRIM_PROFILE_OK defaultTokens=$plain systemTokens=$n boundaryTokens=$boundary")
                    println("KIVRIM_GEMMA_OK format=$format promptTokens=$n answerChars=${reply.answer.length}")
                } finally { Native.close(h) }
            } finally { tmp.delete() }
        }
    }
    @Test fun optionalAgentCheck() {
        if(System.getenv("KIVRIM_AGENT_CHECK")!="1") return
        check(System.getenv("KIVRIM_JNI_CHECK")=="1")
        runBlocking {
            val file=Hub.files("Qwen/Qwen2.5-1.5B-Instruct-GGUF").first { it.name.contains("q4_k_m",true) }
            require(file.size in 100_000_000L..2_000_000_000L && file.digest!=null)
            val tmp=File.createTempFile("kivrim-agent",".gguf")
            try {
                Hub.download(file,tmp) { _,_ -> }
                val h=Native.open(tmp.absolutePath.encodeToByteArray(),4,4096,false)
                try {
                    val prompt=agentPrompt(java.time.LocalDateTime.of(2027,1,1,20,0)).encodeToByteArray()
                    val cases=listOf("Bana sabah 07:30 için alarm kur" to Tool.ALARM,
                        "5 dakika sayaç başlat" to Tool.TIMER,
                        "Yarın 17:30'da ders çalışmamı hatırlat" to Tool.REMINDER,
                        "Yarın 16:00'da 45 dakikalık fizik dersi takvime ekle" to Tool.EVENT)
                    var correct=0
                    for((index,pair) in cases.withIndex()) {
                        Native.reset(h)
                        assertTrue(Native.prepare(h,arrayOf(pair.first.encodeToByteArray()),Thinking.OFF.level,
                            byteArrayOf(),false,prompt)>0)
                        val raw=java.io.ByteArrayOutputStream()
                        if(Native.thinkingPrefix(h)) raw.write("<think>".encodeToByteArray())
                        while(Native.prefill(h)) { }
                        for(i in 1..320) { val piece=Native.next(h) ?: break;raw.write(piece) }
                        val plan=runCatching { parseAgentDecision(parseReply(raw.toString("UTF-8"),false).answer) }.getOrNull()
                        val task=(plan as? AgentDecision.Review)?.plan
                        val ok=task!=null && task.tool==pair.second && when(pair.second) {
                            Tool.ALARM -> task.clock=="07:30"
                            Tool.TIMER -> task.length()==5
                            Tool.REMINDER -> task.date=="2027-01-02" && task.clock=="17:30"
                            Tool.EVENT -> task.date=="2027-01-02" && task.clock=="16:00" && task.length()==45
                        }
                        if(ok) correct++
                        println("KIVRIM_AGENT_CASE ${index+1} ok=$ok decision=${plan?.javaClass?.simpleName} tool=${task?.tool} date=${task?.date} clock=${task?.clock} minutes=${task?.minutes}")
                    }
                    println("KIVRIM_AGENT_RESULT $correct/${cases.size}")
                    assertEquals(cases.size,correct)
                    println("KIVRIM_AGENT_OK")
                } finally { Native.close(h) }
            } finally { tmp.delete() }
        }
    }

}
