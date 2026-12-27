package demo

import java.nio.ShortBuffer
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class PilotTimingTest {
    private val reference = listOf("request\totp\t-","advice\totp\tnever")
    private fun recording(vararg starts: Int): ShortBuffer {
        val pcm = ShortArray(1200 * 320) { 42 }
        for (start in starts) repeat(30 * 320) { pcm[start * 320 + it] = if (it % 2 == 0) 600 else -600 }
        return ShortBuffer.wrap(pcm)
    }

    @Test fun usesAudioTimeAndDoesNotConsumeReplay() {
        val buffer = recording(50,200,520,700)
        val rows = PilotTiming.draft(buffer,reference)
        assertEquals(0,buffer.position())
        assertEquals("1000\t1600\trequest\totp\t-",rows.first())
        assertEquals("10400\t11000\trequest\totp\t-",rows[2])
        assertEquals("15600\t24000\tnoise\t-\t-",rows.last())
        assertTrue(ReplayScore.report(rows,24000,emptyList()).contains("dropped=4/4"))
    }

    @Test fun refusesSilenceMissingTurnShortBreakOrTruncatedNoise() {
        for (bad in listOf(recording(),recording(50,200,520),recording(50,200,350,500),
            recording(50,200,520,1000))) {
            assertThrows(IllegalArgumentException::class.java) { PilotTiming.draft(bad, reference) }
        }
    }
}
