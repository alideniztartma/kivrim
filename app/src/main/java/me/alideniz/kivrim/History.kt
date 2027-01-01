package me.alideniz.kivrim

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.io.ByteArrayOutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.UUID

data class ChatInfo(val id:String, val title:String, val updated:Long, val count:Int)
data class SavedChat(val info:ChatInfo, val turns:List<Turn>)

// One atomic file per chat. Read only its first line to populate the drawer.
// The owning ChatModel serializes all access on its model worker.
class History(root:File) {
    private val dir=File(root,"chats")
    private fun file(id:String):File {
        require(UUID.fromString(id).toString()==id)
        return File(dir,"$id.chat")
    }
    private fun info(id:String,line:String):ChatInfo {
        val head=JSONObject(line)
        require(head.getInt("version")==1)
        return ChatInfo(id,head.getString("title"),head.getLong("updated"),head.getInt("count"))
    }
    fun list():List<ChatInfo> = dir.listFiles().orEmpty().filter { it.extension=="chat" }.mapNotNull { path ->
        runCatching {
            val id=path.nameWithoutExtension
            file(id).bufferedReader().use { info(id,it.readLine()) }
        }.getOrNull()
    }.sortedByDescending { it.updated }

    fun read(id:String):SavedChat = file(id).bufferedReader().use { reader ->
        val header=info(id,reader.readLine())
        val rows=JSONArray(reader.readText())
        require(rows.length()==header.count && header.count>0)
        SavedChat(header,decode(rows))
    }

    private fun decode(rows:JSONArray)=List(rows.length()) { i ->
            val r=rows.getJSONObject(i)
            Turn(r.getString("query"),r.getBoolean("code"),r.getString("answer"),
                r.getBoolean("complete"),model=r.getString("model"),
                mode=Thinking.entries.firstOrNull { it.name==r.optString("mode") } ?: Thinking.AUTO)
        }

    private fun encode(turns:List<Turn>):JSONArray {
        val rows=JSONArray()
        for(t in turns) rows.put(JSONObject().put("query",t.query).put("code",t.code)
            .put("model",t.model).put("mode",t.mode.name)
            .put("answer",if(t.complete) t.answer else "").put("complete",t.complete))
        return rows
    }

    // Limit both directions equally. Parse and validate the entire backup before writing.
    private val maxBytes=8*1024*1024
    fun exportTo(output:OutputStream):Int {
        val records=JSONArray()
        var bytes=0
        for(info in list().asReversed()) {
            val chat=read(info.id)
            val record=JSONObject().put("id",info.id).put("title",info.title).put("turns",encode(chat.turns))
            bytes+=record.toString().toByteArray().size
            require(bytes<=maxBytes && records.length()<2000) { "large" }
            records.put(record)
        }
        val data=JSONObject().put("kivrim",1).put("chats",records).toString().toByteArray()
        require(data.size<=maxBytes) { "large" }
        output.write(data)
        return records.length()
    }

    fun importFrom(input:InputStream):Int {
        val buffer=ByteArrayOutputStream()
        val chunk=ByteArray(16384)
        while(true) {
            val n=input.read(chunk)
            if(n<0) break
            require(n>0 && buffer.size()+n<=maxBytes) { "large" }
            buffer.write(chunk,0,n)
        }
        val backup=JSONObject(buffer.toString("UTF-8"))
        require(backup.getInt("kivrim")==1)
        val records=backup.getJSONArray("chats")
        require(records.length()<=2000)
        val seen=mutableSetOf<String>()
        val pending=List(records.length()) { i ->
            val obj=records.getJSONObject(i)
            val id=obj.getString("id")
            file(id)
            require(seen.add(id))
            val title=obj.getString("title")
            require(title.length in 1..256)
            val rows=decode(obj.getJSONArray("turns"))
            require(rows.isNotEmpty() && rows.all {
                it.query.isNotBlank() && it.query.length<=16000 && it.model.length<=512 &&
                    it.answer.length<=512000 && it.complete==it.answer.isNotBlank()
            })
            Triple(id,rows,title)
        }.filterNot { file(it.first).exists() }
        val added=mutableListOf<String>()
        try {
            for((id,turns,title) in pending) {
                save(id,turns,title)
                added.add(id)
            }
        } catch(e:Exception) {
            added.forEach { file(it).delete() }
            throw e
        }
        return added.size
    }

    fun save(id:String,turns:List<Turn>,title:String):ChatInfo {
        require(turns.isNotEmpty())
        val path=file(id)
        check(dir.isDirectory || dir.mkdirs())
        val temp=File(dir,"$id.tmp")
        val header=JSONObject().put("version",1).put("title",title).put("count",turns.size)
            .put("updated",System.currentTimeMillis()).toString()
        val rows=encode(turns)
        try {
            FileOutputStream(temp).use {
                it.write((header+"\n"+rows.toString()).encodeToByteArray())
                it.fd.sync()
            }
            Files.move(temp.toPath(),path.toPath(),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING)
        } finally { temp.delete() }
        return info(id,header)
    }
    fun delete(id:String) { Files.deleteIfExists(file(id).toPath()) }
}

fun chatTitle(query:String):String {
    val text=query.trim().replace(Regex("\\s+")," ")
    return text.substring(0,text.offsetByCodePoints(0,minOf(64,text.codePointCount(0,text.length))))
}

fun beforeRevision(turns:List<Turn>, index:Int?):List<Turn> {
    if(index==null) return turns
    require(index in turns.indices)
    return turns.take(index)
}
