package kit

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.nio.ByteBuffer
import java.nio.ByteOrder

enum class EngineId(val label: String) {
    CLEAN("Clean capture"), OWN_VOICE("Your voice"), SPEAKER("Speaker mode")
}
enum class Track { CALLER, RECEIVER, MIXED }
data class AudioFrame(val track: Track, val pcm: ShortArray, val tMs: Long)
data class ProtectedCall(val id: String, val speakerRequested: Boolean,
                         val mixedHelper: Boolean = false, val stillEligible: () -> Boolean) {
    fun verify() { if (!stillEligible()) throw CancellationException("Call no longer eligible") }
}
interface CaptureEngine {
    val id: EngineId
    suspend fun isAvailable(): Boolean
    fun start(call: ProtectedCall): Flow<AudioFrame>
    suspend fun stop()
}

class EngineFailed(val engine: EngineId, message: String) : Exception(message)

class SilenceWatchdog(private val engine: EngineId, mixedHelper: Boolean = false) {
    private val expected = when (engine) {
        EngineId.CLEAN -> if (mixedHelper) setOf(Track.MIXED) else setOf(Track.CALLER,Track.RECEIVER)
        EngineId.OWN_VOICE -> setOf(Track.RECEIVER)
        EngineId.SPEAKER -> setOf(Track.MIXED)
    }
    private val counts = mutableMapOf<Track,Int>()
    private val zeros = mutableMapOf<Track,Int>()
    val complete get() = expected.all { counts[it] == RATE * 3 }
    fun accept(frame: AudioFrame) {
        val track = frame.track
        if (track !in expected || frame.pcm.size != FRAME/2)
            throw EngineFailed(engine,"Unexpected audio frame")
        val n = counts[track] ?: 0
        if (n >= RATE * 3) return
        val silent = (zeros[track] ?: 0) + frame.pcm.count { it.toInt() == 0 }
        zeros[track] = silent
        counts[track] = n + frame.pcm.size
        if (counts[track] == RATE * 3 && silent * 100L > RATE * 3 * 99L)
            throw EngineFailed(engine,"Silent $track · over 99% zeros in 3 seconds")
    }
}

class EngineSelector(engines: List<CaptureEngine>) {
    private val ordered = engines.sortedBy { it.id.ordinal }
    suspend fun select(call: ProtectedCall, skipped: Set<EngineId> = emptySet()): CaptureEngine? =
        ordered.firstOrNull { it.id !in skipped &&
            (it.id != EngineId.SPEAKER || call.speakerRequested) && it.isAvailable() }

    suspend fun collect(call: ProtectedCall, testing: Boolean,
                        started: (EngineId) -> Unit,
                        failed: suspend (EngineFailed) -> Unit,
                        signal: (EngineId) -> Unit,
                        consume: (EngineId, AudioFrame) -> Unit) {
        val tried = mutableSetOf<EngineId>()
        while (true) {
            call.verify()
            val engine = select(call,tried) ?: return
            tried += engine.id
            val watchdog = SilenceWatchdog(engine.id,call.mixedHelper)
            var passed = false
            var failure: EngineFailed? = null
            try {
                started(engine.id)
                engine.start(call).takeWhile { frame ->
                    call.verify()
                    consume(engine.id,frame)
                    watchdog.accept(frame)
                    if (!passed && watchdog.complete) {
                        passed = true
                        if (!testing) signal(engine.id)
                    }
                    !(testing && passed)
                }.collect()
                if (!passed || !testing) throw EngineFailed(engine.id,"Audio stopped unexpectedly")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                failure = EngineFailed(engine.id,e.message ?: e.javaClass.simpleName)
            } finally {
                withContext(NonCancellable) { engine.stop() }
            }
            call.verify()
            if (failure != null) failed(failure)
            else { signal(engine.id); return }
        }
    }
}

internal fun ByteArray.audio(track: Track, index: Long): AudioFrame {
    val pcm = ShortArray(FRAME / 2)
    ByteBuffer.wrap(this).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(pcm)
    return AudioFrame(track,pcm,index * 20)
}

class MicGate(private val testing: Boolean, private val changed: (Boolean) -> Unit) {
    var dropped = 0L
        private set
    private var interrupted = false
    private var awakeSamples = 0
    fun accept(blocked: Boolean, interactive: Boolean): Boolean {
        if (blocked != interrupted) {
            interrupted = blocked
            changed(blocked)
        }
        awakeSamples = if (blocked && interactive) awakeSamples + FRAME / 2 else 0
        if (blocked) {
            dropped++
            check(!testing && awakeSamples < RATE * 3) { "Android silenced the microphone" }
        }
        return !blocked
    }
}

