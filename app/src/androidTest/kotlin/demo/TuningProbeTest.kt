package demo

import android.app.Instrumentation
import android.os.Bundle
import androidx.test.platform.app.InstrumentationRegistry
import com.k2fsa.sherpa.onnx.*
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kit.decodeWave
import org.junit.Assume
import org.junit.Test
import speech.Models
import speech.Normalizer

class TuningProbeTest {
    @Test fun isolated() {
        val args = InstrumentationRegistry.getArguments()
        val variant = args.getString("probe")
        Assume.assumeTrue(variant != null)
        val take = PilotTake.valueOf(requireNotNull(args.getString("take")))
        take.checkAccess("tune",false)
        val name = requireNotNull(args.getString("fixture"))
        require(name.matches(Regex("[0-9]+-SPEAKER-MIXED[.]wav")))
        val inst = InstrumentationRegistry.getInstrumentation()
        val app = inst.targetContext
        val dir = app.filesDir
        val folder = File(dir,"audio-tests")
        require(!File(folder,"$name.heldout.tsv").exists() && !File(folder,"$name.heldout.tsv.draft").exists())
        val marker = File(folder,"$name.pilot")
        if (marker.exists()) require(marker.readText() == take.name)
        val intervals = requireNotNull(args.getString("windows")).split(",").map { entry ->
            entry.split("-").map { it.toInt() }.also { require(it.size == 3) }
        }
        val targets = inst.context.assets.open("pilot.tsv").bufferedReader().use { it.readLines() }
        Models.verify(dir)
        val input = ByteBuffer.wrap(decodeWave(File(folder,name).readBytes()))
            .order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
        val pcm = ShortArray(input.remaining()).also { input.get(it) }
        val config = OfflineModelConfig().apply {
            whisper = OfflineWhisperModelConfig(encoder = File(dir,"encoder.onnx").path,
                decoder = File(dir,"decoder.onnx").path, language = "hi", task = "transcribe")
            whisper.tailPaddings = 500
            tokens = File(dir,"tokens.txt").path
            numThreads = minOf(4,Runtime.getRuntime().availableProcessors())
        }
        val engine = OfflineRecognizer(null,OfflineRecognizerConfig(modelConfig = config))
        val diagnostics = StringBuilder()
        try {
            for ((index,a,b) in intervals) {
                val samples = Probe.samples(pcm,a,b,requireNotNull(variant))
                val stream = engine.createStream()
                val text = try {
                    if (variant == "english") stream.setOption("language","en")
                    stream.acceptWaveform(samples,16000)
                    engine.decode(stream)
                    Normalizer.normalize(engine.getResult(stream).text)
                } finally { stream.release() }
                val target = if (index == 0) "otp" else targets[index-1].split('\t')[1]
                val missed = Probe.mismatch(target,text)
                val hits = detect.RulesEngine.matchLine(text).map { it.rule.substringBefore('_') }
                val peak = (a*16 until b*16).maxOf { kotlin.math.abs(pcm[it].toInt()) }
                val clips = (a*16 until b*16).count { kotlin.math.abs(pcm[it].toInt()) >= 32767 }
                val result = "$take $variant $index miss=$missed flags=${ReplayScore.flags(text)} rules=$hits peak=$peak clips=$clips"
                inst.sendStatus(0,Bundle().apply { putString(Instrumentation.REPORT_KEY_STREAMRESULT,"\n$result\n") })
                if (args.getString("privateReview") == "true" && (missed != "-" || index == 0))
                    diagnostics.appendLine("$index\t${text.replace(Regex("[0-9]"),"*")}")
            }
            // Debug app private cache only. Never send decoded text to logcat.
            if (diagnostics.isNotEmpty())
                File(app.cacheDir,"$take-$variant.transcript.tsv").writeText(diagnostics.toString())
        } finally { engine.release() }
    }
}
