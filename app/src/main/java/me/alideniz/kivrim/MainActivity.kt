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
import androidx.compose.ui.graphics.TransformOrigin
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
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
    private var routineRequested by mutableStateOf(false)
    override fun onNewIntent(intent:android.content.Intent) {
        super.onNewIntent(intent)
        if(intent.getBooleanExtra("open_routine",false)) routineRequested=true
    }
    override fun onStart() { super.onStart(); chat.foreground(true) }
    override fun onStop() { chat.foreground(false); super.onStop() }
    override fun onTrimMemory(level:Int) {
        super.onTrimMemory(level)
        if(level==android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW ||
            level==android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL ||
            level>=android.content.ComponentCallbacks2.TRIM_MEMORY_BACKGROUND) chat.memoryPressure()
    }
    override fun onLowMemory() { super.onLowMemory(); chat.memoryPressure() }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        routineRequested=intent.getBooleanExtra("open_routine",false)
        setContent {
            MaterialTheme(colorScheme=scheme,typography=KivrimType) {
                Surface(Modifier.fillMaxSize()) { Conversation(chat,routineRequested) { routineRequested=false } }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Conversation(vm: ChatModel,openRoutine:Boolean=false,routineOpened:()->Unit={}) {
    val ui by vm.state.collectAsStateWithLifecycle()
    val chats by vm.chats.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<Int?>(null) }
    val installed by vm.models.collectAsStateWithLifecycle()
    val transfers by vm.transfers.collectAsStateWithLifecycle()
    val mode=ui.profile.mode
    var settings by remember { mutableStateOf(false) }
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
    var backupDialog by rememberSaveable { mutableStateOf(false) }
    val backupOut=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) {
        if(it!=null) vm.backup(it,false)
    }
    val backupIn=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        if(it!=null) vm.backup(it,true)
    }
    fun choose() = picker.launch(arrayOf("*/*"))
    var tasks by remember { mutableStateOf(false) }
    var smartSleep by remember { mutableStateOf(false) }
    LaunchedEffect(openRoutine) {
        if(openRoutine) {smartSleep=true;routineOpened()}
    }
    var performance by remember { mutableStateOf(false) }
    var comparing by remember { mutableStateOf(false) }
    LaunchedEffect(ui.stage,ui.speedReport) {
        if(comparing && ui.stage==Stage.READY && ui.speedReport!=null) {
            comparing=false
            performance=true
        } else if(ui.stage==Stage.EMPTY) comparing=false
    }
    var sheet by rememberSaveable { mutableStateOf(false) }
    var startHub by rememberSaveable { mutableStateOf(false) }
    var code by rememberSaveable { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }
    var clockRequest by remember { mutableStateOf<ClockCommand?>(null) }
    var clockStatus by remember { mutableStateOf("") }
    var agent by rememberSaveable { mutableStateOf(false) }
    var agentWorking by remember { mutableStateOf(false) }
    var agentJob by remember { mutableStateOf<Job?>(null) }
    var agentReview by remember { mutableStateOf<TaskPlan?>(null) }
    var agentStatus by remember { mutableStateOf("") }
    val directClock=remember(draft,code) { if(code) null else clockCommand(draft) }
    var pending by remember { mutableStateOf<Destination?>(null) }
    val waiting = ui.stage==Stage.LOADING
    val writing = ui.stage==Stage.GENERATING
    val ready = ui.stage==Stage.READY
    val scroll=rememberLazyListState()
    val away by remember { derivedStateOf {
        scroll.firstVisibleItemIndex>0 || scroll.firstVisibleItemScrollOffset>scroll.layoutInfo.viewportSize.height/2
    } }
    LaunchedEffect(ui.chatId,ui.turns.size) { if (ui.turns.isNotEmpty()) scroll.scrollToItem(0) }
    // Reverse layout already anchors item zero. Do not reset an active scroll on each token.

    val drawer=rememberDrawerState(DrawerValue.Closed)
    val scope=rememberCoroutineScope()
    val focus=LocalFocusManager.current
    fun closeDrawer() { scope.launch { drawer.close() } }
    fun models(hub:Boolean=false) { focus.clearFocus(); startHub=hub;sheet=true }
    fun go(to:Destination) {
        if(waiting || writing) return
        pending=null
        focus.clearFocus()
        draft=nextDraft(ui.temporary,ui.turns.isNotEmpty(),draft,to)
        clockStatus=""
        agentStatus=""
        if(to.id!=null) vm.openChat(to.id) else vm.clear(to.temporary)
    }
    fun navigate(to:Destination) {
        if(waiting || writing) return
        if(drawer.isOpen) closeDrawer()
        if(to.id!=null && to.id==ui.chatId) return
        if(confirmLeaving(ui.temporary,ui.turns.isNotEmpty(),draft)) pending=to else go(to)
    }
    fun toggleTemporary() = navigate(Destination(temporary=!ui.temporary))
    BackHandler(ui.temporary && !waiting && !writing && !drawer.isOpen && !sheet && !performance && !tasks && !smartSleep && !settings && agentReview==null && clockRequest==null && pending==null) {
        navigate(Destination())
    }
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
                if(!waiting && !writing) {
                    NavigationDrawerItem(label={Text("Yeni sohbet")},selected=false,
                        onClick={navigate(Destination())},icon={Text("＋",fontSize=20.sp)})
                    NavigationDrawerItem(label={Text(if(ui.temporary) "Geçici sohbeti kapat" else "Geçici sohbet")},
                        selected=ui.temporary,onClick={toggleTemporary()},
                        icon={BubbleIcon(if(ui.temporary) Mint else Muted)})
                }
                if(!waiting && !writing) NavigationDrawerItem(label={Text("Görevler")},selected=false,onClick={
                    closeDrawer(); tasks=true
                })
                if(!waiting && !writing) NavigationDrawerItem(label={Text("Akıllı Uyku")},selected=false,onClick={
                    closeDrawer();smartSleep=true
                })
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
                    NavigationDrawerItem(label={Text("Model ayarları")},selected=false,onClick={
                        closeDrawer(); settings=true
                    },badge={Text(mode.title,color=Mint,fontSize=13.sp)})
                    FormatPicker(ui,vm::chooseTemplate)
                    NavigationDrawerItem(label={Text("Performans")},selected=false,onClick={
                        closeDrawer(); performance=true
                    },badge={Text(ui.performance.device,color=Mint,fontSize=13.sp)})
                }
                }
                if(!waiting && !writing) item {
                    NavigationDrawerItem(label={Text("Sohbet yedeği")},selected=false,onClick={
                        closeDrawer(); backupDialog=true
                    })
                }
                chatList(chats,ui.chatId,!writing && !waiting,open={ id ->
                    navigate(Destination(id=id))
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
        ChatHeader(ui.name,ui.stage,ui.temporary,ui.turns.isNotEmpty(),ui.performance.gpu,
            menu={focus.clearFocus();scope.launch { drawer.open() }},models={models()},
            toggle={toggleTemporary()},newChat={navigate(Destination())})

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
        if(active && waiting) {
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                LinearProgressIndicator(Modifier.weight(1f))
                ui.transfer?.let {
                    Text(it,Modifier.padding(start=8.dp),color=Muted,fontSize=12.sp)
                    TextButton(onClick={vm.stop()}) { Text("İptal") }
                }
            }
        }
        val move=animateFloatAsState(if(active) 1f else 0f,
            tween(if(active) 410 else 340,easing=Glide),label="Karşılama")
        Box(Modifier.weight(1f).fillMaxWidth().clipToBounds()) {
            if(active) LazyColumn(Modifier.fillMaxSize().padding(top=48.dp).graphicsLayer {
                    alpha=((move.value-0.26f)/0.74f).coerceIn(0f,1f)
                    translationY=(1f-move.value)*26.dp.toPx()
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
                        if(t.model.isNotBlank()) Row(verticalAlignment=Alignment.CenterVertically) {
                            Logo(21.dp)
                            Text(t.model,Modifier.padding(start=7.dp),color=Muted,fontSize=12.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                        }
                        if(t.thinking || t.notes.isNotBlank()) ThoughtSection(t)
                        if(!t.thinking && t.answer.isBlank() && writing && i==0) LinearProgressIndicator(Modifier.padding(top=10.dp).width(66.dp))
                        if(t.answer.isBlank() && (!writing || i!=0)) Text("Yanıt alınamadı",color=Muted)
                        for (block in remember(t.answer){blocks(t.answer)}) {
                            if(block.language==null) SelectionContainer {
                                Text(block.text,Modifier.padding(vertical=6.dp),fontSize=17.sp,lineHeight=26.sp)
                            } else CodeBlock(block)
                        }
                        if(ready || writing && i!=0) Row(verticalAlignment=Alignment.CenterVertically) {
                            if(t.answer.isNotBlank()) CopyAnswer(t.answer)
                            TextButton(enabled=ready,onClick={vm.revise(ui.turns.lastIndex-i)}) {
                                Text("Yeniden oluştur",color=Mint,fontSize=13.sp)
                            }
                        }
                    }
                }
            }
            Welcome(ui.stage,ui.name,ui.temporary,ui.progress,ui.transfer,code,move,
                {models(true)},{choose()},{if(agentWorking) agentJob?.cancel() else vm.stop()})
            androidx.compose.animation.AnimatedVisibility(visible=away && active,modifier=Modifier.align(Alignment.BottomCenter).padding(bottom=10.dp),
                enter=fadeIn()+scaleIn(initialScale=0.84f),exit=fadeOut()+scaleOut(targetScale=0.84f)) {
                FilledIconButton(onClick={scope.launch { scroll.animateScrollToItem(0) }},
                    colors=IconButtonDefaults.filledIconButtonColors(containerColor=Panel,contentColor=Mint),
                    modifier=Modifier.semantics { contentDescription="Son mesaja git" }) {
                    ArrowIcon(down=true)
                }
            }
        }
        if(ready || writing) Row(Modifier.fillMaxWidth().padding(start=5.dp),verticalAlignment=Alignment.CenterVertically) {
            ModePicker(mode,!writing) {vm.profile(ui.profile.copy(mode=it))}
            FilterChip(selected=agent && !code,enabled=ready && !code,onClick={agent=!agent;agentStatus=""},label={Text("Ajan")})
            Spacer(Modifier.width(5.dp))
            Spacer(Modifier.weight(1f))
            ui.stats?.let {
                TextButton(onClick={performance=true}) {
                    Text(String.format(Locale("tr","TR"),"%d ms  ·  %.1f token/sn",it.firstMs,it.rate),
                        color=Muted,fontSize=12.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                }
            }
        }
        ui.error?.let { Text(it,color=Color(0xFFFFC5AB),modifier=Modifier.padding(8.dp)) }
        if(agentWorking) Row(Modifier.fillMaxWidth().padding(horizontal=5.dp),verticalAlignment=Alignment.CenterVertically) {
            LinearProgressIndicator(Modifier.weight(1f))
            Text("Ajan inceliyor",Modifier.padding(start=8.dp),color=Muted,fontSize=12.sp)
        }
        if(agentStatus.isNotBlank()) Text(agentStatus,color=Mint,fontSize=13.sp,modifier=Modifier.padding(horizontal=5.dp,vertical=5.dp))
        if(clockStatus.isNotBlank()) Text(clockStatus, color=Mint, fontSize=13.sp,
            modifier=Modifier.padding(horizontal=5.dp,vertical=5.dp))
        val rim by animateColorAsState(when { ui.temporary -> Mint.copy(alpha=0.74f); code -> Mint.copy(alpha=.42f); else -> Color(0xFF393F40) },
            tween(220),label="Geçici sohbet çerçevesi")
        Row(Modifier.fillMaxWidth().padding(bottom=12.dp).background(Color(0xFF1D2122),RoundedCornerShape(29.dp))
            .border(1.dp,rim,RoundedCornerShape(29.dp)).animateContentSize(spring(1f,560f)).padding(5.dp),verticalAlignment=Alignment.CenterVertically) {
            val tint by animateColorAsState(if(code) Mint else Muted,tween(140),label="Kod rengi")
            IconToggleButton(checked=code,onCheckedChange={code=it},modifier=Modifier.semantics {contentDescription="Kod modu"}) {
                CodeGlyph(tint,code)
            }
            BasicTextField(value=draft,enabled=!agentWorking,onValueChange={ if(it.length<=16000) { draft=it; clockStatus="";agentStatus="" } },
                textStyle=LocalTextStyle.current.copy(color=Color.White,fontSize=16.sp),maxLines=5,
                cursorBrush=SolidColor(Mint),modifier=Modifier.weight(1f).padding(horizontal=5.dp),
                decorationBox={field -> Box {
                    if(draft.isEmpty()) Crossfade(when {
                        code -> "Kod yazdır"
                        agent && ready -> "Ajanla bir görev yap"
                        ui.temporary -> "Geçici mesaj yaz"
                        else -> "Mesaj yaz"
                    },animationSpec=tween(150),label="İpucu") { Text(it,color=Muted,maxLines=1) }
                    field()
                }})
            val press = remember { MutableInteractionSource() }
            val pressed by press.collectIsPressedAsState()
            val shrink = animateFloatAsState(if (pressed) 0.91f else 1f,
                spring(dampingRatio=0.78f, stiffness=700f), label="Basma")
            FilledIconButton(interactionSource=press,enabled=agentWorking || !waiting && (writing || !ready || draft.isNotBlank()),onClick={
                when {
                    agentWorking -> agentJob?.cancel()
                    writing -> vm.stop()
                    agent && ready && !code -> {
                        focus.clearFocus()
                        val request=draft.trim()
                        if(request.length>1000) agentStatus="Ajan için isteğini 1000 karakterden kısa yaz."
                        else if(request.isNotEmpty()) {
                            agentWorking=true
                            agentStatus=""
                            clockStatus=""
                            agentJob=scope.launch {
                                try {
                                    when(val decision=vm.proposeAgent(request)) {
                                        AgentDecision.Chat -> {
                                            agentStatus="Ajan bir işlem seçmedi. Sohbet yanıtı hazırlanıyor."
                                            if(draft.trim()==request) draft=""
                                            vm.send(request,false,mode)
                                        }
                                        AgentDecision.Unsupported -> agentStatus="Bu işlem henüz desteklenmiyor. Alarm, sayaç, takvim veya hatırlatma iste."
                                        is AgentDecision.Review -> agentReview=decision.plan
                                    }
                                } catch(e:CancellationException) {
                                    agentStatus="Ajan durduruldu."
                                    throw e
                                } catch(_:Exception) {
                                    agentStatus="Model geçerli bir görev taslağı çıkaramadı. İsteğini kısalt veya başka model dene."
                                } finally { agentWorking=false }
                            }
                        }
                    }
                    directClock!=null -> { focus.clearFocus(); clockRequest=directClock }
                    !ready -> models()
                    else -> { focus.clearFocus(); vm.send(draft,code,mode); draft="" }
                }
            },modifier=Modifier.size(48.dp).graphicsLayer { scaleX=shrink.value; scaleY=shrink.value }.semantics { contentDescription=if(writing || agentWorking) "Durdur" else if(ready || directClock!=null) "Gönder" else "Model seç" }) {
                AnimatedContent(writing || agentWorking,transitionSpec={
                    (fadeIn(tween(120))+scaleIn(initialScale=0.75f)) togetherWith fadeOut(tween(90))
                },label="Gönder") { stop ->
                    if(stop) Box(Modifier.size(15.dp).background(LocalContentColor.current,RoundedCornerShape(4.dp)))
                    else ArrowIcon()
                }
            }
        }
    }
    }
    if(tasks) TaskSheet(draft,ui.active!=null,vm::propose) { tasks=false }
    if(smartSleep) SmartSleepSheet(installed) {smartSleep=false}
    agentReview?.let { plan ->
        TaskSheet(draft,false,vm::propose,initialPlan=plan,completed={ tool ->
            draft=""
            agentStatus=when(tool) {
                Tool.EVENT -> "Takvim uygulaması açıldı. Kaydı orada tamamla."
                Tool.REMINDER -> "Hatırlatma bu telefonda planlandı."
                Tool.ALARM -> "Alarm isteği Saat uygulamasına gönderildi. Alarmı oradan kontrol et."
                Tool.TIMER -> "Sayaç isteği Saat uygulamasına gönderildi. Sayacı oradan kontrol et."
            }
        },close={agentReview=null})
    }
    clockRequest?.let { request ->
        ClockConfirm(request,close={clockRequest=null},sent={
            clockRequest=null
            draft=""
            clockStatus=if(request.tool==Tool.ALARM) "Alarm isteği Saat uygulamasına gönderildi. Alarmı oradan kontrol et."
                else "Sayaç isteği Saat uygulamasına gönderildi. Sayacı oradan kontrol et."
        })
    }
    if(backupDialog) AlertDialog(onDismissRequest={backupDialog=false},
        title={Text("Sohbet yedeği")},
        text={Text("Kayıtlı sohbetler şifresiz bir JSON dosyasına yazılır. Geçici sohbetler, düşünme metinleri ve modeller dahil edilmez. İçe aktarırken mevcut sohbetlerin üzerine yazılmaz.")},
        confirmButton={TextButton(enabled=chats.isNotEmpty(),onClick={
            backupDialog=false; backupOut.launch("Kivrim-sohbetler.json")
        }) { Text("Dışa aktar") }},
        dismissButton={TextButton(onClick={
            backupDialog=false; backupIn.launch(arrayOf("application/json","text/*","application/octet-stream"))
        }) { Text("İçe aktar") }})
    pending?.let { destination ->
        AlertDialog(onDismissRequest={pending=null},title={Text("Geçici sohbet kapatılsın mı?")},
            text={Text("Mesajlar kaydedilmeyecek. Bu konuşmayı geri getiremezsin.")},
            confirmButton={TextButton(onClick={go(destination)}) { Text("Sohbeti kapat") }},
            dismissButton={TextButton(onClick={pending=null}) { Text("Vazgeç") }})
    }
    editing?.let { index ->
        if(ready) ui.turns.getOrNull(index)?.let { turn ->
            EditQuestion(turn,ui.temporary,close={editing=null}) { text ->
                editing=null
                vm.revise(index,text)
            }
        }
    }
    if(settings && (ready || writing)) ProfileSheet(ui,close={settings=false}) {
        vm.profile(it)
        settings=false
    }
    if(performance) PerformanceSheet(ui,close={performance=false},compare={performance=false;comparing=true;vm.compareSpeed(it)}) {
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
                    trailingIcon={ if(value.tokens>0) Text("≤ ${value.tokens}",color=Muted,fontSize=12.sp) },
                    onClick={select(value);expanded=false})
            }
            Text("Seviye desteği modele bağlıdır.\nAyrıntılar model ayarlarında.",fontSize=12.sp,lineHeight=17.sp,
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
private fun Welcome(stage:Stage,name:String,temporary:Boolean,progress:Float?,transfer:String?,
                    code:Boolean,phase:State<Float>,models:()->Unit,local:()->Unit,cancel:()->Unit) {
    val busy=stage==Stage.LOADING
    val intro=remember { Animatable(0.91f) }
    LaunchedEffect(Unit) { intro.animateTo(1f,spring(0.86f,255f)) }
    Layout(modifier=Modifier.fillMaxSize(),content={
        Box(contentAlignment=Alignment.Center,modifier=Modifier.size(108.dp).graphicsLayer {
            scaleX=intro.value; scaleY=intro.value; rotationZ=(intro.value-1f)*40
        }) {
            AnimatedContent(temporary,transitionSpec={
                (fadeIn(tween(200))+scaleIn(tween(260,easing=Glide),initialScale=0.84f)) togetherWith
                    (fadeOut(tween(125))+scaleOut(tween(150),targetScale=0.88f))
            },label="Sohbet simgesi") { temp ->
                if(temp) BubbleIcon(Mint,Modifier.size(80.dp)) else Logo(108.dp)
            }
        }
        Crossfade(temporary,animationSpec=tween(185),label="Karşılama başlığı") { temp ->
            Text(if(temp) "Geçici sohbet" else "Kıvrım",fontFamily=KivrimTitle,fontWeight=FontWeight.Bold,
                fontSize=if(temp) 32.sp else 44.sp,lineHeight=49.sp,letterSpacing=(-1.4f).sp,
                textAlign=TextAlign.Center,maxLines=2,overflow=TextOverflow.Ellipsis)
        }
        Column(Modifier.verticalScroll(rememberScrollState()),horizontalAlignment=Alignment.CenterHorizontally) {
            Crossfade(when {
                busy -> name
                temporary -> "Bu sohbet geçmişe kaydedilmez."
                stage==Stage.EMPTY -> "İlk modelini seç, cihazında çalıştır."
                code -> "Nasıl bir kod yazalım?"
                else -> "Bugün nasıl yardımcı olayım?"
            },animationSpec=tween(180),label="Karşılama açıklaması") { hint ->
                Text(hint,color=Muted,fontSize=16.sp,lineHeight=22.sp,textAlign=TextAlign.Center)
            }
            if(busy) {
                Spacer(Modifier.height(16.dp))
                if(progress!=null) {
                    val smooth=animateFloatAsState(progress,tween(190),label="İndirme")
                    LinearProgressIndicator(progress={smooth.value},modifier=Modifier.fillMaxWidth(0.78f))
                } else LinearProgressIndicator(Modifier.fillMaxWidth(0.78f))
                transfer?.let {
                    Text(it,color=Muted,fontSize=14.sp,modifier=Modifier.padding(top=8.dp))
                    TextButton(onClick=cancel) {Text("İptal et")}
                }
            } else if(stage==Stage.EMPTY) {
                Spacer(Modifier.height(22.dp))
                ModelSources(models,local)
            }
        }
        RibbonField(Modifier.fillMaxWidth().height(164.dp),temporary)
    }) { items,c ->
        val w=c.maxWidth
        val h=c.maxHeight
        val loose=c.copy(minWidth=0,minHeight=0)
        val field=items[3].measure(loose)
        val edge=minOf(w,h/4,108.dp.roundToPx()).coerceAtLeast(0)
        val logo=items[0].measure(loose.copy(maxWidth=edge,maxHeight=edge))
        val title=items[1].measure(loose)
        val gap=6.dp.roundToPx()
        val body=items[2].measure(loose.copy(maxHeight=(h-logo.height-title.height-gap*2).coerceAtLeast(0)))
        val y=((h-logo.height-title.height-body.height-gap*2)/2).coerceAtLeast(0)
        val compact=36.dp.toPx()
        val compactLine=46.dp.toPx()
        val textScale=minOf(if(temporary) 17f/32f else 17f/44f,compactLine/title.height.coerceAtLeast(1))
        // Phase is only observed at placement. Neither font shaping nor measurement
        // needs to run on each frame. Keep the same three child sizes to the end.
        layout(w,h) {
            val p=phase.value.coerceIn(0f,1f)
            fun mix(a:Float,b:Float)=a+(b-a)*p
            if(p<.6f) field.placeRelativeWithLayer(0,y+(logo.height-field.height)/2) {
                alpha=1f-p/.6f
                scaleX=1f-p*.54f
                scaleY=1f-p*.8f
            }
            logo.placeRelativeWithLayer(0,0) {
                transformOrigin=TransformOrigin(0f,0f)
                translationX=mix((w-logo.width)/2f,0f)
                translationY=mix(y.toFloat(),(compactLine-compact)/2f)
                scaleX=mix(1f,compact/logo.width.coerceAtLeast(1)); scaleY=scaleX
            }
            title.placeRelativeWithLayer(0,0) {
                transformOrigin=TransformOrigin(0f,0f)
                translationX=mix((w-title.width)/2f,compact+gap)
                translationY=mix((y+logo.height+gap).toFloat(),(compactLine-title.height*textScale)/2f)
                scaleX=mix(1f,textScale); scaleY=scaleX
            }
            if(p<0.4f) body.placeRelativeWithLayer((w-body.width)/2,y+logo.height+gap*2+title.height) {
                alpha=1f-p*2.5f
                translationY=-p*18.dp.toPx()
            }
        }
    }
}

@Composable
private fun CopyAnswer(answer:String) {
    val clipboard=LocalClipboardManager.current
    var copied by remember(answer) { mutableStateOf(false) }
    LaunchedEffect(copied) { if(copied) { kotlinx.coroutines.delay(1300); copied=false } }
    TextButton(onClick={clipboard.setText(AnnotatedString(answer));copied=true}) {
        Text(if(copied) "Kopyalandı" else "Kopyala",color=Muted,fontSize=13.sp)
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
