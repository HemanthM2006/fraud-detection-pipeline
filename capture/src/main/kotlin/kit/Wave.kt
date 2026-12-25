package kit

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

const val RATE = 16000
const val FRAME = 640
const val SECONDS = 30

data class Levels(val peak: Int, val zeros: Int, val count: Int, val silenced: Boolean) {
    val passed get() = !silenced && count > 0 && zeros * 100L <= count * 99L
    override fun toString() = "${if (passed) "PASS" else "FAIL"} signal · peak $peak/32768 · " +
        "%.2f%% zeros · client silenced=$silenced".format(100.0 * zeros / count)
}

fun levels(pcm: ByteArray, silenced: Boolean = false): Levels {
    require(pcm.isNotEmpty() && pcm.size % 2 == 0)
    val samples = ByteBuffer.wrap(pcm).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
    var peak = 0
    var zeros = 0
    while (samples.hasRemaining()) {
        val x = abs(samples.get().toInt())
        if (x == 0) zeros++
        peak = maxOf(peak, x)
    }
    return Levels(peak, zeros, pcm.size / 2, silenced)
}

fun wave(pcm: ByteArray): ByteArray = waveHeader(pcm.size) + pcm

fun waveHeader(size: Int): ByteArray = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
    .put("RIFF".toByteArray()).putInt(36 + size).put("WAVEfmt ".toByteArray()).putInt(16)
    .putShort(1).putShort(1).putInt(RATE).putInt(RATE * 2).putShort(2).putShort(16)
    .put("data".toByteArray()).putInt(size).array()

fun decodeWave(bytes: ByteArray): ByteArray {
    val b = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
    fun tag() = String(ByteArray(4).also { b.get(it) }, Charsets.US_ASCII)
    require(tag() == "RIFF" && b.int == bytes.size - 8 && tag() == "WAVE") { "Invalid WAV header" }
    var valid = false
    while (b.remaining() >= 8) {
        val type = tag()
        val size = b.int
        require(size in 0..b.remaining()) { "Truncated WAV" }
        val end = b.position() + size
        if (type == "fmt ") {
            valid = size >= 16 && b.short.toInt() == 1 && b.short.toInt() == 1 &&
                b.int == RATE && b.int == RATE * 2 && b.short.toInt() == 2 && b.short.toInt() == 16
        }
        if (type == "data") {
            require(valid && size > 0 && size % 2 == 0) { "Expected 16 kHz mono PCM16 WAV" }
            return ByteArray(size).also { b.get(it) }
        }
        b.position(end + size % 2)
    }
    error("No WAV data")
}
