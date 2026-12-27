package speech

import kit.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class SpeechTest {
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
