package me.alideniz.kivrim

import java.io.File
import java.security.MessageDigest
import java.util.UUID
import org.json.JSONObject

data class LocalModel(val id:String, val name:String, val size:Long, val source:String)

val Weights.key: String
    get() = MessageDigest.getInstance("SHA-256")
        .digest("$repo\n$revision\n$path".encodeToByteArray())
        .joinToString("") { "%02x".format(it) }

class ModelStore(private val root:File) {
    private val folder=File(root,"models").apply { check(isDirectory || mkdir() || isDirectory) }
    private fun safe(id:String):String {
        require(id.matches(Regex("[a-zA-Z0-9-]{1,70}")))
        return id
    }
    fun weights(id:String)=File(folder,safe(id)+".gguf")
    private fun info(id:String)=File(folder,safe(id)+".json")
    fun partial(task:UUID)=File(folder,"$task.part")
    private val active=File(folder,"selected")

    fun selected()=active.takeIf { it.isFile }?.readText()?.trim()?.takeIf { it.matches(Regex("[a-zA-Z0-9-]{1,70}")) }
    fun select(id:String?) {
        if(id==null) active.delete()
        else {
            check(weights(id).isFile)
            val tmp=File(folder,"selected.tmp")
            tmp.writeText(id)
            check(tmp.renameTo(active))
        }
    }
    fun list():List<LocalModel> = folder.listFiles().orEmpty()
        .filter { it.extension=="gguf" }.sortedByDescending { it.lastModified() }
        .map { f ->
            val id=f.nameWithoutExtension
            val meta=runCatching { JSONObject(info(id).readText()) }.getOrNull()
            LocalModel(id,meta?.optString("name") ?: "GGUF · ${id.take(8)}",f.length(),
                meta?.optString("source") ?: "Cihaz")
        }

    // A model becomes visible only when its finished GGUF is renamed.
    fun install(tmp:File,id:String,name:String,source:String) {
        require(tmp.length()>4)
        check(!weights(id).exists())
        info(id).writeText(JSONObject().put("name",name.take(180)).put("source",source.take(180)).toString())
        check(tmp.renameTo(weights(id)))
    }
    fun remove(id:String) {
        if (weights(id).exists()) check(weights(id).delete())
        info(id).delete()
        if (selected()==id) select(null)
    }
    fun migrate() {
        val previous=File(root,"current.gguf")
        val label=File(root,"model.txt")
        if(previous.isFile && !weights("legacy").exists()) {
            install(previous,"legacy",if(label.exists()) label.readText() else "Yerel model","Cihaz")
            select("legacy")
            label.delete()
        }
        File(root,"incoming.part").delete()
    }
}
