package demo

import android.app.*
import android.app.role.RoleManager
import android.content.*
import android.content.pm.ServiceInfo
import android.os.*
import android.telecom.CallAudioState
import android.util.Log
import androidx.datastore.preferences.core.*
import com.scamcallguard.BuildConfig
import kit.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import phone.*
import speech.SpeechMode

object AudioKeys {
    val speech = stringPreferencesKey("speechEngine")
    val both = booleanPreferencesKey("automaticBothVoices")
    val balance = booleanPreferencesKey("levelMixedPassages")
    val mixedResult = stringPreferencesKey("manualMixedResult")
    val boost = booleanPreferencesKey("boostQuiet")
    fun confirmed(id: EngineId) = booleanPreferencesKey("heard_" + id.name)
    val enabled = booleanPreferencesKey("audioConsent")
    val speaker = booleanPreferencesKey("allowSpeakerFallback")
    val wav = booleanPreferencesKey("debugWav")
    val last = stringPreferencesKey("audioLast")
    fun result(id: EngineId) = stringPreferencesKey("signal_" + id.name)
    const val PASS = "Signal detected · Speech not verified"
}

class GuardApp : Application() {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    lateinit var bridge: DeviceBridge
    lateinit var controller: ProtectionController

    override fun onCreate() {
        super.onCreate()
        configureKey()
        bridge = DeviceBridge(this)
        controller = ProtectionController(this)
        scope.launch(Dispatchers.IO) {
            do {
                runCatching { bridge.maintain() }.onFailure {
                    bridge.status.value = it.message ?: "Check Developer options and Wi-Fi"
                    Log.w("Guard","Could not restore debugging mode")
                }
                delay(30000)
            } while (isActive)
        }
    }
}

class PairReply : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as GuardApp
        val code = RemoteInput.getResultsFromIntent(intent)?.getCharSequence("code")?.toString()?.trim().orEmpty()
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.cancel(PAIR_ID)
        val pending = goAsync()
        app.scope.launch(Dispatchers.IO) {
            try {
                // Release the broadcast quickly even if discovery takes longer.
                val work = app.scope.async(Dispatchers.IO) {
                    try {
                        check(Session.lines.value.isEmpty()) { "Finish the call before pairing" }
                        app.bridge.pair(code)
                    } catch (e: Exception) {
                        Log.w("Guard","Local pairing failed: " + e.javaClass.simpleName)
                        app.bridge.status.value = "Pairing failed. Check Wi-Fi, code and grants. Turn debugging off manually if needed."
                    }
                    runCatching {
                        manager.notify(PAIR_ID,Notification.Builder(app,"pair")
                            .setSmallIcon(app.applicationInfo.icon).setContentTitle("Clean capture")
                            .setContentText(app.bridge.status.value).setAutoCancel(true)
                            .setContentIntent(PendingIntent.getActivity(app,62,Intent(app,PhoneActivity::class.java),
                                PendingIntent.FLAG_IMMUTABLE)).build())
                    }
                }
                withTimeoutOrNull(7000) { work.join() }
            } finally { pending.finish() }
        }
    }
}

private fun List<LineState>.candidate() = filterNot { it.finished }.singleOrNull()?.takeIf {
    it.active && it.identity?.decision?.eligible == true
}?.id

data class Request(val id: String, val test: EngineId? = null, val speaker: Boolean = false,
                   val mixedHelper: Boolean = false) {
    init { require(!mixedHelper || (!speaker && test == null)) }
}
internal fun captureStatus(audio: String, lock: Boolean, mute: Boolean, error: String?) = when {
    lock -> "Not protected · Screen locked or off"
    mute -> "Not protected · Android silenced the microphone"
    else -> error ?: audio
}

