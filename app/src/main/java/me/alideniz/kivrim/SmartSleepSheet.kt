package me.alideniz.kivrim

import android.Manifest
import android.content.SharedPreferences
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SmartSleepSheet(models:List<LocalModel>,close:()->Unit) {
    val context=LocalContext.current
    val prefs=remember { context.routinePrefs() }
    val scope=rememberCoroutineScope()
    val eligible=remember(models) { models.filter(::routineEligible) }
    var modelId by remember { mutableStateOf(prefs.getString("model",null) ?: eligible.firstOrNull()?.id.orEmpty()) }
    var prompt by remember { mutableStateOf(prefs.getString("prompt","").orEmpty()) }
    var status by remember { mutableStateOf(prefs.getString("status","Henüz rutin yok.").orEmpty()) }
    var result by remember { mutableStateOf(prefs.getString("answer","").orEmpty()) }
    var active by remember { mutableStateOf(prefs.getString("id",null)!=null) }
    var working by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf("") }
    DisposableEffect(prefs) {
        val listener=SharedPreferences.OnSharedPreferenceChangeListener { p,_ ->
            status=p.getString("status","Henüz rutin yok.").orEmpty()
            result=p.getString("answer","").orEmpty()
            active=p.getString("id",null)!=null
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        notice=if(ok) "İzin verildi. Planlamak için düğmeye tekrar dokun." else "Bildirim izni olmadan rutin planlanmadı."
    }
    fun perform(block:suspend ()->Unit) {
        if(working) return
        working=true
        notice=""
        scope.launch {
            try {block()} catch(e:CancellationException) {throw e}
            catch(_:Exception) {notice="İşlem tamamlanamadı. Tekrar dene."}
            finally {working=false}
        }
    }
    ModalBottomSheet(onDismissRequest={if(!working) close()},sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true),containerColor=Base) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding().padding(horizontal=20.dp,vertical=16.dp),
            verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Text("Akıllı Uyku",fontFamily=KivrimTitle,fontWeight=FontWeight.Bold,fontSize=26.sp)
            Text("Son model açılışta yüklenir. Uygulamadan çıkınca 2 dakika hazır bekler; işlem yapmaz. Pil düşükse, tasarruf modu veya bellek baskısı varsa daha erken kapanır.",color=Muted,fontSize=14.sp,lineHeight=21.sp)
            HorizontalDivider(color=Panel)
            Text("Günlük yerel rutin",fontFamily=KivrimTitle,fontWeight=FontWeight.Bold,fontSize=20.sp)
            Text("Yalnız şarjdayken, cihaz boşta ve pil uygunken çalışır. Saat kesin değildir. Küçük modelle kısa bir yazılı sonuç üretir; dış işlem yapmaz.",color=Muted,fontSize=13.sp,lineHeight=19.sp)
            if(eligible.isEmpty()) Text("Rutin için 1,5 GB veya daha küçük bir GGUF modeli indir.",color=Mint,fontSize=14.sp)
            eligible.forEach { model ->
                Row(verticalAlignment=Alignment.CenterVertically,modifier=Modifier.fillMaxWidth()
                    .selectable(selected=modelId==model.id,enabled=!working,onClick={modelId=model.id})) {
                    RadioButton(selected=modelId==model.id,onClick=null,modifier=Modifier.padding(10.dp))
                    Column {Text(model.name);Text(bytesLabel(model.size),color=Muted,fontSize=12.sp)}
                }
            }
            OutlinedTextField(value=prompt,onValueChange={if(it.length<=ROUTINE_MAX_PROMPT) prompt=it},enabled=!working,
                modifier=Modifier.fillMaxWidth(),maxLines=4,label={Text("Her gün ne üretsin?")},
                placeholder={Text("Örneğin: Bugün için 3 kısa fizik tekrar sorusu hazırla.")})
            Text(status,color=Mint,fontSize=13.sp)
            if(result.isNotBlank()) {
                Text("Son sonuç",fontWeight=FontWeight.SemiBold)
                Text(result,fontSize=14.sp,lineHeight=21.sp)
            }
            Button(enabled=!working && prompt.isNotBlank() && eligible.any {it.id==modelId},modifier=Modifier.fillMaxWidth(),onClick={
                val model=eligible.firstOrNull {it.id==modelId} ?: return@Button
                if(!context.routineNotificationAllowed()) {
                    if(Build.VERSION.SDK_INT>=33) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    else notice="Rutin bildirimlerini telefon ayarlarından aç."
                } else perform {withContext(Dispatchers.IO){context.planRoutine(model,prompt)}}
            }) {Text(if(active) "Günlük rutini değiştir" else "Günlük rutini planla")}
            if(active) OutlinedButton(enabled=!working,modifier=Modifier.fillMaxWidth(),onClick={perform {withContext(Dispatchers.IO){context.cancelRoutine()}}}) {Text("Rutini durdur")}
            if(working) LinearProgressIndicator(Modifier.fillMaxWidth())
            if(notice.isNotBlank()) Text(notice,color=Mint,fontSize=13.sp)
            TextButton(enabled=!working,onClick=close,modifier=Modifier.align(Alignment.CenterHorizontally)) {Text("Kapat")}
        }
    }
}
