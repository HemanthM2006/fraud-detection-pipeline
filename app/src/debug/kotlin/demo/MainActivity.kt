package demo

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import kotlinx.coroutines.delay
import com.scamcallguard.R

import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.*
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.activity.SystemBarStyle
import androidx.compose.ui.window.*
import androidx.compose.foundation.lazy.*


class MainActivity : ComponentActivity() {
    internal val demo by viewModels<Demo>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val theme by demo.theme.collectAsState()
            val night = if (theme == "System") isSystemInDarkTheme() else theme == "Dark"
            val alert = demo.page == Page.Alert
            val scale = LocalDensity.current.fontScale
            val scaleSetting = LocalView.current
            var animations by remember { mutableStateOf(true) }
            DisposableEffect(scaleSetting) {
                val observer = object : android.database.ContentObserver(android.os.Handler(mainLooper)) {
                    override fun onChange(selfChange: Boolean) {
                        animations = Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
                    }
                }
                observer.onChange(false)
                contentResolver.registerContentObserver(Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE),
                    false, observer)
                onDispose { contentResolver.unregisterContentObserver(observer) }
            }
            LaunchedEffect(night, alert) {
                val style = if (night || alert) SystemBarStyle.dark(0) else SystemBarStyle.light(0, 0)
                enableEdgeToEdge(style, style)
            }
            CompositionLocalProvider(dark provides night, large provides (scale >= 1.3f), motion provides animations) {
                GuardTheme(night) { demo.Root() }
            }
        }
    }
}

@Composable private fun Demo.Root() {
    val alert = page == Page.Alert
    val bg = if (alert) Color(0xffb3261e) else MaterialTheme.colorScheme.surface
    BackHandler(page != Page.Recents || dialog != "") {
        if (alert && dialog.isEmpty()) dialog = "Exit alert" else back()
    }
    LaunchedEffect(page) {
        if (page == Page.Splash) {
            // No startup timer. Replay the splash from the gallery at any time.
            withFrameNanos { }
            if (page == Page.Splash && !replaying) go(Page.Welcome, true)
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(bg).safeDrawingPadding().imePadding()) {
        val wide = maxWidth >= 720.dp
        val showTabs = page in tabs
        Row(Modifier.fillMaxSize()) {
            if (wide && showTabs) Navigation(true)
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.widthIn(max = 620.dp).fillMaxWidth()) { Header() }
                Box(Modifier.widthIn(max = 620.dp).weight(1f)) {
                    val animate = motion.current && !alert
                    AnimatedContent(page, transitionSpec = {
                        val dir = if (reversing) -1 else 1
                        if (!animate || targetState == Page.Alert) EnterTransition.None togetherWith ExitTransition.None
                        else (fadeIn(tween(ENTER)) + slideInHorizontally(tween(ENTER)) { dir * it / 6 }) togetherWith
                            (fadeOut(tween(EXIT)) + slideOutHorizontally(tween(EXIT)) { -dir * it / 6 })
                    }) { destination ->
                        key(destination) { Box(Modifier.testTag(destination.name)) { Body(destination) } }
                    }
                }
                if (alert && state == ViewState.Normal) {
                    Pill("End call", Modifier.widthIn(max = 620.dp).fillMaxWidth().padding(16.dp).heightIn(min = 72.dp),
                        "call_end", Color.White, Color(0xffb3261e), 24) { finish() }
                }
                if (!wide && showTabs) Navigation(false)
            }
        }
        var last by remember { mutableStateOf("") }
        LaunchedEffect(notice) {
            if (notice != "") { last = notice; delay(4600); notice = ""; undo = null }
        }
        AnimatedVisibility(notice.isNotEmpty(), Modifier.align(Alignment.BottomCenter),
            enter = fadeIn(tween(ENTER)) + slideInVertically(tween(ENTER)) { it },
            exit = fadeOut(tween(EXIT)) + slideOutVertically(tween(EXIT)) { it }) {
            Row(Modifier.padding(12.dp).widthIn(max = 580.dp).clip(round).background(primary).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Label(last, 14, MaterialTheme.colorScheme.onPrimary, mod = Modifier.weight(1f))
                val restore = undo
                if (restore != null) Pill("Undo", bg = secondary, fg = ink) { restore(); notice = "" }
                RoundIcon("close", "Dismiss message", primary, MaterialTheme.colorScheme.onPrimary) { notice = "" }
            }
        }
    }
    if (dialog.isNotEmpty()) Overlay()
}

