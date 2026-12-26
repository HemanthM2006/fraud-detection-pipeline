package kit

import android.app.AppOpsManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.provider.Settings.Global
import com.flyfishxu.kadb.Kadb
import com.flyfishxu.kadb.cert.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okio.Path.Companion.toPath
import java.io.File

fun Context.configureKey() =
    KadbCert.configure(OkioFilePrivateKeyStore(File(noBackupFilesDir,"adb.pem").path.toPath()))

interface Switches {
    fun change(key: String, enabled: Boolean)
}

class DebugOptions(private val switches: Switches) {
    private val keys = listOf("development_settings_enabled","adb_enabled","adb_wifi_enabled")
    fun enable() {
        try { keys.forEach { switches.change(it,true) } }
        catch (e: Exception) { disable(); throw e }
    }
    fun disable() {
        val failed = keys.reversed().filter { runCatching { switches.change(it,false) }.isFailure }
        check(failed.isEmpty()) { "Turn off debugging manually: " + failed.joinToString() }
    }
}

class DeviceBridge(private val app: Context) : LocalBridge {
    // Synchronously mark the system change before touching global settings. Recover
    // an interrupted safe-mode shutdown when the process next starts.
    private val marker = app.getSharedPreferences("debugging-owner",Context.MODE_PRIVATE)
    val paired get() = marker.getBoolean("paired",false) &&
        app.checkSelfPermission("android.permission.WRITE_SECURE_SETTINGS") == 0
    val armed get() = marker.getBoolean("armed",false)
    private val options = DebugOptions(object : Switches {
        override fun change(key: String, enabled: Boolean) {
            val target = if (enabled) 1 else 0
            val resolver = app.contentResolver
            if (Global.getInt(resolver,key,-1) != target) {
                check(Global.putInt(resolver,key,target) && Global.getInt(resolver,key,-1) == target) {
                    "System refused $key"
                }
            }
        }
    })
    private var adb: Kadb? = null
    private var helper: Helper? = null
    private val lock = Mutex()
    private var recording = false
    val status = MutableStateFlow("")
    override fun connectedToWifi(): Boolean {
        val manager = app.getSystemService(ConnectivityManager::class.java)
        return manager.getNetworkCapabilities(manager.activeNetwork)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
    }

    suspend fun pair(code: String) = lock.withLock {
        check(!recording && !armed) { "Stop capture and always armed mode first" }
        check(connectedToWifi()) { "Clean capture needs Wi-Fi" }
        status.value = "Pairing with this phone…"
        app.pairLocal(code,"Scam Call Guard")
        status.value = "Verifying local shell and permissions…"
        app.openLocalAdb(15000).use { client ->
            val pkg = app.packageName
            check(client.shell("pm grant $pkg android.permission.WRITE_SECURE_SETTINGS").exitCode == 0 &&
                app.checkSelfPermission("android.permission.WRITE_SECURE_SETTINGS") == 0) {
                "Secure settings permission denied"
            }
            check(client.shell("appops set $pkg GET_USAGE_STATS allow").exitCode == 0 &&
                app.getSystemService(AppOpsManager::class.java).unsafeCheckOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,android.os.Process.myUid(),pkg) == AppOpsManager.MODE_ALLOWED) {
                "Usage access grant failed"
            }
        }
        check(marker.edit().putBoolean("paired",true).putBoolean("dirty",true).commit())
        disarm()
        status.value = "Paired · Debugging off. Run the clean capture test."
    }

    private fun close() {
        helper?.close()
        helper = null
        runCatching { adb?.close() }
        adb = null
    }
    private fun disarm() {
        close()
        if (marker.getBoolean("dirty",false)) {
            try { options.disable() } catch (e: Exception) {
                status.value = "Turn off Wireless debugging, USB debugging and Developer options manually"
                throw e
            }
            check(marker.edit().putBoolean("dirty",false).commit())
        }
    }
    private suspend fun connect() {
        check(paired) { "Pair this phone first" }
        check(connectedToWifi()) { "Clean capture needs Wi-Fi" }
        if (helper != null && runCatching { helper!!.ping() }.isSuccess) return
        close()
        check(marker.edit().putBoolean("dirty",true).commit())
        options.enable()
        val client = app.openLocalAdb(0)
        adb = client
        helper = Helper.open(app,client)
    }
    suspend fun mode(always: Boolean) = lock.withLock {
        check(!recording) { "End the call before changing debugging mode" }
        if (always) {
            try {
                connect()
                check(marker.edit().putBoolean("armed",true).commit())
                status.value = "Always armed · Helper ready"
            } catch (e: Exception) {
                if (!armed) disarm()
                throw e
            }
        } else {
            check(marker.edit().putBoolean("armed",false).commit())
            disarm()
            status.value = "UPI-safe · Debugging off"
        }
    }
    suspend fun maintain() = lock.withLock {
        if (recording) return@withLock
        if (armed) {
            connect()
            status.value = "Always armed · Helper ready"
        } else if (marker.getBoolean("dirty",false)) {
            disarm()
            status.value = "Debugging turned off"
        }
    }

    override suspend fun prepare() = lock.withLock {
        check(!recording)
        recording = true
        status.value = "Connecting to local helper…"
        connect()
        status.value = "Local helper connected"
    }
    override fun frames(call: ProtectedCall) = flow {
        val session = checkNotNull(helper)
        call.verify()
        session.begin(mixed = call.mixedHelper)
        var index = 0L
        try {
            while (true) {
                currentCoroutineContext().ensureActive()
                call.verify()
                val pair = mutableListOf<AudioFrame>()
                session.read { i, data, muted ->
                    val track = when {
                        call.mixedHelper -> Track.MIXED
                        i == 0 -> Track.CALLER
                        else -> Track.RECEIVER
                    }
                    check(!muted) { "Android silenced $track" }
                    pair += data.audio(track,index)
                }
                pair.forEach { emit(it) }
                index++
            }
        } finally {
            if (runCatching { session.end() }.isFailure) close()
        }
    }
    override suspend fun release() = withContext(Dispatchers.IO) {
        lock.withLock {
            recording = false
            if (!armed) {
                disarm()
                status.value = "UPI-safe · Debugging off"
            } else if (helper == null) status.value = "Helper disconnected · Reconnect on Wi-Fi"
            else status.value = "Always armed · Helper ready"
        }
    }
}
