package demo

import android.app.KeyguardManager
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import com.scamcallguard.BuildConfig
import kit.*
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import speech.*

internal fun GuardApp.lockedForSpeech() =
    !getSystemService(PowerManager::class.java).isInteractive ||
        getSystemService(KeyguardManager::class.java).isKeyguardLocked

// One bounded, non-blocking input per real capture track. A slow decoder never holds the call.
internal class LiveSpeech(
    private val app: GuardApp,
    private val mode: SpeechMode,
    private val owner: Job,
    private val ui: MutableStateFlow<List<String>>,
    private val warning: MutableStateFlow<String?>,
    private val eligible: () -> Boolean
) {
    private val workers = mutableMapOf<Track, Channel<AudioFrame>>()
    private var session = SupervisorJob(owner)
    private var failed = false

    @Synchronized fun reset() {
        session.cancel()
        workers.values.forEach { it.cancel() }
        workers.clear()
        session = SupervisorJob(owner)
        ui.value = emptyList()
        warning.value = null
        failed = false
    }

    @Synchronized fun close() {
        reset()
        session.cancel()
    }

    @Synchronized private fun fail(job: Job, message: String) {
        if (job !== session || !job.isActive) return
        failed = true
        session.cancel()
        workers.values.forEach { it.cancel() }
        ui.value = emptyList()
        warning.value = "Not protected · $message"
        Log.w("GuardSpeech",message)
    }

    @Synchronized fun accept(frame: AudioFrame) {
        if (failed || mode == SpeechMode.OFF || !session.isActive) return
        val job = session
        val channel = workers.getOrPut(frame.track) {
            val input = Channel<AudioFrame>(RATE * 8 / (FRAME / 2))
            val base = SystemClock.elapsedRealtime() - frame.tMs - 20L
            CoroutineScope(job + Dispatchers.Default).launch {
                try {
                    val system = mode == SpeechMode.SYSTEM ||
                        (mode == SpeechMode.AUTO && available(app) && frame.track != Track.RECEIVER)
                    val transcriber: Transcriber = if (system) SystemTranscriber(app)
                        else SherpaTranscriber(app.filesDir)
                    Log.i("GuardSpeech","track=${frame.track} engine=${if (system) "system" else "sherpa"}")
                    transcriber.transcribe(input.receiveAsFlow()).collect { line ->
                        ensureActive()
                        if (!eligible() || app.lockedForSpeech()) return@collect
                        val delayMs = (SystemClock.elapsedRealtime() - base - line.endMs).coerceAtLeast(0)
                        if (BuildConfig.DEBUG) {
                            Log.i("GuardSpeech","track=${line.speaker} startMs=${line.startMs} endMs=${line.endMs} final=${line.isFinal} delayMs=$delayMs")
                            synchronized(this@LiveSpeech) {
                                if (job === session && job.isActive) {
                                    val tag = if (line.isFinal) "" else " · partial"
                                    ui.value = (ui.value + "${line.speaker}$tag · $delayMs ms\n${line.text}").takeLast(3)
                                }
                            }
                        }
                    }
                } catch (e: CancellationException) { throw e }
                catch (e: Exception) {
                    val detail = e.message?.takeIf { message -> listOf("Missing speech model",
                        "Checksum failed","On-device","Install offline Hindi","System speech","Speech service")
                        .any { message.startsWith(it) } }
                    fail(job,detail ?: "Speech unavailable · Check speech models")
                }
            }
            input
        }
        if (!channel.trySend(frame).isSuccess) fail(job,"Speech fell behind · Paused for this call")
    }
}
