@file:Suppress("DEPRECATION")
package phone

import android.app.*
import android.content.*
import android.os.*
import android.telecom.*
import android.util.Log
import android.widget.RemoteViews
import com.scamcallguard.telecom.R
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.util.UUID

data class LineState(val id: String, val state: Int, val number: String, val sim: String,
                     val identity: Identity?, val connected: Long, val canHold: Boolean, val supportsHold: Boolean,
                     val choices: List<PhoneAccountHandle>) : Leg {
    override val ringing get() = state == Call.STATE_RINGING || state == Call.STATE_SIMULATED_RINGING
    override val held get() = state == Call.STATE_HOLDING
    override val active get() = state == Call.STATE_ACTIVE
    override val finished get() = state == Call.STATE_DISCONNECTED
    val title get() = identity?.name ?: number.ifBlank { "Hidden number" }
}

object Session {
    internal var service: GuardCalls? = null
    val lines = MutableStateFlow<List<LineState>>(emptyList())
    val audio = MutableStateFlow<CallAudioState?>(null)
    val error = MutableStateFlow("")
    fun command(id: String, action: String, account: PhoneAccountHandle? = null) {
        runCatching { checkNotNull(service).perform(id, action, account) }.onFailure {
            Log.w("Phone","Call control unavailable")
            error.value = "Could not change the call. Check the call status."
        }
    }
    suspend fun eligibleNow(id: String): Boolean {
        val details = withContext(Dispatchers.Main.immediate) { service?.detailsFor(id) } ?: return false
        return withContext(Dispatchers.IO) { service?.identify(details)?.decision?.eligible == true }
    }
    fun screen(context: Context) = Intent().setClassName(context,"demo.CallActivity")
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
}

