package me.alideniz.kivrim

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.os.Build
import android.provider.AlarmClock
import android.provider.CalendarContract
import androidx.core.app.NotificationCompat
import androidx.work.*
import java.time.*
import java.util.concurrent.TimeUnit

private const val REMINDER_CHANNEL="kivrim-reminders"
const val REMINDER_TAG="kivrim-notes"
fun Context.canReadCalendar()=checkSelfPermission(Manifest.permission.READ_CALENDAR)==PackageManager.PERMISSION_GRANTED

// Deliberately leave event names, attendees, descriptions and locations out of the query.
fun Context.busy(window:Span):List<Span> {
    check(canReadCalendar())
    val cursor=CalendarContract.Instances.query(contentResolver,
        arrayOf(CalendarContract.Instances.BEGIN,CalendarContract.Instances.END,
            CalendarContract.Events.AVAILABILITY,CalendarContract.Events.STATUS),window.start,window.end)
    return checkNotNull(cursor).use {
        val result=mutableListOf<Span>()
        while(it.moveToNext()) {
            if(it.getInt(2)==CalendarContract.Events.AVAILABILITY_FREE ||
                it.getInt(3)==CalendarContract.Events.STATUS_CANCELED) continue
            if(it.getLong(1)>it.getLong(0)) result.add(Span(it.getLong(0),it.getLong(1)))
        }
        result
    }
}

fun TaskPlan.eventRange(zone:ZoneId):Span {
    val start=requireNotNull(start(zone)).toEpochMilli()
    return Span(start,start+requireNotNull(length())*60000L)
}

fun TaskPlan.intentFor(zone:ZoneId,skipClockUi:Boolean=false):Intent = when(tool) {
    Tool.EVENT -> {
        val span=eventRange(zone)
        Intent(Intent.ACTION_INSERT,CalendarContract.Events.CONTENT_URI)
            .putExtra(CalendarContract.Events.TITLE,title)
            .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME,span.start)
            .putExtra(CalendarContract.EXTRA_EVENT_END_TIME,span.end)
    }
    Tool.ALARM -> Intent(AlarmClock.ACTION_SET_ALARM)
        .putExtra(AlarmClock.EXTRA_MESSAGE,title)
        .putExtra(AlarmClock.EXTRA_HOUR,requireNotNull(time()).hour)
        .putExtra(AlarmClock.EXTRA_MINUTES,requireNotNull(time()).minute)
        .putExtra(AlarmClock.EXTRA_SKIP_UI,skipClockUi)
    Tool.TIMER -> Intent(AlarmClock.ACTION_SET_TIMER)
        .putExtra(AlarmClock.EXTRA_MESSAGE,title)
        .putExtra(AlarmClock.EXTRA_LENGTH,requireNotNull(length())*60)
        .putExtra(AlarmClock.EXTRA_SKIP_UI,skipClockUi)
    Tool.REMINDER -> error("local-only")
}

fun Context.allowReminders():Boolean {
    if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)
        return false
    val manager=getSystemService(NotificationManager::class.java) ?: return false
    manager.createNotificationChannel(NotificationChannel(REMINDER_CHANNEL,"Hatırlatmalar",NotificationManager.IMPORTANCE_DEFAULT))
    return manager.areNotificationsEnabled() &&
        manager.getNotificationChannel(REMINDER_CHANNEL)?.importance!=NotificationManager.IMPORTANCE_NONE
}

fun Context.scheduleReminder(task:TaskPlan,zone:ZoneId) {
    check(task.tool==Tool.REMINDER && task.issue(Instant.now(),zone)==null && allowReminders())
    val at=requireNotNull(task.start(zone)).toEpochMilli()
    val delay=at-System.currentTimeMillis()
    require(delay>0L)
    val work=OneTimeWorkRequestBuilder<ReminderWorker>()
        .setInputData(workDataOf("title" to task.title))
        .setInitialDelay(delay,TimeUnit.MILLISECONDS)
        .addTag(REMINDER_TAG).addTag("at:$at").build()
    WorkManager.getInstance(this).enqueue(work).result.get()
}

class ReminderWorker(private val app:Context,params:WorkerParameters):CoroutineWorker(app,params) {
    override suspend fun doWork():Result {
        val text=inputData.getString("title") ?: return Result.failure()
        if(!app.allowReminders()) return Result.failure()
        val open=PendingIntent.getActivity(app,0,Intent(app,MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),PendingIntent.FLAG_IMMUTABLE)
        val note=NotificationCompat.Builder(app,REMINDER_CHANNEL)
            .setContentTitle("Kıvrım · Hatırlatma").setContentText(text)
            .setSmallIcon(R.drawable.ic_reminder).setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setContentIntent(open).build()
        return try {
            if(!isStopped) checkNotNull(app.getSystemService(NotificationManager::class.java)).notify(id.toString(),1,note)
            Result.success()
        } catch(_:SecurityException) { Result.failure() }
    }
}
