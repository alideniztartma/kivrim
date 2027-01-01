package me.alideniz.kivrim

import java.io.File
import java.util.UUID
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class HistoryTest {
    @get:Rule val dir=TemporaryFolder()
    private val id=UUID.randomUUID().toString()
    private val question=Turn("İlk soru\n2",true,mode=Thinking.ON,model="Test")
    private val full=question.render("<think>private-note</think>cevap",true)

    @Test fun reloadAndRemove() {
        val items=listOf(full,question.render("partial-output",false))
        History(dir.root).save(id,items,chatTitle(question.query))
        val loaded=History(dir.root)
        val info=loaded.list().single()
        assertEquals("İlk soru 2",info.title)
        assertEquals(2,info.count)
        val rows=loaded.read(id).turns
        assertEquals(full.copy(notes=""),rows.first())
        assertEquals(question,rows.last())
        val data=File(dir.root,"chats/$id.chat").readText()
        assertFalse(data.contains("private-note"))
        assertFalse(data.contains("partial-output"))
        loaded.delete(id)
        assertTrue(loaded.list().isEmpty())
    }
    @Test fun branchPreservesOriginalAndDropsFuture() {
        val original=listOf(full,full.copy(query="ikinci"),full.copy(query="üçüncü"))
        val store=History(dir.root)
        store.save(id,original,"Özgün")
        val branch=beforeRevision(original,1)+full.copy(query="değişti")
        store.save(UUID.randomUUID().toString(),branch,"Yeni")
        assertEquals(3,store.read(id).turns.size)
        assertEquals(2,store.list().size)
        assertEquals(listOf("İlk soru\n2","değişti"),branch.map { it.query })
        assertEquals(original,beforeRevision(original,null))
        assertTrue(beforeRevision(original,0).isEmpty())
    }
    @Test fun overwriteAndSkipDamagedEntries() {
        val store=History(dir.root)
        store.save(id,listOf(question),"Önce")
        store.save(id,listOf(full),"Sonra")
        File(dir.root,"chats/${UUID.randomUUID()}.chat").writeText("{")
        assertEquals("Sonra",store.list().single().title)
        assertEquals("cevap",store.read(id).turns.single().answer)
        assertThrows(IllegalArgumentException::class.java) {store.delete("../file")}
    }
    @Test fun gemmaChannelAcrossPieces() {
        val stream="<|channel>thought\nnotlar\n<channel|>son"
        for(i in 1..stream.indexOf("son")) assertEquals("",parseReply(stream.take(i),true).answer)
        assertEquals(Parsed("son","notlar",false),parseReply(stream,false))
        val literal="`<|channel>thought`"
        assertEquals(literal,parseReply(literal,false).answer)
        assertEquals(listOf(question.prompt(false)),contextFor(emptyList(),question,withMode=false))
    }
}
