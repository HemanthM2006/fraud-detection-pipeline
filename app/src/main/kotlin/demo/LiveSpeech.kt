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

internal interface ReviewSink {
    val checkKeywords: Boolean
    val fastTrial: Boolean
    fun add(line: TranscriptLine, delay: Long, suggestion: String? = null, retried: Boolean = false,
            possibleTerm: String? = null)
    fun gap()
    fun finish()
}

// One bounded, non-blocking input per real capture track. A slow decoder never holds the call.
internal class LiveSpeech(
    private val app: GuardApp,
    private val mode: SpeechMode,
    private val owner: Job,
    private val ui: MutableStateFlow<List<String>>,
    private val warning: MutableStateFlow<String?>,
    private val review: ReviewSink?,
    private val rules: CallRules,
    private val ruleStatus: MutableStateFlow<String?>,
    private val eligible: () -> Boolean
) {
    private val workers = mutableMapOf<Track, Channel<AudioFrame>>()
    private fun workerSession() = SupervisorJob(if (review == null) owner else app.scope.coroutineContext.job)
    private var session = workerSession()
    private var failed = false
    private var finishing = false
    private var freshCapture = true

    @Synchronized fun reset() {
        if (finishing) return
        if (workers.isNotEmpty()) review?.gap()
        session.cancel()
        workers.values.forEach { it.cancel() }
        workers.clear()
        session = workerSession()
        freshCapture = true
        ruleStatus.value = null
        ui.value = emptyList()
        warning.value = null
        failed = false
    }

    @Synchronized fun close(ended: Boolean) {
        if (finishing) return
        finishing = true
        ruleStatus.value = null
        ui.value = emptyList()
        warning.value = null
        val job = session
        job.invokeOnCompletion { review?.finish() }
        if (ended && review != null && !failed) {
            // End-of-input flushes Silero. No service or recorder is held open.
            workers.values.forEach { it.close() }
            job.complete()
        } else {
            review?.gap()
            workers.values.forEach { it.cancel() }
            job.cancel()
        }
        workers.clear()
    }

    @Synchronized private fun fail(job: Job, message: String) {
        if (job !== session || !job.isActive) return
        failed = true
        review?.gap()
        session.cancel()
        if (finishing) return
        workers.values.forEach { it.cancel() }
        ruleStatus.value = null
        ui.value = emptyList()
        warning.value = "Not protected · $message"
        Log.w("GuardSpeech",message)
    }

    // Serialize both tracks without holding the recorder lock during regex work.
    private fun evaluateRules(job: Job, line: TranscriptLine) {
        fun active() = job === session && job.isActive && !finishing &&
            eligible() && !app.lockedForSpeech()
        synchronized(rules) {
            synchronized(this) {
                if (!active()) return
                if (freshCapture) {
                    rules.restartCapture()
                    freshCapture = false
                }
            }
            val summary = try {
                rules.evaluate(line) ?: return
            } catch (e: Exception) {
                Log.w("GuardRules", "Rules failed: " + e.javaClass.simpleName)
                "Not protected · Rule evaluation failed"
            }
            synchronized(this) {
                if (active()) ruleStatus.value = summary
            }
        }
    }

    @Synchronized fun accept(frame: AudioFrame) {
        if (finishing || failed || mode == SpeechMode.OFF || !session.isActive) return
        val job = session
        val channel = workers.getOrPut(frame.track) {
            val input = Channel<AudioFrame>(RATE * 8 / (FRAME / 2))
            val base = SystemClock.elapsedRealtime() - frame.tMs - 20L
            CoroutineScope(job + Dispatchers.Default).launch {
                try {
                    val system = mode == SpeechMode.SYSTEM ||
                        (mode == SpeechMode.AUTO && available(app) && frame.track != Track.RECEIVER)
                    val frames = input.receiveAsFlow()
                    // Publish once, before any debug comparison. Retry output is review-only.
                    fun publish(line: TranscriptLine) {
                        ensureActive()
                        val delayMs = (SystemClock.elapsedRealtime() - base - line.endMs).coerceAtLeast(0)
                        if (line.isFinal) evaluateRules(job, line)
                        if (BuildConfig.DEBUG) {
                            synchronized(this@LiveSpeech) {
                                if (job === session && job.isActive) {
                                    val visible = !finishing && eligible() && !app.lockedForSpeech()
                                    if (!visible) return
                                    Log.i("GuardSpeech","track=${line.speaker} startMs=${line.startMs} endMs=${line.endMs} final=${line.isFinal} delayMs=$delayMs")
                                    val tag = if (line.isFinal) "" else " · partial"
                                    ui.value = listOf("${line.speaker}$tag · $delayMs ms\n${line.text}")
                                }
                            }
                        }
                    }
                    val results = if (system) SystemTranscriber(app).transcribe(frames).map {
                        publish(it)
                        SpeechResult(it)
                    } else SherpaTranscriber(app.filesDir,review?.fastTrial == true)
                        .recognize(frames,review?.checkKeywords == true,::publish)
                    Log.i("GuardSpeech","track=${frame.track} engine=${if (system) "system" else "sherpa"}")
                    results.collect { result ->
                        if (BuildConfig.DEBUG && review != null) synchronized(this@LiveSpeech) {
                            if (job === session && job.isActive) {
                                val delay = (SystemClock.elapsedRealtime() - base - result.original.endMs).coerceAtLeast(0)
                                review.add(result.original,delay,result.checkedText,result.retried,result.possibleTerm)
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
