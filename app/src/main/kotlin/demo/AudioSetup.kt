package demo

import android.Manifest.permission.*
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.datastore.preferences.core.*
import com.scamcallguard.BuildConfig
import kit.*
import kotlinx.coroutines.*
import phone.*

@Composable fun ColumnScope.AudioSetup(page: Page, prefs: Preferences, revision: Int,
        ask: (String) -> Unit, open: (Intent) -> Unit, go: (Page) -> Unit,
        update: ((MutablePreferences) -> Unit) -> Unit) {
    val app = LocalContext.current.applicationContext as GuardApp
    val bridge = app.bridge
    val status by bridge.status.collectAsState()
    val running by app.controller.running.collectAsState()
    val progress by app.controller.status.collectAsState()
    val lines by Session.lines.collectAsState()
    var warning by remember { mutableStateOf(false) }
    var changing by remember { mutableStateOf(false) }
    val requirements = buildMap {
        put(RECORD_AUDIO,"Microphone for the audio test")
        put(READ_CONTACTS,"Contacts to exclude saved numbers")
        if (Build.VERSION.SDK_INT >= 33) put(POST_NOTIFICATIONS,"Call audio and pairing notifications")
        if (page == Page.Pair && Build.VERSION.SDK_INT >= 37)
            put("android.permission.ACCESS_LOCAL_NETWORK","Find this phone’s wireless debugging port")
    }
    val missing = remember(revision,page) { requirements.filterNot { app.allowed(it.key) } }
    fun changeMode(always: Boolean) {
        changing = true
        app.scope.launch {
            try { withContext(Dispatchers.IO) { bridge.mode(always) } }
            catch (e: Exception) {
                android.util.Log.w("Guard","Debugging mode change failed")
                bridge.status.value = e.message ?: "Could not change debugging mode"
            } finally { changing = false }
        }
    }
    if (warning) AlertDialog(onDismissRequest={warning=false},
        title={Label("Keep debugging on?",20,bold=true)},
        text={Label("Developer options and wireless debugging will remain enabled. Banking and UPI apps may refuse to open. Use only on trusted Wi-Fi.")},
        confirmButton={TextButton({warning=false; changeMode(true)}) { Label("Always arm") }},
        dismissButton={TextButton({warning=false}) { Label("Cancel") }})
    if (page == Page.Pair) {
        Heading("Clean capture","Optional · Separate caller and receiver channels")
        Panel(pad=16) {
            Label("1. Connect to trusted Wi-Fi. In Android settings, enable Developer options and Wireless debugging.")
            Label("2. Tap Pair below. Open Wireless debugging → Pair device with pairing code. Keep the code visible.")
            Label("3. Pull down notifications and enter the code in the pairing reply. Return here to check the result.")
            Label("Pairing authorizes a local shell, grants secure settings and usage access, and switches debugging off after setup. The private key stays on this phone.",14,sub)
        }
        missing.forEach { (permission,reason) -> Action(reason,true) { ask(permission) } }
        if (status.isNotEmpty()) Badge(status)
        if (changing || status.startsWith("Pairing with") || status.startsWith("Verifying")) CircularProgressIndicator()
        if (missing.isEmpty() && !bridge.armed) Action("Pair this phone") {
            runCatching {
                check(lines.isEmpty()) { "Finish the call before pairing" }
                check(bridge.connectedToWifi()) { "Clean capture needs Wi-Fi" }
                app.showPairing(PairReply::class.java,"Pair Scam Call Guard")
                bridge.status.value = "Waiting for notification reply"
                open(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
            }.onFailure { bridge.status.value = it.message ?: "Unable to open pairing" }
        }
        if (bridge.paired && !changing) {
            Panel {
                Line("UPI-safe","Turns debugging off after capture. Pairing survival needs a phone test.",
                    checked=!bridge.armed) { changeMode(false) }
                Line("Always armed","Leaves debugging on. May block banking apps.",checked=bridge.armed) {
                    if (bridge.armed) changeMode(false) else warning=true
                }
            }
        }
        Action("Back to voice self-test",true) { go(Page.Voice) }
        Action("Continue") { go(if (prefs[Keys.setup] == true) Page.Settings else Page.Family) }
        return
    }
    Heading("Voice self-test","Full mode only · No scam detection")
    Label("Use an unsaved, untrusted test number with everyone’s consent. During the call tap Test audio. Both people should speak for the first three seconds. A signal pass cannot confirm intelligible speech.",center=true)
    missing.forEach { (permission,reason) -> Action(reason,true) { ask(permission) } }
    Panel {
        Line("Your voice and speaker mode",if (VoiceService.current == null)
            "Enable Scam Call Guard under Accessibility. If restricted, check App info → More → Allow restricted settings."
            else "Accessibility connected","mic","chevron_right") { open(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        Line("Clean capture",if (bridge.paired) "Paired · " + if (bridge.armed) "Always armed" else "UPI-safe"
            else "Set up wireless pairing","settings","chevron_right") { go(Page.Pair) }
    }
    SectionTitle("Signal results on this phone")
    Panel {
        prefs[AudioKeys.mixedResult]?.let { Line("Mixed call audio · Manual only",it,compact=true) }
        EngineId.entries.forEach { engine ->
            Line(engine.label,prefs[AudioKeys.result(engine)] ?: "Not tested",compact=true)
            if (prefs[AudioKeys.result(engine)] == AudioKeys.PASS) {
                val key = AudioKeys.confirmed(engine)
                Line("Use " + engine.label + " automatically", when (engine) {
                    EngineId.OWN_VOICE -> "Only your microphone. Leave off if you need the caller too."
                    EngineId.SPEAKER -> "Confirm both voices are clear. Also allow speaker fallback below."
                    EngineId.CLEAN -> "Confirm both tracks are clear."
                },checked=prefs[key] == true) { update { it[key] = it[key] != true } }
            }
        }
    }
    if (running) Label(progress)
    prefs[AudioKeys.last]?.let { Label(it,color=MaterialTheme.colorScheme.error) }
    if (status.isNotBlank()) Label(status,14,sub)
    if (lines.isEmpty()) Action("Open keypad for test",true,"dialpad") { go(Page.Keypad) }
    val enabled = prefs[AudioKeys.enabled] == true
    Panel {
        Line("Boost quiet audio","Up to 4× for microphone and speaker recordings. May amplify room noise. Call volume stays the same.",
            checked=prefs[AudioKeys.boost] == true) { update { it[AudioKeys.boost] = it[AudioKeys.boost] != true } }
        Line("Balance speaker audio","Lift quieter passages in speaker recordings. Can also raise room noise. Does not change call volume.",
            checked=prefs[AudioKeys.balance] == true) { update { it[AudioKeys.balance] = it[AudioKeys.balance] != true } }
        Line("Automatic audio capture","Uses confirmed methods on eligible calls. Speech enables local rules.",
            checked=enabled) {
            update { it[AudioKeys.enabled] = !enabled }
            if (enabled) lines.firstOrNull { it.active }?.let { app.controller.pause(it.id) }
        }
        Line("Both voices only","Skip Your voice on automatic calls. If Clean capture is unavailable, use confirmed Speaker mode with permission or stop.",
            checked=prefs[AudioKeys.both] == true) { update { it[AudioKeys.both] = it[AudioKeys.both] != true } }
        Line("Allow speaker fallback","May play the other person aloud. Only after a passing speaker test.",
            checked=prefs[AudioKeys.speaker] == true) { update { it[AudioKeys.speaker] = it[AudioKeys.speaker] != true } }
        if (BuildConfig.DEBUG) Line("Save debug WAV files","Stores each channel privately for new sessions. Obtain consent first.",
            checked=prefs[AudioKeys.wav] == true) { update { it[AudioKeys.wav] = it[AudioKeys.wav] != true } }
    }
    Action("Continue") { go(if (prefs[Keys.setup] == true) Page.Settings else Page.Pair) }
    if (prefs[Keys.setup] != true) Action("Skip audio setup",true) { go(Page.Family) }
}

@Composable fun AudioPanel(id: String) {
    val app = LocalContext.current.applicationContext as GuardApp
    val controller = app.controller
    val status by controller.status.collectAsState()
    val running by controller.running.collectAsState()
    var choose by remember { mutableStateOf(false) }
    Badge(status,Risk.Paused)
    if (running) {
        Action("Pause protection",true,"pause") { controller.pause(id) }
        SpeechPreview()
    } else if (!controller.isPaused(id)) {
        Action("Test audio",true,"mic") { choose = true }
    }
    if (choose) AlertDialog(onDismissRequest={choose=false},
        title={Label("Test audio",20,bold=true)},
        text={
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Label("Get consent first. Both people should speak now. Speaker mode plays the call aloud. Three-second tests skip detection.")
                if (BuildConfig.DEBUG) Label("If debug WAV saving is on, audio is stored privately.",14,sub)
                EngineId.entries.forEach { engine ->
                    Line(engine.label,"Test 3 seconds") {
                        choose = false
                        controller.start(Request(id,test=engine))
                    }
                }
                Line("Use speaker for this call","Turn on speaker and capture mixed audio") {
                    choose = false
                    controller.start(Request(id,speaker=true))
                }
                Line("Mixed call audio","For this call only. Uses the paired helper and Wi-Fi. Both voices on one track if supported. May enable debugging.") {
                    choose = false
                    controller.start(Request(id,mixedHelper=true))
                }
            }
        },confirmButton={TextButton({choose=false}) { Label("Cancel") }})
}
