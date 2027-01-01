package me.alideniz.kivrim

import java.io.File
import java.util.UUID
import java.security.MessageDigest
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class LibraryTest {
    @get:Rule val root=TemporaryFolder()

    @Test fun migrateThenSwitchAndRemove() {
        File(root.root,"current.gguf").writeText("GGUFold")
        File(root.root,"model.txt").writeText("A")
        val store=ModelStore(root.root)
        store.migrate()
        store.migrate()
        assertEquals("legacy",store.selected())
        val job=UUID.randomUUID()
        store.partial(job).writeText("GGUFnew")
        assertEquals(1,store.list().size)
        store.install(store.partial(job),"second","B","test")
        store.select("second")
        val reopened=ModelStore(root.root)
        assertEquals(setOf("A","B"),reopened.list().map{it.name}.toSet())
        assertEquals("second",reopened.selected())
        reopened.remove("legacy")
        assertEquals("GGUFnew",reopened.weights("second").readText())
        assertEquals("second",reopened.selected())
        reopened.remove("second")
        assertNull(reopened.selected())
        assertTrue(reopened.list().isEmpty())
    }

    @Test fun rejectUnsafeIdentifiers() {
        val store=ModelStore(root.root)
        assertThrows(IllegalArgumentException::class.java){ store.remove("../secret") }
        val w=Weights("a/b","a".repeat(40),"sub/file.gguf",100,null)
        assertNotEquals(w.key,w.copy(repo="x/y").key)
        assertNotEquals(w.key,w.copy(revision="b".repeat(40)).key)
    }

    @Test fun resumeChecksRange() {
        assertEquals(5L,resumeOffset(5,10,206,"bytes 5-9/10",5))
        assertEquals(0L,resumeOffset(5,10,200,null,10))
        assertThrows(HubError::class.java){ resumeOffset(5,10,206,"bytes 3-7/10",5) }
        assertThrows(HubError::class.java){ resumeOffset(5,10,206,"bytes 5-9/10",6) }
    }

    @Test fun checksumIncludesEarlierBytes() {
        val full="GGUF123456789"
        val hash=MessageDigest.getInstance("SHA-256").digest(full.toByteArray()).joinToString(""){"%02x".format(it)}
        val tmp=root.newFile()
        tmp.writeText(full.take(6))
        copyChecked(full.drop(6).byteInputStream(),tmp,full.length.toLong(),hash,6){}
        assertEquals(full,tmp.readText())
        tmp.writeText("GGUFZZ")
        assertThrows(HubError::class.java) {
            copyChecked(full.drop(6).byteInputStream(),tmp,full.length.toLong(),hash,6){}
        }
        copyChecked(full.byteInputStream(),tmp,full.length.toLong(),hash,0){}
        assertEquals(full,tmp.readText())
    }
}
