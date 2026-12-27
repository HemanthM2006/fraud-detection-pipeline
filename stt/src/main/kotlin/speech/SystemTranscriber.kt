package speech

import android.content.Context
import android.content.Intent
import android.media.AudioFormat
import android.os.*
import android.speech.*
import android.speech.RecognizerIntent.*
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kit.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

enum class SpeechMode(val label: String) {
    OFF("Off"), AUTO("Automatic"), SYSTEM("System"), SHERPA("Offline model")
}

fun available(context: Context) = Build.VERSION.SDK_INT >= 33 &&
    SpeechRecognizer.isOnDeviceRecognitionAvailable(context)

class SystemTranscriber(private val context: Context) : Transcriber {
    override fun transcribe(frames: Flow<AudioFrame>) = flow {
        check(Build.VERSION.SDK_INT >= 33 && available(context)) {
            "On-device audio input unavailable · Select Offline model"
        }
        Models.verify(context.filesDir,offline=false)
        segments(context.filesDir,frames).buffer(4).collect { part ->
            emitAll(recognize(part))
        }
    }.flowOn(Dispatchers.Default)

    @android.annotation.TargetApi(33)
    private fun recognize(part: Utterance): Flow<TranscriptLine> = channelFlow {
        val recognizer = SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
        val (read,write) = ParcelFileDescriptor.createPipe()
        val done = CompletableDeferred<Unit>()
        var segmented = false
        val listener = object : RecognitionListener {
            fun publish(bundle: Bundle?, final: Boolean) {
                val raw = bundle?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull() ?: return
                val text = Normalizer.normalize(raw)
                if (text.isNotEmpty()) trySend(TranscriptLine(part.track,text,part.start,part.end,final))
            }
            override fun onPartialResults(partialResults: Bundle?) = publish(partialResults,false)
            override fun onSegmentResults(segmentResults: Bundle) {
                segmented = true
                publish(segmentResults,true)
            }
            override fun onResults(results: Bundle?) {
                if (!segmented) publish(results,true)
                done.complete(Unit)
            }
            override fun onEndOfSegmentedSession() { done.complete(Unit) }
            override fun onError(error: Int) {
                done.completeExceptionally(IllegalStateException(when(error) {
                    12,13 -> "Install offline Hindi (India) in system speech settings or choose Offline model"
                    else -> "On-device recognition error $error · Select Offline model"
                }))
            }
            override fun onReadyForSpeech(params: Bundle?) = Unit
            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() = Unit
            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        }
        try {
            recognizer.setRecognitionListener(listener)
            recognizer.startListening(Intent(ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(EXTRA_LANGUAGE,"hi-IN")
                putExtra(EXTRA_LANGUAGE_MODEL,LANGUAGE_MODEL_FREE_FORM)
                putExtra(EXTRA_PREFER_OFFLINE,true)
                putExtra(EXTRA_PARTIAL_RESULTS,true)
                putExtra(EXTRA_AUDIO_SOURCE,read)
                putExtra(EXTRA_AUDIO_SOURCE_ENCODING,AudioFormat.ENCODING_PCM_16BIT)
                putExtra(EXTRA_AUDIO_SOURCE_SAMPLING_RATE,RATE)
                putExtra(EXTRA_AUDIO_SOURCE_CHANNEL_COUNT,1)
                putExtra(EXTRA_SEGMENTED_SESSION,EXTRA_AUDIO_SOURCE)
            })
            val writer = async(Dispatchers.IO) {
                val pcm = ByteBuffer.allocate(part.samples.size*2).order(ByteOrder.LITTLE_ENDIAN)
                part.samples.forEach { pcm.putShort((it * 32768f).toInt().toShort()) }
                ParcelFileDescriptor.AutoCloseOutputStream(write).use { it.write(pcm.array()) }
            }
            check(withTimeoutOrNull(95000) { done.await(); true } == true) { "Speech service timed out" }
            check(writer.isCompleted) { "System speech ended before audio finished" }
            writer.await()
        } finally {
            recognizer.destroy()
            read.close()
            write.close()
        }
    }.flowOn(Dispatchers.Main.immediate)
}
