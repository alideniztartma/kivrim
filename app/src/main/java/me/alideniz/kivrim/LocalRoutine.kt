package me.alideniz.kivrim

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.*
import java.time.Instant
import java.util.concurrent.TimeUnit
import java.util.concurrent.Executors
import kotlinx.coroutines.*

internal const val ROUTINE_TAG="kivrim-local-routine"
internal const val ROUTINE_CHANNEL="kivrim-routines"
internal const val ROUTINE_MAX_BYTES=1_500_000_000L
internal const val ROUTINE_MAX_PROMPT=800
internal fun routineEligible(model:LocalModel)=model.size in 1L..ROUTINE_MAX_BYTES
internal fun routineConstraints()=Constraints.Builder()
    .setRequiresCharging(true).setRequiresDeviceIdle(true).setRequiresBatteryNotLow(true).build()
private val routineLock=Any()
internal fun Context.routinePrefs()=getSharedPreferences("local-routine",Context.MODE_PRIVATE)
internal fun Context.routineNotificationAllowed():Boolean {
    if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED) return false
    val nm=getSystemService(NotificationManager::class.java) ?: return false
    nm.createNotificationChannel(NotificationChannel(ROUTINE_CHANNEL,"Yerel rutinler",NotificationManager.IMPORTANCE_DEFAULT))
    return nm.areNotificationsEnabled() && nm.getNotificationChannel(ROUTINE_CHANNEL)?.importance!=NotificationManager.IMPORTANCE_NONE
}

internal fun Context.planRoutine(model:LocalModel,prompt:String) {
    require(routineEligible(model) && prompt.isNotBlank() && prompt.length<=ROUTINE_MAX_PROMPT)
    check(routineNotificationAllowed())
    val work=PeriodicWorkRequestBuilder<LocalRoutineWorker>(24,TimeUnit.HOURS)
        .setInitialDelay(24,TimeUnit.HOURS)
        .setConstraints(routineConstraints())
        .addTag(ROUTINE_TAG).setInputData(workDataOf("model" to model.id,"prompt" to prompt.trim())).build()
    WorkManager.getInstance(this).enqueueUniquePeriodicWork(ROUTINE_TAG,ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE,work).result.get()
    synchronized(routineLock) {
        check(routinePrefs().edit().putString("id",work.id.toString()).putString("model",model.id)
            .putString("prompt",prompt.trim()).putString("status","İlk uygun çalışma yarından itibaren.").remove("answer").remove("at").commit())
    }
}
internal fun Context.cancelRoutine() {
    // Revoke the stored generation before canceling a possibly active worker.
    synchronized(routineLock) {
        routinePrefs().edit().remove("id").putString("status","Rutin durduruldu.").apply()
    }
    WorkManager.getInstance(this).cancelUniqueWork(ROUTINE_TAG).result.get()
}
internal fun Context.recordRoutine(id:String,status:String,answer:String?=null) {
    synchronized(routineLock) {
        val prefs=routinePrefs()
        if(prefs.getString("id",null)!=id) return
        val edit=prefs.edit().putString("status",status)
        if(answer!=null) edit.putString("answer",answer).putString("at",Instant.now().toString())
        edit.apply()
    }
}

/** User-authored local prompt only. No autonomous tool calls or private data acquisition. */
class LocalRoutineWorker(private val app:Context,params:WorkerParameters):CoroutineWorker(app,params) {
    override suspend fun doWork():Result {
        val dispatcher=Executors.newSingleThreadExecutor().asCoroutineDispatcher()
        return try {withContext(dispatcher) {runRoutine()}} finally {dispatcher.close()}
    }
    private suspend fun runRoutine():Result=coroutineScope {
        val idText=id.toString()
        val prefs=app.routinePrefs()
        fun active()=prefs.getString("id",null)==idText
        val prompt=inputData.getString("prompt") ?: return@coroutineScope Result.failure()
        val selected=inputData.getString("model") ?: return@coroutineScope Result.failure()
        if(!active() || prompt.isBlank() || prompt.length>ROUTINE_MAX_PROMPT) return@coroutineScope Result.failure()
        if(modelGate.hasVisibleUi() || app.shouldRestModel()) return@coroutineScope Result.retry()
        if(!app.routineNotificationAllowed()) {
            app.recordRoutine(idText,"Bildirim izni kapalı; model çalıştırılmadı.")
            return@coroutineScope Result.success()
        }
        val owner=Any()
        if(!modelGate.tryBackground(owner)) return@coroutineScope Result.retry()
        val engine=GgufEngine()
        try {
            ensureActive()
            if(!active() || modelGate.hasVisibleUi() || app.shouldRestModel()) return@coroutineScope Result.retry()
            val store=ModelStore(app.noBackupFilesDir)
            val model=store.list().firstOrNull { it.id==selected && routineEligible(it) }
            if(model==null) {
                app.recordRoutine(idText,"Rutin modeli bulunamadı. Küçük bir model seç.")
                return@coroutineScope Result.success()
            }
            // CPU-only, 2 threads, small context and bounded 128-token response.
            engine.load(store.weights(model.id),Performance(threads=2,context=2048))
            ensureActive()
            if(modelGate.hasVisibleUi() || !active() || app.shouldRestModel()) return@coroutineScope Result.retry()
            var raw=""
            val stats=withTimeoutOrNull(90_000) {
                engine.reply(listOf(prompt),Thinking.OFF,Template.AUTO,false,
                    "Kısa ve açık Türkçe yaz. Sadece verilen metinle çalış. Hiçbir cihaz işlemi yaptığını iddia etme.",
                    maxTokens=128) { piece ->
                        if(modelGate.hasVisibleUi() || !active()) throw RoutineYield()
                        raw=piece
                    }
            }
            ensureActive()
            if(stats==null) {
                app.recordRoutine(idText,"Rutin süre sınırına ulaştı.")
                return@coroutineScope Result.success()
            }
            if(modelGate.hasVisibleUi() || !active() || app.shouldRestModel()) return@coroutineScope Result.retry()
            val reply=parseReply(raw,false)
            if(reply.thinking || reply.answer.isBlank()) {
                app.recordRoutine(idText,"Model tamamlanmış bir sonuç üretmedi.")
                return@coroutineScope Result.success()
            }
            app.recordRoutine(idText,"Sonuç hazır.",reply.answer.take(2000))
            val open=PendingIntent.getActivity(app,0,Intent(app,MainActivity::class.java)
                .putExtra("open_routine",true)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),PendingIntent.FLAG_IMMUTABLE)
            synchronized(routineLock) { if(active() && !isStopped && app.routineNotificationAllowed()) {
                val note=NotificationCompat.Builder(app,ROUTINE_CHANNEL).setContentTitle("Kıvrım rutini hazır")
                    .setContentText("Sonucu uygulamada aç.").setSmallIcon(R.drawable.ic_reminder)
                    .setVisibility(NotificationCompat.VISIBILITY_PRIVATE).setAutoCancel(true).setContentIntent(open).build()
                app.getSystemService(NotificationManager::class.java)?.notify(ROUTINE_TAG,1,note)
            } }
            Result.success()
        } catch(e:CancellationException) { throw e }
        catch(_:RoutineYield) { Result.retry() }
        catch(_:Exception) {
            app.recordRoutine(idText,"Rutin modeli açılamadı veya yanıt üretemedi.")
            Result.success()
        } finally { try {engine.close()} finally {modelGate.release(owner)} }
    }
    private class RoutineYield:RuntimeException()
}
