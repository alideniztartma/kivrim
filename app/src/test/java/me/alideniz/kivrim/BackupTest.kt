package me.alideniz.kivrim

import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayOutputStream
import java.util.UUID

class BackupTest {
    @get:Rule val temp=TemporaryFolder()
    @Test fun roundTripSkipsNotesAndNeverReplacesLocalEdits() {
        val src=History(temp.newFolder())
        val dst=History(temp.newFolder())
        val id=UUID.randomUUID().toString()
        val turns=listOf(Turn("Örnek",false,"Evet",true,notes="notlar"),Turn("B",true,"yarım"))
        src.save(id,turns,"Türkçe")
        val out=ByteArrayOutputStream()
        assertEquals(1,src.exportTo(out))
        val json=out.toString("UTF-8")
        assertFalse(json.contains("notlar") || json.contains("yarım"))
        assertEquals(1,dst.importFrom(json.byteInputStream()))
        assertEquals("Evet",dst.read(id).turns.first().answer)
        dst.save(id,turns,"Yeni")
        assertEquals(0,dst.importFrom(json.byteInputStream()))
        assertEquals("Yeni",dst.read(id).info.title)
    }
    @Test fun validateBeforeWriting() {
        val src=History(temp.newFolder())
        val dst=History(temp.newFolder())
        val id=UUID.randomUUID().toString()
        src.save(id,listOf(Turn("Örnek",false)),"Test")
        val out=ByteArrayOutputStream()
        src.exportTo(out)
        val json=org.json.JSONObject(out.toString("UTF-8"))
        json.getJSONArray("chats").put(org.json.JSONObject().put("id","../test"))
        assertThrows(Exception::class.java) { dst.importFrom(json.toString().byteInputStream()) }
        assertTrue(dst.list().isEmpty())
        assertThrows(IllegalArgumentException::class.java) { dst.importFrom(ByteArray(8388609).inputStream()) }
    }
}
