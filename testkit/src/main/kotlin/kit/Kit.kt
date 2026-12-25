package kit

import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.telecom.TelecomManager
import android.telephony.TelephonyManager
import com.flyfishxu.kadb.cert.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import okio.Path.Companion.toPath
import org.json.*
import java.io.File
import java.time.Instant

class Kit : Application() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val busy = MutableStateFlow("")
    val events = MutableStateFlow<List<String>>(emptyList())
    val transcript = MutableStateFlow("")
    val files = MutableStateFlow<List<File>>(emptyList())
    val directory get() = checkNotNull(getExternalFilesDir(null)) { "App storage unavailable" }
    private val history get() = File(filesDir, "events.jsonl")

    override fun onCreate() {
        super.onCreate()
        KadbCert.configure(OkioFilePrivateKeyStore(File(noBackupFilesDir, "adb.pem").path.toPath()))
        if (history.exists()) events.value = history.readLines().map { runCatching { JSONTokener(it).nextValue().toString() }.getOrDefault("Incomplete log entry") }
        refresh()
    }

    fun refresh() {
        files.value = getExternalFilesDir(null)?.listFiles()?.filter { it.extension.equals("wav", true) }
            ?.sortedByDescending { it.lastModified() }.orEmpty()
    }

    @Synchronized fun log(message: String) {
        val line = "${Instant.now()}  $message"
        events.value += line
        runCatching { history.appendText(JSONObject.quote(line) + "\n") }
            .onFailure { events.value += "Cannot persist log: $it" }
    }

    fun report() = JSONObject().apply {
        put("phone", "${Build.MANUFACTURER} ${Build.MODEL}")
        put("android", Build.VERSION.RELEASE)
        put("sdk", Build.VERSION.SDK_INT)
        put("carrier", getSystemService(TelephonyManager::class.java).networkOperatorName)
        put("results", JSONArray(events.value))
    }.toString(2)

    fun runTest(label: String, action: suspend Kit.() -> Unit) {
        if (!busy.compareAndSet("", label)) {
            log("Busy. Retry $label when finished.")
            return
        }
        stopRequested = false
        scope.launch {
            try {
                log("$label started")
                action()
            } catch (e: Throwable) {
                log("$label failed · ${e.javaClass.simpleName}: ${e.message}")
            } finally {
                busy.value = ""
            }
        }
    }

    @Volatile var stopRequested = false

    @Suppress("DEPRECATION")
    fun checkCall() {
        check(!stopRequested) { "Stopped by tester" }
        check(getSystemService(TelephonyManager::class.java).callState == TelephonyManager.CALL_STATE_OFFHOOK) {
            "Answer a cellular test call first. Idle or ringing — capture stopped."
        }
        check(checkSelfPermission("android.permission.READ_PHONE_STATE") == PackageManager.PERMISSION_GRANTED) {
            "Phone permission required"
        }
        check(getSystemService(TelecomManager::class.java).isInManagedCall) {
            "No managed phone call. Capture stopped."
        }
    }

    fun save(name: String, track: TrackData): Boolean {
        val file = File(directory, "$name-${System.currentTimeMillis()}.wav")
        val stats = levels(track.pcm, track.silenced)
        file.writeBytes(wave(track.pcm))
        log("${file.name} · $stats")
        refresh()
        return stats.passed
    }

    fun state(): String = "Developer options ${setting(Settings.Global.DEVELOPMENT_SETTINGS_ENABLED)} · " +
        "USB debugging ${setting(Settings.Global.ADB_ENABLED)} · " +
        "Accessibility ${if (VoiceService.current != null) "connected" else "disconnected"} · " +
        "Secure settings ${if (canWrite()) "granted" else "not granted"}"

    @Synchronized fun clearResults() {
        files.value.forEach { check(it.delete()) { "Could not delete ${it.name}" } }
        if (history.exists()) check(history.delete())
        events.value = emptyList()
        transcript.value = ""
        refresh()
    }
}
