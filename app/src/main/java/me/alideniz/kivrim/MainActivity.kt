package me.alideniz.kivrim

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.Locale

private val Mint = Color(0xFFA2E8CC)
private val Base = Color(0xFF101213)
private val Panel = Color(0xFF282A2C)
private val Muted = Color(0xFFC0C4C4)
private val scheme = darkColorScheme(primary=Mint,onPrimary=Base,background=Base,
    surface=Base,surfaceContainer=Panel,onSurface=Color(0xFFF6F8F7))

class MainActivity : ComponentActivity() {
    private val chat by viewModels<ChatModel>()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme=scheme) {
                Surface(Modifier.fillMaxSize()) { Conversation(chat) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Conversation(vm: ChatModel) {
    val ui by vm.state.collectAsStateWithLifecycle()
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { vm.load(it) }
    }
    fun choose() = picker.launch(arrayOf("*/*"))
    var sheet by remember { mutableStateOf(false) }
    var code by rememberSaveable { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }
    val waiting = ui.stage==Stage.LOADING
    val writing = ui.stage==Stage.GENERATING
    val ready = ui.stage==Stage.READY
    val scroll=rememberLazyListState()
    val follow by remember { derivedStateOf { scroll.firstVisibleItemIndex==0 && scroll.firstVisibleItemScrollOffset<64 } }
    LaunchedEffect(ui.turns.size) { if (ui.turns.isNotEmpty()) scroll.scrollToItem(0) }
    LaunchedEffect(ui.turns.lastOrNull()?.answer?.length) {
        if (writing && follow && !scroll.isScrollInProgress) scroll.scrollToItem(0)
    }

    Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().padding(horizontal=16.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical=6.dp),verticalAlignment=Alignment.CenterVertically) {
            IconButton(onClick={sheet=true},modifier=Modifier.semantics {contentDescription="Model ve performans"}) {
                Canvas(Modifier.size(23.dp)) {
                    for (i in 0..1) drawRoundRect(Muted,
                        androidx.compose.ui.geometry.Offset(0f,size.height*(0.30f+0.36f*i)),
                        androidx.compose.ui.geometry.Size(size.width*(1f-0.35f*i),2.dp.toPx()),
                        androidx.compose.ui.geometry.CornerRadius(3f))
                }
            }
            Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).clickable { sheet=true }.padding(6.dp),
                horizontalAlignment=Alignment.CenterHorizontally) {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).background(if(ready||writing) Mint else Muted,CircleShape))
                    Spacer(Modifier.width(8.dp))
                    Text(ui.name,fontWeight=FontWeight.SemiBold,maxLines=1,overflow=TextOverflow.Ellipsis,
                        modifier=Modifier.weight(1f,fill=false))
                    Text("  ⌄")
                }
                AnimatedContent(ui.stage,label="Durum") { stage ->
                    Text(when(stage) {
                        Stage.EMPTY -> "Kıvrım"
                        Stage.LOADING -> "Hazırlanıyor"
                        Stage.READY -> "Cihazda"
                        Stage.GENERATING -> "Yanıt yazıyor"
                    },color=Muted,fontSize=12.sp)
                }
            }
            IconButton(onClick={vm.clear();draft=""},enabled=ready && ui.turns.isNotEmpty(),
                modifier=Modifier.semantics { contentDescription="Yeni sohbet" }) { Text("＋",fontSize=26.sp) }
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            androidx.compose.animation.AnimatedVisibility(ui.turns.isEmpty(),enter=fadeIn(tween(220))+slideInVertically { it/10 },
                exit=fadeOut(tween(120))) {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal=6.dp,vertical=36.dp)) {
                    val scale=remember { Animatable(0.8f) }
                    LaunchedEffect(Unit) { scale.animateTo(1f,spring(0.75f,260f)) }
                    Image(painterResource(R.drawable.mark),null,Modifier.width(86.dp).graphicsLayer {
                        scaleX=scale.value; scaleY=scale.value; rotationZ=(scale.value-1f)*30
                    })
                    Spacer(Modifier.height(16.dp))
                    Text("Merhaba, ben Kıvrım",fontWeight=FontWeight.SemiBold,fontSize=29.sp,lineHeight=35.sp,letterSpacing=(-0.7).sp)
                    Spacer(Modifier.height(8.dp))
                    Text(when {
                        waiting -> "Model telefonunda hazırlanıyor."
                        !ready -> "Başlamak için telefonundan bir GGUF sohbet modeli seç."
                        code -> "Bir dil ve yapmak istediğin şeyi yaz."
                        else -> "Bugün nasıl yardımcı olayım?"
                    },color=Muted,fontSize=17.sp,lineHeight=25.sp)
                    Spacer(Modifier.height(24.dp))
                    when {
                        waiting -> {
                            val progress=ui.progress
                            if(progress!=null) LinearProgressIndicator(progress={progress},modifier=Modifier.fillMaxWidth())
                            else LinearProgressIndicator(Modifier.fillMaxWidth())
                        }
                        !ready -> Button(onClick={choose()}) { Text("GGUF modeli seç") }
                        else -> OutlinedButton(onClick={draft=if(code) "Python ile bir geri sayım sayacı yaz." else "Bir konuyu öğrenirken nasıl tekrar yapmalıyım?"}) {
                            Text(if(code) "Python örneği dene" else "Örnek bir soru dene")
                        }
                    }
                }
            }
            if(ui.turns.isNotEmpty()) LazyColumn(Modifier.fillMaxSize(),state=scroll,reverseLayout=true,
                contentPadding=PaddingValues(vertical=14.dp),verticalArrangement=Arrangement.spacedBy(26.dp,Alignment.Bottom)) {
                items(ui.turns.size,key={ui.turns.lastIndex-it}) { i ->
                    val t=ui.turns[ui.turns.lastIndex-i]
                    Column(Modifier.fillMaxWidth().animateItem()) {
                        Surface(Modifier.align(Alignment.End).widthIn(max=310.dp),color=Panel,
                            shape=RoundedCornerShape(21.dp,21.dp,5.dp,21.dp)) {
                            SelectionContainer { Text(t.query,Modifier.padding(16.dp),fontSize=17.sp,lineHeight=24.sp) }
                        }
                        Spacer(Modifier.height(17.dp))
                        Image(painterResource(R.drawable.mark),null,Modifier.width(34.dp))
                        if(t.answer.isBlank() && writing && i==0) LinearProgressIndicator(Modifier.padding(top=10.dp).width(66.dp))
                        if(t.answer.isBlank() && (!writing || i!=0)) Text("Yanıt alınamadı",color=Muted)
                        for (block in remember(t.answer){blocks(t.answer)}) {
                            if(block.language==null) SelectionContainer {
                                Text(block.text,Modifier.padding(vertical=6.dp),fontSize=17.sp,lineHeight=26.sp)
                            } else CodeBlock(block)
                        }
                    }
                }
            }
        }
        ui.stats?.let {
            Text(String.format(Locale("tr","TR"),"İlk token %d ms   ·   %.1f token/sn",it.firstMs,it.rate),
                color=Muted,fontSize=12.sp,modifier=Modifier.padding(start=9.dp,bottom=5.dp))
        }
        ui.error?.let { Text(it,color=Color(0xFFFFC5AB),modifier=Modifier.padding(8.dp)) }
        Row(Modifier.fillMaxWidth().padding(bottom=10.dp).background(Panel,RoundedCornerShape(29.dp))
            .animateContentSize(tween(160)).padding(5.dp),verticalAlignment=Alignment.CenterVertically) {
            val tint by animateColorAsState(if(code) Mint else Muted,tween(140),label="Kod rengi")
            IconToggleButton(checked=code,onCheckedChange={code=it},modifier=Modifier.semantics {contentDescription="Kod modu"}) {
                Text("</>",color=tint,fontWeight=FontWeight.Bold,fontSize=16.sp)
            }
            BasicTextField(value=draft,onValueChange={ if(it.length<=16000) draft=it },
                textStyle=LocalTextStyle.current.copy(color=Color.White,fontSize=16.sp),maxLines=5,
                cursorBrush=SolidColor(Mint),modifier=Modifier.weight(1f).padding(horizontal=5.dp),
                decorationBox={field -> Box {
                    if(draft.isEmpty()) Crossfade(code,label="İpucu") { Text(if(it) "Kod yazdır" else "Mesaj yaz",color=Muted) }
                    field()
                }})
            val press = remember { MutableInteractionSource() }
            val pressed by press.collectIsPressedAsState()
            val shrink = animateFloatAsState(if (pressed) 0.91f else 1f,
                spring(dampingRatio=0.78f, stiffness=700f), label="Basma")
            FilledIconButton(interactionSource=press,enabled=!waiting && (writing || !ready || draft.isNotBlank()),onClick={
                when {
                    writing -> vm.stop()
                    !ready -> choose()
                    else -> { vm.send(draft,code); draft="" }
                }
            },modifier=Modifier.size(48.dp).graphicsLayer { scaleX=shrink.value; scaleY=shrink.value }.semantics { contentDescription=if(writing) "Durdur" else if(ready) "Gönder" else "Model seç" }) {
                AnimatedContent(writing,transitionSpec={
                    (fadeIn(tween(120))+scaleIn(initialScale=0.75f)) togetherWith fadeOut(tween(90))
                },label="Gönder") { stop -> Text(if(stop) "■" else "↑",fontSize=22.sp) }
            }
        }
    }
    if(sheet) ModalBottomSheet(onDismissRequest={sheet=false}) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Text("Yerel model",style=MaterialTheme.typography.headlineSmall)
            Text(ui.name,color=Mint)
            Text("llama.cpp  ·  CPU  ·  4 iş parçacığı\n4.096 token bağlamı  ·  GGUF",color=Muted)
            ui.loadMs?.let { Text("Yükleme süresi $it ms") }
            Text("Yalnızca güvendiğin tek dosyalı modelleri seç. Yeni model seçimi bu sohbeti temizler. Sohbetler uygulama kapandıktan sonra saklanmaz.")
            Button(onClick={sheet=false;choose()},enabled=!waiting && !writing) { Text("Model seç") }
            TextButton(onClick={vm.forget();sheet=false},enabled=!waiting && !writing) { Text("Uygulamadaki kopyayı sil") }
        }
    }
}

@Composable
private fun CodeBlock(block: Block) {
    val clipboard = LocalClipboardManager.current
    var copied by remember(block.text) { mutableStateOf(false) }
    LaunchedEffect(copied) { if(copied) { kotlinx.coroutines.delay(1500);copied=false } }
    Column(Modifier.padding(vertical=7.dp).fillMaxWidth().background(Panel,RoundedCornerShape(17.dp)).padding(12.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Text(block.language.orEmpty(),Modifier.weight(1f),color=Mint,maxLines=1)
            TextButton(onClick={clipboard.setText(AnnotatedString(block.text));copied=true}) {
                Text(if(copied) "Kopyalandı" else "Kopyala")
            }
        }
        SelectionContainer {
            Text(block.text,Modifier.horizontalScroll(rememberScrollState()),fontFamily=FontFamily.Monospace,
                fontSize=14.sp,lineHeight=21.sp,softWrap=false)
        }
    }
}
