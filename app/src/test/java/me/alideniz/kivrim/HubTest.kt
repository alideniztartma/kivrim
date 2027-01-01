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
                        val h=Native.open(tmp.absolutePath.encodeToByteArray(),2)
                        try {
                            val n=Native.prepare(h,arrayOf("What is 2 + 2?".encodeToByteArray()))
                            assertTrue(n>0)
                            Native.thinkingPrefix(h)
                            while(Native.prefill(h)) { }
                            val answer=java.io.ByteArrayOutputStream()
                            for(i in 1..24) {
                                val piece=Native.next(h) ?: break
                                answer.write(piece)
                            }
                            assertTrue(answer.toString("UTF-8").isNotBlank())
                            Native.reset(h)
                            println("KIVRIM_JNI_OK promptTokens=$n outputBytes=${answer.size()}")
                        } finally { Native.close(h) }
                    }
                } finally { tmp.delete() }
            }
        }
    }
}
