package me.alideniz.kivrim

import android.app.TimePickerDialog
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale

/** A clock command uses the device clock only after the user sees and confirms the exact value. */
@Composable
internal fun ClockConfirm(command:ClockCommand,close:()->Unit,sent:()->Unit) {
    val context=LocalContext.current
    val focus=LocalFocusManager.current
    val alarm=command.tool==Tool.ALARM
    val zone=ZoneId.systemDefault()
    var clock by remember(command) { mutableStateOf(command.clock) }
    var minutes by remember(command) { mutableStateOf(command.minutes?.toString().orEmpty()) }
    var notice by remember(command) { mutableStateOf(command.notice) }
    var handingOff by remember { mutableStateOf(false) }
    val timeLabel=clock?.format(DateTimeFormatter.ofPattern("HH:mm"))
    val now=ZonedDateTime.now(zone)
    val dateIssue=if(alarm) command.alarmDateIssue(clock,now) else null
    val duration=minutes.toIntOrNull()?.takeIf { it in 1..1440 }
    val valid=!command.unsupported && if(alarm) clock!=null && dateIssue==null else duration!=null
    fun confirm() {
        if(handingOff || !valid) return
        val actualNow=ZonedDateTime.now(zone)
        if(alarm) command.alarmDateIssue(clock,actualNow)?.let { notice=it;return }
        val task=if(alarm) TaskPlan(Tool.ALARM,"Kıvrım",clock=timeLabel.orEmpty())
            else TaskPlan(Tool.TIMER,"Kıvrım",minutes=minutes)
        task.issue(actualNow.toInstant(),zone)?.let { notice=it;return }
        handingOff=true
        focus.clearFocus()
        try {
            // Android Clock may still present UI. Dispatch alone is not verification of an alarm.
            context.startActivity(task.intentFor(zone,skipClockUi=true))
            sent()
        } catch(_:Exception) {
            handingOff=false
            notice="Saat uygulaması açılamadı. Telefonda uyumlu bir Saat uygulaması olduğundan emin ol."
        }
    }
    AlertDialog(onDismissRequest={if(!handingOff) close()},title={
        Text(if(alarm) "Alarm kur" else "Sayaç başlat",fontFamily=KivrimTitle,fontWeight=FontWeight.Bold)
    },text={
        Column(verticalArrangement=Arrangement.spacedBy(10.dp)) {
            if(alarm) {
                OutlinedButton(enabled=!command.unsupported && !handingOff,onClick={
                    val t=clock ?: LocalTime.now(zone)
                    TimePickerDialog(context,{_,h,m->clock=LocalTime.of(h,m);notice=""},t.hour,t.minute,true).show()
                },modifier=Modifier.fillMaxWidth().heightIn(min=58.dp)) {
                    Text(timeLabel ?: "Saat seç",fontFamily=KivrimTitle,fontSize=if(clock==null) 18.sp else 30.sp)
                }
                if(clock!=null && !command.unsupported && dateIssue==null) {
                    val day=nextAlarmDate(requireNotNull(clock),now)
                    Text(day.format(DateTimeFormatter.ofPattern("d MMMM EEEE",Locale.forLanguageTag("tr-TR"))),
                        color=Muted,fontSize=14.sp)
                }
            } else OutlinedTextField(value=minutes,onValueChange={if(it.length<=4 && it.all(Char::isDigit)){minutes=it;notice=""}},
                label={Text("Dakika")},singleLine=true,enabled=!command.unsupported && !handingOff,
                keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
            Text("Onayladığında telefonun Saat uygulamasına gönderilir.",fontSize=13.sp,lineHeight=18.sp,color=Muted)
            val visibleNotice=notice.ifBlank { if(alarm && clock!=null) dateIssue.orEmpty() else "" }
            if(visibleNotice.isNotBlank()) Text(visibleNotice,color=MaterialTheme.colorScheme.error,fontSize=13.sp)
        }
    },confirmButton={
        Button(enabled=valid && !handingOff,onClick=::confirm) { Text("Onayla") }
    },dismissButton={
        TextButton(enabled=!handingOff,onClick=close) { Text("Vazgeç") }
    })
}
