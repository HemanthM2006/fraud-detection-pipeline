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

private const val HOST = "127.0.0.1"
private const val PAIR_ID = 61
private const val WIFI_ADB = "adb_wifi_enabled"

@Suppress("DEPRECATION")
private suspend fun Context.port(kind: String): Int {
    val manager = getSystemService(NsdManager::class.java)
    val result = CompletableDeferred<Int>()
    val listener = object : NsdManager.DiscoveryListener {
        override fun onDiscoveryStarted(type: String) = Unit
        override fun onDiscoveryStopped(type: String) = Unit
        override fun onStopDiscoveryFailed(type: String, code: Int) = Unit
        override fun onStartDiscoveryFailed(type: String, code: Int) {
            result.completeExceptionally(IOException("Discovery $type failed ($code)"))
        }
        override fun onServiceLost(info: NsdServiceInfo) = Unit
        override fun onServiceFound(info: NsdServiceInfo) {
            manager.resolveService(info, object : NsdManager.ResolveListener {
                override fun onResolveFailed(service: NsdServiceInfo, code: Int) {
                    if (code != NsdManager.FAILURE_ALREADY_ACTIVE)
                        result.completeExceptionally(IOException("Resolve $kind failed ($code)"))
                }
                override fun onServiceResolved(service: NsdServiceInfo) {
                    val address = service.host ?: return
                    if (address.isLoopbackAddress || NetworkInterface.getByInetAddress(address) != null)
                        result.complete(service.port)
                }
            })
        }
    }
    manager.discoverServices("_adb-tls-$kind._tcp", NsdManager.PROTOCOL_DNS_SD, listener)
    return try {
        withTimeoutOrNull(if (kind == "pairing") 60000L else 15000L) { result.await() }
            ?: error("No local $kind port found. Check Wi-Fi, Wireless debugging and local network access.")
    } finally { runCatching { manager.stopServiceDiscovery(listener) } }
}

fun Kit.pairNotification() {
    val manager = getSystemService(NotificationManager::class.java)
    manager.createNotificationChannel(NotificationChannel("pair", "Wireless pairing", NotificationManager.IMPORTANCE_HIGH))
    check(manager.areNotificationsEnabled() && manager.getNotificationChannel("pair").importance != 0) {
        "Enable pairing notifications first"
    }
    val flags = PendingIntent.FLAG_CANCEL_CURRENT or PendingIntent.FLAG_ONE_SHOT or
        (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
    val reply = PendingIntent.getBroadcast(this, 1, Intent(this, PairReceiver::class.java), flags)
    val action = Notification.Action.Builder(null, "Enter code", reply)
        .addRemoteInput(RemoteInput.Builder("code").setLabel("6-digit pairing code").build()).build()
    manager.notify(PAIR_ID, Notification.Builder(this, "pair")
        .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
        .setContentTitle("Pair Guard Test Kit")
        .setContentText("Open Wireless debugging → Pair device, then reply here.")
        .setVisibility(Notification.VISIBILITY_SECRET).setTimeoutAfter(120000).addAction(action).build())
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
            val pairingPort = kit.port("pairing")
            Kadb.pair(HOST, pairingPort, code, "Guard Test Kit")
            kit.log("Pairing exchange complete. Checking local shell.")
            kit.connect().close()
        }
    }
}

private suspend fun Kit.connect(): Kadb {
    val adb = Kadb.create(HOST, port("connect"), 5000, 90000)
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

private suspend fun Kit.transfer(adb: Kadb, seconds: Int, mixed: Boolean): List<TrackData> = coroutineScope {
    val secret = UUID.randomUUID().toString()
    val reply = UUID.randomUUID().toString()
    val tracks = List(if (mixed) 1 else 2) { TrackData(seconds) }
    ServerSocket(0, 1, InetAddress.getByName(HOST)).use { server ->
        server.soTimeout = 12000
        val mode = if (mixed) "mixed" else "split"
        val command = "CLASSPATH='${applicationInfo.sourceDir}' app_process / kit.ShellAudio " +
            "${server.localPort} $secret $reply $mode $seconds"
        val shell = async(Dispatchers.IO) {
            try { adb.shell(command) } finally { server.close() }
        }
        try {
            server.accept().use { socket ->
                socket.soTimeout = 5000
                val input = DataInputStream(socket.getInputStream().buffered())
                check(input.readUTF() == secret) { "Helper authentication failed" }
                checkCall()
                DataOutputStream(socket.getOutputStream()).writeUTF(reply)
                repeat(seconds * 50) { index ->
                    if (index % 10 == 0) checkCall()
                    for (track in tracks) {
                        when (input.readUnsignedByte()) {
                            0 -> Unit
                            1 -> track.silenced = true
                            2 -> error(input.readUTF())
                            else -> error("Invalid helper frame")
                        }
                        input.readFully(track.pcm, index * FRAME, FRAME)
                    }
                }
            }
        } finally {
            val response = shell.await()
            if (response.exitCode != 0) log("Shell exit ${response.exitCode}: " +
                response.allOutput.replace(secret, "***").replace(reply, "***").take(350))
        }
    }
    tracks
}
