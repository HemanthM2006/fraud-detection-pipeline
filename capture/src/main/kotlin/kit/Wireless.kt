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
const val PAIR_ID = 61
private const val WIFI_ADB = "adb_wifi_enabled"

@Suppress("DEPRECATION")
suspend fun Context.port(kind: String): Int {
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

fun Context.showPairing(receiver: Class<*>, title: String) {
    val manager = getSystemService(NotificationManager::class.java)
    manager.createNotificationChannel(NotificationChannel("pair", "Wireless pairing", NotificationManager.IMPORTANCE_HIGH))
    check(manager.areNotificationsEnabled() && manager.getNotificationChannel("pair").importance != 0) {
        "Enable pairing notifications first"
    }
    val flags = PendingIntent.FLAG_CANCEL_CURRENT or PendingIntent.FLAG_ONE_SHOT or
        (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
    val reply = PendingIntent.getBroadcast(this, 1, Intent(this, receiver), flags)
    val action = Notification.Action.Builder(null, "Enter code", reply)
        .addRemoteInput(RemoteInput.Builder("code").setLabel("6-digit pairing code").build()).build()
    manager.notify(PAIR_ID, Notification.Builder(this, "pair")
        .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
        .setContentTitle(title)
        .setContentText("Open Wireless debugging → Pair device, then reply here.")
        .setVisibility(Notification.VISIBILITY_SECRET).setTimeoutAfter(120000).addAction(action).build())
}

suspend fun Context.pairLocal(code: String, label: String) {
    require(code.matches(Regex("[0-9]{6}"))) { "Expected six digits" }
    Kadb.pair(HOST, port("pairing"), code, label)
}

suspend fun Context.openLocalAdb(timeout: Int): Kadb = Kadb.create(HOST, port("connect"), 5000, timeout)
