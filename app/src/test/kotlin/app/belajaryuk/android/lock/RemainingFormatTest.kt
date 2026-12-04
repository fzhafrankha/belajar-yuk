package app.belajaryuk.android.lock

import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals

class RemainingFormatTest {
    @Test fun minutesAndSecondsUnderAnHour() {
        assertEquals("42:17", formatRemaining(Duration.ofSeconds(42 * 60 + 17)))
        assertEquals("0:05", formatRemaining(Duration.ofSeconds(5)))
        assertEquals("0:00", formatRemaining(Duration.ZERO))
    }

    @Test fun hoursWhenAnHourOrMore() {
        assertEquals("1:00:00", formatRemaining(Duration.ofHours(1)))
        assertEquals("12:00:00", formatRemaining(Duration.ofHours(12)))
    }

    @Test fun partSecondsRoundUpSoZeroShowsOnlyAtTheEnd() {
        assertEquals("0:01", formatRemaining(Duration.ofMillis(1)))
        assertEquals("25:00", formatRemaining(Duration.ofMillis(25 * 60_000L - 400)))
    }
}
