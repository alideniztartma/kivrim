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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*

private val starters=listOf("Qwen/Qwen3-1.7B-GGUF","unsloth/SmolLM2-135M-Instruct-GGUF","Qwen/Qwen2.5-1.5B-Instruct-GGUF",
    "Qwen/Qwen2.5-Coder-1.5B-Instruct-GGUF","Qwen/Qwen2.5-0.5B-Instruct-GGUF")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Catalog(ui:Screen,vm:ChatModel,models:List<LocalModel>,tasks:List<Transfer>,startHub:Boolean,
            dismiss:()->Unit,local:()->Unit,download:(Weights)->Unit) {
    var hub by rememberSaveable { mutableStateOf(startHub) }
    var removal by remember { mutableStateOf<LocalModel?>(null) }
    val canSelect=ui.stage!=Stage.GENERATING && ui.stage!=Stage.LOADING
    val focus=LocalFocusManager.current
    ModalBottomSheet(onDismissRequest=dismiss,sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true),
        containerColor=Base) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(0.92f).imePadding().padding(horizontal=20.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Text("Modeller",Modifier.weight(1f),fontSize=24.sp,fontFamily=KivrimTitle,fontWeight=FontWeight.Bold)
                TextButton(onClick=dismiss) { Text("Kapat") }
            }
            Row(Modifier.fillMaxWidth().background(Panel,RoundedCornerShape(24.dp)).padding(4.dp)) {
                listOf("Cihazım (${models.size})","Hugging Face").forEachIndexed { i,title ->
                    val selected=hub==(i==1)
                    val fill by animateColorAsState(if(selected) Mint else Panel,label="Kütüphane")
                    Surface(onClick={ focus.clearFocus(); hub=i==1 },modifier=Modifier.weight(1f),
                        shape=RoundedCornerShape(22.dp),color=fill) {
                        Box(Modifier.heightIn(min=42.dp),contentAlignment=Alignment.Center) {
                            Text(title,color=if(selected) Base else Muted,fontWeight=FontWeight.Medium)
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            if (hub) {
                Discover(models,tasks) { w -> hub=false;download(w) }
            } else LazyColumn(Modifier.fillMaxWidth().weight(1f),contentPadding=PaddingValues(bottom=28.dp)) {
                item {
                    OutlinedButton(onClick=local,enabled=canSelect,modifier=Modifier.fillMaxWidth()) { Text("Telefondan GGUF ekle") }
                    if(!canSelect) Text("İşlem bitince model değiştirebilirsin.",color=Muted,fontSize=14.sp)
                }
                items(tasks,key={"job-"+it.job}) { t ->
                    Column(Modifier.animateItem().padding(vertical=10.dp)) {
                        Row(verticalAlignment=Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(t.name,maxLines=2,overflow=TextOverflow.Ellipsis)
                                Text(t.error ?: if(t.bytes>0) "${bytesLabel(t.bytes)} / ${bytesLabel(t.total)}" else t.status,
                                    fontSize=13.sp,color=Muted)
                            }
                            TextButton(onClick={vm.dismiss(t)}) { Text(if(t.error==null) "İptal" else "Kapat") }
                        }
                        if(t.error==null) TransferBar(t)
                    }
                }
                item {
                    if(models.isEmpty() && tasks.isEmpty()) {
                        Text("Henüz bir model eklemedin.",Modifier.padding(top=26.dp),fontWeight=FontWeight.Medium)
                        TextButton(onClick={hub=true}) { Text("Hugging Face’te ara") }
                    } else if(models.isNotEmpty()) {
                        Text("Cihazda ${bytesLabel(models.sumOf { it.size })}",Modifier.padding(vertical=12.dp),color=Muted)
                    }
                }
                items(models,key={it.id}) { model ->
                    val active=model.id==ui.active
                    Column(Modifier.animateItem().fillMaxWidth().padding(vertical=10.dp)) {
                        Text(model.name,fontSize=16.sp,fontWeight=FontWeight.Medium,color=if(active) Mint else MaterialTheme.colorScheme.onSurface)
                        Text("${bytesLabel(model.size)}  ·  ${model.source}",fontSize=13.sp,color=Muted)
                        Row(verticalAlignment=Alignment.CenterVertically) {
                            if(active) Text("●  Kullanımda",color=Mint,fontSize=14.sp)
                            else TextButton(enabled=canSelect,onClick={vm.activate(model.id); dismiss()}) {Text("Kullan")}
                            Spacer(Modifier.weight(1f))
                            TextButton(enabled=canSelect,onClick={removal=model}) { Text("Sil",color=Muted) }
                        }
                        HorizontalDivider(color=Panel)
                    }
                }
            }
        }
        removal?.let { target ->
            AlertDialog(onDismissRequest={removal=null},title={Text("Modeli sil?")},
                text={Text(target.name+"\n\nUygulamadaki kopya silinecek. Diğer modeller korunur."+
                    if(target.id==ui.active) " Sohbete başka bir modelle devam edebilirsin." else "")},
                confirmButton={TextButton(onClick={vm.forget(target.id);removal=null}){Text("Sil")}},
                dismissButton={TextButton(onClick={removal=null}){Text("Vazgeç")}})
        }
    }
}

