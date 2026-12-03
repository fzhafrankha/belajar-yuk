package app.belajaryuk.core

import java.time.Duration
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals

class SessionClockTest {
    private val t0 = Instant.parse("2026-12-07T12:30:00Z")
    private val timing = SessionTiming(ClockReading(t0, 1_000_000, 7), Duration.ofMinutes(60))
    private fun left(wallSec: Long, elapsedSec: Long, boot: Int) =
        remaining(timing, ClockReading(t0.plusSeconds(wallSec), 1_000_000 + elapsedSec * 1000, boot))

    @Test fun sameBootIgnoresWallClockChanges() {
        assertEquals(Duration.ofMinutes(50), left(wallSec = 7200, elapsedSec = 600, boot = 7))
        assertEquals(Duration.ofMinutes(50), left(wallSec = -7200, elapsedSec = 600, boot = 7))
    }
    @Test fun afterRebootUsesWallClock() {
        assertEquals(Duration.ofMinutes(40), left(wallSec = 1200, elapsedSec = -900, boot = 8))
    }
    @Test fun clampedAtEndsAndBackwardClock() {
        assertEquals(Duration.ZERO, left(wallSec = 3600, elapsedSec = 0, boot = 8))
        assertEquals(Duration.ZERO, left(wallSec = 0, elapsedSec = 4000, boot = 7))
        assertEquals(Duration.ofMinutes(60), left(wallSec = -600, elapsedSec = 0, boot = 8))
    }
}
