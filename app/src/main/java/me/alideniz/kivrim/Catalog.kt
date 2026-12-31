package me.alideniz.kivrim

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.*
import kotlinx.coroutines.*

private val starters=listOf("Qwen/Qwen2.5-1.5B-Instruct-GGUF","Qwen/Qwen2.5-Coder-1.5B-Instruct-GGUF",
    "Qwen/Qwen2.5-0.5B-Instruct-GGUF")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Catalog(ui: Screen, dismiss: ()->Unit, local: ()->Unit, download: (Weights)->Unit, forget: ()->Unit) {
    var entry by rememberSaveable { mutableStateOf("") }
    var term by rememberSaveable { mutableStateOf("") }
    var repo by rememberSaveable { mutableStateOf<String?>(null) }
    var retry by remember { mutableIntStateOf(0) }
    var repos by remember { mutableStateOf(starters) }
    var files by remember { mutableStateOf(emptyList<Weights>()) }
    var selected by remember { mutableStateOf<Weights?>(null) }
    var removal by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(term,repo,retry) {
        val owner=repo
        error=null
        loading=true
        try {
            if(owner!=null) {
                files=Hub.files(owner)
                if(files.isEmpty()) error="Bu depoda tek parçalı GGUF modeli bulunamadı."
            } else {
                repos=if(term.isBlank()) starters else Hub.search(term)
                if(repos.isEmpty()) error="Sonuç yok. Model adını veya sahibi/depo biçimini dene."
            }
        } catch(e: CancellationException) { throw e }
        catch(e: Exception) { error=if(e is HubError) e.message else "Hugging Face’e bağlanılamadı. İnternet bağlantını kontrol et." }
        finally { loading=false }
    }
    ModalBottomSheet(onDismissRequest=dismiss,sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true),
        containerColor=Base) {
        val focus=LocalFocusManager.current
        fun search() { focus.clearFocus(); term=entry.trim(); retry++ }
        BackHandler(enabled=repo!=null) { repo=null }
        Column(Modifier.fillMaxWidth().fillMaxHeight(0.9f).imePadding().padding(horizontal=20.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Text(if(repo==null) "Modeller" else "GGUF dosyaları",Modifier.weight(1f),
                    fontSize=23.sp,fontWeight=FontWeight.SemiBold)
                TextButton(onClick={if(repo!=null) repo=null else dismiss()}) { Text(if(repo!=null) "Geri" else "Kapat") }
            }
            if (repo==null) {
                OutlinedButton(onClick=local,modifier=Modifier.fillMaxWidth()) { Text("Telefondan GGUF seç") }
                if(ui.stage==Stage.READY) Row(verticalAlignment=Alignment.CenterVertically) {
                    Text(ui.name,Modifier.weight(1f),color=Mint,maxLines=2,fontSize=13.sp)
                    TextButton(onClick={removal=true}) { Text("Kopyayı sil") }
                }
                Text("Hugging Face",fontSize=18.sp,fontWeight=FontWeight.Medium,modifier=Modifier.padding(top=12.dp,bottom=8.dp))
                OutlinedTextField(entry,{entry=it.take(160)},singleLine=true,modifier=Modifier.fillMaxWidth(),
                    placeholder={Text("Model veya sahibi/depo")},
                    trailingIcon={TextButton(onClick={search()}) { Text("Ara") }},
                    shape=RoundedCornerShape(18.dp),keyboardOptions=KeyboardOptions(imeAction=ImeAction.Search),
                    keyboardActions=KeyboardActions(onSearch={search()}))
                Text(if(term.isEmpty()) "İlk deneme için" else "Arama sonuçları",color=Muted,
                    modifier=Modifier.padding(top=16.dp,bottom=4.dp),fontSize=14.sp)
            } else Text(repo.orEmpty(),color=Muted,modifier=Modifier.padding(vertical=10.dp))
            when {
                loading -> LinearProgressIndicator(Modifier.fillMaxWidth().padding(vertical=18.dp))
                error!=null -> {
                    Text(error.orEmpty(),modifier=Modifier.padding(vertical=12.dp))
                    TextButton(onClick={retry++}) { Text("Yeniden dene") }
                }
                else -> key(repo,term) {
                    LazyColumn(Modifier.weight(1f)) {
                        if (repo==null) items(repos,key={it}) { id ->
                            CatalogRow(id.substringAfter('/'),id.substringBefore('/'),"›") {
                                focus.clearFocus(); repo=id
                            }
                        } else items(files,key={it.path}) { file ->
                            CatalogRow(file.path,bytesLabel(file.size),"İndir") { selected=file }
                        }
                    }
                }
            }
        }
        selected?.let { file ->
            AlertDialog(onDismissRequest={selected=null},title={Text("İndir ve kullan")},
                text={Text(file.repo+"\n"+file.path+"\n"+bytesLabel(file.size)+
                    "\n\nİndirme sırasında uygulamayı açık tut. Yalnız güvendiğin modelleri aç."+
                    if(ui.stage==Stage.READY) " Yeni model açıldığında önceki kopya ve sohbet kaldırılacak." else "")},
                confirmButton={TextButton(onClick={download(file)}){Text("İndir ve kullan")}},
                dismissButton={TextButton(onClick={selected=null}){Text("Vazgeç")}})
        }
        if(removal) AlertDialog(onDismissRequest={removal=false},title={Text("Model silinsin mi?")},
            text={Text("Uygulamadaki kopya ve bu sohbet silinecek. Kaynak dosya korunur.")},
            confirmButton={TextButton(onClick=forget){Text("Sil")}},
            dismissButton={TextButton(onClick={removal=false}){Text("Vazgeç")}})
    }
}

@Composable
private fun CatalogRow(title:String, subtitle:String, action:String, onClick:()->Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick=onClick).padding(vertical=15.dp),
        verticalAlignment=Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end=12.dp)) {
            Text(title,fontWeight=FontWeight.Medium)
            Text(subtitle,fontSize=13.sp,color=Muted)
        }
        Text(action,color=Mint,fontSize=if(action=="›") 24.sp else 15.sp)
    }
    HorizontalDivider(color=Panel)
}
