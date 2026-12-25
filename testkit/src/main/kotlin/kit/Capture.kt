package kit

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.media.*
import android.view.accessibility.AccessibilityEvent
import java.io.*
import java.net.Socket
import android.os.Looper

class VoiceService : AccessibilityService() {
    companion object { @Volatile var current: VoiceService? = null }
    override fun onServiceConnected() { current = this }
    override fun onDestroy() { current = null; super.onDestroy() }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() = Unit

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
private fun withRecorders(sources: List<Int>, run: (List<AudioRecord>) -> Unit) {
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

private fun AudioRecord.frame(buffer: ByteArray, offset: Int): Boolean {
    var n = 0
    while (n < FRAME) {
        val read = read(buffer, offset + n, FRAME - n, AudioRecord.READ_BLOCKING)
        check(read > 0) { "AudioRecord.read returned $read" }
        n += read
    }
    return activeRecordingConfiguration?.isClientSilenced == true
}

// app_process entry point. Only the local shell process opens telephony sources.
object ShellAudio {
    @JvmStatic fun main(args: Array<String>) {
        check(android.os.Process.myUid() == 2000)
        Looper.prepare()
        Socket("127.0.0.1", args[0].toInt()).use { socket ->
            socket.soTimeout = 5000
            val out = DataOutputStream(socket.getOutputStream().buffered())
            out.writeUTF(args[1])
            out.flush()
            val input = DataInputStream(socket.getInputStream())
            check(input.readUTF() == args[2])
            val sources = if (args[3] == "mixed") listOf(MediaRecorder.AudioSource.VOICE_CALL)
                else listOf(MediaRecorder.AudioSource.VOICE_DOWNLINK, MediaRecorder.AudioSource.VOICE_UPLINK)
            try {
                withRecorders(sources) { records ->
                    val frame = ByteArray(FRAME)
                    repeat(args[4].toInt() * 50) {
                        records.forEach { rec ->
                            val muted = rec.frame(frame, 0)
                            out.writeByte(if (muted) 1 else 0)
                            out.write(frame)
                        }
                        out.flush()
                    }
                }
            } catch (e: Throwable) {
                out.writeByte(2)
                out.writeUTF(e.toString().take(400))
                out.flush()
            }
        }
    }
}
