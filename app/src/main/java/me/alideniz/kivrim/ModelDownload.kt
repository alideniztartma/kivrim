package me.alideniz.kivrim

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.work.*
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException
import java.util.UUID
import java.util.concurrent.TimeUnit

data class Transfer(val job:UUID, val key:String, val name:String, val bytes:Long, val total:Long,
                    val status:String, val error:String?=null)

private const val CHANNEL="models"
const val DOWNLOADS="gguf-downloads"
private val gate=Mutex()

fun WorkInfo.transfer():Transfer {
    fun field(prefix:String)=tags.firstOrNull { it.startsWith(prefix) }?.removePrefix(prefix).orEmpty()
    return Transfer(id, field("model:"),field("name:"),
        progress.getLong("bytes",0L),field("size:").toLongOrNull() ?: -1L,
        when {
            state==WorkInfo.State.FAILED -> "Başarısız"
            state==WorkInfo.State.RUNNING && progress.getBoolean("active",false) -> "İndiriliyor"
            state==WorkInfo.State.ENQUEUED && runAttemptCount>0 -> "Yeniden denenecek"
            else -> "Sırada"
        }, outputData.getString("error"))
}

class ModelDownload(private val app:Context,params:WorkerParameters):CoroutineWorker(app,params) {
    companion object {
        fun enqueue(app:Context,w:Weights) {
            val task=OneTimeWorkRequestBuilder<ModelDownload>()
                .setInputData(workDataOf("repo" to w.repo,"revision" to w.revision,
                    "path" to w.path,"size" to w.size,"digest" to w.digest.orEmpty()))
                .addTag(DOWNLOADS).addTag("model:"+w.key).addTag("size:"+w.size).addTag("name:"+w.name)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL,15,TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(app).enqueueUniqueWork("download-"+w.key,ExistingWorkPolicy.KEEP,task)
        }
    }

    private val notifications=app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    private val notificationId=(id.hashCode() and Int.MAX_VALUE).coerceAtLeast(1)
    private fun notification(name:String,n:Long,total:Long,waiting:Boolean=false):ForegroundInfo {
        val open=PendingIntent.getActivity(app,0,Intent(app,MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),PendingIntent.FLAG_IMMUTABLE)
        val stop=WorkManager.getInstance(app).createCancelPendingIntent(id)
        val detail=when {
            waiting -> "Sırada bekliyor"
            total<=0 -> bytesLabel(n)
            else -> "${bytesLabel(n)} / ${bytesLabel(total)}"
        }
        val note=NotificationCompat.Builder(app,CHANNEL)
            .setSmallIcon(R.drawable.ic_download).setContentTitle(name).setContentText(detail)
            .setContentIntent(open).setOngoing(true).setOnlyAlertOnce(true).setSilent(true)
            .setProgress(100,if(total>0) (n*100/total).toInt() else 0,total<=0 || waiting)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel,"İptal et",stop).build()
        return if(Build.VERSION.SDK_INT>=29)
            ForegroundInfo(notificationId,note,ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        else ForegroundInfo(notificationId,note)
    }

    override suspend fun doWork():Result = withContext(Dispatchers.IO) {
        val file=Weights(inputData.getString("repo")!!,inputData.getString("revision")!!,
            inputData.getString("path")!!,inputData.getLong("size",-1),
            inputData.getString("digest")?.ifBlank { null })
        val store=ModelStore(app.noBackupFilesDir)
        val tmp=store.partial(id)
        val key=file.key
        try {
            notifications.createNotificationChannel(NotificationChannel(CHANNEL,"Model indirmeleri",NotificationManager.IMPORTANCE_LOW))
            setForeground(notification(file.name,0L,file.size,true))
            gate.withLock {
                if(!store.weights(key).exists()) {
                    var last=-1500L
                    Hub.download(file,tmp) { n,total ->
                        val now=SystemClock.elapsedRealtime()
                        if(now-last>=1200L || n==total) {
                            last=now
                            setProgressAsync(workDataOf("bytes" to n,"total" to total,"active" to true))
                            if(notifications.areNotificationsEnabled()) {
                                runCatching { notifications.notify(notificationId,notification(file.name,n,total).notification) }
                            }
                        }
                    }
                    ensureActive()
                    store.install(tmp,key,file.name.dropLast(5),file.repo)
                }
            }
            Result.success(workDataOf("saved" to key))
        } catch(e:CancellationException) {
            // WorkManager may restart this id after system interruption.
            throw e
        } catch(e:Exception) {
            ensureActive()
            if((e is IOException && e !is HubError || e.javaClass.simpleName=="ForegroundServiceStartNotAllowedException")
                && runAttemptCount<4) Result.retry()
            else {
                tmp.delete()
                val msg=when {
                    e is HubError -> e.message
                    e.message=="space" -> "Yeterli boş alan yok."
                    e.message=="gguf" -> "Dosya eksik veya geçersiz."
                    else -> "İndirme tamamlanamadı. Bağlantıyı kontrol edip tekrar dene."
                }
                Result.failure(workDataOf("error" to msg))
            }
        }
    }
}
