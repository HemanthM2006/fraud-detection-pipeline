package demo

import android.os.SystemClock
import android.util.Log
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kit.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.junit.*
import speech.*

class SpeechReplayTest {
    @Test fun originalNonSpeechRegression() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        Assume.assumeTrue(Models.hashes.keys.all { File(app.filesDir,it).isFile })
        // Phase 1 fixture.wav contained 16,000 identical PCM16 samples of value 42.
        val frames = flow {
            repeat(50) { emit(AudioFrame(Track.MIXED,ShortArray(320) { 42 },20L*it)) }
        }
        runBlocking { Assert.assertEquals(0,SherpaTranscriber(app.filesDir).transcribe(frames).count()) }
        if (android.os.Build.VERSION.SDK_INT < 33) Assert.assertFalse(available(app))
    }

    @Test fun icu() {
        Assert.assertEquals("namaste?",Normalizer.normalize("नमस्ते?"))
    }

    // Only run when the operator explicitly supplies the consented local recording.
    @Test fun localReplay() {
        val name = InstrumentationRegistry.getArguments().getString("fixture")
        Assume.assumeTrue(name != null)
        require(name!!.matches(Regex("[0-9]+-SPEAKER-MIXED.wav")))
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        val dir = app.filesDir
        val output = File(app.cacheDir,"review.transcript.tsv")
        output.delete()
        val decoder = SherpaTranscriber(dir)
        runBlocking {
            val random = kotlin.random.Random(42)
            for (kind in listOf("silence","constant","noise")) {
                val negative = flow {
                    repeat(500) { i ->
                        emit(AudioFrame(Track.MIXED,ShortArray(320) {
                            when (kind) {
                                "constant" -> 1000
                                "noise" -> random.nextInt(-8192,8192).toShort()
                                else -> 0
                            }
                        },i * 20L))
                    }
                }
                val count = decoder.transcribe(negative).count()
                Log.i("GuardReplay","$kind lines=$count")
                Assert.assertEquals(kind,0,count)
            }
            val pcm = ByteBuffer.wrap(decodeWave(File(dir,"audio-tests/$name").readBytes()))
                .order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
            val seconds = pcm.remaining().toDouble()/RATE
            val frames = flow {
                var time = 0L
                while (pcm.hasRemaining()) {
                    emit(AudioFrame(Track.MIXED,ShortArray(320).also { pcm.get(it) },time))
                    time += 20
                }
            }
            val start = SystemClock.elapsedRealtime()
            var count = 0
            output.bufferedWriter().use { out ->
                decoder.transcribe(frames).collect { line ->
                    check(line.speaker == Track.MIXED && line.isFinal && line.endMs - line.startMs in 1..8000)
                    out.appendLine("${line.startMs}\t${line.endMs}\t${line.text}")
                    count++
                    Log.i("GuardReplay","MIXED segment=$count endMs=${line.endMs} elapsedMs=${SystemClock.elapsedRealtime()-start}")
                }
            }
            val ms = SystemClock.elapsedRealtime()-start
            Log.i("GuardReplay","done lines=$count ms=$ms msPer10s=${(ms*10/seconds).toLong()}")
            check(count > 0) { "No speech detected on positive control" }
        }
    }
}
