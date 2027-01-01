package me.alideniz.kivrim

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PerformanceSheet(ui:Screen,close:()->Unit,compare:(Performance)->Unit={},apply:(Performance)->Unit) {
    var value by remember(ui.active,ui.performance) { mutableStateOf(ui.performance) }
    ModalBottomSheet(onDismissRequest=close,containerColor=Base,sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
            .padding(start=22.dp,end=22.dp,bottom=20.dp)) {
            Text("Performans",fontSize=24.sp,fontFamily=KivrimTitle,fontWeight=FontWeight.Bold)
            Text(ui.name,color=Muted,maxLines=1,overflow=TextOverflow.Ellipsis,fontSize=14.sp)
            Text("Etkin  ·  "+ui.performance.device,color=Mint,fontSize=14.sp)
            ui.speedReport?.let {
                Text(it,Modifier.padding(top=12.dp),fontSize=13.sp,lineHeight=20.sp,color=Muted)
            }
            ui.stats?.let { last ->
                Spacer(Modifier.height(18.dp))
                if(last.budgetReached) Text("Düşünme sınırında yanıta geçildi.",color=Mint,fontSize=13.sp)
                Text("Son yanıt  ·  "+ui.performance.device,color=Mint,fontWeight=FontWeight.Medium)
                Text(String.format(Locale("tr","TR"),"%d ms ilk token  ·  %.1f token/sn",last.firstMs,last.rate))
                Text("${last.count} token  ·  Uygulama belleği ${last.pssKiB/1024} MiB (PSS)",color=Muted,fontSize=13.sp)
            }
            ChoiceRow("CPU iş parçacığı",Performance.threadOptions,value.threads) { value=value.copy(threads=it) }
            ChoiceRow("Bağlam uzunluğu",Performance.contexts,value.context) { value=value.copy(context=it) }
            Text(when(value.context) {
                2048 -> "Daha az bellek kullanır. Uzun sohbetlerde eski mesajlar daha erken çıkar."
                8192 -> "Daha uzun geçmiş için ek bellek gerekir. Modelin de bu uzunluğu desteklemesi gerekir."
                else -> "Sorular ve yanıtlar bu token sınırını paylaşır."
            },color=Muted,fontSize=13.sp,lineHeight=19.sp,modifier=Modifier.padding(top=8.dp))
            HorizontalDivider(Modifier.padding(vertical=18.dp),color=Panel)
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("GPU hızlandırma",fontWeight=FontWeight.Medium)
                    Text("Deneysel  ·  Adreno / OpenCL",color=Mint,fontSize=13.sp)
                }
                Switch(checked=value.gpu,onCheckedChange={value=value.copy(gpu=it)})
            }
            if(BuildConfig.HTP) Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("NPU hızlandırma",fontWeight=FontWeight.Medium)
                    Text("Deneysel  ·  Hexagon v79",color=Mint,fontSize=13.sp)
                }
                Switch(checked=value.npu,onCheckedChange={value=value.copy(npu=it)})
            }
            Text("Her hızlandırıcıya en fazla 8 katman ayrılır. Seçimler bu oturumda geçerli. Sürücü açılamazsa CPU ile devam edilir.",
                color=Muted,fontSize=13.sp,lineHeight=19.sp,modifier=Modifier.padding(top=6.dp))
            Spacer(Modifier.height(24.dp))
            if(value.gpu || value.npu) {
                Button(onClick={compare(value)},enabled=ui.stage==Stage.READY,
                    modifier=Modifier.fillMaxWidth().heightIn(min=50.dp)) { Text("En hızlı ayarı bul") }
                Text("CPU ve seçili seçenekler aynı kısa istekle ikişer kez denenir. Test birkaç dakika sürebilir. Yakın sonuçlarda CPU tercih edilir.",
                    Modifier.padding(vertical=8.dp),color=Muted,fontSize=13.sp,lineHeight=19.sp)
            }
            OutlinedButton(onClick={apply(value)},enabled=value!=ui.performance && ui.stage==Stage.READY,
                modifier=Modifier.fillMaxWidth().heightIn(min=50.dp)) { Text("Modeli yeniden yükle") }
            TextButton(onClick={value=Performance()},modifier=Modifier.align(Alignment.CenterHorizontally)) {
                Text("Varsayılanlara dön")
            }
        }
    }
}

@Composable
private fun ChoiceRow(label:String,choices:List<Int>,selected:Int,set:(Int)->Unit) {
    Text(label,fontWeight=FontWeight.Medium,modifier=Modifier.padding(top=20.dp,bottom=9.dp))
    Row(Modifier.fillMaxWidth().selectableGroup().background(Panel,RoundedCornerShape(18.dp)).padding(4.dp)) {
        choices.forEach { number ->
            val active=number==selected
            val bg by animateColorAsState(if(active) Mint else Color.Transparent,tween(160),label="Seçim")
            Box(Modifier.weight(1f).heightIn(min=46.dp).clip(RoundedCornerShape(14.dp)).background(bg)
                .selectable(active,role=Role.RadioButton,onClick={set(number)}),contentAlignment=Alignment.Center) {
                Text(number.toString(),color=if(active) Base else Color.White,fontWeight=FontWeight.Medium)
            }
        }
    }
}
