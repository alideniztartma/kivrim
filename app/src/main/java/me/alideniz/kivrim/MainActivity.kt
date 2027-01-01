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
import androidx.compose.ui.draw.clipToBounds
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
import kotlinx.coroutines.launch
import androidx.activity.compose.BackHandler
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.layout.Layout
import kotlin.math.roundToInt

internal val Mint = Color(0xFFA2E8CC)
internal val Base = Color(0xFF101213)
internal val Panel = Color(0xFF282A2C)
internal val Muted = Color(0xFFC0C4C4)
private val scheme = darkColorScheme(primary=Mint,onPrimary=Base,background=Base,
    surface=Base,surfaceContainer=Panel,onSurface=Color(0xFFF6F8F7))

class MainActivity : ComponentActivity() {
    private val chat by viewModels<ChatModel>()
    override fun onStart() { super.onStart(); chat.foreground(true) }
    override fun onStop() { chat.foreground(false); super.onStop() }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme=scheme,typography=KivrimType) {
                Surface(Modifier.fillMaxSize()) { Conversation(chat) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Conversation(vm: ChatModel) {
    val ui by vm.state.collectAsStateWithLifecycle()
    val chats by vm.chats.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<Int?>(null) }
    val installed by vm.models.collectAsStateWithLifecycle()
    val transfers by vm.transfers.collectAsStateWithLifecycle()
    var mode by rememberSaveable(ui.active) { mutableStateOf(Thinking.AUTO) }
    val context=androidx.compose.ui.platform.LocalContext.current
    val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    fun startDownload(w:Weights) {
        vm.download(w)
        if(android.os.Build.VERSION.SDK_INT>=33 &&
            context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED) {
            permission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { vm.load(it) }
    }
    fun choose() = picker.launch(arrayOf("*/*"))
    var performance by remember { mutableStateOf(false) }
    var sheet by rememberSaveable { mutableStateOf(false) }
    var startHub by rememberSaveable { mutableStateOf(false) }
    var code by rememberSaveable { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }
    val waiting = ui.stage==Stage.LOADING
    val writing = ui.stage==Stage.GENERATING
    val ready = ui.stage==Stage.READY
    val scroll=rememberLazyListState()
    val follow by remember { derivedStateOf { scroll.firstVisibleItemIndex==0 && scroll.firstVisibleItemScrollOffset<64 } }
    LaunchedEffect(ui.chatId,ui.turns.size) { if (ui.turns.isNotEmpty()) scroll.scrollToItem(0) }
    LaunchedEffect(ui.turns.lastOrNull()?.answer?.length) {
        if (writing && follow && !scroll.isScrollInProgress) scroll.scrollToItem(0)
    }

    val drawer=rememberDrawerState(DrawerValue.Closed)
    val scope=rememberCoroutineScope()
    val focus=LocalFocusManager.current
    fun closeDrawer() { scope.launch { drawer.close() } }
    fun models(hub:Boolean=false) { focus.clearFocus(); startHub=hub;sheet=true }
    BackHandler(drawer.isOpen) { closeDrawer() }
    ModalNavigationDrawer(drawerState=drawer,gesturesEnabled=!sheet,drawerContent={
        ModalDrawerSheet(drawerContainerColor=Base,modifier=Modifier.fillMaxWidth(0.84f)) {
            LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(12.dp)) {
                item {
                Row(verticalAlignment=Alignment.CenterVertically,modifier=Modifier.padding(vertical=22.dp,horizontal=10.dp)) {
                    Logo(44.dp)
                    Text("Kıvrım",Modifier.weight(1f).padding(start=12.dp),fontFamily=KivrimTitle,fontWeight=FontWeight.Bold,fontSize=23.sp)
                    IconButton(onClick={closeDrawer()},modifier=Modifier.semantics {contentDescription="Menüyü kapat"}) { Text("×",fontSize=24.sp) }
                }
                if(!waiting && !writing) NavigationDrawerItem(label={Text("Yeni sohbet")},selected=false,onClick={
                    vm.clear()
                    draft=""
                    closeDrawer()
                },icon={Text("＋",fontSize=20.sp)})
                if(!waiting && !writing) NavigationDrawerItem(label={Text("Geçici sohbet")},
                    selected=ui.temporary,onClick={vm.clear(true);draft="";closeDrawer()},
                    icon={Text("◌",fontSize=22.sp)})
                NavigationDrawerItem(label={Text("Modeller")},selected=false,onClick={
                    closeDrawer()
                    models()
                },icon={Text("↓",fontSize=21.sp)})
                if(!waiting && !writing) NavigationDrawerItem(label={Text("Telefondan GGUF seç")},selected=false,onClick={
                    closeDrawer()
                    choose()
                })
                Row(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=6.dp),verticalAlignment=Alignment.CenterVertically) {
                    Text("Kod modu",Modifier.weight(1f))
                    Switch(checked=code,onCheckedChange={code=it})
                }
                if(ready || writing) {
                    FormatPicker(ui,vm::chooseTemplate)
                    NavigationDrawerItem(label={Text("Performans")},selected=false,onClick={
                        closeDrawer(); performance=true
                    },badge={Text(ui.performance.device,color=Mint,fontSize=13.sp)})
                }
                }
                chatList(chats,ui.chatId,!writing && !waiting,open={ id ->
                    if(id!=ui.chatId) { draft=""; vm.openChat(id) }
                    closeDrawer()
                },delete=vm::deleteChat)
                item {
                HorizontalDivider(Modifier.padding(vertical=15.dp),color=Panel)
                Text(ui.name,color=Mint)
                Text("llama.cpp  ·  ${ui.performance.device}  ·  ${ui.performance.threads} iş parçacığı\n${ui.performance.context} token bağlamı",color=Muted,fontSize=13.sp)
                ui.loadMs?.let { Text("Yükleme süresi $it ms",color=Muted,fontSize=13.sp) }
                ui.stats?.let { Text("Kullanılan biçim · "+templateLabel(it.format),color=Muted,fontSize=13.sp) }
                Text("Sohbetler bu telefonda saklanır. Geçici sohbetler ve düşünme bölümleri kaydedilmez.",
                    color=Muted,fontSize=13.sp,modifier=Modifier.padding(top=10.dp))
                }
            }
        }
    }) {
    Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().padding(horizontal=16.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical=6.dp),verticalAlignment=Alignment.CenterVertically) {
            IconButton(onClick={focus.clearFocus();scope.launch {drawer.open()}},modifier=Modifier.semantics {contentDescription="Menüyü aç"}) {
                Canvas(Modifier.size(23.dp)) {
                    for (i in 0..1) drawRoundRect(Muted,
                        androidx.compose.ui.geometry.Offset(0f,size.height*(0.30f+0.36f*i)),
                        androidx.compose.ui.geometry.Size(size.width*(1f-0.35f*i),2.dp.toPx()),
                        androidx.compose.ui.geometry.CornerRadius(3f))
                }
            }
            Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).clickable { models() }.padding(6.dp),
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
                        Stage.EMPTY -> if(ui.temporary) "Geçici sohbet" else "Kıvrım"
                        Stage.LOADING -> "Hazırlanıyor"
                        Stage.READY -> if(ui.temporary) "Geçici sohbet" else "Cihazda"
                        Stage.GENERATING -> "Yanıt yazıyor"
                    },color=Muted,fontSize=12.sp)
                }
            }
            IconButton(onClick={vm.clear();draft=""},enabled=!waiting && !writing && (ui.temporary || ui.turns.isNotEmpty()),
                modifier=Modifier.semantics { contentDescription="Yeni sohbet" }) { Text("＋",fontSize=26.sp) }
        }

        transfers.firstOrNull()?.let { task ->
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { models() }.padding(8.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Text(task.name,maxLines=1,overflow=TextOverflow.Ellipsis,modifier=Modifier.weight(1f),fontSize=13.sp)
                    val label=if(task.bytes>0 && task.total>0) "%${task.bytes*100/task.total}" else task.status
                    Text("  $label  ›",color=Mint,fontSize=13.sp)
                }
                if(task.error==null) TransferBar(task)
            }
        }
        val active=ui.turns.isNotEmpty()
        val move=animateFloatAsState(if(active) 1f else 0f,
            tween(380,easing=CubicBezierEasing(0.22f,0.85f,0.22f,1f)),label="Karşılama")
        Box(Modifier.weight(1f).fillMaxWidth().clipToBounds()) {
            if(active) LazyColumn(Modifier.fillMaxSize().padding(top=48.dp).graphicsLayer {
                    alpha=move.value; translationY=(1f-move.value)*32.dp.toPx()
                },state=scroll,reverseLayout=true,
                contentPadding=PaddingValues(vertical=14.dp),verticalArrangement=Arrangement.spacedBy(26.dp,Alignment.Top)) {
                items(ui.turns.size,key={"${ui.chatId}-${ui.turns.lastIndex-it}"}) { i ->
                    val t=ui.turns[ui.turns.lastIndex-i]
                    Column(Modifier.fillMaxWidth().animateItem()) {
                        Surface(Modifier.align(Alignment.End).widthIn(max=310.dp),color=Panel,
                            shape=RoundedCornerShape(21.dp,21.dp,5.dp,21.dp)) {
                            SelectionContainer { Text(t.query,Modifier.padding(16.dp),fontSize=17.sp,lineHeight=24.sp) }
                        }
                        if(ready || writing) TextButton(enabled=ready,
                            onClick={editing=ui.turns.lastIndex-i},modifier=Modifier.align(Alignment.End)) {
                            Text("Düzenle",fontSize=13.sp,color=Muted)
                        } else Spacer(Modifier.height(17.dp))
                        if (t.model.isNotBlank()) Text(t.model,color=Muted,fontSize=12.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                        if(t.thinking || t.notes.isNotBlank()) ThoughtSection(t)
                        if(!t.thinking && t.answer.isBlank() && writing && i==0) LinearProgressIndicator(Modifier.padding(top=10.dp).width(66.dp))
                        if(t.answer.isBlank() && (!writing || i!=0)) Text("Yanıt alınamadı",color=Muted)
                        for (block in remember(t.answer){blocks(t.answer)}) {
                            if(block.language==null) SelectionContainer {
                                Text(block.text,Modifier.padding(vertical=6.dp),fontSize=17.sp,lineHeight=26.sp)
                            } else CodeBlock(block)
                        }
                        if(ready || writing && i!=0) TextButton(enabled=ready,
                            onClick={vm.revise(ui.turns.lastIndex-i)}) {
                            Text("↻  Yeniden oluştur",color=Mint,fontSize=13.sp)
                        }
                    }
                }
            }
            Welcome(ui,code,move.value,{models(true)},{choose()},{vm.stop()})
        }
        if(ready || writing) Row(Modifier.fillMaxWidth().padding(start=5.dp),verticalAlignment=Alignment.CenterVertically) {
            ModePicker(mode,!writing) {mode=it}
            Spacer(Modifier.weight(1f))
            ui.stats?.let {
            Text(String.format(Locale("tr","TR"),"%d ms  ·  %.1f token/sn",it.firstMs,it.rate),
                color=Muted,fontSize=12.sp,modifier=Modifier.padding(start=9.dp,bottom=5.dp))
        }
        }
        ui.error?.let { Text(it,color=Color(0xFFFFC5AB),modifier=Modifier.padding(8.dp)) }
        Row(Modifier.fillMaxWidth().padding(bottom=10.dp).background(Panel,RoundedCornerShape(29.dp))
            .animateContentSize(tween(160)).padding(5.dp),verticalAlignment=Alignment.CenterVertically) {
            val tint by animateColorAsState(if(code) Mint else Muted,tween(140),label="Kod rengi")
            IconToggleButton(checked=code,onCheckedChange={code=it},modifier=Modifier.semantics {contentDescription="Kod modu"}) {
                Text("</>",color=tint,fontWeight=FontWeight.SemiBold,fontSize=16.sp)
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
                    !ready -> models()
                    else -> { focus.clearFocus(); vm.send(draft,code,mode); draft="" }
                }
            },modifier=Modifier.size(48.dp).graphicsLayer { scaleX=shrink.value; scaleY=shrink.value }.semantics { contentDescription=if(writing) "Durdur" else if(ready) "Gönder" else "Model seç" }) {
                AnimatedContent(writing,transitionSpec={
                    (fadeIn(tween(120))+scaleIn(initialScale=0.75f)) togetherWith fadeOut(tween(90))
                },label="Gönder") { stop -> Text(if(stop) "■" else "↑",fontSize=22.sp) }
            }
        }
    }
    }
    editing?.let { index ->
        if(ready) ui.turns.getOrNull(index)?.let { turn ->
            EditQuestion(turn,ui.temporary,close={editing=null}) { text ->
                editing=null
                vm.revise(index,text)
            }
        }
    }
    if(performance) PerformanceSheet(ui,close={performance=false}) {
        performance=false
        vm.tune(it)
    }
    if(sheet) Catalog(ui,vm,installed,transfers,startHub,dismiss={sheet=false},
        local={sheet=false;choose()},download={startDownload(it)})
}

