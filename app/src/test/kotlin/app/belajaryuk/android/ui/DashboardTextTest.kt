package app.belajaryuk.android.ui

import app.belajaryuk.android.data.Course
import app.belajaryuk.core.Forecast
import app.belajaryuk.core.Track
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DashboardTextTest {
    private fun row(track: Track, target: Double?, reaches: Boolean?, gap: Double?) = CourseRow(
        Course("c", "Math", track, null, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 6, 30), null, target),
        Outlook.NotEnough, null, gap, reaches, emptyList(), null, emptyList(),
    )

    @Test
    fun merdekaShowsTheNumberAndIgcseTheGrade() {
        assertEquals("78", scoreText(Track.MERDEKA, 78.4))
        assertEquals("7", scoreText(Track.IGCSE, 76.0))
        assertEquals("A*", scoreText(Track.ALEVEL, 93.0))
    }

    @Test
    fun rangeShowsPointAndBounds() {
        assertEquals("78 (72–84)", rangeText(Track.MERDEKA, Forecast(78.0, 72.0, 84.0)))
        assertEquals("7 (6–8)", rangeText(Track.IGCSE, Forecast(75.0, 65.0, 85.0)))
        assertEquals("7", rangeText(Track.IGCSE, Forecast(75.0, 72.0, 78.0)))
    }

    @Test
    fun reachedShortAndUnjudged() {
        assertEquals(TargetStatus.Reached, targetStatus(row(Track.MERDEKA, 80.0, true, -3.0)))
        assertEquals(TargetStatus.Short(8), targetStatus(row(Track.MERDEKA, 80.0, false, 7.6)))
        assertEquals(TargetStatus.Short(2), targetStatus(row(Track.IGCSE, 85.0, false, 20.0)))
        assertEquals(TargetStatus.Short(1), targetStatus(row(Track.MERDEKA, 80.0, false, 0.2)))
        assertEquals(TargetStatus.MayFall, targetStatus(row(Track.MERDEKA, 80.0, false, -2.0)))
        assertNull(targetStatus(row(Track.MERDEKA, 80.0, null, null)))
        assertNull(targetStatus(row(Track.MERDEKA, null, null, null)))
    }
}