class ProtectionController(private val app: GuardApp) {
    private val audioStatus = MutableStateFlow("Capture off · No scam detection")
    private val speechError = MutableStateFlow<String?>(null)
    private val locked = MutableStateFlow(false)
    private val silenced = MutableStateFlow(false)
    private val rulesByCall = java.util.concurrent.ConcurrentHashMap<String, CallRules>()
    internal val ruleStatus = MutableStateFlow<String?>(null)
    private val recent = MutableStateFlow<List<String>>(emptyList())
    val transcript = recent.asStateFlow()
    @Volatile private var live: LiveSpeech? = null
    val status = combine(audioStatus,locked,silenced,speechError,::captureStatus)
        .stateIn(app.scope,SharingStarted.Eagerly,audioStatus.value)
    fun screenChanged() {
        locked.value = running.value && app.lockedForSpeech()
        if (locked.value) live?.reset()
    }
    val running = MutableStateFlow(false)
    val speakerSession = MutableStateFlow<String?>(null)
    val capturedSeconds = MutableStateFlow(0L)
    private val paused = androidx.compose.runtime.mutableStateListOf<String>()
    private var request: Request? = null
    private var run: Job? = null
    private val serial = Mutex()
    private var activeId: String? = null

    init {
        app.scope.launch {
            Session.lines.collect { lines ->
                lines.filterNot { it.finished }.forEach { CallReview.otherCall(it.id) }
                rulesByCall.keys.retainAll(lines.filterNot { it.finished }.map { it.id }.toSet())
                paused.retainAll(lines.map { it.id }.toSet())
                val id = lines.candidate()
                if (id == activeId) return@collect
                activeId = id
                stopCapture()
                audioStatus.value = "Capture off · No scam detection"
                if (id != null && id !in paused) {
                    app.scope.launch {
                        val p = runCatching { app.settings.data.first() }.getOrNull()
                        if (p == null) report("Settings unavailable")
                        else if (p[AudioKeys.enabled] == true && activeId == id && request == null && id !in paused)
                            start(Request(id))
                    }
                }
            }
        }
    }

