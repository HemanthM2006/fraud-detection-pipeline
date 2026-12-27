package detect

import kit.Track.*
import kit.Track
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import speech.TranscriptLine

class DetectorTest {
    private fun line(text: String, track: Track = CALLER, start: Long = 0, final: Boolean = true) =
        TranscriptLine(track, text, start, start + 100, final)

    @Test fun mixedAndReceiverNeverImpersonateCaller() {
        val d = Detector()
        assertNull(d.accept(line("share otp", final = false)))
        val mixed = d.accept(line("share otp", MIXED))!!
        assertEquals(listOf("R1_secret_request"), mixed.mixedRules)
        assertEquals(Level.NORMAL, mixed.decision.level)
        assertEquals(Level.NORMAL, d.accept(line("share otp 1234", RECEIVER, 200))!!.decision.level)
        assertEquals(Level.NORMAL, d.accept(line("1234", RECEIVER, 400))!!.decision.level)
    }

    @Test fun digitsRequireOrderedSeparateTracks() {
        val d = Detector()
        d.accept(line("verification code", start = 50))
        for (invalid in listOf(line("1234", RECEIVER, 20), line("1234", MIXED, 200),
            line("1234", CALLER, 250), line("123 and 4", RECEIVER, 300)))
            assertEquals(Level.NORMAL, d.accept(invalid)!!.decision.level)
        val result = d.accept(line("1 2 3 4", RECEIVER, 500))!!.decision
        assertEquals(Level.ALERT, result.level)
        assertEquals("DigitGuard", result.reasons.single().rule)
        assertEquals(600L, d.accept(line("hello", start = 800))!!.decision.firstAlertMs)
    }

    @Test fun trackArrivalOrderDoesNotOverrideSpeechTime() {
        val d = Detector()
        val later = line("1234", RECEIVER, 200)
        assertEquals(Level.NORMAL, d.accept(later)!!.decision.level)
        assertEquals(Level.ALERT, d.accept(line("pin"))!!.decision.level)
        d.restartCapture()
        assertEquals(Level.ALERT, d.accept(line("hello"))!!.decision.level)
        val next = Detector()
        next.accept(later)
        next.restartCapture()
        assertEquals(Level.NORMAL, next.accept(line("pin"))!!.decision.level)
    }

    @Test fun judgeRequiresIndependentSupport() {
        for (flag in RedFlag.entries) {
            val policy = PolicyEngine()
            val result = policy.update(1, RulesEngine.evaluate("police"), judgment = Judgment(Verdict.SCAM, flag, 0.6))
            val weak = flag in listOf(RedFlag.NONE, RedFlag.DETAILS)
            assertEquals(if (weak) Level.REVIEW else Level.ALERT, result.level)
            val supported = policy.update(2, listOf(Hit("T1", Level.REVIEW, "turn", "")))
            assertEquals(Level.ALERT, supported.level)
            assertEquals(if (weak) 2L else 1L, supported.firstAlertMs)
            assertEquals(1, supported.reasons.count { it.rule.startsWith("J") })
        }
    }

    @Test fun notesNeverRaiseRisk() {
        val policy = PolicyEngine()
        for (j in listOf(Judgment(Verdict.SCAM, RedFlag.MONEY, 0.59),
            Judgment(Verdict.SUSPICIOUS, RedFlag.MONEY, 1.0))) {
            val result = policy.update(0, judgment = j)
            assertTrue(result.judgeNote)
            assertEquals(Level.NORMAL, result.level)
        }
        assertFalse(policy.update(1, judgment = Judgment(Verdict.NORMAL, RedFlag.NONE, 1.0)).judgeNote)
    }

    @Test fun failuresAndThrottle() = runBlocking {
        val errors = mutableListOf<String>()
        val pipeline = DetectionPipeline(PolicyConfig(1.0, 1, 0.8, 0.4),
            caller = CallerModel { Double.NaN }, judge = Judge { error("offline") })
        val results = pipeline.detect(flowOf(line("hello"), line("hello", start = 8999),
            line("hello", MIXED, 9000), line("share otp", start = 9000)), errors::add).toList()
        assertEquals(2, errors.count { it == "Judge unavailable" })
        assertEquals(3, errors.count { it == "Model unavailable" })
        assertEquals(Level.ALERT, results.last().decision.level)
        assertNull(results.last().decision.smoothedScore)
    }

    @Test fun callsAreIndependent() = runBlocking {
        val pipeline = DetectionPipeline()
        repeat(2) {
            val results = pipeline.detect(flowOf(line("hello"), line("share otp")), ::error).toList()
            assertEquals(listOf(Level.NORMAL, Level.ALERT), results.map { it.decision.level })
        }
    }
}
