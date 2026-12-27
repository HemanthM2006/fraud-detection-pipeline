package speech

import android.icu.text.Transliterator
import com.k2fsa.sherpa.onnx.*
import java.io.File
import java.security.MessageDigest
import kit.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

interface Transcriber { fun transcribe(frames: Flow<AudioFrame>): Flow<TranscriptLine> }
data class TranscriptLine(val speaker: Track, val text: String, val startMs: Long, val endMs: Long, val isFinal: Boolean)

object Normalizer {
    const val status = "Normalizer unverified · No shared word or number table"
    private val latin = ThreadLocal.withInitial {
        Transliterator.getInstance("Devanagari-Latin; Latin-ASCII")
    }
    fun normalize(input: String): String = clean(latin.get()!!.transliterate(input))
    internal fun clean(text: String) = text.lowercase().replace(Regex("[\\p{P}&&[^?]]"),"")
        .trim().replace(Regex("\\s+")," ")
}

object Models {
    val hashes = mapOf(
        "silero_vad.onnx" to "9e2449e1087496d8d4caba907f23e0bd3f78d91fa552479bb9c23ac09cbb1fd6",
        "encoder.onnx" to "817f10919051ba8c784935a54da22683fceefd45a8c3547e68369204fc36c5ff",
        "decoder.onnx" to "19e88530a38a00af1744bc2c9340e72d4687f017e19b37b1b6c69c2b5128fc12",
        "tokens.txt" to "b34b360dbb493e781e479794586d661700670d65564001f23024971d1f2fa126"
    )
    fun verify(dir: File, offline: Boolean = true, progress: (String) -> Unit = {}) {
        for ((name, expected) in hashes) {
            if (!offline && name != "silero_vad.onnx") continue
            val file = File(dir,name)
            progress("Checking $name")
            check(file.isFile) { "Missing speech model · $name" }
            val digest = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { input ->
                val buffer = ByteArray(65536)
                while (true) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    digest.update(buffer,0,n)
                }
            }
            check(digest.digest().joinToString("") { "%02x".format(it) } == expected) { "Checksum failed · $name" }
        }
    }
}

internal data class Utterance(val track: Track, val start: Long, val samples: FloatArray) {
    val end get() = start + samples.size * 1000L / RATE
}

// Keep the real PCM already consumed by Silero while it was deciding whether speech
// had ended. No extra wait, and no context crosses a gap or a previous utterance.
internal class SpeechContext(private val padding: Int) {
    private val ring = FloatArray(RATE * 8 + padding * 3)
    private var written = 0L
    private var consumed = 0L
    fun clear() { written = 0; consumed = 0 }
    fun push(samples: FloatArray, length: Int = samples.size) {
        for (i in 0 until length) {
            ring[(written % ring.size).toInt()] = samples[i]
            written++
        }
    }
    fun extend(start: Long, speech: FloatArray): Pair<Long,FloatArray> {
        val end = start + speech.size
        val from = maxOf(0L,consumed,start - padding,written - ring.size)
        val until = minOf(written,end + padding)
        consumed = until
        if (from >= until || from > start) return start to speech
        return from to FloatArray((until - from).toInt()) { ring[((from + it) % ring.size).toInt()] }
    }
}

internal fun splitSpeech(samples: FloatArray): Sequence<Pair<Int,FloatArray>> = sequence {
    // Avoid orphaning a final syllable in a tiny second decode.
    val limit = RATE * 8
    val count = (samples.size + limit - 1) / limit
    for (i in 0 until count) {
        val from = i * samples.size / count
        val end = (i + 1) * samples.size / count
        yield(from to if (count == 1) samples else samples.copyOfRange(from,end))
    }
}

internal fun FloatArray.levelForWhisper() {
    // Only after the VAD accepted speech. The raw recording and VAD input stay unchanged.
    val peak = maxOfOrNull { kotlin.math.abs(it) } ?: return
    if (peak > 0f) for (i in indices) this[i] /= peak
}

