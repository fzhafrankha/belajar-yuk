package app.belajaryuk.android.ui

import app.belajaryuk.android.data.Course
import app.belajaryuk.core.Forecast
import app.belajaryuk.core.Track
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DashboardTextTest {
    private fun row(track: Track, target: Double?, outlook: Outlook, reaches: Boolean?): CourseRow {
        val value = when (outlook) {
            is Outlook.Actual -> outlook.percent
            is Outlook.Estimate -> outlook.forecast.point
            Outlook.NotEnough -> null
        }
        return CourseRow(
            Course("c", "Math", track, null, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 6, 30), null, target),
            outlook, null, if (target != null && value != null) target - value else null, reaches, emptyList(), null, emptyList(),
        )
    }

    private fun estimate(point: Double) = Outlook.Estimate(Forecast(point, point - 5, point + 5), 3)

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
    fun onlyARealResultIsReachedAndAForecastIsOnTrack() {
        assertEquals(TargetStatus.Reached, targetStatus(row(Track.MERDEKA, 80.0, Outlook.Actual(83.0), true)))
        assertEquals(TargetStatus.OnTrack, targetStatus(row(Track.MERDEKA, 80.0, estimate(88.0), true)))
        assertEquals(TargetStatus.OnTrack, targetStatus(row(Track.IGCSE, 75.0, estimate(88.0), true)))
    }

    @Test
    fun merdekaShortfallIsInPoints() {
        assertEquals(TargetStatus.Short(8), targetStatus(row(Track.MERDEKA, 80.0, estimate(72.4), false)))
        assertEquals(TargetStatus.Short(1), targetStatus(row(Track.MERDEKA, 80.0, Outlook.Actual(79.8), false)))
        assertEquals(TargetStatus.MayFall, targetStatus(row(Track.MERDEKA, 80.0, estimate(82.0), false)))
    }

    @Test
    fun otherTrackShortfallIsInPointsLikeMerdeka() {
        assertEquals("78", scoreText(Track.OTHER, 78.4))
        assertEquals(TargetStatus.Short(8), targetStatus(row(Track.OTHER, 80.0, estimate(72.4), false)))
        assertEquals(TargetStatus.MayFall, targetStatus(row(Track.OTHER, 80.0, estimate(82.0), false)))
    }

    @Test
    fun gradeShortfallComesFromTheShownLabels() {
        // Target 85 is grade 8; point 81 is also grade 8, so never "short by 1" beside matching labels.
        assertEquals(TargetStatus.MayFall, targetStatus(row(Track.IGCSE, 85.0, estimate(81.0), false)))
        // Point 62 is grade 6: two grades under 8.
        assertEquals(TargetStatus.Short(2), targetStatus(row(Track.IGCSE, 85.0, estimate(62.0), false)))
        // A Level: target A (85), point 62 is C: two grades under.
        assertEquals(TargetStatus.Short(2), targetStatus(row(Track.ALEVEL, 85.0, estimate(62.0), false)))
        assertEquals(TargetStatus.MayFall, targetStatus(row(Track.ALEVEL, 85.0, estimate(81.0), false)))
    }

    @Test
    fun noJudgmentGivesNoStatus() {
        assertNull(targetStatus(row(Track.MERDEKA, 80.0, Outlook.NotEnough, null)))
        assertNull(targetStatus(row(Track.MERDEKA, null, Outlook.Actual(70.0), null)))
    }
}