@Composable private fun Demo.Header() {
    val alert = page == Page.Alert
    val night = dark.current
    val fg = if (alert) Color.White else ink
    val bg = if (alert) Color(0xff8c1d18) else high
    val onboard = page.ordinal in 1..7
    val showTitle = !onboard && page !in listOf(Page.Live, Page.Alert, Page.Splash, Page.Payment,
        Page.Incoming, Page.Outgoing, Page.Second, Page.Role)
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        if (page !in tabs && page !in listOf(Page.Splash, Page.Alert, Page.Welcome)) {
            RoundIcon("arrow_back", "Back", Color.Transparent) { back() }
        } else if (page == Page.Welcome) IconMark("shield")
        Column(Modifier.weight(1f)) {
            when {
                alert -> Split { IconMark("gpp_bad", fg, 20); Label("ALERT · 01:38", 16, fg, true) }
                onboard -> {
                    if (page == Page.Welcome && !large.current) Label("Scam Call Guard", 16, bold = true)
                    Label("Step ${page.ordinal} of 7" + if (page.ordinal >= 6) " · Optional" else "", 14, sub, true)
                }
                showTitle -> Label(page.title, if (page in tabs) 24 else 18, bold = true)
                page == Page.Live || page == Page.Outgoing -> Label("SIM $sim · ${if (sim == 1) "Jio 5G" else "Airtel"}", 14)
            }
        }
        if (page == Page.Live && !large.current)
            Label(if (hold) "On hold" else "%02d:%02d".format(elapsed / 60, elapsed % 60),
                16, sub, true, Modifier.padding(end = 6.dp), numeric = !hold)
        if (!alert && !large.current && page in tabs) RoundIcon(if (dark.current) "light_mode" else "dark_mode",
            "Switch theme", Color.Transparent) { theme.value = if (night) "Light" else "Dark" }
        Pill("Demo", icon = "grid_view", bg = bg, fg = fg, size = 14) { dialog = "Demo" }
    }
}

@Composable private fun Demo.Navigation(rail: Boolean) {
    val items = @Composable { dest: Page ->
        val active = page == dest
        val icon = listOf("dialpad", "history", "contacts", "settings")[tabs.indexOf(dest)]
        Column(Modifier.widthIn(min = 64.dp).clip(round).tap { go(dest, true) }.padding(vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.width(64.dp).height(32.dp).background(if (active) secondary else Color.Transparent,
                CircleShape), contentAlignment = Alignment.Center) { IconMark(icon, if (active) primary else sub, 22) }
            Label(dest.title, 12, if (active) primary else sub, true)
        }
    }
    val bg = MaterialTheme.colorScheme.surfaceContainer
    if (rail) Column(Modifier.fillMaxHeight().background(bg).verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) { tabs.forEach { items(it) } }
    else Row(Modifier.fillMaxWidth().background(bg).then(if (large.current)
        Modifier.horizontalScroll(rememberScrollState()) else Modifier),
        horizontalArrangement = Arrangement.SpaceEvenly) { tabs.forEach { items(it) } }
}

@Composable private fun Demo.Body(dest: Page) {
    if (state != ViewState.Normal && dest == page) {
        PreviewState()
        return
    }
    when (dest) {
        Page.Splash, Page.Welcome, Page.Role, Page.Permissions, Page.Battery,
        Page.Voice, Page.Pair, Page.Family -> Setup(dest)
        Page.Contacts, Page.Picker -> People(dest == Page.Picker)
        Page.Keypad -> Dialer()
        Page.Recents -> Dashboard()
        Page.Summary -> Summary()
        Page.Incoming, Page.Outgoing, Page.Live, Page.Second, Page.Status, Page.Payment,
        Page.Notifications, Page.Alert -> CallPage(dest)
        else -> Preferences(dest)
    }
}

