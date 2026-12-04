package app.belajaryuk.android.lock

import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ExitRulesTest {
    @Test fun waitCountsDownFromTheStartAndStopsAtZero() {
        assertEquals(Duration.ofSeconds(120), exitWaitLeft(5_000, 5_000, 120))
        assertEquals(Duration.ofMillis(1), exitWaitLeft(5_000, 124_999, 120))
        assertEquals(Duration.ZERO, exitWaitLeft(5_000, 125_000, 120))
        assertEquals(Duration.ZERO, exitWaitLeft(5_000, 900_000, 120))
    }

    @Test fun stopNeedsTheWaitOverAndTheIntentionRetyped() {
        assertTrue(canStop(Duration.ZERO, "paham bab ini.", "PAHAM bab ini"))
        assertFalse(canStop(Duration.ofMillis(1), "paham bab ini.", "paham bab ini."))
        assertFalse(canStop(Duration.ZERO, "paham bab ini.", "paham bab itu"))
        assertFalse(canStop(Duration.ZERO, "paham bab ini.", ""))
    }
}
