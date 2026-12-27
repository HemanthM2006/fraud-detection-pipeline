package demo

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class PilotTakeTest {
    @Test fun sameReadersAlternateAcrossIndependentCalls() {
        assertEquals(listOf("AB1","AB2","AB3","AB4"),PilotTake.entries.map { it.name })
        assertEquals(listOf("B","A","B","A"),PilotTake.entries.map { it.firstReader })
        for (take in listOf(PilotTake.AB1,PilotTake.AB2)) {
            take.checkAccess("tune",false)
            assertThrows(IllegalArgumentException::class.java) { take.checkAccess("heldout",true) }
        }
    }

    @Test fun heldOutCannotBeTunedOrOpenedEarly() {
        for (take in listOf(PilotTake.AB3,PilotTake.AB4)) {
            for (split in listOf(null,"tune","heldout")) {
                assertThrows(IllegalArgumentException::class.java) { take.checkAccess(split,false) }
            }
            assertThrows(IllegalArgumentException::class.java) { take.checkAccess("tune",true) }
            take.checkAccess("heldout",true)
        }
    }
}
