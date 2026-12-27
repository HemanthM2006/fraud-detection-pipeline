package speech

import kit.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class SpeechTest {
    @Test fun retainsRealEdgesWithoutReplayingPriorSpeech() {
        val context = SpeechContext(2)
        val input = FloatArray(16) { it.toFloat() }
        context.push(input)
        val (from,part) = context.extend(3,input.copyOfRange(3,7))
        assertEquals(1L,from)
        assertArrayEquals(input.copyOfRange(1,9),part)
        assertEquals(9L,context.extend(10,input.copyOfRange(10,13)).first)
        context.clear()
        context.push(floatArrayOf(1f,2f))
        assertArrayEquals(floatArrayOf(1f,2f),context.extend(0,floatArrayOf(1f)).second)
    }
    @Test fun splitDoesNotDecodeAnIsolatedTrailingSample() {
        val input = FloatArray(RATE*8+1) { it.toFloat() }
        val parts = splitSpeech(input).toList()
        assertEquals(2,parts.size)
        assertEquals(4*RATE,parts.last().first)
        assertArrayEquals(input,parts.first().second + parts.last().second)
    }
    @Test fun postVadLevelingPreservesZerosAndPolarity() {
        val pcm = floatArrayOf(-0.125f,0f,0.25f)
        pcm.levelForWhisper()
        assertArrayEquals(floatArrayOf(-0.5f,0f,1f),pcm)
        val zeros = FloatArray(320)
        zeros.levelForWhisper()
        assertArrayEquals(FloatArray(320),zeros)
    }
    @Test fun mechanicalOnly() {
        assertEquals("nahin kya? 42",Normalizer.clean("  NAHIN, kya?  42! "))
        assertEquals("one two",Normalizer.clean("One TWO."))
        assertTrue(Normalizer.status.contains("unverified"))
    }
    @Test fun missingOrChangedModelFailsClosed(@TempDir dir: File) {
        assertThrows(IllegalStateException::class.java) { Models.verify(dir) }
        File(dir,"silero_vad.onnx").writeText("invalid")
        assertThrows(IllegalStateException::class.java) { Models.verify(dir,false) }
    }
    @Test fun fakeRecognizerPreservesMixAndTiming() = runBlocking {
        val frames = flowOf(AudioFrame(Track.MIXED,ShortArray(320),40L))
        val fake = object : Transcriber {
            override fun transcribe(frames: Flow<AudioFrame>) = frames.transform {
                emit(TranscriptLine(it.track,"hi",it.tMs,it.tMs+20,false))
                emit(TranscriptLine(it.track,"hi there",it.tMs,it.tMs+20,true))
            }
        }
        val result = fake.transcribe(frames).toList()
        assertEquals(listOf(false,true),result.map { it.isFinal })
        assertTrue(result.all { it.speaker == Track.MIXED && it.startMs == 40L && it.endMs == 60L })
    }
}
