package demo

import android.content.Intent
import android.os.Bundle
import android.telecom.*
import androidx.activity.ComponentActivity
import androidx.activity.compose.*
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.*
import androidx.compose.ui.unit.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import phone.*

@Composable fun PhoneTheme(theme: String, guarded: Boolean = false, content: @Composable () -> Unit) {
    val night = if (theme == "System") isSystemInDarkTheme() else theme == "Dark"
    CompositionLocalProvider(dark provides night, large provides (LocalDensity.current.fontScale >= 1.3f),
        motion provides android.animation.ValueAnimator.areAnimatorsEnabled()) {
        GuardTheme(night) {
            Surface(Modifier.fillMaxSize(),color=if (guarded) Color.Black else MaterialTheme.colorScheme.surface) {
                Box(Modifier.safeDrawingPadding().imePadding(),contentAlignment = Alignment.Center) { content() }
            }
        }
    }
}

class CallActivity : ComponentActivity() {
    private fun handle(i: Intent) {
        if (i.action == "answer") Session.command(i.identifier ?: return,"answer")
    }
    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); handle(intent) }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) handle(intent)
        setContent {
            val lines by Session.lines.collectAsState()
            val line = lines.foreground()
            val prefs by settings.data.catch { emit(androidx.datastore.preferences.core.emptyPreferences()) }.collectAsState(null)
            if (line == null) LaunchedEffect(Unit) { finishAndRemoveTask() }
            else key(line.id,line.ringing) {
                val controller = (application as GuardApp).controller
                val speakerId by controller.speakerSession.collectAsState()
                val audio by Session.audio.collectAsState()
                val others = lines.filter { it.id != line.id && !it.finished }
                val speakerActive = speakerId == line.id && line.active && others.isEmpty() &&
                    audio?.route == CallAudioState.ROUTE_SPEAKER && line.identity?.decision?.eligible == true
                var dim by remember(speakerActive) { mutableStateOf(false) }
                PhoneTheme(prefs?.get(Keys.theme) ?: "System",dim) {
                Box(Modifier.widthIn(max = 620.dp)) {
                    if (dim) {
                        val seconds by controller.capturedSeconds.collectAsState()
                        val status by controller.status.collectAsState()
                        val view = LocalView.current
                        DisposableEffect(view) {
                            val prior = window.attributes.screenBrightness
                            val priorKeep = view.keepScreenOn
                            view.keepScreenOn = true
                            window.attributes = window.attributes.apply { screenBrightness = 0.01f }
                            onDispose {
                                view.keepScreenOn = priorKeep
                                window.attributes = window.attributes.apply { screenBrightness = prior }
                            }
                        }
                        GuardScreen(seconds,status) { dim = false }
                    } else CallView(line,others,speakerActive) { dim = true }
                }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable fun GuardScreen(seconds: Long, status: String, unlock: () -> Unit) {
    BackHandler { unlock() }
    var hint by remember { mutableStateOf(false) }
    val muted = Color(0xffa3afc1)
    Column(Modifier.fillMaxSize().background(Color.Black).verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
        Label("Speaker audio captured",16,muted,center=true)
        Label("%02d:%02d".format(seconds / 60,seconds % 60),36,Color.White,numeric=true)
        Label(status,14,muted,center=true)
        SpeechPreview(guarded=true)
        Spacer(Modifier.height(40.dp))
        Box(Modifier.clip(round).background(Color(0xff19222f))
            .combinedClickable(onLongClickLabel="Show call controls",onLongClick=unlock,onClick={ hint = true })
            .padding(horizontal=22.dp,vertical=18.dp)) {
            Label("Hold for call controls",17,Color.White,true,center=true)
        }
        Label(if (hint) "Keep holding the button or use Back" else "Touch guard on · Back also unlocks",
            14,muted,center=true,mod=Modifier.padding(top=16.dp))
    }
}

@Composable private fun CallView(line: LineState, others: List<LineState>, speakerActive: Boolean, dim: () -> Unit) {
    val context = LocalContext.current
    val audio by Session.audio.collectAsState()
    val error by Session.error.collectAsState()
    val keypad by GuardCalls.dialpad.collectAsState()
    val wait by GuardCalls.waitForDigits.collectAsState()
    val red = if (dark.current) Color(0xfff2b8b5) else Color(0xffb3261e)
    val onRed = if (dark.current) Color(0xff601410) else Color.White
    val green = if (dark.current) Color(0xff6dd58c) else Color(0xff146c2e)
    val onGreen = if (dark.current) Color(0xff003915) else Color.White
    fun act(action: String) = Session.command(line.id,action)
    var elapsed by remember { mutableLongStateOf(0L) }
    LaunchedEffect(line.connected) {
        while (line.connected > 0L) {
            elapsed = ((System.currentTimeMillis() - line.connected)/1000).coerceAtLeast(0)
            delay(1000)
        }
    }
    val current = others.firstOrNull { it.active }
    val title = when {
        line.ringing && others.isNotEmpty() -> "Second incoming call"
        line.ringing -> "Incoming call"
        line.held -> "On hold"
        line.active -> "%02d:%02d".format(elapsed/60,elapsed%60)
        line.state == Call.STATE_SELECT_PHONE_ACCOUNT -> "Choose SIM"
        line.state == Call.STATE_DISCONNECTING -> "Ending call"
        else -> "Connecting…"
    }
    BackHandler(keypad && !line.ringing) { GuardCalls.dialpad.value = false }
    val body: @Composable ColumnScope.() -> Unit = {
        if (line.ringing) others.forEach {
            Panel { Line(it.title, (if (it.held) "On hold" else "Current call") + " · " + it.sim,"call") }
        }
        if (line.ringing) Spacer(Modifier.weight(.6f))
        Split {
            Label(line.sim,14,sub,mod = Modifier.weight(1f))
            Label(title,16,sub,true)
        }
        if (!line.ringing) Spacer(Modifier.weight(1f))
        if (!keypad || !line.active) {
            if (!speakerActive) Ring(if (line.ringing) "person" else if (line.active) "shield" else "call_made",
                Color(0xff1e2a5e),Color(0xffdde1ff),false)
            Label(line.title,28,bold = true,center = true)
            if (line.identity?.name != null) PhoneLabel(line.number,16,sub)
            Label(line.identity?.decision?.label ?: "Checking caller…",color = sub,center = true)
            if (line.active && line.identity?.decision?.eligible == true && others.isEmpty()) AudioPanel(line.id)
            else Badge("Not protected · No listening or analysis",Risk.Paused)
            if (speakerActive) {
                Line("Dim screen & guard touches",icon="lock",compact=true,click=dim)
            }
        }
        if (error.isNotEmpty()) Label(error,color = MaterialTheme.colorScheme.error)
        if (!keypad || !line.active) Spacer(Modifier.weight(1f))
        if (line.ringing) {
            if (current != null) {
                // During call waiting Telecom may revoke manual HOLD while still supporting automatic hold.
                if (others.none { it.held } && (current.canHold || current.supportsHold)) Pill("Answer and hold current call",Modifier.fillMaxWidth(),"phone_paused",green,onGreen) {
                    act("answer") // Telecom coordinates hold and answer.
                }
                Action("End current & answer",true,"swap_calls") {
                    Session.command(current.id,"end")
                    act("answer")
                }
                Pill("Decline incoming",Modifier.fillMaxWidth(),"call_end",red,onRed) { act("decline") }
            } else Split {
                Pill("Decline",Modifier.weight(1f).heightIn(min=64.dp),"call_end",red,onRed) { act("decline") }
                Pill("Answer",Modifier.weight(1f).heightIn(min=64.dp),"call",green,onGreen) { act("answer") }
            }
        } else {
            line.choices.forEachIndexed { i, account ->
                Action("SIM " + (i+1) + " · " + context.simName(account)) { Session.command(line.id,"sim",account) }
            }
            if (wait == line.id) {
                Action("Send remaining digits") { act("send") }
                Action("Skip digits",true) { act("skip") }
            }
            others.forEach { other ->
                if (other.held) Line("Swap calls","On hold · " + other.title,"swap_calls","chevron_right") {
                    Session.command(other.id,"hold")
                }
                Action("End call · " + other.title,true,"call_end") { Session.command(other.id,"end") }
            }
            if (keypad && line.active) NumberGrid { act(it) }
        }
    }
    val controls: @Composable ColumnScope.() -> Unit = {
            if (line.active || line.held) {
                val mute = audio?.isMuted == true
                val speaker = audio?.route == CallAudioState.ROUTE_SPEAKER
                val controls = listOf("Mute","Keypad","Speaker","Hold")
                controls.chunked(if (large.current) 2 else 4).forEach { group ->
                    Split {
                        group.forEach { name ->
                            val active = when(name) { "Mute" -> mute; "Speaker" -> speaker; "Hold" -> line.held; else -> keypad }
                            val icon = when(name) { "Mute" -> "mic_off"; "Speaker" -> "volume_up"; "Hold" -> "pause"; else -> "dialpad" }
                            Column(Modifier.weight(1f).clip(round).background(if (active) secondary else low).tap {
                                if (name != "Keypad") act(name.lowercase())
                                else if (line.active) GuardCalls.dialpad.value = !keypad
                                else Session.error.value = "Resume the call to send digits."
                            }.padding(vertical=12.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                                IconMark(icon,ink)
                                Label(if (!active) name else when(name) {
                                    "Mute" -> "Unmute"; "Hold" -> "Resume"; "Speaker" -> "Speaker on"; else -> "Close"
                                },12,bold = true,center = true)
                            }
                        }
                    }
                }
            }
            RoundIcon("call_end","End call",red,onRed,64) { act("end") }
    }
    if (line.active || line.held) ActiveCallLayout(body,controls)
    else PageBody {
        body()
        if (!line.ringing) controls()
    }
}

@Composable internal fun ActiveCallLayout(
    body: @Composable ColumnScope.() -> Unit,
    controls: @Composable ColumnScope.() -> Unit
) {
    Column(Modifier.fillMaxSize(),horizontalAlignment=Alignment.CenterHorizontally) {
        Box(Modifier.weight(1f)) { PageBody(body) }
        Column(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=8.dp),
            verticalArrangement=Arrangement.spacedBy(12.dp),
            horizontalAlignment=Alignment.CenterHorizontally,content=controls)
    }
}
