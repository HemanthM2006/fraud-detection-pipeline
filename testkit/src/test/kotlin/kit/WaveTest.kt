package kit

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class WaveTest {
    private fun signal(nonzero: Int) = ByteArray(2000).also { a ->
        repeat(nonzero) { a[it * 2 + 1] = 0x80.toByte() }
    }
    @Test fun silence() = assertFalse(levels(signal(0)).passed)
    @Test fun over99() = assertFalse(levels(signal(9)).passed)
    @Test fun exactly99() = assertTrue(levels(signal(10)).passed)
    @Test fun muted() = assertFalse(levels(signal(900), true).passed)
    @Test fun negativePeak() = assertEquals(32768, levels(signal(1)).peak)
    @Test fun roundTrip() {
        val pcm = ByteArray(RATE * 2 * SECONDS) { it.toByte() }
        assertEquals(960044, wave(pcm).size)
        assertArrayEquals(pcm, decodeWave(wave(pcm)))
    }
    @Test fun wrongRate() {
        assertThrows(IllegalArgumentException::class.java) { decodeWave(wave(signal(2)).also { it[24] = 0 }) }
    }
    @Test fun truncated() {
        assertThrows(IllegalArgumentException::class.java) { decodeWave(wave(signal(2)).copyOf(60)) }
    }
}
