package demo

import kit.Track.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import speech.TranscriptLine

class CallRulesTest {
    @Test fun mixedMatchesNeverClaimCallerIdentity() {
        val rules = CallRules()
        val text = "share otp"
        val message = rules.evaluate(TranscriptLine(MIXED, text, 0, 100, true))!!
        assertTrue("Speaker unknown" in message && "secret request" in message)
        assertFalse(text in message || "ALERT" in message)
        assertTrue("unavailable" in rules.evaluate(TranscriptLine(RECEIVER, "1234", 200, 300, true))!!)
    }

    @Test fun onlyFinalCallerMessagesCanLatchCallerRules() {
        val rules = CallRules()
        val line = TranscriptLine(CALLER, "share otp", 0, 100, false)
        assertNull(rules.evaluate(line))
        val alert = rules.evaluate(line.copy(isFinal = true))!!
        assertTrue("ALERT" in alert)
        assertEquals(alert, rules.evaluate(TranscriptLine(RECEIVER, "hello", 200, 300, true)))
        assertFalse("ALERT" in CallRules().evaluate(TranscriptLine(CALLER, "hello", 0, 100, true))!!)
    }
}
