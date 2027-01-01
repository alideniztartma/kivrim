package me.alideniz.kivrim

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProfileSheet(ui:Screen,close:()->Unit,save:(ModelProfile)->Unit) {
    var draft by remember(ui.active) { mutableStateOf(ui.profile) }
    ModalBottomSheet(onDismissRequest=close,containerColor=Base,
        sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true)) {
        val focus=LocalFocusManager.current
        Column(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState())
            .padding(start=20.dp,end=20.dp,bottom=20.dp)) {
            Text("Model ayarları",fontFamily=KivrimTitle,fontWeight=FontWeight.Bold,fontSize=25.sp)
            Text(ui.name,color=Muted,maxLines=1,overflow=TextOverflow.Ellipsis,fontSize=14.sp)
            Spacer(Modifier.height(18.dp))
            OutlinedTextField(value=draft.system,onValueChange={
                if(it.length<=4000 && '\u0000' !in it) draft=draft.copy(system=it)
            },modifier=Modifier.fillMaxWidth(),label={Text("Sistem talimatı")},
                placeholder={Text("Boş bırakırsan ek talimat gönderilmez.")},
                shape=RoundedCornerShape(18.dp),minLines=4,maxLines=8)
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                TextButton(onClick={draft=draft.copy(system=DEFAULT_SYSTEM)}) {Text("Varsayılana dön")}
                Spacer(Modifier.weight(1f))
                Text("${draft.system.length} / 4000",color=Muted,fontSize=12.sp)
            }
            Text("Düşünme düzeyi",fontWeight=FontWeight.SemiBold)
            Column(Modifier.selectableGroup()) { Thinking.entries.forEach { mode ->
                Row(Modifier.fillMaxWidth().selectable(selected=draft.mode==mode,role=Role.RadioButton,onClick={focus.clearFocus(); draft=draft.copy(mode=mode)}).heightIn(min=48.dp),
                    verticalAlignment=Alignment.CenterVertically) {
                    RadioButton(selected=draft.mode==mode,onClick=null,modifier=Modifier.padding(end=12.dp))
                    Text(mode.title,modifier=Modifier.weight(1f))
                    Text(when(mode) {
                        Thinking.AUTO -> "Modelin tercihi"
                        Thinking.OFF -> "Kapatmayı iste"
                        else -> "En çok ${mode.tokens} token"
                    },fontSize=13.sp,color=Muted)
                }
            } }
            Text("Düzey desteği modele bağlıdır. Etiketli düşünmede yanıta yer kalması için sınır düşebilir.",
                color=Muted,fontSize=13.sp,lineHeight=19.sp)
            Spacer(Modifier.height(16.dp))
            Button(onClick={save(draft.copy(system=draft.system.trim()))},enabled=ui.stage==Stage.READY,
                modifier=Modifier.fillMaxWidth().heightIn(min=50.dp)) {Text("Bu model için kaydet")}
        }
    }
}
