package demo

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.OpenMultipleDocuments
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.platform.LocalContext
import androidx.datastore.preferences.core.*
import com.scamcallguard.BuildConfig
import java.io.File
import kotlinx.coroutines.*
import phone.Session
import speech.*

@Composable fun ColumnScope.SpeechSetup(p: Preferences, update: ((MutablePreferences) -> Unit) -> Unit) {
    val app = LocalContext.current.applicationContext as GuardApp
    val scope = rememberCoroutineScope()
    val current = SpeechMode.entries.find { it.name == p[AudioKeys.speech] } ?: SpeechMode.OFF
    val system = remember { available(app) }
    var progress by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    fun prepare(uris: List<Uri>) {
        if (busy) return
        busy = true
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val resolver = app.contentResolver
                    val dir = if (uris.isEmpty()) app.filesDir else File(app.cacheDir,"speech-import")
                    if (uris.isNotEmpty()) {
                        check(Session.lines.value.isEmpty()) { "End the call before importing models" }
                        dir.mkdirs()
                        val names = mutableSetOf<String>()
                        for (uri in uris) {
                            val name = resolver.query(uri,arrayOf(OpenableColumns.DISPLAY_NAME),null,null,null)
                                ?.use { if (it.moveToFirst()) it.getString(0) else null }
                            check(name != null && name in Models.hashes && names.add(name)) { "Select the four prepared model files" }
                            progress = "Importing $name"
                            checkNotNull(resolver.openInputStream(uri)).use { input ->
                                File(dir,name).outputStream().use { input.copyTo(it) }
                            }
                        }
                        check(names == Models.hashes.keys) { "Select all four model files" }
                    }
                    Models.verify(dir) { progress = it }
                    if (uris.isNotEmpty()) {
                        check(Session.lines.value.isEmpty()) { "A call started · Retry after the call" }
                        Models.hashes.keys.forEach {
                            check(File(dir,it).renameTo(File(app.filesDir,it))) { "Could not install $it" }
                        }
                    }
                    progress = "Offline model and VAD verified"
                }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { progress = e.message ?: "Speech model verification failed" }
            finally { busy = false }
        }
    }
    val picker = rememberLauncherForActivityResult(OpenMultipleDocuments()) {
        if (it.isNotEmpty()) prepare(it)
    }
    LaunchedEffect(Unit) { prepare(emptyList()) }
    Heading("Speech engine","Local transcription · Rules only")
    ReviewSettings()
    Label("Get everyone’s consent first. Speaker audio stays MIXED. Locking the screen stops transcription.")
    Panel {
        SpeechMode.entries.forEach { mode ->
            Line(mode.label,when (mode) {
                SpeechMode.OFF -> "No transcription"
                SpeechMode.AUTO -> if (system) "On-device Hindi when available" else "Offline model on this phone"
                SpeechMode.SYSTEM -> if (system) "On-device Hindi · Requires Silero VAD" else "Requires Android 13+ with on-device recognition"
                SpeechMode.SHERPA -> "Sherpa · Whisper Hinglish with Silero VAD"
            },checked=current == mode) {
                if (mode == SpeechMode.SYSTEM && !system) progress = "System speech unavailable · Choose Offline model"
                else update { it[AudioKeys.speech] = mode.name }
            }
        }
    }
    if (busy) LinearProgressIndicator()
    Label(progress)
    if (!busy) Action("Import local model files",true) { picker.launch(arrayOf("*/*")) }
    Label("Select encoder.onnx, decoder.onnx, tokens.txt and silero_vad.onnx from the prepared folder.",14,sub)
    Label("Rules check final speech locally. Mixed voices cannot identify the caller. A match is not proof of fraud.",14,sub)
    Label(Normalizer.status,14,sub)
    Label(if (BuildConfig.DEBUG) "Review is optional and memory only. Logs contain timing without words."
        else "No transcript display or storage in this build.",14,sub)
}

@Composable fun SpeechPreview(guarded: Boolean = false) {
    val controller = (LocalContext.current.applicationContext as GuardApp).controller
    val color = if (guarded) Color(0xffc4cde0) else ink
    val summary by controller.ruleStatus.collectAsState()
    summary?.let { Label(it,14,color,true) }
    if (!BuildConfig.DEBUG) return
    val lines by controller.transcript.collectAsState()
    if (lines.isEmpty()) return
    val line = lines.last()
    Column(Modifier.fillMaxWidth().heightIn(max=if (guarded) 180.dp else 132.dp)
        .verticalScroll(key(line) { rememberScrollState() })) {
        Label("Live · Debug · " + line.substringBefore('\n'),13,color,true)
        Label(line.substringAfter('\n'),16,color)
    }
}