class GuardCalls : InCallService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val tracked = linkedMapOf<Call, Tracker>()
    private val notifications get() = getSystemService(NotificationManager::class.java)!!
    private var tone: Job? = null
    private var lastNotice: LineState? = null

    private inner class Tracker(val call: Call) : Call.Callback() {
        val id = UUID.randomUUID().toString()
        var identity: Identity? = null
        var lookup: Job? = null
        var key: List<Any?>? = null
        fun refresh() {
            val details = call.details
            val next = listOf(details.handle, details.handlePresentation, details.callProperties, details.accountHandle)
            if (key != next) {
                key = next
                identity = null
                lookup?.cancel()
                lookup = scope.launch {
                    identity = withContext(Dispatchers.IO) {
                        runCatching { identify(details) }.getOrElse {
                            Log.w("Phone","Identity unavailable")
                            Identity()
                        }
                    }
                    publish()
                }
            }
            publish()
        }
        override fun onStateChanged(call: Call, state: Int) = refresh()
        override fun onDetailsChanged(call: Call, details: Call.Details) = refresh()
        override fun onParentChanged(call: Call, parent: Call?) = publish()
        override fun onPostDialWait(call: Call, remainingPostDialSequence: String) {
            waitForDigits.value = id
        }
        fun snapshot(): LineState {
            val d = call.details
            val choices = if (call.state == Call.STATE_SELECT_PHONE_ACCOUNT)
                    accounts() else emptyList()
            return LineState(id, call.state, d.number(), simName(d.accountHandle), identity,
                d.connectTimeMillis, d.can(Call.Details.CAPABILITY_HOLD),
                d.can(Call.Details.CAPABILITY_SUPPORT_HOLD), choices)
        }
    }

    internal fun detailsFor(id: String) = tracked.values.singleOrNull { it.id == id }?.call?.details

    override fun onCallAdded(call: Call) {
        Session.service = this
        Session.error.value = ""
        Session.audio.value = callAudioState
        val item = Tracker(call)
        tracked[call] = item
        call.registerCallback(item)
        item.refresh()
        if (!item.snapshot().ringing) open()
    }
    override fun onCallRemoved(call: Call) {
        tracked.remove(call)?.let { it.lookup?.cancel(); call.unregisterCallback(it) }
        publish()
    }
    override fun onCallAudioStateChanged(state: CallAudioState) { Session.audio.value = state }
    override fun onBringToForeground(showDialpad: Boolean) {
        dialpad.value = showDialpad
        open()
    }
    private fun open() {
        runCatching { startActivity(Session.screen(this)) }.onFailure {
            Log.w("Phone","Open call from notification")
        }
    }
    override fun onDestroy() {
        scope.cancel()
        tracked.forEach { (call,item) -> call.unregisterCallback(item) }
        tracked.clear()
        if (Session.service === this) {
            Session.service = null
            Session.audio.value = null
            publish()
        }
        super.onDestroy()
    }

    private fun publish() {
        val list = tracked.values.filter { it.call.parent == null }.map { it.snapshot() }
        Session.lines.value = list
        val front = list.foreground()
        if (front == null) {
            notifications.cancel(41)
            lastNotice = null
            dialpad.value = false
            waitForDigits.value = null
        } else if (front != lastNotice) {
            val incoming = front.ringing && (lastNotice?.id != front.id || lastNotice?.ringing != true)
            lastNotice = front
            runCatching { notice(front, incoming) }.onFailure {
                Log.w("Phone","Call notification unavailable: " + it.javaClass.simpleName)
                Session.error.value = "Incoming notifications unavailable. Check notification settings."
                open()
            }
        }
    }
    private fun notice(line: LineState, incoming: Boolean) {
        val channel = if (line.ringing) "ring" else "talk"
        notifications.createNotificationChannel(NotificationChannel(channel,
            if (line.ringing) "Incoming calls" else "Ongoing calls",
            if (line.ringing) NotificationManager.IMPORTANCE_HIGH else NotificationManager.IMPORTANCE_LOW
        ).apply { setSound(null,null) }) // Telecom owns the ringtone.
        if (!notifications.areNotificationsEnabled() ||
            notifications.getNotificationChannel(channel)?.importance == NotificationManager.IMPORTANCE_NONE)
            error("Notifications disabled")
        val flag = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        fun intent(action: String): PendingIntent {
            val show = action == "show" || action == "answer"
            val i = if (show) Session.screen(this) else Intent(this, CallAction::class.java)
            i.action = action
            i.identifier = line.id
            return if (show) PendingIntent.getActivity(this,0,i,flag) else PendingIntent.getBroadcast(this,0,i,flag)
        }
        val show = intent("show")
        val end = intent(if (line.ringing) "decline" else "end")
        val builder = Notification.Builder(this,channel).setCategory(Notification.CATEGORY_CALL)
            .setSmallIcon(applicationInfo.icon).setContentIntent(show).setOngoing(true)
            .setVisibility(Notification.VISIBILITY_PRIVATE).setOnlyAlertOnce(!incoming)
            .setContentTitle(line.title).setContentText(line.sim + " · No analysis")
        // Keep the full-screen intent on every incoming CallStyle update.
        // Ongoing calls have no foreground capture service in Phase 3.
        if (incoming || !line.ringing && notifications.activeNotifications.any {
                it.id == 41 && it.notification.channelId == "ring"
            }) notifications.cancel(41)
        if (line.ringing) builder.setFullScreenIntent(show,true)
        if (line.ringing && Build.VERSION.SDK_INT >= 31) {
            val person = Person.Builder().setName(line.title).setImportant(true).build()
            builder.setStyle(Notification.CallStyle.forIncomingCall(person,end,intent("answer")))
        } else if (line.ringing) {
            // Android 11 has no CallStyle. SystemUI inflates this notification via RemoteViews.
            val answer = intent("answer")
            val initials = line.identity?.name.orEmpty().split(" ").filter { it.isNotBlank() }
                .take(2).joinToString("") { it.take(1) }.uppercase().ifEmpty { "?" }
            val caption = "Incoming call · " + line.sim
            fun banner(compact: Boolean) = RemoteViews(packageName,R.layout.ring_banner).apply {
                setTextViewText(R.id.ring_avatar,initials)
                setTextViewText(R.id.ring_caller,line.title)
                setTextViewText(R.id.ring_caption,caption)
                if (compact) setViewVisibility(R.id.ring_actions,android.view.View.GONE)
                else {
                    setOnClickPendingIntent(R.id.ring_decline,end)
                    setOnClickPendingIntent(R.id.ring_answer,answer)
                }
            }
            builder.setContentText(caption)
                .setCustomContentView(banner(true))
                .setCustomHeadsUpContentView(banner(false))
                .setCustomBigContentView(banner(false))
        } else {
            builder.addAction(0,"End call",end)
        }
        notifications.notify(41,builder.build())
    }

    internal fun perform(id: String, action: String, account: PhoneAccountHandle?) {
        val item = tracked.values.firstOrNull { it.id == id } ?: return
        val call = item.call
        val line = item.snapshot()
        Session.error.value = ""
        when (action) {
            "answer" -> if (line.ringing) call.answer(VideoProfile.STATE_AUDIO_ONLY)
            "decline" -> if (line.ringing) call.reject(Call.REJECT_REASON_DECLINED)
            "end" -> if (!line.ringing) call.disconnect()
            "hold" -> if (line.canHold && line.active) call.hold() else if (line.held) call.unhold() else error("Hold")
            "mute" -> setMuted(!checkNotNull(callAudioState).isMuted)
            "speaker" -> {
                val audio = checkNotNull(callAudioState)
                val route = if (audio.route == CallAudioState.ROUTE_SPEAKER)
                    CallAudioState.ROUTE_WIRED_OR_EARPIECE else CallAudioState.ROUTE_SPEAKER
                check(audio.supportedRouteMask and route != 0)
                setAudioRoute(route)
            }
            "sim" -> if (account in line.choices) call.phoneAccountSelected(account,false)
            "send","skip" -> { call.postDialContinue(action == "send"); waitForDigits.value = null }
            else -> if (action.length == 1 && action[0] in "0123456789*#" && line.active) {
                tone?.cancel()
                tone = scope.launch {
                    call.playDtmfTone(action[0])
                    try { delay(150) } finally { call.stopDtmfTone() }
                }
            }
        }
    }
    companion object {
        val dialpad = MutableStateFlow(false)
        val waitForDigits = MutableStateFlow<String?>(null)
    }
}

class CallAction : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Session.command(intent.identifier ?: return, intent.action ?: return)
    }
}
