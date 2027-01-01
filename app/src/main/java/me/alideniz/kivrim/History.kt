package me.alideniz.kivrim

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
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
        val turns=List(rows.length()) { i ->
            val r=rows.getJSONObject(i)
            Turn(r.getString("query"),r.getBoolean("code"),r.getString("answer"),
                r.getBoolean("complete"),model=r.getString("model"),
                mode=Thinking.entries.firstOrNull { it.name==r.optString("mode") } ?: Thinking.AUTO)
        }
        SavedChat(header,turns)
    }

    fun save(id:String,turns:List<Turn>,title:String):ChatInfo {
        require(turns.isNotEmpty())
        val path=file(id)
        check(dir.isDirectory || dir.mkdirs())
        val temp=File(dir,"$id.tmp")
        val header=JSONObject().put("version",1).put("title",title).put("count",turns.size)
            .put("updated",System.currentTimeMillis()).toString()
        val rows=JSONArray()
        for(t in turns) rows.put(JSONObject().put("query",t.query).put("code",t.code)
            .put("model",t.model).put("mode",t.mode.name)
            .put("answer",if(t.complete) t.answer else "").put("complete",t.complete))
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
