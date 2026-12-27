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
    private fun report(message: String) {
        Log.i("GuardReplay",message)
        InstrumentationRegistry.getInstrumentation().sendStatus(0,android.os.Bundle().apply {
            putString(android.app.Instrumentation.REPORT_KEY_STREAMRESULT,"\n$message\n")
        })
    }

    // Independent of the model. Review the private draft before promoting it to a score file.
    @Test fun pilotDraft() {
        val args = InstrumentationRegistry.getArguments()
        val alias = args.getString("pilot")
        Assume.assumeTrue(alias != null)
        val take = PilotTake.valueOf(requireNotNull(alias))
        val split = take.split
        take.checkAccess(split,args.getString("frozen") == "true")
        val name = requireNotNull(args.getString("fixture"))
        require(name.matches(Regex("[0-9]+-SPEAKER-MIXED[.]wav")))
        val inst = InstrumentationRegistry.getInstrumentation()
        val dir = File(inst.targetContext.filesDir,"audio-tests")
        val marker = File(dir,"$name.pilot")
        require(!marker.exists() || marker.readText() == take.name) { "Recording already assigned to another take" }
        require(listOf("tune","heldout").none {
            File(dir,"$name.$it.tsv").exists() || File(dir,"$name.$it.tsv.draft").exists()
        }) { "Recording already annotated" }
        if (marker.createNewFile()) marker.writeText(take.name)
        val reference = inst.context.assets.open("pilot.tsv").bufferedReader().use { it.readLines() }
        require(reference.size == 16)
        val pcm = ByteBuffer.wrap(decodeWave(File(dir,name).readBytes()))
            .order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
        val draft = PilotTiming.draft(pcm,reference)
        val file = File(dir,"$name.$split.tsv.draft")
        check(file.createNewFile()) { "Draft already exists" }
        file.writeText(draft.joinToString("\n",postfix="\n"))
        report("Pilot $alias first=${take.firstReader} split=$split draft rows=${draft.size}. Check timing before scoring.")
        // Display only timing ranges, never reference words or transcript text.
        report(draft.mapIndexed { i, row ->
            val (start, end) = row.split('\t')
            "${i+1}=$start-$end"
        }.joinToString(" "))
    }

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
        Assume.assumeTrue(InstrumentationRegistry.getArguments().getString("pilot") == null)
        val name = InstrumentationRegistry.getArguments().getString("fixture")
        Assume.assumeTrue(name != null)
        require(name!!.matches(Regex("[0-9]+-SPEAKER-MIXED[.]wav")))
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        val dir = app.filesDir
        val output = File(app.cacheDir,"review.transcript.tsv")
        val args = InstrumentationRegistry.getArguments()
        val split = args.getString("score")
        val inspect = args.getString("inspectTune")?.let { PilotTake.valueOf(it) }
        if (inspect != null) {
            require(split == null)
            inspect.checkAccess("tune",false)
        }
        require(split == null || split == "tune" || split == "heldout")
        val marker = File(dir,"audio-tests/$name.pilot")
        val take = if (marker.exists()) PilotTake.valueOf(marker.readText()) else null
        require(split == null || take != null) { "Missing pilot assignment" }
        take?.checkAccess(split,args.getString("frozen") == "true")
        val mode = args.getString("mode") ?: "standard"
        require(mode == "standard" || mode == "fast")
        val assigned = listOf("tune","heldout").filter { File(dir,"audio-tests/$name.$it.tsv").exists() }
        require(listOf("tune","heldout").none { File(dir,"audio-tests/$name.$it.tsv.draft").exists() }) {
            "Review draft before running replay"
        }
        require(assigned == listOfNotNull(split)) { "Missing, conflicting or wrong split annotation" }
        val labels = split?.let { File(dir,"audio-tests/$name.$it.tsv").readLines() }
        val legacy = labels == null && inspect == null
        if (legacy && output.exists()) check(output.delete()) { "Cannot clear old review" }
        val live = args.getString("liveMs")?.split(',')?.map { it.toLong() }.orEmpty()
        require(live.isEmpty() || (mode == "fast" && labels != null)) { "Pilot live delays belong to fast only" }
        val results = mutableListOf<TranscriptLine>()
        val decoder = SherpaTranscriber(dir,fastTrial = mode == "fast")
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
                    val samples = ShortArray(320)
                    pcm.get(samples,0,minOf(samples.size,pcm.remaining()))
                    emit(AudioFrame(Track.MIXED,samples,time))
                    time += 20
                }
            }
            val start = SystemClock.elapsedRealtime()
            var count = 0
            val writer = if (legacy) output.bufferedWriter() else null
            writer.use { out ->
                decoder.transcribe(frames).collect { line ->
                    check(line.speaker == Track.MIXED && line.isFinal && line.endMs - line.startMs in 1..8000)
                    if (out != null) out.appendLine("${line.startMs}\t${line.endMs}\t${line.text}")
                    else results += line
                    count++
                    Log.i("GuardReplay","MIXED segment=$count endMs=${line.endMs} elapsedMs=${SystemClock.elapsedRealtime()-start}")
                }
            }
            val ms = SystemClock.elapsedRealtime()-start
            Log.i("GuardReplay","done lines=$count ms=$ms msPer10s=${(ms*10/seconds).toLong()}")
            if (inspect != null) {
                val detector = detect.Detector()
                report("inspection=$inspect mode=$mode segments=$count processingMs=$ms")
                results.forEach { line ->
                    val hits = detector.accept(line)?.mixedRules.orEmpty().map { it.substringBefore('_') }
                    report("${line.startMs}-${line.endMs} flags=${ReplayScore.flags(line.text)} hits=$hits")
                }
                check(count > 0) { "No speech detected during inspection" }
            } else if (labels == null) check(count > 0) { "No speech detected on positive control" }
            else {
                val score = ReplayScore.report(labels,(pcm.limit()*1000L + RATE-1)/RATE,results,live)
                report("pilot=$take split=$split mode=$mode $score")
                if (count == 0) report("No speech detected. Check scored drops and audio.")
            }
        }
    }
}
