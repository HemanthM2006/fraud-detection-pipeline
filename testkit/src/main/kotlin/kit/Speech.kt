package kit

import android.content.Intent
import android.media.AudioFormat
import android.os.*
import android.speech.*
import android.speech.RecognizerIntent.*
import com.k2fsa.sherpa.onnx.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.update
import java.io.File
import java.nio.*

private fun samples(file: File): ByteArray {
    require(file.length() in 45..4_000_000L) { "Select a short PCM WAV up to 4 MB" }
    val data = decodeWave(file.readBytes())
    check(levels(data).passed) { "WAV failed silence check" }
    return data
}

suspend fun Kit.speech(file: File, second: File? = null) {
    check(!getSystemService(android.telecom.TelecomManager::class.java).isInCall) { "End the call before Test D" }
    transcript.value = ""
    val pcm = samples(file)
    val other = second?.let { samples(it) }
    suspend fun measure(label: String, data: ByteArray, run: suspend () -> String) {
        val start = SystemClock.elapsedRealtime()
        try {
            val text = run()
            require(text.isNotBlank()) { "No speech returned" }
            val ms = SystemClock.elapsedRealtime() - start
            transcript.update { "$it\n$label · $text" }
            log("$label · $ms ms · ${ms * 10L * RATE * 2 / data.size} ms per 10 s · ${text.length} characters")
        } catch (e: Throwable) {
            log("$label failed after ${SystemClock.elapsedRealtime() - start} ms · $e")
        }
    }
    val available = Build.VERSION.SDK_INT >= 31 && SpeechRecognizer.isOnDeviceRecognitionAvailable(this)
    log("On-device recognizer available=$available · hi-IN · API ${Build.VERSION.SDK_INT}")
    coroutineScope {
        listOfNotNull(file to pcm, if (second != null && other != null) second to other else null)
            .map { (f, data) ->
                launch {
                    measure("System ${f.name}", data) {
                        check(Build.VERSION.SDK_INT >= 33) { "WAV injection requires Android 13 or newer" }
                        check(available) { "On-device recognizer unavailable" }
                        recognize(data)
                    }
                }
            }.joinAll()
    }
    if (second == null) measure("Sherpa ${file.name}", pcm) { sherpa(pcm) }
}

@android.annotation.TargetApi(33)
private suspend fun Kit.recognize(data: ByteArray): String = withContext(Dispatchers.Main) {
    val recognizer = SpeechRecognizer.createOnDeviceSpeechRecognizer(this@recognize)
    val (read, write) = ParcelFileDescriptor.createPipe()
    val result = CompletableDeferred<String>()
    val segments = mutableListOf<String>()
    fun extract(bundle: Bundle?) = bundle?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
        ?.firstOrNull().orEmpty()
    try {
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                result.complete(extract(results).ifBlank { segments.joinToString(" ") })
            }
            override fun onSegmentResults(segmentResults: Bundle) { segments.add(extract(segmentResults)) }
            override fun onEndOfSegmentedSession() { result.complete(segments.joinToString(" ")) }
            override fun onError(error: Int) {
                val hint = when (error) {
                    12, 13 -> "Install offline Hindi (India) in system speech settings."
                    8 -> "Recognizer busy"
                    9 -> "Insufficient permissions"
                    else -> "Check offline Hindi and WAV input support"
                }
                result.completeExceptionally(IllegalStateException("SpeechRecognizer error $error. $hint"))
            }
            override fun onReadyForSpeech(params: Bundle?) = Unit
            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() = Unit
            override fun onPartialResults(partialResults: Bundle?) = Unit
            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })
        recognizer.startListening(Intent(ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(EXTRA_LANGUAGE, "hi-IN")
            putExtra(EXTRA_LANGUAGE_MODEL, LANGUAGE_MODEL_FREE_FORM)
            putExtra(EXTRA_PREFER_OFFLINE, true)
            putExtra(EXTRA_AUDIO_SOURCE, read)
            putExtra(EXTRA_AUDIO_SOURCE_ENCODING, AudioFormat.ENCODING_PCM_16BIT)
            putExtra(EXTRA_AUDIO_SOURCE_SAMPLING_RATE, RATE)
            putExtra(EXTRA_AUDIO_SOURCE_CHANNEL_COUNT, 1)
            putExtra(EXTRA_SEGMENTED_SESSION, EXTRA_AUDIO_SOURCE)
        })
        val writer = async(Dispatchers.IO) {
            runCatching { ParcelFileDescriptor.AutoCloseOutputStream(write).use { it.write(data) } }
        }
        withTimeout(95000) {
            val text = result.await()
            check(writer.isCompleted) { "Recognition ended before WAV input finished. Input may be unsupported." }
            writer.await().getOrThrow()
            text
        }
    } finally {
        recognizer.destroy()
        read.close()
        write.close()
    }
}

private fun Kit.sherpa(data: ByteArray): String {
    fun model(name: String): String {
        val f = File(directory, name)
        check(f.isFile && f.length() > 0) { "Missing local Whisper-Hinglish file ${f.path}" }
        return f.path
    }
    val config = OfflineModelConfig().apply {
        whisper = OfflineWhisperModelConfig(encoder = model("encoder.onnx"),
            decoder = model("decoder.onnx"), language = "hi", task = "transcribe")
        tokens = model("tokens.txt")
        numThreads = 2
    }
    val recognizer = OfflineRecognizer(null, OfflineRecognizerConfig(modelConfig = config))
    val input = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
    try {
        val parts = mutableListOf<String>()
        while (input.hasRemaining()) {
            val stream = recognizer.createStream()
            try {
                stream.acceptWaveform(FloatArray(minOf(input.remaining(), RATE * 30)) { input.get() / 32768f }, RATE)
                recognizer.decode(stream)
                parts.add(recognizer.getResult(stream).text)
            } finally { stream.release() }
        }
        return parts.joinToString(" ")
    } finally { recognizer.release() }
}
