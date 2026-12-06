package app.belajaryuk.android.ui

import app.belajaryuk.android.data.Course
import app.belajaryuk.android.data.SchoolScore
import app.belajaryuk.android.data.ScoreKind
import app.belajaryuk.core.Forecast
import app.belajaryuk.core.Track
import java.time.LocalDate
import java.util.Locale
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
        // Inside one grade the grade is shown once; a steady line on the minimum width spans two.
        assertEquals("7", rangeText(Track.IGCSE, Forecast(75.0, 72.0, 78.0)))
        assertEquals("7 (7–8)", rangeText(Track.IGCSE, Forecast(75.0, 70.0, 80.0)))
        assertEquals("B (B–A)", rangeText(Track.ALEVEL, Forecast(75.0, 70.0, 80.0)))
    }

    @Test
    fun steadyTargetGradeShowsOnTrack() {
        val steady = Outlook.Estimate(Forecast(75.0, 70.0, 80.0), 3)
        assertEquals(TargetStatus.OnTrack, targetStatus(row(Track.IGCSE, 75.0, steady, true)))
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
        assertEquals(TargetStatus.MayFall, targetStatus(row(Track.MERDEKA, 80.0, estimate(82.0), false)))
    }

    @Test
    fun shortfallComesFromTheShownRoundedNumbers() {
        // Shown "79" next to target 80 is short by 1, not 2.
        assertEquals(TargetStatus.Short(1), targetStatus(row(Track.MERDEKA, 80.0, Outlook.Actual(78.5), false)))
        assertEquals(TargetStatus.Short(1), targetStatus(row(Track.MERDEKA, 80.0, estimate(78.5), false)))
        assertEquals(TargetStatus.Short(2), targetStatus(row(Track.MERDEKA, 80.0, Outlook.Actual(78.4), false)))
    }

    @Test
    fun equalShownNumbersBelowTheTargetNeverSayShort() {
        // An estimate that rounds to the target may fall short.
        assertEquals(TargetStatus.MayFall, targetStatus(row(Track.MERDEKA, 80.0, estimate(79.6), false)))
        // A real result under the target shows its exact value next to "below target".
        assertEquals(TargetStatus.Below, targetStatus(row(Track.MERDEKA, 80.0, Outlook.Actual(79.8), false)))
        assertEquals(TargetStatus.Below, targetStatus(row(Track.OTHER, 80.0, Outlook.Actual(79.6), false)))
    }

    @Test
    fun aRealResultBelowTheTargetShowsItsExactValue() {
        val indonesian = Locale.forLanguageTag("id-ID")
        assertEquals("79,8", actualText(Track.MERDEKA, 79.8, TargetStatus.Below, indonesian))
        assertEquals("79.8", actualText(Track.MERDEKA, 79.8, TargetStatus.Below, Locale.US))
        assertEquals("80", actualText(Track.MERDEKA, 79.8, null, Locale.US))
        assertEquals("78", actualText(Track.MERDEKA, 78.4, TargetStatus.Short(2), Locale.US))
        assertEquals("7", actualText(Track.IGCSE, 75.0, TargetStatus.Reached, Locale.US))
    }

    @Test
    fun aTargetBesideAnExactBelowResultIsExactToo() {
        val indonesian = Locale.forLanguageTag("id-ID")
        // Target 85,4 and result 85,3 both round to 85, so the status is Below and both numbers are exact.
        val below = row(Track.MERDEKA, 85.4, Outlook.Actual(85.3), false)
        assertEquals(TargetStatus.Below, targetStatus(below))
        assertEquals("85,4", targetValueText(Track.MERDEKA, 85.4, TargetStatus.Below, indonesian))
        assertEquals("85.4", targetValueText(Track.MERDEKA, 85.4, TargetStatus.Below, Locale.US))
        assertEquals("85,3", actualText(Track.MERDEKA, 85.3, TargetStatus.Below, indonesian))
        // A whole target is the same either way.
        assertEquals(TargetStatus.Below, targetStatus(row(Track.MERDEKA, 80.0, Outlook.Actual(79.8), false)))
        assertEquals("80", targetValueText(Track.MERDEKA, 80.0, TargetStatus.Below, indonesian))
        // Short, reached and the rest keep the rounded target.
        assertEquals("85", targetValueText(Track.MERDEKA, 85.4, TargetStatus.Short(2), indonesian))
        assertEquals("85", targetValueText(Track.MERDEKA, 85.4, TargetStatus.Reached, indonesian))
        assertEquals("85", targetValueText(Track.OTHER, 85.4, null, indonesian))
        assertEquals("7", targetValueText(Track.IGCSE, 75.0, TargetStatus.Short(1), indonesian))
    }

    @Test
    fun aSubjectWithoutScoresSaysSo() {
        assertEquals(true, hasNoScores(row(Track.MERDEKA, 80.0, Outlook.NotEnough, null)))
        val one = row(Track.MERDEKA, 80.0, Outlook.NotEnough, null)
            .copy(scores = listOf(SchoolScore("s", "c", ScoreKind.UH, 70.0, LocalDate.of(2026, 2, 1))))
        assertEquals(false, hasNoScores(one))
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
