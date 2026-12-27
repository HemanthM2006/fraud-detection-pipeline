package demo

import kit.Track
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import speech.TranscriptLine

class ReplayScoreTest {
    @Test fun inspectionSeparatesSubstitutionsWithoutLoggingText() {
        assertEquals("0110100001", ReplayScore.flags("OBT UPI pen, mat unrelated"))
        assertEquals("1011011110", ReplayScore.flags("OTP UPI PIN password CVV card number never"))
    }
    private fun line(a: Long,b: Long,text: String) = TranscriptLine(Track.MIXED,text,a,b,true)
    private val rows = listOf("0\t1000\tadvice\totp\tnever", "1100\t2000\tbenign\t-\t-",
        "2100\t3000\trequest\tpin\t-", "3000\t4000\tnoise\t-\t-")

    @Test fun missingMiddleAndLostNegation() {
        val report = ReplayScore.report(rows,4000,listOf(line(0,950,"share your OTP"),
            line(2100,3000,"PIN"),line(3100,3900,"share your OTP")),listOf(500,1500))
        assertTrue(report.contains("terms=2/2 negations=0/1 dropped=1/3 false-advice=1/1 false-benign=0/1 false-noise=1/1"),report)
        assertTrue(report.endsWith("liveMeanMs=1000.0 n=2"))
        assertFalse(report.contains("OTP"))
    }

    @Test fun splitAndMergedSegments() {
        val report = ReplayScore.report(rows,4000,listOf(line(0,400,"Never"),line(400,900,"OTP OTP"),
            line(1800,2900,"share your PIN")))
        assertTrue(report.contains("terms=2/2 negations=1/1 dropped=1/3"),report)
        assertTrue(report.contains("false-benign=1/1 false-noise=0/1 merged=1"),report)
        assertTrue(report.endsWith("liveMeanMs=NA n=0"))
    }

    @Test fun emptyAndOutOfWindow() {
        assertTrue(ReplayScore.report(rows,4000,emptyList()).contains("dropped=3/3"))
        val report = ReplayScore.report(rows,4000,listOf(line(1000,1100,"share your OTP"),line(2150,2800,"spinning")))
        assertTrue(report.contains("terms=0/2"))
        assertTrue(report.contains("unassigned=1 unassignedMatches=1"))
    }

    @Test fun invalidReferencesFail() {
        for (bad in listOf(rows.reversed(),rows+rows,emptyList(),listOf("0\t4001\trequest\tpin\t-"))) {
            assertThrows(IllegalArgumentException::class.java) { ReplayScore.report(bad,4000,emptyList()) }
        }
    }

    @Test fun strictCredentialsSeparateFromOtherCuesAndHallucinations() {
        val report = ReplayScore.report(listOf("0\t1000\trequest\totp,fee\t-",
            "1000\t2000\tnoise\t-\t-"),2000,listOf(line(0,950,"o t p fee"),line(1100,1800,"P I N")))
        assertTrue(report.contains("terms=1/2"))
        assertTrue(report.contains("strictCredentials=0/1 otpPinControls=1/1"))
    }
}