    private fun watchExclusions(id: String, owner: Job) {
        // Stop before repeating any asynchronous lookup if the address book changes.
        val observer = object : android.database.ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                if (request?.id == id && owner.isActive) {
                    pause(id)
                    report("Capture stopped · Contacts changed")
                }
            }
        }
        app.contentResolver.registerContentObserver(android.provider.ContactsContract.Contacts.CONTENT_URI,true,observer)
        val policy = app.scope.launch {
            app.settings.data.map {
                listOf(it[Keys.enabled], it[Keys.hidden], it[Keys.unsaved], it[Keys.trusted], it[AudioKeys.speaker],
                    it[AudioKeys.wav], it[AudioKeys.enabled], it[AudioKeys.boost], it[AudioKeys.both], it[AudioKeys.balance], it[AudioKeys.speech],
                    EngineId.entries.map { id -> request?.test == null && it[AudioKeys.confirmed(id)] == true })
            }.distinctUntilChanged().drop(1).collect {
                if (request?.id == id && owner.isActive) {
                    pause(id)
                    report("Capture stopped · Privacy settings changed")
                }
            }
        }
        owner.invokeOnCompletion {
            policy.cancel()
            app.contentResolver.unregisterContentObserver(observer)
        }
    }

    private fun report(text: String) {
        audioStatus.value = text
        Log.w("Guard",text)
    }
    private fun stopCapture() {
        speakerSession.value = null
        request = null
        run?.cancel()
        ruleStatus.value = null
        recent.value = emptyList()
        locked.value = false
        silenced.value = false
        speechError.value = null
        running.value = false
        app.stopService(Intent(app,AudioService::class.java))
    }
    fun isPaused(id: String) = id in paused
    fun pause(id: String) {
        if (id !in paused) paused.add(id)
        stopCapture()
        audioStatus.value = if (app.bridge.armed) "Paused · Always armed remains on" else "Paused for this call"
    }
    fun start(next: Request) {
        if (Session.lines.value.candidate() != next.id || next.id in paused || running.value) return
        if (!app.holds(RoleManager.ROLE_DIALER)) return report("Full phone role required")
        if (!app.allowed(android.Manifest.permission.RECORD_AUDIO)) return report("Microphone permission missing")
        if (!app.allowed(android.Manifest.permission.READ_CONTACTS)) return report("Contacts permission missing")
        val notifications = app.getSystemService(NotificationManager::class.java)
        if (!notifications.areNotificationsEnabled() ||
            notifications.getNotificationChannel("capture")?.importance == NotificationManager.IMPORTANCE_NONE)
            return report("Enable notifications for audio capture")
        request = next
        running.value = true
        screenChanged()
        audioStatus.value = "Preparing audio · No scam detection"
        try { app.startForegroundService(Intent(app,AudioService::class.java)) }
        catch (e: Exception) { unavailable(e) }
    }
    fun unavailable(e: Exception) {
        report("Cannot start microphone service · " + e.javaClass.simpleName + ". Open call and retry.")
        running.value = false
        request = null
    }

    fun attach(service: AudioService, startId: Int) {
        val next = request ?: run { service.stopSelfResult(startId); return }
        run = app.scope.launch {
            try {
                serial.withLock {
                    watchExclusions(next.id,currentCoroutineContext().job)
                    check(Session.eligibleNow(next.id)) { "Caller excluded or lookup unavailable" }
                    val lock = app.getSystemService(PowerManager::class.java)
                        .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "ScamCallGuard:Audio")
                    lock.acquire()
                    try { withContext(Dispatchers.IO) { capture(next) } }
                    finally { lock.release() }
                }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                val reason = e.message ?: e.javaClass.simpleName
                report("Audio stopped · $reason")
                withContext(NonCancellable) { rememberFailure(reason) }
            } finally {
                if (request === next) {
                    speakerSession.value = null
                    running.value = false
                    locked.value = false
                    silenced.value = false
                    request = null
                }
                service.stopSelfResult(startId)
            }
        }
    }

    private suspend fun rememberFailure(reason: String) {
        runCatching { app.settings.edit { it[AudioKeys.last] = reason } }
            .onFailure { Log.w("Guard","Could not save audio failure") }
    }

    private suspend fun capture(next: Request) {
        val p = app.settings.data.first()
        val test = next.test
        val mixed = next.mixedHelper
        check(mixed || test != null || next.speaker || p[AudioKeys.enabled] == true) { "Capture is off" }
        val forced = if (mixed) EngineId.CLEAN else test ?: EngineId.SPEAKER.takeIf { next.speaker }
        fun label(id: EngineId) = if (mixed) "Mixed call audio" else id.label
        if (mixed) app.settings.edit { it[AudioKeys.mixedResult] = "Attempted · Check recording and any errors" }
        val reasons = mutableListOf<String>()
        val speaker = forced == EngineId.SPEAKER || p[AudioKeys.speaker] == true
        val both = forced == null && p[AudioKeys.both] == true
        fun ready(id: EngineId) = if (forced != null) forced == id else automaticReady(
            id, p[AudioKeys.result(id)] == AudioKeys.PASS, p[AudioKeys.confirmed(id)] == true, speaker, both)
        if (test != null) app.settings.edit {
            it.remove(AudioKeys.confirmed(test))
            it[AudioKeys.result(test)] = "Test incomplete"
        }
        val bridge = app.bridge
        if (both && !ready(EngineId.CLEAN)) {
            reasons += if (!bridge.connectedToWifi()) "Wi-Fi off" else "Clean capture unconfirmed"
            if (!ready(EngineId.SPEAKER)) reasons += "Confirm Speaker mode and allow speaker fallback"
        }
        if (ready(EngineId.CLEAN)) {
            if (!bridge.paired) reasons += "Pair Clean capture first"
            else if (!bridge.connectedToWifi()) reasons += "Clean capture needs Wi-Fi"
        }
        if (VoiceService.current == null && (ready(EngineId.OWN_VOICE) || ready(EngineId.SPEAKER) && speaker))
            reasons += "Enable accessibility"
        var changedRoute = false
        val route: suspend (Boolean) -> Unit = { on ->
            val current = Session.audio.value?.route
            if (on) {
                if (forced == null) check(current == CallAudioState.ROUTE_EARPIECE ||
                    current == CallAudioState.ROUTE_SPEAKER) { "Automatic speaker unavailable on this audio route" }
                if (current != CallAudioState.ROUTE_SPEAKER) {
                    changedRoute = true
                    withContext(Dispatchers.Main.immediate) { Session.command(next.id,"speaker") }
                    check(withTimeoutOrNull(3000) {
                        Session.audio.first { it?.route == CallAudioState.ROUTE_SPEAKER }
                    } != null) { "Speaker route unavailable" }
                }
            } else if (changedRoute && current == CallAudioState.ROUTE_SPEAKER &&
                Session.lines.value.candidate() == next.id) withContext(Dispatchers.Main.immediate) { Session.command(next.id,"speaker") }
        }
        val rebind = {
            report("Audio interrupted · Checking accessibility connection")
        }
        val boost = p[AudioKeys.boost] == true
        val gates = mutableMapOf<EngineId, MicGate>()
        fun gate(id: EngineId) = MicGate(test != null) { blocked ->
            silenced.value = blocked
            if (blocked) live?.reset()
            if (BuildConfig.DEBUG) {
                val state = ActivityManager.RunningAppProcessInfo()
                ActivityManager.getMyMemoryState(state)
                val interactive = app.getSystemService(PowerManager::class.java).isInteractive
                Log.i("Guard","Mic blocked=$blocked interactive=$interactive importance=${state.importance}")
            }
            if (Session.lines.value.candidate() == next.id) report(id.label + if (blocked)
                " · Not protected · Android paused microphone" else " · Not protected · Microphone resumed after gap")
        }.also { gates[id] = it }
        val selector = EngineSelector(listOf(
            CleanEngine(bridge) { ready(EngineId.CLEAN) && bridge.paired },
            VoiceEngine(EngineId.OWN_VOICE,{ready(EngineId.OWN_VOICE)},rebind,route,gate(EngineId.OWN_VOICE),boost),
            VoiceEngine(EngineId.SPEAKER,{ready(EngineId.SPEAKER)},rebind,route,gate(EngineId.SPEAKER),boost,
                p[AudioKeys.balance] == true)))
        val call = ProtectedCall(next.id,speaker,mixed) { Session.lines.value.candidate() == next.id }
        var success: EngineId? = null
        var previous = ""
        val sink = DebugTracks(app,BuildConfig.DEBUG && p[AudioKeys.wav] == true)
        var firstMixedMs: Long? = null
        var mixedFrames = 0L
        var speakerFrames = 0L
        capturedSeconds.value = 0
        val mode = SpeechMode.entries.find { it.name == p[AudioKeys.speech] } ?: SpeechMode.OFF
        val speech = if (mode != SpeechMode.OFF && test == null)
            LiveSpeech(app,mode,currentCoroutineContext().job,recent,speechError,CallReview.start(next.id),
                rulesByCall.computeIfAbsent(next.id) { CallRules() }, ruleStatus, call.stillEligible) else null
        val analysis = if (speech == null) "No detection" else "Rules only"
        live = speech
        try {
            selector.collect(call,test != null,started = { engine ->
                silenced.value = false
                speech?.reset()
                previous = if (reasons.isEmpty()) "" else reasons.joinToString(" · ") + " → "
                audioStatus.value = previous + label(engine) + " · Speak now. Checking signal…"
            },failed = { failure ->
                success = null
                val message = label(failure.engine) + ": " + failure.message
                reasons += message
                report(message)
                app.settings.edit {
                    it[if (mixed) AudioKeys.mixedResult else AudioKeys.result(failure.engine)] = "Failed · " + failure.message
                    it[AudioKeys.last] = message
                }
            },signal = { engine ->
                success = engine
                if (engine == EngineId.SPEAKER && test == null && call.stillEligible())
                    speakerSession.value = next.id
                audioStatus.value = previous + label(engine) + " · " +
                    if (test == null) "Audio active · $analysis" else AudioKeys.PASS
            }) { engine,frame ->
                if (mixed) {
                    if (firstMixedMs == null) firstMixedMs = SystemClock.elapsedRealtime()
                    mixedFrames++
                }
                if (engine == EngineId.SPEAKER && Session.audio.value?.route != CallAudioState.ROUTE_SPEAKER)
                    error("Speaker disconnected")
                if (audioStatus.value.startsWith("Audio interrupted"))
                    audioStatus.value = engine.label + " · Audio resumed after interruption · $analysis"
                sink.write(engine,frame)
                if (!locked.value && !silenced.value) speech?.accept(frame)
                if (engine == EngineId.SPEAKER && ++speakerFrames % 50L == 0L)
                    capturedSeconds.value = speakerFrames / 50
            }
        } finally {
            val ended = Session.lines.value.all { it.finished ||
                (it.id == next.id && it.state == android.telecom.Call.STATE_DISCONNECTING) }
            speech?.close(ended && !locked.value && !silenced.value)
            live = null
            sink.close()
            if (mixed && success == EngineId.CLEAN) withContext(NonCancellable) {
                val elapsed = SystemClock.elapsedRealtime() - checkNotNull(firstMixedMs)
                val summary = "Received ${mixedFrames * 20} ms over $elapsed ms · Speech not verified"
                Log.i("Guard","Mixed call audio · $summary")
                app.settings.edit { it[AudioKeys.mixedResult] = summary }
            }
            val missedMs = gates.values.sumOf { it.dropped } * 20
            if (missedMs > 0 && test == null) withContext(NonCancellable) {
                val gap = "Android paused the microphone · $missedMs ms of audio missing"
                Log.w("Guard",gap)
                rememberFailure(gap)
            }
        }
        if (success != null && test != null) {
            app.settings.edit { it[AudioKeys.result(test)] = AudioKeys.PASS; it.remove(AudioKeys.last) }
        } else {
            val message = reasons.joinToString(" · ").ifEmpty { "Test and confirm a method in Voice self-test" }
            if (mixed) app.settings.edit { it[AudioKeys.mixedResult] = message }
            if (test != null) app.settings.edit { it[AudioKeys.result(test)] = "Unavailable · $message" }
            report("Not protected · $message")
            rememberFailure(message)
        }
    }

    fun currentJob() = run
}