@Composable
private fun ModePicker(mode:Thinking,enabled:Boolean,select:(Thinking)->Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        TextButton(enabled=enabled,onClick={expanded=true}) {
            AnimatedContent(mode,label="Yanıt modu") { Text(it.title+"  ⌄") }
        }
        DropdownMenu(expanded=expanded,onDismissRequest={expanded=false}) {
            Text("Yanıt modu",Modifier.padding(horizontal=16.dp,vertical=8.dp),fontFamily=KivrimTitle,fontWeight=FontWeight.Bold)
            Thinking.entries.forEach { value ->
                DropdownMenuItem(text={Text(value.title,color=if(value==mode) Mint else Muted)},
                    onClick={select(value);expanded=false})
            }
            Text("Düşün ve Hızlı, Qwen3 gibi\nuyumlu modellerde çalışır.",fontSize=12.sp,lineHeight=17.sp,
                color=Muted,modifier=Modifier.padding(horizontal=16.dp,vertical=6.dp))
        }
    }
}

@Composable
private fun ThoughtSection(t:Turn) {
    var open by rememberSaveable(t.query) { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(vertical=6.dp)) {
        Row(Modifier.clip(RoundedCornerShape(18.dp)).clickable {open=!open}.padding(vertical=10.dp,horizontal=4.dp),
            verticalAlignment=Alignment.CenterVertically) {
            if(t.thinking) CircularProgressIndicator(Modifier.size(15.dp),strokeWidth=2.dp,color=Mint)
            else Image(painterResource(R.drawable.ribbon),null,Modifier.size(19.dp))
            Text(if(t.thinking) "Düşünüyor…" else "Düşünme bölümü",
                color=Mint,fontSize=14.sp,modifier=Modifier.padding(horizontal=8.dp))
            val rotation=animateFloatAsState(if(open) 90f else 0f,label="Aç")
            Text("›",color=Muted,modifier=Modifier.graphicsLayer {rotationZ=rotation.value})
        }
        AnimatedVisibility(open,enter=fadeIn()+expandVertically(),exit=fadeOut()+shrinkVertically()) {
            SelectionContainer {
                Text(t.notes,Modifier.fillMaxWidth().background(Panel,RoundedCornerShape(14.dp)).padding(14.dp),
                    color=Muted,fontSize=14.sp,lineHeight=22.sp)
            }
        }
    }
}

