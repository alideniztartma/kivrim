package me.alideniz.kivrim

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.*
import androidx.work.WorkManager
import java.time.*
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TaskSheet(initial:String,hasModel:Boolean,propose:suspend (String)->TaskPlan,initialPlan:TaskPlan?=null,
                       completed:(Tool)->Unit={},close:()->Unit) {
    val context=LocalContext.current
    val focus=LocalFocusManager.current
    val scope=rememberCoroutineScope()
    val zone=ZoneId.systemDefault()
    var request by remember { mutableStateOf(initial.take(1000)) }
    var plan by remember { mutableStateOf(initialPlan ?: TaskPlan()) }
    var notice by remember { mutableStateOf(if(initialPlan==null) "" else "Modelin taslağı. Alanları kontrol et; henüz işlem yapılmadı.") }
    var working by remember { mutableStateOf(false) }
    var handoff by remember { mutableStateOf(false) }
    val wm=remember { WorkManager.getInstance(context) }
    val reminders by remember(wm) { wm.getWorkInfosByTagFlow(REMINDER_TAG) }.collectAsState(emptyList())
    fun edit(change:TaskPlan) {
        if(working) return
        plan=change
        notice=""
    }
    fun perform(failure:String,block:suspend ()->Unit) {
        if(working || handoff) return
        working=true
        focus.clearFocus()
        scope.launch {
            try { block() }
            catch(e:CancellationException) { throw e }
            catch(_:Exception) { notice=failure }
            finally { working=false }
        }
    }
    fun findTime() {
        val date=plan.day()
        val duration=plan.length()
        if(date==null || duration==null) { notice="Önce günü ve süreyi seç."; return }
        perform("Takvim okunamadı. Boşluk doğrulanamadı.") {
            val now=System.currentTimeMillis()
            val from=maxOf(date.atTime(9,0).atZone(zone).toInstant().toEpochMilli(),(now/60000+1)*60000)
            val to=date.atTime(21,0).atZone(zone).toInstant().toEpochMilli()
            if(from>=to) { notice="Bu gün için uygun saat kalmadı."; return@perform }
            val window=Span(from,to)
            val busy=withContext(Dispatchers.IO) { context.busy(window) }
            val at=firstFree(window,duration,busy)
            if(at==null) { notice="09.00–21.00 arasında yeterli boşluk bulunamadı."; return@perform }
            val time=Instant.ofEpochMilli(at).atZone(zone).toLocalTime().withSecond(0).withNano(0)
            plan=plan.copy(clock=time.toString())
            notice="İlk uygun saat seçildi. Takvim açılmadan önce tekrar kontrol edilir."
        }
    }
    val calendar=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if(ok) findTime() else notice="İzin verilmedi. Boşluk kontrol edilmedi."
    }
    val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        notice=if(ok) "Bildirim izni verildi. Saatini kontrol edip tekrar onayla." else "İzin verilmedi. Hatırlatma kurulmadı."
    }
    fun confirm() {
        if(working || handoff) return
        val task=plan.copy(title=plan.title.trim())
        task.issue(Instant.now(),zone)?.let { notice=it;return }
        if(task.tool==Tool.REMINDER && Build.VERSION.SDK_INT>=33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED) {
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
            return
        }
        perform(when(task.tool) {
            Tool.REMINDER -> "Hatırlatma kurulamadı. Bildirim ayarlarını ve zamanı kontrol et."
            Tool.EVENT -> "Takvim açılamadı. İzinleri ve takvim uygulamasını kontrol et."
            else -> "Saat uygulaması bu işlemi açamadı."
        }) {
            if(task.tool==Tool.EVENT && context.canReadCalendar()) {
                val range=task.eventRange(zone)
                val conflict=withContext(Dispatchers.IO) { context.busy(range).any { it.overlaps(range) } }
                if(conflict) { notice="Bu saat dolu. Başka saat seç veya boşluk bul."; return@perform }
            }
            task.issue(Instant.now(),zone)?.let { notice=it; return@perform }
            if(task.tool==Tool.REMINDER) {
                withContext(Dispatchers.IO) { context.scheduleReminder(task,zone) }
                Toast.makeText(context,"Hatırlatma planlandı.",Toast.LENGTH_SHORT).show()
            } else context.startActivity(task.intentFor(zone,skipClockUi=initialPlan!=null && task.tool in listOf(Tool.ALARM,Tool.TIMER)))
            handoff=true
            completed(task.tool)
            close()
        }
    }

    ModalBottomSheet(onDismissRequest={if(!working) close()},sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true),
        containerColor=Base) {
        Column(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState())
            .padding(start=20.dp,end=20.dp,bottom=24.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
            Text(if(initialPlan==null) "Görevler" else "Ajan önerisi",fontFamily=KivrimTitle,fontWeight=FontWeight.Bold,fontSize=26.sp)
            if(hasModel && initialPlan==null) {
                OutlinedTextField(value=request,onValueChange={ if(it.length<=1000) request=it },enabled=!working,
                    modifier=Modifier.fillMaxWidth(),maxLines=4,shape=RoundedCornerShape(18.dp),
                    label={Text("Ne yapalım?")},placeholder={ Text("Yarın 16.00’da 45 dakika fizik çalış") })
                FilledTonalButton(enabled=!working && request.isNotBlank(),onClick={
                    perform("Taslak çıkarılamadı. Aşağıdaki alanları elle doldurabilirsin.") {
                        val proposal=propose(request)
                        plan=proposal
                        notice="Taslak hazır. Alanları kontrol et. Henüz işlem yapılmadı."
                    }
                }) { Text("Modelle taslak hazırla") }
            }
            if(working) LinearProgressIndicator(Modifier.fillMaxWidth())
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(7.dp)) {
                Tool.entries.forEach { tool ->
                    FilterChip(selected=plan.tool==tool,enabled=!working,onClick={ edit(if(tool==plan.tool) plan else TaskPlan(tool,title=plan.title)) },
                        label={ Text(tool.label) })
                }
            }
            OutlinedTextField(value=plan.title,enabled=!working,onValueChange={if(it.length<=140) edit(plan.copy(title=it))},
                modifier=Modifier.fillMaxWidth(),singleLine=true,label={Text("Başlık")},shape=RoundedCornerShape(16.dp))
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                if(plan.tool==Tool.EVENT || plan.tool==Tool.REMINDER || plan.tool==Tool.ALARM && plan.date.isNotBlank()) {
                    OutlinedButton(enabled=!working,onClick={
                        val d=plan.day() ?: LocalDate.now(zone)
                        DatePickerDialog(context,{_,y,m,day->edit(plan.copy(date=LocalDate.of(y,m+1,day).toString()))},
                            d.year,d.monthValue-1,d.dayOfMonth).show()
                    },modifier=Modifier.weight(1.45f)) {
                        Text(plan.day()?.format(DateTimeFormatter.ofPattern("dd.MM.yyyy")) ?: "Gün seç")
                    }
                }
                if(plan.tool!=Tool.TIMER) OutlinedButton(enabled=!working,onClick={
                    val t=plan.time() ?: LocalTime.now(zone)
                    TimePickerDialog(context,{_,h,m->edit(plan.copy(clock=LocalTime.of(h,m).toString()))},
                        t.hour,t.minute,true).show()
                },modifier=Modifier.weight(1f)) {Text(plan.clock.ifBlank { "Saat seç" })}
            }
            if(plan.tool==Tool.EVENT || plan.tool==Tool.TIMER)
                OutlinedTextField(value=plan.minutes,enabled=!working,onValueChange={
                    if(it.length<=4 && it.all(Char::isDigit)) edit(plan.copy(minutes=it))
                },keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),
                    modifier=Modifier.fillMaxWidth(),singleLine=true,label={Text("Süre (dakika)")},
                    shape=RoundedCornerShape(16.dp))
            if(plan.tool==Tool.EVENT) TextButton(enabled=!working,onClick={
                if(plan.day()==null || plan.length()==null || context.canReadCalendar()) findTime()
                else calendar.launch(Manifest.permission.READ_CALENDAR)
            }) { Text("Takvimde boşluk bul") }
            Text(when(plan.tool) {
                Tool.EVENT -> if(context.canReadCalendar()) "Yalnız dolu saatler kontrol edilir. Kaydı takvimde tamamla."
                    else "Uygunluk kontrol edilmedi. Kaydı takvimde tamamla."
                Tool.REMINDER -> "Hatırlatma telefona kaydedilir. Pil kısıtlamaları bildirimi geciktirebilir."
                Tool.ALARM -> plan.time()?.let { chosen ->
                    val day=nextAlarmDate(chosen,ZonedDateTime.now(zone))
                    "Bir sonraki alarm: "+day.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))+" "+plan.clock+
                        ". İstek Saat uygulamasına gider."
                } ?: "Bir sonraki seçili saat için alarm isteği Saat uygulamasına gider."
                Tool.TIMER -> "Onayladığında istek Saat uygulamasına gönderilir."
            },fontSize=13.sp,lineHeight=19.sp,color=Muted)
            if(notice.isNotBlank()) Text(notice,color=Mint,fontSize=14.sp)
            Button(enabled=!working && !handoff,onClick={confirm()},modifier=Modifier.fillMaxWidth().heightIn(min=50.dp)) {
                Text(plan.tool.action)
            }
            TextButton(enabled=!working,onClick=close,modifier=Modifier.align(Alignment.CenterHorizontally)) { Text("Vazgeç") }
            val scheduled=reminders.filterNot { it.state.isFinished }
            if(scheduled.isNotEmpty()) {
                HorizontalDivider(color=Panel)
                Text("Bekleyen hatırlatmalar",fontWeight=FontWeight.SemiBold)
                scheduled.forEach { job ->
                    val millis=job.tags.firstOrNull { it.startsWith("at:") }?.substringAfter(':')?.toLongOrNull()
                    if(millis!=null) Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                        Text(Instant.ofEpochMilli(millis).atZone(zone).format(DateTimeFormatter.ofPattern("dd.MM.yyyy · HH:mm")),
                            modifier=Modifier.weight(1f))
                        TextButton(onClick={wm.cancelWorkById(job.id)}) { Text("İptal et") }
                    }
                }
            }
        }
    }
}