internal fun segments(dir: File, frames: Flow<AudioFrame>) = flow {
    val config = SileroVadModelConfig(model = File(dir,"silero_vad.onnx").path, maxSpeechDuration = 8f)
    val vad = Vad(null,VadModelConfig(sileroVadModelConfig = config, sampleRate = RATE))
    val window = FloatArray(config.windowSize)
    val context = SpeechContext((config.minSilenceDuration * RATE).toInt())
    var activeSamples = 0
    var used = 0
    var origin = 0L
    var next = -1L
    var track: Track? = null
    suspend fun drain() {
        while (!vad.empty()) {
            val segment = vad.front()
            vad.pop()
            val (offset,pcm) = context.extend(segment.start,segment.samples)
            for ((i,part) in splitSpeech(pcm)) {
                if (part.any { it != 0f }) emit(Utterance(checkNotNull(track),
                    origin + (offset + i) * 1000 / RATE,part))
            }
        }
    }
    try {
        frames.collect { frame ->
            require(frame.pcm.size == FRAME / 2)
            if (track == null) track = frame.track
            check(track == frame.track) { "Use one transcriber per track" }
            if (frame.tMs != next) {
                if (next >= 0) vad.reset()
                context.clear()
                activeSamples = 0
                used = 0
                origin = frame.tMs
            }
            next = frame.tMs + 20
            for (x in frame.pcm) {
                window[used++] = x / 32768f
                if (used == window.size) {
                    context.push(window)
                    vad.acceptWaveform(window)
                    activeSamples = if (vad.isSpeechDetected()) activeSamples + used else 0
                    if (activeSamples >= 8 * RATE) {
                        vad.flush()
                        activeSamples = 0
                    }
                    used = 0
                    drain()
                }
            }
        }
        if (used > 0) {
            context.push(window,used)
            window.fill(0f,used)
            vad.acceptWaveform(window)
        }
        vad.flush()
        drain()
    } finally { vad.release() }
}

data class SpeechResult(val original: TranscriptLine, val checkedText: String? = null,
                        val retried: Boolean = false, val possibleTerm: String? = null)

// Stretch only a private copy of an already accepted short utterance to 0.8x.
// Never alter the VAD input, the original timestamps or the first two decodes.
internal fun FloatArray.retrySamples(): FloatArray = FloatArray(size * 5 / 4) { index ->
    val left = index * 4 / 5
    val fraction = (index * 4 % 5) / 5f
    this[left] * (1f - fraction) + this[minOf(left + 1,lastIndex)] * fraction
}

class SherpaTranscriber(private val dir: File, private val fastTrial: Boolean = false) : Transcriber {
    private fun decode(engine: OfflineRecognizer, samples: FloatArray, english: Boolean): String {
        val stream = engine.createStream()
        return try {
            if (english) stream.setOption("language","en")
            stream.acceptWaveform(samples,RATE)
            engine.decode(stream)
            Normalizer.normalize(engine.getResult(stream).text)
        } finally { stream.release() }
    }

    override fun transcribe(frames: Flow<AudioFrame>) = recognize(frames,false).map { it.original }

    fun recognize(frames: Flow<AudioFrame>, checkKeywords: Boolean,
                  onOriginal: (TranscriptLine) -> Unit = {}) = flow {
        Models.verify(dir)
        val model = OfflineModelConfig().apply {
            whisper = OfflineWhisperModelConfig(encoder = File(dir,"encoder.onnx").path,
                decoder = File(dir,"decoder.onnx").path, language = "hi", task = "transcribe")
            // Decoder padding only. Keep all PCM and the Silero boundaries unchanged.
            if (fastTrial) whisper.tailPaddings = 500
            tokens = File(dir,"tokens.txt").path
            numThreads = minOf(4,Runtime.getRuntime().availableProcessors())
        }
        // Prepare once at track start instead of loading weights after the first sentence.
        val engine = OfflineRecognizer(null, OfflineRecognizerConfig(modelConfig = model))
        try {
            segments(dir,frames).buffer(4).collect { part ->
                currentCoroutineContext().ensureActive()
                part.samples.levelForWhisper()
                val raw = decode(engine,part.samples,false)
                if (raw.isBlank()) return@collect
                val original = TranscriptLine(part.track,raw,part.start,part.end,true)
                currentCoroutineContext().ensureActive()
                onOriginal(original)
                if (!checkKeywords || fastTrial) {
                    emit(SpeechResult(original))
                    return@collect
                }
                val first = KeywordCheck.joinLetters(raw)
                val retry = part.samples.size <= 5 * RATE && KeywordCheck.needsRetry(first)
                var term: String? = null
                val text = if (retry) {
                    currentCoroutineContext().ensureActive()
                    val second = KeywordCheck.joinLetters(decode(engine,part.samples,true))
                    val suggestion = KeywordCheck.choose(first,second)
                    if (suggestion == raw && KeywordCheck.canSuggestTerm(first)) {
                        term = KeywordCheck.possibleTerm(first,second)
                        if (term == null && part.samples.size <= 4 * RATE && second.none(Char::isDigit)) {
                            currentCoroutineContext().ensureActive()
                            val slower = KeywordCheck.joinLetters(decode(engine,part.samples.retrySamples(),true))
                            term = KeywordCheck.possibleTerm(first,slower)
                        }
                    }
                    suggestion
                } else first
                currentCoroutineContext().ensureActive()
                emit(SpeechResult(original,text.takeIf { it != raw },retry,term))
            }
        } finally { engine.release() }
    }.flowOn(Dispatchers.Default)
}