// Soft compression with 4x small-signal gain, unity at full scale. Preserve exact zeros.
internal fun boostQuietAudio(pcm: ShortArray) {
    for (i in pcm.indices) {
        val x = pcm[i].toInt()
        pcm[i] = (x * 4L * 32768 / (32768 + 3 * kotlin.math.abs(x))).toShort()
    }
}

// Level whole passages, never infer speaker identity. Reference is the boosted caller
// RMS in OnePlus clip M. Smooth gain increases over successive 20 ms frames.
internal class MixedLeveler {
    private var gain = 1.0
    fun apply(pcm: ShortArray) {
        var peak = 0
        var energy = 0.0
        for (sample in pcm) {
            val x = sample.toInt()
            peak = maxOf(peak,kotlin.math.abs(x))
            energy += x * x
        }
        if (peak == 0) {
            gain = 1.0
            return
        }
        val rms = kotlin.math.sqrt(energy / pcm.size)
        val desired = kotlin.math.sqrt(2935.94 / rms).coerceIn(1.0,2.0)
        val headroom = maxOf(1.0,32767.0 / peak)
        val start = minOf(gain,headroom)
        gain = minOf(headroom,if (desired < start) desired else start + (desired - start) / 10)
        for (i in pcm.indices) {
            val scale = start + (gain - start) * (i + 1) / pcm.size
            pcm[i] = (pcm[i] * scale).toInt().coerceIn(-32768,32767).toShort()
        }
    }
}

fun automaticReady(id: EngineId, passed: Boolean, confirmed: Boolean, speakerAllowed: Boolean,
                   bothVoices: Boolean = false) =
    passed && confirmed && (id != EngineId.SPEAKER || speakerAllowed) &&
        (!bothVoices || id != EngineId.OWN_VOICE)

class VoiceEngine(override val id: EngineId, private val ready: () -> Boolean,
                  private val rebind: () -> Unit, private val route: suspend (Boolean) -> Unit,
                  private val gate: MicGate, private val boost: Boolean,
                  private val balance: Boolean = false) : CaptureEngine {
    init { require(id != EngineId.CLEAN) }
    private var switched = false
    override suspend fun isAvailable() = ready() && VoiceService.current != null
    override fun start(call: ProtectedCall) = flow {
        call.verify()
        val speaker = id == EngineId.SPEAKER
        val leveler = if (speaker && balance) MixedLeveler() else null
        if (speaker) {
            check(call.speakerRequested) { "Speaker not requested" }
            switched = true
            route(true)
        }
        call.verify()
        var voice = checkNotNull(VoiceService.current) { "Enable accessibility" }
        var index = 0L
        val track = if (speaker) Track.MIXED else Track.RECEIVER
        var reconnecting = false
        while (true) {
            call.verify()
            voice.frames(gate).collect { bytes ->
                call.verify()
                val frame = bytes.audio(track,index++ + gate.dropped)
                if (boost) boostQuietAudio(frame.pcm)
                leveler?.apply(frame.pcm)
                emit(frame)
            }
            check(!reconnecting) { "Accessibility repeatedly disconnected" }
            reconnecting = true
            rebind()
            voice = withTimeoutOrNull(3000) { VoiceService.connection.filterNotNull().first() }
                ?: error("Accessibility disconnected")
        }
    }.flowOn(Dispatchers.IO)
    override suspend fun stop() {
        if (switched) route(false)
        switched = false
    }
}

interface LocalBridge {
    fun connectedToWifi(): Boolean
    suspend fun prepare()
    suspend fun release()
    fun frames(call: ProtectedCall): Flow<AudioFrame>
}

class CleanEngine(private val bridge: LocalBridge, private val ready: () -> Boolean) : CaptureEngine {
    override val id = EngineId.CLEAN
    override suspend fun isAvailable() = ready() && bridge.connectedToWifi()
    override fun start(call: ProtectedCall) = flow {
        call.verify()
        bridge.prepare()
        call.verify()
        emitAll(bridge.frames(call))
    }.flowOn(Dispatchers.IO)
    override suspend fun stop() = bridge.release()
}