@Composable private fun Demo.PreviewState() {
    PageBody {
        Spacer(Modifier.weight(1f))
        when (state) {
            ViewState.Loading -> { CircularProgressIndicator(); Label("Loading ${page.title.lowercase()}…") }
            ViewState.Empty -> {
                IconMark("history", size = 52)
                Label(when (page) {
                    Page.Recents -> "No recent calls yet"
                    Page.Contacts, Page.Picker -> "No matching contacts"
                    Page.Trusted -> "No trusted numbers yet"
                    else -> "Nothing to show yet"
                }, 20, bold = true)
            }
            ViewState.Error -> Banner(Risk.Alert, "Demo · ${page.title}", when (page) {
                Page.Voice, Page.Audio -> "Silent audio. No usable signal was detected."
                Page.Pair -> "Pairing code expired. Request a new code."
                Page.Speech -> "Offline Hindi recognition is unavailable."
                Page.Judge -> "Judge unavailable. Rules remain active."
                Page.Live, Page.Status -> "Capture failed. No working method is available."
                Page.Evaluation -> "Export failed. Choose another destination."
                else -> "Could not load this example. Retry to return to the preview."
            })
            ViewState.Denied -> Banner(Risk.Review, "Demo · Permission denied", when (page) {
                Page.Contacts, Page.Picker, Page.Family -> "Contacts are unavailable. Caller eligibility cannot be checked."
                Page.Recents -> "Call log access is off. Recent calls are unavailable."
                Page.Voice, Page.Live, Page.Audio -> "Microphone access is off. Listening cannot start."
                Page.Notifications -> "Notifications are disabled."
                Page.Apps, Page.Payment -> "Usage access is off. Payment apps cannot be detected."
                else -> "Access is off. No device permission has been requested."
            })
            ViewState.Success -> Reveal(scale = true) { Banner(Risk.Protected, "Demo · Success", "Example only. No device change.") }
            else -> Unit
        }
        Action(if (state == ViewState.Error) "Retry" else "Back to example") { state = ViewState.Normal }
        Spacer(Modifier.weight(1f))
    }
}

@Composable private fun Demo.Overlay() {
    val sheet = dialog in listOf("Demo", "Keypad")
    Dialog(onDismissRequest = { dialog = "" }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .32f))
            .safeDrawingPadding().imePadding(), contentAlignment = if (sheet) Alignment.BottomCenter else Alignment.Center) {
            val height = maxHeight
            var visible by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) { visible = true }
            AnimatedVisibility(visible, enter = fadeIn(tween(ENTER)) + slideInVertically(tween(ENTER)) { it / 3 }) {
                Column(Modifier.widthIn(max = 580.dp).fillMaxWidth().heightIn(max = height * .94f)
                    .padding(if (sheet) 0.dp else 16.dp).clip(round).background(MaterialTheme.colorScheme.surface)
                    .padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Split {
                        Label(if (dialog == "Demo") "Demo screens" else dialog, 21, bold = true, mod = Modifier.weight(1f))
                        RoundIcon("close", "Close") { dialog = "" }
                    }
                    if (dialog == "Demo") Gallery()
                    else Column(Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)) { DialogBody() }
                }
            }
        }
    }
}

@Composable private fun Demo.Gallery() {
    var search by remember { mutableStateOf("") }
    Field(search, "Find a screen or enter its ID") { search = it }
    val pages = Page.entries.filter { it.title.contains(search, true) || it.ordinal.toString().padStart(2,'0') == search }
    LazyColumn(Modifier.testTag("gallery")) {
        if (search.isBlank()) item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Label("All actions are simulated. Alerts vibrate once. No calls, messages or uploads.", 14, sub)
                Label("Theme", bold = true)
                Choices(listOf("System", "Light", "Dark"), theme.collectAsState().value) { theme.value = it }
                Label("Preview state", bold = true)
                Choices(ViewState.entries.map { it.label }, state.label) { value ->
                    state = ViewState.entries.first { it.label == value }
                    dialog = ""
                }
            }
        }
        if (pages.isEmpty()) item { Label("No matching screens") }
        items(pages) { dest ->
            Line("${dest.ordinal.toString().padStart(2,'0')}   ${dest.title}", tail = "chevron_right") {
                replaying = dest == Page.Splash
                preview(dest)
            }
        }
    }
}
