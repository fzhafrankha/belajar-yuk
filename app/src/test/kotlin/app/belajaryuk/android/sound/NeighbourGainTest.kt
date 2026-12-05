package app.belajaryuk.android.sound

import kotlin.test.Test
import kotlin.test.assertTrue

class NeighbourGainTest {
    @Test fun differsAndStaysInRangeAtBothEndsAndBetween() {
        for (gain in listOf(0f, 0.49f, 1f)) {
            val other = neighbourGain(gain)
            assertTrue(other != gain && other in 0f..1f, "$gain gave $other")
        }
    }
}
