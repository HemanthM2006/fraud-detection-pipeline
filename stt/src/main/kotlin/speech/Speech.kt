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

internal fun segments(dir: File, frames: Flow<AudioFrame>) = flow {
    val config = SileroVadModelConfig(model = File(dir,"silero_vad.onnx").path, maxSpeechDuration = 8f)
    val vad = Vad(null,VadModelConfig(sileroVadModelConfig = config, sampleRate = RATE))
    val window = FloatArray(config.windowSize)
    var used = 0
    var origin = 0L
    var next = -1L
    var track: Track? = null
    suspend fun drain() {
        while (!vad.empty()) {
            val segment = vad.front()
            vad.pop()
            val pcm = segment.samples
            for (i in pcm.indices step RATE * 8) {
                val part = pcm.copyOfRange(i,minOf(i + RATE * 8,pcm.size))
                if (part.any { it != 0f }) emit(Utterance(checkNotNull(track),
                    origin + (segment.start + i) * 1000 / RATE,part))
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
                used = 0
                origin = frame.tMs
            }
            next = frame.tMs + 20
            for (x in frame.pcm) {
                window[used++] = x / 32768f
                if (used == window.size) {
                    vad.acceptWaveform(window)
                    used = 0
                    drain()
                }
            }
        }
        if (used > 0) {
            window.fill(0f,used)
            vad.acceptWaveform(window)
        }
        vad.flush()
        drain()
    } finally { vad.release() }
}

class SherpaTranscriber(private val dir: File) : Transcriber {
    override fun transcribe(frames: Flow<AudioFrame>) = flow {
        Models.verify(dir)
        val model = OfflineModelConfig().apply {
            whisper = OfflineWhisperModelConfig(encoder = File(dir,"encoder.onnx").path,
                decoder = File(dir,"decoder.onnx").path, language = "hi", task = "transcribe")
            tokens = File(dir,"tokens.txt").path
            numThreads = 2
        }
        var recognizer: OfflineRecognizer? = null
        try {
            segments(dir,frames).buffer(4).collect { part ->
                currentCoroutineContext().ensureActive()
                val engine = recognizer ?: OfflineRecognizer(null, OfflineRecognizerConfig(modelConfig = model))
                    .also { recognizer = it }
                val stream = engine.createStream()
                val text = try {
                    stream.acceptWaveform(part.samples,RATE)
                    engine.decode(stream)
                    Normalizer.normalize(engine.getResult(stream).text)
                } finally { stream.release() }
                if (text.isNotBlank()) emit(TranscriptLine(part.track,text,part.start,part.end,true))
            }
        } finally { recognizer?.release() }
    }.flowOn(Dispatchers.Default)
}