@Composable
fun TransferBar(t:Transfer) {
    if(t.total>0 && t.bytes>0) {
        val fraction=androidx.compose.animation.core.animateFloatAsState(
            (t.bytes.toFloat()/t.total).coerceIn(0f,1f),label="İndiriliyor")
        LinearProgressIndicator(progress={fraction.value},modifier=Modifier.fillMaxWidth())
    } else LinearProgressIndicator(Modifier.fillMaxWidth())
}

@Composable
private fun ColumnScope.Discover(models:List<LocalModel>,tasks:List<Transfer>,download:(Weights)->Unit) {
    var entry by rememberSaveable { mutableStateOf("") }
    var term by rememberSaveable { mutableStateOf("") }
    var repo by rememberSaveable { mutableStateOf<String?>(null) }
    var retry by remember { mutableIntStateOf(0) }
    var repos by remember { mutableStateOf(starters) }
    var files by remember { mutableStateOf(emptyList<Weights>()) }
    var selected by remember { mutableStateOf<Weights?>(null) }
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
        } catch(e: kotlinx.coroutines.CancellationException) { throw e }
        catch(e: Exception) { error=if(e is HubError) e.message else "Hugging Face’e bağlanılamadı. İnternet bağlantını kontrol et." }
        finally { loading=false }
    }
    val focus=LocalFocusManager.current
    fun search() { focus.clearFocus(); term=entry.trim();retry++ }
    BackHandler(enabled=repo!=null) { repo=null }
    if(repo==null) {
        OutlinedTextField(entry,{entry=it.take(160)},singleLine=true,modifier=Modifier.fillMaxWidth(),
            placeholder={Text("Model veya sahibi/depo")},trailingIcon={TextButton(onClick={search()}){Text("Ara")}},
            shape=RoundedCornerShape(18.dp),keyboardOptions=KeyboardOptions(imeAction=ImeAction.Search),
            keyboardActions=KeyboardActions(onSearch={search()}))
        Text(if(term.isEmpty()) "İlk deneme için" else "Arama sonuçları",color=Muted,
            modifier=Modifier.padding(top=16.dp,bottom=4.dp),fontSize=14.sp)
    } else Row(verticalAlignment=Alignment.CenterVertically) {
        TextButton(onClick={repo=null}) {Text("‹ Geri")}
        Text(repo.orEmpty(),color=Muted,fontSize=14.sp)
    }
    when {
        loading -> LinearProgressIndicator(Modifier.fillMaxWidth().padding(vertical=18.dp))
        error!=null -> {
            Text(error.orEmpty(),modifier=Modifier.padding(vertical=12.dp))
            TextButton(onClick={retry++}) {Text("Yeniden dene")}
        }
        else -> key(repo,term) {
            LazyColumn(Modifier.weight(1f)) {
                if(repo==null) items(repos,key={it}) { id ->
                    CatalogRow(id.substringAfter('/'),id.substringBefore('/'),"›") {
                        focus.clearFocus(); repo=id
                    }
                } else items(files,key={it.path}) { file ->
                    val id=remember(file){file.key}
                    val status=when {
                        models.any {it.id==id} -> "Cihazda"
                        tasks.any {it.key==id && it.error==null} -> "Sırada"
                        else -> "İndir"
                    }
                    CatalogRow(file.path,bytesLabel(file.size),status) { if(status=="İndir") selected=file }
                }
            }
        }
    }
    selected?.let { file ->
        AlertDialog(onDismissRequest={selected=null},title={Text("Modeli indir?")},
            text={Text(file.repo+"\n"+file.path+"\n"+bytesLabel(file.size)+
                "\n\nİndirme arka planda sürebilir. Mobil veri kullanıyorsan kotandan düşebilir. Yalnız güvendiğin modelleri aç.")},
            confirmButton={TextButton(onClick={selected=null;download(file)}){Text("İndir")}},
            dismissButton={TextButton(onClick={selected=null}){Text("Vazgeç")}})
    }
}

@Composable
private fun CatalogRow(title:String, subtitle:String, action:String, onClick:()->Unit) {
    Row(Modifier.fillMaxWidth().clickable(enabled=action=="İndir" || action=="›",onClick=onClick).padding(vertical=15.dp),
        verticalAlignment=Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end=12.dp)) {
            Text(title,fontWeight=FontWeight.Medium)
            Text(subtitle,fontSize=13.sp,color=Muted)
        }
        Text(action,color=Mint,fontSize=if(action=="›") 24.sp else 15.sp)
    }
    HorizontalDivider(color=Panel)
}