class AudioService : Service() {
    private val screen = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = controller.screenChanged()
    }
    override fun onCreate() {
        super.onCreate()
        registerReceiver(screen,IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        })
    }
    private var notices: Job? = null
    private var work: Job? = null
    private val controller get() = (application as GuardApp).controller
    override fun onBind(intent: Intent?) = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        try {
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(NotificationChannel("capture","Call audio",NotificationManager.IMPORTANCE_LOW))
            val note = Notification.Builder(this,"capture").setSmallIcon(applicationInfo.icon)
                .setContentTitle("Call audio · Research prototype")
                .setContentText("Tap to return to the call or pause capture.")
                .setContentIntent(PendingIntent.getActivity(this,73,Session.screen(this),PendingIntent.FLAG_IMMUTABLE))
                .setOnlyAlertOnce(true).setOngoing(true)
            startForeground(73,note.build(),ServiceInfo.FOREGROUND_SERVICE_TYPE_PHONE_CALL or
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
            controller.attach(this,startId)
            work = controller.currentJob()
            notices?.cancel()
            notices = (application as GuardApp).scope.launch {
                controller.status.collect { text ->
                    if (controller.running.value) manager.notify(73,note
                        .setPublicVersion(Notification.Builder(this@AudioService,"capture")
                            .setSmallIcon(applicationInfo.icon).setContentTitle("Not protected")
                            .setContentText("Unlock to check call audio · No scam detection").build())
                        .setContentText(text).build())
                }
            }
        } catch (e: Exception) { controller.unavailable(e); stopSelfResult(startId) }
        return START_NOT_STICKY
    }
    override fun onDestroy() {
        unregisterReceiver(screen)
        notices?.cancel()
        work?.cancel()
        super.onDestroy()
    }
}
