package me.alideniz.kivrim

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun FormatPicker(ui:Screen,select:(Template)->Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .clickable(enabled=ui.stage==Stage.READY) { expanded=true }
            .padding(horizontal=16.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Sohbet şablonu")
                Text(ui.template.label,color=Mint,fontSize=13.sp)
            }
            Text("⌄",color=Mint)
        }
        DropdownMenu(expanded=expanded,onDismissRequest={expanded=false}) {
            Template.entries.forEach { choice ->
                DropdownMenuItem(text={Text(choice.label,color=if(choice==ui.template) Mint else Muted)},
                    onClick={expanded=false; select(choice)})
            }
        }
    }
}

internal fun LazyListScope.chatList(
    chats:List<ChatInfo>,current:String?,enabled:Boolean,open:(String)->Unit,delete:(String)->Unit
) {
    item {
        HorizontalDivider(Modifier.padding(vertical=12.dp),color=Panel)
        Text("Sohbetler",Modifier.padding(horizontal=16.dp,vertical=6.dp),fontFamily=KivrimTitle,fontWeight=FontWeight.Bold)
        if(chats.isEmpty()) Text("Kaydedilen sohbetler burada görünür.",
            Modifier.padding(horizontal=16.dp,vertical=8.dp),fontSize=13.sp,color=Muted)
    }
    items(chats,key={it.id}) { chat ->
        var confirm by remember { mutableStateOf(false) }
        val time=remember(chat.updated) {
            SimpleDateFormat("d MMM · HH:mm",Locale("tr","TR")).format(Date(chat.updated))
        }
        val selected=current==chat.id
        Row(Modifier.fillMaxWidth().padding(vertical=2.dp).clip(RoundedCornerShape(16.dp))
            .background(if(selected) Mint.copy(alpha=0.10f) else Color.Transparent)
            .clickable(enabled=enabled) { open(chat.id) }.padding(start=16.dp,top=8.dp,bottom=8.dp),
            verticalAlignment=Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(chat.title,maxLines=1,overflow=TextOverflow.Ellipsis,
                    color=if(selected) Mint else MaterialTheme.colorScheme.onSurface)
                Text("$time  ·  ${chat.count} soru",color=Muted,fontSize=12.sp)
            }
            IconButton(onClick={confirm=true},enabled=enabled,
                modifier=Modifier.semantics { contentDescription="Sohbeti sil, ${chat.title}" }) {
                TrashIcon()
            }
        }
        if(confirm) AlertDialog(onDismissRequest={confirm=false},title={Text("Sohbet silinsin mi?")},
            text={Text("“${chat.title}” bu cihazdan kalıcı olarak silinecek.")},
            confirmButton={TextButton(onClick={confirm=false;delete(chat.id)}) { Text("Sil",color=Color(0xFFFFB7A5)) }},
            dismissButton={TextButton(onClick={confirm=false}) { Text("Vazgeç") }})
    }
}

@Composable
private fun TrashIcon() {
    androidx.compose.foundation.Canvas(Modifier.size(18.dp)) {
        val a=size.width/20f
        fun stroke(x:Float,y:Float,u:Float,v:Float) = drawLine(Muted,
            androidx.compose.ui.geometry.Offset(x*a,y*a),androidx.compose.ui.geometry.Offset(u*a,v*a),
            strokeWidth=1.45f*a,cap=androidx.compose.ui.graphics.StrokeCap.Round)
        stroke(2f,5f,18f,5f)
        stroke(7.5f,2f,12.5f,2f)
        stroke(4f,5f,5f,18f)
        stroke(16f,5f,15f,18f)
        stroke(5f,18f,15f,18f)
        stroke(8f,9f,8f,14f)
        stroke(12f,9f,12f,14f)
    }
}

@Composable
internal fun EditQuestion(turn:Turn,temporary:Boolean,close:()->Unit,send:(String)->Unit) {
    var value by remember(turn.query) { mutableStateOf(turn.query) }
    AlertDialog(onDismissRequest=close,title={Text("Mesajı düzenle")},
        text={
            Column {
                OutlinedTextField(value=value,onValueChange={if(it.length<=16000) value=it},minLines=2,
                    maxLines=7,modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(16.dp))
                Text(if(temporary) "Geçici sohbette bu mesajdan sonraki yanıtlar silinir."
                    else "Yeni bir sohbet açılır. Önceki konuşma geçmişte kalır.",
                    modifier=Modifier.padding(top=12.dp),color=Muted,fontSize=14.sp)
            }
        },
        confirmButton={Button(enabled=value.isNotBlank(),onClick={send(value)}) {Text("Gönder")}},
        dismissButton={TextButton(onClick=close) {Text("Vazgeç")}})
}
