package kit

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.media.*
import android.os.PowerManager
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import android.view.accessibility.AccessibilityEvent
import kotlinx.coroutines.flow.MutableStateFlow

class VoiceService : AccessibilityService() {
    companion object {
        internal val connection = MutableStateFlow<VoiceService?>(null)
        val current get() = connection.value
    }
    override fun onServiceConnected() { connection.value = this }
    override fun onDestroy() {
        connection.compareAndSet(this,null)
        super.onDestroy()
    }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() = Unit

    internal fun frames(gate: MicGate) = kotlinx.coroutines.flow.flow<ByteArray> {
        withRecorders(listOf(MediaRecorder.AudioSource.VOICE_RECOGNITION)) { records ->
            val frame = ByteArray(FRAME)
            val power = getSystemService(PowerManager::class.java)
            while (current === this@VoiceService) {
                currentCoroutineContext().ensureActive()
                val blocked = records.single().frame(frame, 0)
                if (gate.accept(blocked, !blocked || power.isInteractive)) emit(frame)
            }
            // A rebind releases the recorder before the engine checks the new service.
        }
    }

    fun capture(checkCall: () -> Unit): TrackData {
        val data = TrackData(SECONDS)
        withRecorders(listOf(MediaRecorder.AudioSource.VOICE_RECOGNITION)) { records ->
            repeat(SECONDS * 50) { index ->
                if (index % 10 == 0) {
                    check(current === this) { "Accessibility disconnected" }
                    checkCall()
                }
                data.silenced = records.single().frame(data.pcm, index * FRAME) || data.silenced
            }
        }
        return data
    }
}

class TrackData(seconds: Int) {
    val pcm = ByteArray(seconds * RATE * 2)
    var silenced = false
}

@SuppressLint("MissingPermission")
internal inline fun withRecorders(sources: List<Int>, run: (List<AudioRecord>) -> Unit) {
    val records = mutableListOf<AudioRecord>()
    try {
        for (source in sources) {
            val channel = AudioFormat.CHANNEL_IN_MONO
            val format = AudioFormat.ENCODING_PCM_16BIT
            val size = maxOf(FRAME * 16, AudioRecord.getMinBufferSize(RATE, channel, format))
            val rec = AudioRecord(source, RATE, channel, format, size)
            records.add(rec)
            check(rec.state == AudioRecord.STATE_INITIALIZED) { "Source $source failed to initialize" }
            rec.startRecording()
            check(rec.recordingState == AudioRecord.RECORDSTATE_RECORDING) { "Source $source failed to start" }
        }
        run(records)
    } finally {
        records.forEach { it.release() }
    }
}

internal fun AudioRecord.frame(buffer: ByteArray, offset: Int): Boolean {
    var n = 0
    while (n < FRAME) {
        val read = read(buffer, offset + n, FRAME - n, AudioRecord.READ_BLOCKING)
        check(read > 0) { "AudioRecord.read returned $read" }
        n += read
    }
    return activeRecordingConfiguration?.isClientSilenced == true
}
