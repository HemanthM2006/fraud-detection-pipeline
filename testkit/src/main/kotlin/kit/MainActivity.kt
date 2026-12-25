package kit

import android.Manifest.permission.*
import android.content.Intent
import android.media.MediaPlayer
import android.os.*
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.*
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import java.io.File

class MainActivity : ComponentActivity() {
    private val kit get() = application as Kit
    private var player: MediaPlayer? = null
    override fun onResume() { super.onResume(); kit.refresh() }
    override fun onStop() { stopPlayback(); super.onStop() }
    private fun stopPlayback() { player?.release(); player = null }
    private fun play(file: File) {
        stopPlayback()
        player = MediaPlayer().apply {
            setOnCompletionListener { stopPlayback() }
            setOnErrorListener { _, what, extra ->
                kit.log("Playback error $what/$extra")
                stopPlayback()
                true
            }
            setDataSource(file.path)
            prepare()
            start()
        }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val palette = if (isSystemInDarkTheme()) darkColorScheme(
                primary = Color(0xffb9c3ff), surface = Color(0xff131317), surfaceContainer = Color(0xff1f1f23)
            ) else lightColorScheme(primary = Color(0xff1e2a5e), surface = Color(0xfffaf8ff))
            MaterialTheme(colorScheme = palette) {
                Surface(Modifier.fillMaxSize()) { Dashboard() }
            }
        }
    }

    @Composable private fun Dashboard() {
        val events by kit.events.collectAsState()
        val busy by kit.busy.collectAsState()
        val files by kit.files.collectAsState()
        val transcript by kit.transcript.collectAsState()
        var selected by remember { mutableStateOf<File?>(null) }
        val wav = selected?.takeIf { it in files } ?: files.firstOrNull()
        var confirm by remember { mutableStateOf("") }
        var status by remember { mutableStateOf(kit.state()) }
        var note by remember { mutableStateOf("") }
        val permissions = rememberLauncherForActivityResult(RequestMultiplePermissions()) { values ->
            values.forEach { (name, ok) -> kit.log("$name ${if (ok) "granted" else "denied"}") }
        }
        val export = rememberLauncherForActivityResult(CreateDocument("application/json")) { uri ->
            if (uri != null) kit.runTest("Export") {
                checkNotNull(contentResolver.openOutputStream(uri)).bufferedWriter().use { it.write(report()) }
                log("JSON saved")
            }
        }
        LaunchedEffect(Unit) { while (true) { status = kit.state(); delay(1000) } }
        LaunchedEffect(busy) { if (busy.isNotEmpty()) stopPlayback() }
        fun request(list: List<String>) {
            val missing = list.filter { checkSelfPermission(it) != 0 }
            if (missing.isEmpty()) kit.log("Requested permissions already granted")
            else permissions.launch(missing.toTypedArray())
        }
        Column(Modifier.safeDrawingPadding()) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("SCAM CALL GUARD   /   DEBUG", color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge)
                Text("Phone test kit", style = MaterialTheme.typography.headlineLarge)
                Text("Research prototype · Use only with a consenting unsaved teammate. Audio is saved locally. A signal pass only checks silence. Play every track to verify audible voices.")
                Panel("Before the call", "Microphone captures test audio. Phone access checks whether a call is in progress.") {
                    Action("Allow microphone and phone") { request(listOf(RECORD_AUDIO, READ_PHONE_STATE)) }
                }
                Panel("A   Clean capture", "Pair only with this phone on trusted Wi-Fi. The kit uses local shell access to grant secure settings and test both voice tracks.") {
                    Action("Allow pairing permissions") {
                        request(buildList {
                            if (Build.VERSION.SDK_INT >= 33) add(POST_NOTIFICATIONS)
                            if (Build.VERSION.SDK_INT >= 37) add(ACCESS_LOCAL_NETWORK)
                        })
                    }
                    Action("Pair via notification") { kit.pairNotification() }
                    Action("Test A · 30 s") { confirm = "A" }
                    Action("Screen-off test · 60 s") { confirm = "A60" }
                    Action("Test reconnection") { confirm = "Reconnect" }
                }
                Panel("B + C   Microphone", "Enable Guard Test Kit in Accessibility. Change audio routing in your phone app before each recording.") {
                    Action("Open Accessibility") { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                    Action("Test B · Earpiece · 30 s") { confirm = "B" }
                    Action("Test C · Speaker · 30 s") { confirm = "C" }
                }
                Panel("D   Offline speech", "End the call first. Turn off networking, stay quiet and compare the result with playback. Android 13+ required for system WAV input.") {
                    if (wav == null) Text("No WAV files yet.")
                    files.forEach { file ->
                        TextButton(onClick = { selected = file }, enabled = busy.isEmpty()) {
                            Text((if (file == wav) "●  " else "○  ") + file.name)
                        }
                    }
                    Action("Refresh recordings") { kit.refresh() }
                    if (wav != null) {
                        Action("Play selected WAV") { play(wav) }
                        Action("Stop playback") { stopPlayback() }
                        Action("Test D · Both engines") {
                            stopPlayback()
                            kit.runTest("D") { speech(wav) }
                        }
                        val other = files.firstOrNull { it != wav }
                        if (other != null) {
                            Text("Second file for concurrent system test · ${other.name}")
                            Action("Test two system sessions") {
                                stopPlayback()
                                kit.runTest("D dual") { speech(wav, other) }
                            }
                        }
                    }
                    if (transcript.isNotBlank()) Text(transcript)
                }
                Panel("E   Payment app checks", "$status\n1 = on, 0 = off, −1 = unknown. Open home screens only. Never pay.") {
                    if (!kit.canWrite()) Text(kit.grantCommand)
                    Action("Developer options on") { confirm = "Enable" }
                    Action("Developer options off") { confirm = "Disable" }
                    OutlinedTextField(note, { note = it }, label = { Text("App and observation") })
                    Action("Record Test E state") {
                        kit.log("E · $status · $note")
                        note = ""
                    }
                }
                Panel("Results", "JSON includes device details, logs and notes. No WAVs or recognized text. Choose a private destination.") {
                    Action("Save JSON") { export.launch("guard-results.json") }
                    Action("Share results") {
                        val share = Intent(Intent.ACTION_SEND).setType("text/plain")
                            .putExtra(Intent.EXTRA_TEXT, kit.report())
                        startActivity(Intent.createChooser(share, "Share JSON results"))
                    }
                    Action("Delete WAVs and results") { confirm = "Delete" }
                    Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                        events.asReversed().forEach { Text(it, style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(vertical = 4.dp)) }
                    }
                }
            }
            if (busy.isNotEmpty()) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
                Text("Running · $busy")
                if (busy in listOf("A", "A60", "B", "C")) {
                    Button({ kit.stopRequested = true }) { Text("Stop recording") }
                }
            }
            events.lastOrNull()?.let { Text(it.substringAfter("  "), maxLines = 3, color = MaterialTheme.colorScheme.primary) }
        }
        if (confirm.isNotEmpty()) {
            val key = confirm
            val message = when (key) {
                "Reconnect" -> "Turn Developer options and wireless debugging off for five seconds, then on again? USB debugging may disconnect."
                "Enable", "Disable" -> "$key Developer options for this device? Debugging connections and banking apps may be affected."
                "Delete" -> "Delete every WAV in the kit folder, local results and displayed text? Exported copies remain."
                else -> "Confirm a single answered, non-emergency call with an unsaved, untrusted teammate who agreed in writing. No other calls. The kit cannot verify the number." +
                    if (key.startsWith("A")) " If separate tracks fail, A may record an additional mixed track for the same duration." else ""
            }
            AlertDialog(onDismissRequest = { confirm = "" }, title = { Text("Confirm · $key") },
                text = { Text(message) }, dismissButton = { TextButton({ confirm = "" }) { Text("Cancel") } },
                confirmButton = { Button({
                    confirm = ""
                    stopPlayback()
                    kit.runTest(key) {
                        when (key) {
                            "Reconnect" -> reconnect()
                            "Enable", "Disable" -> change(Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, key == "Enable")
                            "Delete" -> clearResults()
                            else -> {
                                checkCall()
                                if (key.startsWith("A")) clean(if (key == "A") 30 else 60)
                                else {
                                    val service = checkNotNull(VoiceService.current) { "Enable Guard Test Kit in Accessibility" }
                                    save(key, service.capture { checkCall() })
                                }
                            }
                        }
                    }
                }) { Text("Confirm") } })
        }
    }

    @Composable private fun Panel(title: String, description: String, content: @Composable () -> Unit) {
        Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Text(description, style = MaterialTheme.typography.bodyMedium)
                content()
            }
        }
    }

    @Composable private fun Action(title: String, action: () -> Unit) {
        val busy by kit.busy.collectAsState()
        FilledTonalButton(onClick = { runCatching(action).onFailure { kit.log("$title failed · $it") } },
            enabled = busy.isEmpty(), modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(title) }
    }
}