@Composable
private fun Logo(size:Dp) {
    Image(painterResource(R.drawable.ribbon),null,Modifier.size(size))
}

@Composable
private fun Welcome(ui:Screen,code:Boolean,phase:Float,models:()->Unit,local:()->Unit,cancel:()->Unit) {
    val intro=remember { Animatable(0.84f) }
    LaunchedEffect(Unit) { intro.animateTo(1f,spring(0.79f,245f)) }
    val busy=ui.stage==Stage.LOADING
    // Interpolate positions within the same layout so both the title and the icon
    // move continuously between the visual center and the conversation header.
    Layout(modifier=Modifier.fillMaxSize(),content={
        Box(Modifier.graphicsLayer { scaleX=intro.value;scaleY=intro.value; rotationZ=(intro.value-1f)*32 }) {
            Logo((88-52*phase).dp)
        }
        Text("Merhaba, ben Kıvrım",fontFamily=KivrimTitle,fontWeight=FontWeight.Bold,
            fontSize=(28-11*phase).sp,lineHeight=(34-12*phase).sp,
            letterSpacing=(-0.55f+0.35f*phase).sp,textAlign=TextAlign.Center,maxLines=2,overflow=TextOverflow.Ellipsis)
        Column(Modifier.graphicsLayer {alpha=(1-3*phase).coerceIn(0f,1f)}
            .verticalScroll(rememberScrollState()),horizontalAlignment=Alignment.CenterHorizontally) {
            if(phase<0.34f) {
                Text(when {
                    busy -> ui.name
                    ui.stage==Stage.EMPTY -> "Başlamak için bir model seç."
                    code -> "Nasıl bir kod yazalım?"
                    else -> "Bugün nasıl yardımcı olayım?"
                },color=Muted,fontSize=16.sp,textAlign=TextAlign.Center)
                if(busy) {
                    Spacer(Modifier.height(16.dp))
                    val progress=ui.progress
                    if(progress!=null) {
                        val smooth=animateFloatAsState(progress,tween(190),label="İndirme")
                        LinearProgressIndicator(progress={smooth.value},modifier=Modifier.fillMaxWidth(0.78f))
                    } else LinearProgressIndicator(Modifier.fillMaxWidth(0.78f))
                    ui.transfer?.let {
                        Text(it,color=Muted,fontSize=14.sp,modifier=Modifier.padding(top=8.dp))
                        TextButton(onClick=cancel) {Text("İptal et")}
                    }
                } else if(ui.stage==Stage.EMPTY) {
                    Spacer(Modifier.height(20.dp))
                    Button(onClick=models) {Text("Hugging Face’ten indir")}
                    TextButton(onClick=local) {Text("Telefondan GGUF seç")}
                }
            }
        }
    }) { items,c ->
        val w=c.maxWidth
        val h=c.maxHeight
        val loose=c.copy(minWidth=0,minHeight=0)
        val logo=items[0].measure(loose)
        val gap=12.dp.roundToPx()
        val title=items[1].measure(loose.copy(maxWidth=(w-(phase*(logo.width+gap)).roundToInt()).coerceAtLeast(0)))
        val body=items[2].measure(loose.copy(maxHeight=(h-logo.height-title.height-gap*2).coerceAtLeast(0)))
        val y=((h-logo.height-title.height-body.height-gap*2)/2).coerceAtLeast(0)
        fun mix(a:Int,b:Int)=(a+(b-a)*phase).roundToInt()
        layout(w,h) {
            logo.placeRelative(mix((w-logo.width)/2,0),mix(y,4.dp.roundToPx()))
            title.placeRelative(mix((w-title.width)/2,logo.width+gap),mix(y+logo.height+gap,(44.dp.roundToPx()-title.height)/2))
            body.placeRelative((w-body.width)/2,y+logo.height+gap*2+title.height)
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
            Text(block.text,Modifier.horizontalScroll(rememberScrollState()),fontFamily=KivrimMono,
                fontSize=14.sp,lineHeight=21.sp,softWrap=false)
        }
    }
}
