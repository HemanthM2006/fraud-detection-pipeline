package demo

import android.content.Context
import kit.*
import java.io.*

class DebugTracks(private val context: Context, private val enabled: Boolean) : Closeable {
    private val start = System.currentTimeMillis()
    private val files = mutableMapOf<String,RandomAccessFile>()
    fun write(engine: EngineId, frame: AudioFrame) {
        if (!enabled) return
        val key = "$start-$engine-${frame.track}.wav"
        val file = files.getOrPut(key) {
            val dir = File(context.filesDir,"audio-tests")
            check(dir.isDirectory || dir.mkdirs()) { "Cannot create debug audio folder" }
            RandomAccessFile(File(dir,key),"rw").apply { write(waveHeader(0)) }
        }
        val bytes = ByteArray(FRAME)
        java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN).asShortBuffer().put(frame.pcm)
        file.write(bytes)
    }
    override fun close() {
        var problem: IOException? = null
        for (file in files.values) try {
            file.use { it.seek(0); it.write(waveHeader((it.length()-44).toInt())) }
        } catch (e: IOException) { problem = e }
        problem?.let { throw it }
    }
}
