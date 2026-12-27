package demo

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class ProbeTest {
    @Test fun isolatedVariants() {
        val pcm = ShortArray(32000) { if (it == 16000) Short.MIN_VALUE else 16 }
        val original = Probe.samples(pcm,750,1250,"base")
        assertEquals(-1f,original[4000])
        assertEquals(8000,original.size)
        assertArrayEquals(original,Probe.samples(pcm,750,1250,"english"))
        assertArrayEquals(original,Probe.samples(pcm,750,1250,"lead").takeLast(8000).toFloatArray())
        assertArrayEquals(original,Probe.samples(pcm,750,1250,"tail").take(8000).toFloatArray())
        assertEquals(10000,Probe.samples(pcm,750,1250,"slow").size)
    }

    @Test fun literalControls() {
        assertEquals("upi_pin",Probe.mismatch("upi pin","my UPI pen"))
        assertEquals("cvv",Probe.mismatch("cvv,card number","card number"))
        assertEquals("-",Probe.mismatch("otp","OTP?"))
        for (benign in listOf("pass me a pen","share your bank pen","UPI pen holder",
            "tell me your pen colour","please share your pin code","bank pen refill","a pen by the bank")) {
            assertTrue(detect.RulesEngine.matchLine(benign).isEmpty(),benign)
        }
    }

    @Test fun emphasisPreservesTimeAndSilence() {
        val zeros = Probe.samples(ShortArray(320),0,20,"emphasis")
        assertArrayEquals(FloatArray(320),zeros)
        val step = Probe.samples(ShortArray(320) { 1500 },0,20,"emphasis")
        assertEquals(320,step.size)
        assertEquals(1f,step.first())
        assertEquals(0.05f,step.last(),0.0001f)
    }
}
