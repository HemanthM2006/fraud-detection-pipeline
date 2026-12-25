package phone

import android.app.*
import android.app.role.RoleManager
import android.content.*
import android.telecom.*
import android.telephony.TelephonyManager
import android.util.Log
import kotlinx.coroutines.*

// Screening is short lived. Never wait for storage or a provider before allowing a call.
// Keep only a transient decision. A lost process or ambiguous call sequence drops the hint.
private object Lite {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    var candidate: Deferred<Identity>? = null
    var ringing = false
    var busy = false
    fun reset() {
        candidate?.cancel()
        candidate = null
        ringing = false
    }
}

fun Context.holds(role: String): Boolean = getSystemService(RoleManager::class.java)?.isRoleHeld(role) == true

class Screening : CallScreeningService() {
    override fun onScreenCall(details: Call.Details) {
        Lite.reset()
        if (details.callDirection != Call.Details.DIRECTION_INCOMING) return
        respondToCall(details, CallResponse.Builder().build())
        if (Lite.busy || holds(RoleManager.ROLE_DIALER) || !allowed(android.Manifest.permission.READ_PHONE_STATE)) return
        val app = applicationContext
        Lite.candidate = Lite.scope.async(Dispatchers.IO) {
            runCatching { app.identify(details) }.getOrElse {
                Log.w("Phone","Lite lookup unavailable")
                Identity()
            }
        }
    }
}

class LiteState : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val manager = context.getSystemService(NotificationManager::class.java)!!
        when (intent.getStringExtra(TelephonyManager.EXTRA_STATE)) {
            TelephonyManager.EXTRA_STATE_IDLE -> {
                Lite.busy = false
                Lite.reset()
                manager.cancel(42)
            }
            TelephonyManager.EXTRA_STATE_RINGING -> Lite.ringing = !Lite.busy
            TelephonyManager.EXTRA_STATE_OFFHOOK -> {
                Lite.busy = true
                val candidate = Lite.candidate ?: return
                if (!Lite.ringing) { Lite.reset(); return }
                Lite.ringing = false
                val pending = goAsync()
                Lite.scope.launch {
                    try {
                        val result = withTimeoutOrNull(3000) { candidate.await() }
                        if (candidate !== Lite.candidate || result?.decision?.eligible != true ||
                            !context.holds(RoleManager.ROLE_CALL_SCREENING) || context.holds(RoleManager.ROLE_DIALER)) return@launch
                        manager.createNotificationChannel(NotificationChannel("lite","Lite mode",NotificationManager.IMPORTANCE_DEFAULT))
                        val open = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return@launch
                        manager.notify(42,Notification.Builder(context,"lite")
                            .setSmallIcon(context.applicationInfo.icon)
                            .setContentTitle("Lite · Not protected")
                            .setContentText("Speaker protection is unavailable. No listening or analysis.")
                            .setContentIntent(PendingIntent.getActivity(context,42,open,PendingIntent.FLAG_IMMUTABLE))
                            .setAutoCancel(true).build())
                    } catch (_: SecurityException) {
                        Log.w("Phone","Lite notification permission missing")
                    } finally { pending.finish() }
                }
            }
        }
    }
}
