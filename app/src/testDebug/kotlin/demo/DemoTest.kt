package demo

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class DemoTest {
    @Test fun lockAndMicrophoneLossOverrideActiveCapture() {
        val active = "Speaker mode · Audio active"
        assertTrue(captureStatus(active,true,false,null).startsWith("Not protected"))
        assertTrue(captureStatus(active,false,true,null).startsWith("Not protected"))
        assertEquals(active,captureStatus(active,false,false,null))
        assertEquals("Not protected",captureStatus(active,false,false,"Not protected"))
    }
    @Test fun mixedCallMustBeAnIndependentRequest() {
        assertFalse(Request("call").mixedHelper)
        assertThrows(IllegalArgumentException::class.java) { Request("call",speaker=true,mixedHelper=true) }
        assertThrows(IllegalArgumentException::class.java) { Request("call",test=kit.EngineId.CLEAN,mixedHelper=true) }
    }
    private val d = Demo()
    @Test fun undecidedDefaults() {
        assertNull(d.audio)
        assertNull(d.speech)
        assertNull(d.upi)
        assertEquals("Off", d.judge)
    }
    @Test fun contactsAreExcludedAcrossFormats() {
        contacts.forEach { assertFalse(d.allowed(it.number)) }
        assertFalse(d.allowed("9820144512"))
    }
    @Test fun neverProtectEmergencyExamples() {
        listOf(emergency, "112", "100", "101", "102", "108").forEach { assertFalse(d.allowed(it)) }
    }
    @Test fun trustWins() {
        assertTrue(d.allowed(unknown))
        d.trust("9811273045")
        assertFalse(d.allowed(unknown))
    }
    @Test fun hiddenIsIndependent() {
        d.unsaved = false
        assertTrue(d.allowed(hidden))
        assertFalse(d.allowed(unknown))
        d.consent = false
        assertFalse(d.allowed(hidden))
    }
    @Test fun endAlertReturnsSummary() {
        d.preview(Page.Alert)
        d.finish()
        assertEquals(Page.Summary, d.page)
        assertEquals("Alert", d.selected.verdict)
    }
    @Test fun resetClearsTemporaryData() {
        d.audio = methods.first()
        d.family = contacts.first()
        d.sms = true
        d.clear()
        assertTrue(d.entries.isEmpty() && d.trusted.isEmpty())
        assertFalse(d.sms || d.consent)
        assertNull(d.family)
        assertNull(d.audio)
    }
    @Test fun pickerReturnsToOrigin() {
        d.preview(Page.Apps)
        d.go(Page.Picker)
        d.back()
        assertEquals(Page.Apps, d.page)
    }
}
