package phone

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class DecisionTest {
    private fun decide(emergency: Boolean? = false, trusted: Boolean = false, saved: Boolean? = false,
                       hidden: Boolean = false, enabled: Boolean = true, unsavedOn: Boolean = true,
                       hiddenOn: Boolean = true) =
        ProtectionDecider.decide(emergency,trusted,saved,hidden,enabled,unsavedOn,hiddenOn)

    @Test fun emergencyOverrides() {
        for (value in listOf("112","100","101","102","108","1-1-2"))
            assertEquals(true,ProtectionDecider.emergency(value,false))
        assertEquals(true,ProtectionDecider.emergency("999",true))
        assertEquals(null,ProtectionDecider.emergency("999",null))
        assertEquals(Decision.EMERGENCY,decide(emergency=true,hidden=true))
        assertFalse(decide(emergency=null).eligible)
    }
    @Test fun exclusions() {
        for (hidden in listOf(true,false)) {
            assertFalse(decide(trusted=true,hidden=hidden).eligible)
            assertFalse(decide(saved=true,hidden=hidden).eligible)
            assertFalse(decide(enabled=false,hidden=hidden).eligible)
        }
        assertFalse(decide(saved=null).eligible)
    }
    @Test fun independentSettings() {
        assertTrue(decide(hiddenOn=false).eligible)
        assertTrue(decide(hidden=true,saved=null,unsavedOn=false).eligible)
        assertFalse(decide(hidden=true,hiddenOn=false).eligible)
        assertFalse(decide(unsavedOn=false).eligible)
    }
    private data class Fake(override val ringing: Boolean=false,override val held: Boolean=false,
                            override val finished: Boolean=false,override val active: Boolean=false): Leg
    @Test fun secondIncomingAndSwap() {
        val first = Fake(active=true)
        val second = Fake(ringing=true)
        assertSame(second,listOf(first,second).foreground())
        val held = Fake(held=true)
        val answered = Fake(active=true)
        assertSame(answered,listOf(held,answered).foreground())
        assertSame(first,listOf(first,held).foreground())
        assertSame(held,listOf(held,Fake(finished=true)).foreground())
        assertNull(listOf(Fake(finished=true)).foreground())
    }
    @Test fun selectingAccountWhileActive() {
        val outgoing = Fake()
        assertSame(outgoing,listOf(Fake(active=true),outgoing).foreground())
    }
}
