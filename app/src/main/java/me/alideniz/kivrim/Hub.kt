package me.alideniz.kivrim

import kotlinx.coroutines.*
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.*
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.TimeUnit

data class Weights(val repo: String, val revision: String, val path: String, val size: Long, val digest: String?) {
    val name get() = path.substringAfterLast('/')
    fun url(): HttpUrl {
        require(Hub.validId(repo) && revision.matches(Regex("[0-9a-f]{40}")))
        val builder = Hub.base.newBuilder().addPathSegments(repo).addPathSegment("resolve").addPathSegment(revision)
        path.split('/').forEach {
            require(it.isNotEmpty() && it != "." && it != "..")
            builder.addPathSegment(it)
        }
        return builder.build()
    }
}

fun bytesLabel(bytes: Long): String = when {
    bytes <= 0 -> "Boyut bilinmiyor"
    bytes < 1_000_000_000 -> String.format(Locale("tr","TR"), "%.1f MB", bytes / 1e6)
    else -> String.format(Locale("tr","TR"), "%.2f GB", bytes / 1e9)
}

class HubError(message: String): IOException(message)

object Hub {
    val base = "https://huggingface.co/".toHttpUrl()
    private val id = Regex("[A-Za-z0-9_][A-Za-z0-9_.-]*/[A-Za-z0-9_][A-Za-z0-9_.-]*")
    fun validId(s: String) = id.matches(s) && ".." !in s
    private val client by lazy {
        OkHttpClient.Builder().connectTimeout(15,TimeUnit.SECONDS).readTimeout(45,TimeUnit.SECONDS)
            .followSslRedirects(false)
            .addNetworkInterceptor { chain ->
                val url = chain.request().url
                if (!url.isHttps || url.port != 443 || listOf("huggingface.co","hf.co","xethub.hf.co","huggingface.lfs.huggingface.co").none {
                    url.host == it || url.host.endsWith(".$it")
                }) throw HubError("Hugging Face dışına yönlendirme engellendi.")
                chain.proceed(chain.request())
            }.build()
    }

    // Blocking I/O is isolated from Compose. Cancel the socket even during a stalled read.
    private suspend fun <T> read(url: HttpUrl, range: Boolean=false, use: (Response)->T): T =
        withContext(Dispatchers.IO) {
            val request=Request.Builder().url(url).header("User-Agent","Kivrim-Android/0.1.1")
                .apply { if(range) header("Range","bytes=0-3") }.build()
            val call=client.newCall(request)
            val guard=launch(start=CoroutineStart.UNDISPATCHED) {
                try { awaitCancellation() } finally { call.cancel() }
            }
            try {
                call.execute().use { r ->
                    when(r.code) {
                        200,206 -> use(r)
                        401,403 -> throw HubError("Bu model erişim izni istiyor. Herkese açık bir model seç.")
                        404 -> throw HubError("Model ya da dosya bulunamadı.")
                        429 -> throw HubError("Hugging Face istek sınırına ulaşıldı. Biraz sonra tekrar dene.")
                        else -> throw HubError("Hugging Face yanıtı ${r.code}. Tekrar dene.")
                    }
                }
            } finally { guard.cancel() }
        }

    suspend fun search(term: String): List<String> {
        val q=term.trim().removePrefix("https://huggingface.co/").trimEnd('/')
        if(validId(q)) return listOf(q)
        val url=base.newBuilder().addPathSegments("api/models").addQueryParameter("filter","gguf")
            .addQueryParameter("search",q).addQueryParameter("limit","40")
            .addQueryParameter("sort","downloads").addQueryParameter("direction","-1").build()
        return read(url) { response ->
            val a=JSONArray(response.body!!.string())
            (0 until a.length()).mapNotNull {
                val obj=a.getJSONObject(it)
                obj.optString("id",obj.optString("modelId")).takeIf(::validId)
            }.distinct()
        }
    }

    suspend fun files(repo: String): List<Weights> {
        require(validId(repo))
        val url=base.newBuilder().addPathSegments("api/models").addPathSegments(repo)
            .addQueryParameter("blobs","true").build()
        return read(url) { parse(repo,it.body!!.string()) }
    }

    fun parse(repo: String, json: String): List<Weights> {
        val obj=JSONObject(json)
        val rev=obj.getString("sha")
        val a=obj.getJSONArray("siblings")
        val split=Regex("-[0-9]{5}-of-[0-9]{5}\\.gguf$",RegexOption.IGNORE_CASE)
        return (0 until a.length()).mapNotNull { i ->
            val file=a.getJSONObject(i)
            val path=file.getString("rfilename")
            val name=path.substringAfterLast('/').lowercase()
            if (!name.endsWith(".gguf") || split.containsMatchIn(name) || "mmproj" in name ||
                name.startsWith("ggml-vocab") || name.startsWith("adapter_model")) return@mapNotNull null
            val lfs=file.optJSONObject("lfs")
            val sha=lfs?.optString("sha256")?.takeIf { it.matches(Regex("[0-9a-fA-F]{64}")) }
            Weights(repo,rev,path,file.optLong("size",lfs?.optLong("size",-1L) ?: -1L),sha)
        }.sortedWith(compareBy<Weights> { !it.name.contains("q4_k_m",true) }.thenBy { it.size })
    }

    suspend fun probe(file: Weights) = read(file.url(), true) { r ->
        val magic=ByteArray(4)
        DataInputStream(r.body!!.byteStream()).readFully(magic)
        magic.decodeToString()
    }

    suspend fun download(file: Weights, tmp: File, report: (Long,Long)->Unit) {
        val ctx=currentCoroutineContext()
        read(file.url()) { r ->
            val body=r.body!!
            val size=if(file.size>0) file.size else body.contentLength()
            if(r.code!=200 || (size>0 && body.contentLength()>0 && size!=body.contentLength()))
                throw HubError("Dosya boyutu eşleşmedi. Yeniden seç.")
            copyChecked(body.byteStream(),tmp,size,file.digest) { count ->
                ctx.ensureActive()
                report(count,size)
            }
        }
    }
}

fun copyChecked(input: InputStream, tmp: File, size: Long, sha: String?, tick: (Long)->Unit) {
    val reserve=128L*1024*1024
    check(size < tmp.parentFile!!.usableSpace-reserve) { "space" }
    val digest=sha?.let { MessageDigest.getInstance("SHA-256") }
    val magic=ByteArray(4)
    DataInputStream(input).readFully(magic)
    check(magic.decodeToString()=="GGUF") { "gguf" }
    tmp.outputStream().buffered().use { out ->
        out.write(magic)
        digest?.update(magic)
        val buf=ByteArray(256*1024)
        var total=4L
        var checked=0L
        while(true) {
            tick(total)
            val n=input.read(buf)
            if(n<0) break
            if(total>=checked) {
                check(tmp.usableSpace>reserve) { "space" }
                checked=total+8*1024*1024
            }
            total+=n
            check(size<=0 || total<=size) { "gguf" }
            digest?.update(buf,0,n)
            out.write(buf,0,n)
        }
        check(total>4 && (size<=0 || size==total)) { "gguf" }
    }
    if(digest!=null) {
        val actual=digest.digest().joinToString("") { "%02x".format(it) }
        if(!actual.equals(sha,true)) throw HubError("Dosyanın özeti eşleşmedi. Model açılmadı.")
    }
}
