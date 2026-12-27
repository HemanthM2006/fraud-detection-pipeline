package demo

import android.util.Log
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kit.AudioFrame
import kit.Track
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import speech.SherpaTranscriber

class KeywordReplayTest {
    // Synthetic benchmark only. No call fixtures, files written, or recognized text logged.
    @Test fun syntheticKeywords() = replay(false)
    @Test fun fastKeywords() = replay(true)

    private fun replay(fast: Boolean) {
        assumeTrue(InstrumentationRegistry.getArguments().getString("synthetic") == "true")
        val dir = InstrumentationRegistry.getInstrumentation().targetContext.filesDir
        val decoder = SherpaTranscriber(dir,fast)
        val expected = listOf("otp","otp","pin","password","upi pin","cvv","pin","otp",null,null)
        val frames = flow {
            var ms = 0L
            suspend fun frame(samples: ShortArray) {
                emit(AudioFrame(Track.MIXED,samples,ms))
                ms += 20
            }
            val random = kotlin.random.Random(42)
            repeat(500) { frame(ShortArray(320)) }
            repeat(500) { frame(ShortArray(320) { 42 }) }
            repeat(500) { frame(ShortArray(320) { random.nextInt(-8192,8192).toShort() }) }
            repeat(20) { i ->
                ms = 40000L + i * 10000L
                val bytes = File(dir,"keyword-test/$i.wav").readBytes()
                val start = bytes.toString(Charsets.ISO_8859_1).indexOf("data")+8
                require(start >= 8 && bytes.size-start in 2..200000)
                val pcm = ByteBuffer.wrap(bytes,start,bytes.size-start).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                while (pcm.hasRemaining()) frame(ShortArray(320).also { pcm.get(it,0,minOf(320,pcm.remaining())) })
                repeat(75) { frame(ShortArray(320)) }
            }
        }
        val seen = mutableSetOf<Int>()
        val raw = mutableSetOf<Int>()
        val checked = mutableSetOf<Int>()
        val hints = mutableSetOf<Int>()
        val retries = mutableSetOf<Int>()
        val live = java.util.concurrent.ConcurrentLinkedQueue<speech.TranscriptLine>()
        val start = android.os.SystemClock.elapsedRealtime()
        runBlocking {
            decoder.recognize(frames,true) { live.add(it) }.collect { result ->
                assertEquals(result.original,live.poll())
                assertTrue("Non-speech output",result.original.startMs >= 40000)
                val i = ((result.original.startMs - 40000)/10000).toInt()
                seen += i
                if (result.retried) retries += i
                val keyword = expected[i%10]
                val original = result.original.text
                val candidate = result.checkedText ?: original
                if (keyword == null) {
                    assertNull(result.possibleTerm)
                    assertNull(result.checkedText)
                    assertFalse(Regex("""\b(otp|pin|password|cvv|upi)\b""").containsMatchIn(candidate))
                } else {
                    result.possibleTerm?.let {
                        assertEquals(keyword.substringAfterLast(' '),it.lowercase())
                        hints += i
                    }
                    val pattern = Regex("""\b$keyword\b""")
                    if (pattern.containsMatchIn(original)) raw += i
                    if (pattern.containsMatchIn(candidate)) checked += i
                }
            }
        }
        val elapsed = android.os.SystemClock.elapsedRealtime() - start
        Log.i("KeywordTrial","fast=$fast elapsedMs=$elapsed samples=${seen.size} retries=$retries baseline=$raw checked=$checked hints=$hints")
        assertTrue(live.isEmpty())
        assertEquals(20,seen.size)
        assertTrue(checked.containsAll(raw))
        if (fast) {
            assertTrue(retries.isEmpty() && hints.isEmpty())
            assertEquals(raw,checked)
            assertTrue(raw.size >= 11)
            return
        }
        assertTrue(checked.size > raw.size)
        assertTrue((hints - checked).isNotEmpty())
    }
}
