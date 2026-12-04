package app.belajaryuk.android.ui

import app.belajaryuk.android.data.HistoryEntry
import app.belajaryuk.core.Outcome
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals

class StudiedMinutesTest {
    private fun minutes(millis: Long) =
        studiedMinutes(HistoryEntry("", Instant.EPOCH, Instant.EPOCH.plusMillis(millis), Outcome.COMPLETED))

    @Test fun roundsToTheNearestMinute() {
        assertEquals(1, minutes(60_000))
        // A scheduled session starts a moment after its window does.
        assertEquals(60, minutes(3_599_700))
        assertEquals(1, minutes(89_999))
        assertEquals(2, minutes(90_000))
    }

    @Test fun aClockMovedBackShowsZero() = assertEquals(0, minutes(-120_000))
}
