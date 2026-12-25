package kit

import android.app.*
import android.content.*
import android.net.nsd.*
import android.os.Build
import android.provider.Settings
import com.flyfishxu.kadb.Kadb
import kotlinx.coroutines.*
import java.io.*
import java.net.*
import java.util.UUID

private const val WIFI_ADB = "adb_wifi_enabled"

fun Kit.pairNotification() {
    showPairing(PairReceiver::class.java,"Pair Guard Test Kit")
    log("Open Pair device with pairing code. Keep it open while replying to the notification.")
    startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

class PairReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val kit = context.applicationContext as Kit
        val code = RemoteInput.getResultsFromIntent(intent)?.getCharSequence("code")?.toString()?.trim().orEmpty()
        context.getSystemService(NotificationManager::class.java).cancel(PAIR_ID)
        kit.runTest("Pairing") {
            require(code.matches(Regex("[0-9]{6}"))) { "Expected six digits" }
            kit.pairLocal(code,"Guard Test Kit")
            kit.log("Pairing exchange complete. Checking local shell.")
            kit.connect().close()
        }
    }
}

private suspend fun Kit.connect(): Kadb {
    val adb = openLocalAdb(90000)
    try {
        val grant = adb.shell("pm grant $packageName android.permission.WRITE_SECURE_SETTINGS")
        log("Secure settings grant exit ${grant.exitCode} ${grant.allOutput.take(240)}")
        check(grant.exitCode == 0 && canWrite()) { "Secure settings grant failed. $grantCommand" }
        return adb
    } catch (e: Throwable) {
        adb.close()
        throw e
    }
}

val Kit.grantCommand get() = "adb shell pm grant $packageName android.permission.WRITE_SECURE_SETTINGS"
fun Kit.canWrite() = checkSelfPermission("android.permission.WRITE_SECURE_SETTINGS") == 0
fun Kit.setting(key: String) = Settings.Global.getInt(contentResolver, key, -1)
fun Kit.change(key: String, on: Boolean) {
    check(canWrite()) { grantCommand }
    val value = if (on) 1 else 0
    check(Settings.Global.putInt(contentResolver, key, value) && setting(key) == value) {
        "System refused $key = $value"
    }
    log("$key = $value")
}

suspend fun Kit.reconnect() {
    connect().close()
    try {
        change(WIFI_ADB, false)
        change(Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, false)
        delay(5000)
    } finally {
        change(Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, true)
        change(WIFI_ADB, true)
    }
    delay(2000)
    connect().close()
    log("Reconnected after Developer options cycle without a pairing code")
}

suspend fun Kit.clean(seconds: Int) {
    connect().use { adb ->
        checkCall()
        val separate = runCatching {
            transfer(adb, seconds, false).mapIndexed { i, track ->
                save(if (i == 0) "A-downlink" else "A-uplink", track)
            }.all { it }
        }.getOrElse {
            log("Separate tracks failed: ${it.message}")
            false
        }
        if (!separate) {
            checkCall()
            log("Trying VOICE_CALL mixed for $seconds s. This cannot verify separation.")
            save("A-mixed", transfer(adb, seconds, true).single())
        }
    }
}

private suspend fun Kit.transfer(adb: Kadb, seconds: Int, mixed: Boolean): List<TrackData> {
    val tracks = List(if (mixed) 1 else 2) { TrackData(seconds) }
    Helper.open(this, adb).use { helper ->
        checkCall()
        helper.begin(mixed)
        repeat(seconds * 50) { index ->
            if (index % 10 == 0) checkCall()
            helper.read { i, data, muted ->
                data.copyInto(tracks[i].pcm, index * FRAME)
                if (muted) tracks[i].silenced = true
            }
        }
        helper.end()
    }
    return tracks
}
