package app.belajaryuk.android.ui

import java.time.LocalDate
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CourseDetailTest {
    private val start = LocalDate.of(2026, 1, 1)
    private val end = LocalDate.of(2026, 1, 11)

    @Test
    fun datesMapAcrossThePeriod() {
        assertEquals(0f, xFraction(start, start, end))
        assertEquals(0.5f, xFraction(LocalDate.of(2026, 1, 6), start, end))
        assertEquals(1f, xFraction(end, start, end))
    }

    @Test
    fun datesOutsideThePeriodStayOnTheChart() {
        assertEquals(0f, xFraction(start.minusDays(5), start, end))
        assertEquals(1f, xFraction(end.plusDays(5), start, end))
    }

    @Test
    fun aOneDayPeriodPutsEverythingInTheMiddle() {
        assertEquals(0.5f, xFraction(start, start, start))
        assertEquals(0.5f, xFraction(start, start, start.minusDays(3)))
    }

    @Test
    fun percentMapsToAFixedZeroToHundredAxis() {
        assertEquals(0f, yFraction(0.0))
        assertEquals(0.5f, yFraction(50.0))
        assertEquals(1f, yFraction(100.0))
        assertEquals(1f, yFraction(130.0))
        assertEquals(0f, yFraction(-4.0))
        assertEquals(0f, yFraction(Double.NaN))
    }

    @Test
    fun labelsThatWouldTouchAreLeftOutAndTheLastOneStays() {
        assertEquals(emptySet(), labelledIndices(emptyList(), 10f))
        assertEquals(setOf(0), labelledIndices(listOf(5f), 10f))
        assertEquals(setOf(0, 1, 2), labelledIndices(listOf(0f, 20f, 40f), 10f))
        assertEquals(setOf(1, 2), labelledIndices(listOf(18f, 20f, 40f), 10f))
        assertEquals(setOf(2), labelledIndices(listOf(35f, 38f, 40f), 10f))
        // Equal positions: only the last is labelled.
        assertEquals(setOf(2), labelledIndices(listOf(7f, 7f, 7f), 10f))
    }

    @Test
    fun barsAreRelativeToTheLongestWeek() {
        assertEquals(listOf(0f, 0.5f, 1f), barFractions(listOf(0, 30, 60)))
        assertEquals(listOf(0f, 0f), barFractions(listOf(0, 0)))
        assertEquals(emptyList(), barFractions(emptyList()))
    }

    @Test
    fun onlyTheLastTwoWeeksAreLabelled() {
        assertEquals(
            listOf(WeekLabel.NONE, WeekLabel.NONE, WeekLabel.NONE, WeekLabel.LAST, WeekLabel.THIS),
            (0 until 5).map { weekLabel(it, 5) },
        )
        assertEquals(WeekLabel.THIS, weekLabel(0, 1))
    }

    @Test
    fun hoursShowOneDecimalOnlyWhenNeeded() {
        assertEquals("0", hoursText(0, Locale.US))
        assertEquals("2", hoursText(120, Locale.US))
        assertEquals("1.5", hoursText(90, Locale.US))
        assertEquals("0.3", hoursText(20, Locale.US))
        assertEquals("1,5", hoursText(90, Locale.forLanguageTag("id")))
    }

    @Test
    fun theEstimateNeverSitsBeforeTheLastScore() {
        val last = LocalDate.of(2026, 1, 8)
        assertEquals(last, forecastDay(LocalDate.of(2026, 1, 5), last))
        assertEquals(LocalDate.of(2026, 1, 9), forecastDay(LocalDate.of(2026, 1, 9), last))
        assertEquals(LocalDate.of(2026, 1, 5), forecastDay(LocalDate.of(2026, 1, 5), null))
    }

    @Test
    fun theTargetLabelMovesBelowItsLineOnlyWhenAboveIsTakenAndBelowIsFree() {
        val above = 10f..22f
        val below = 30f..42f
        assertTrue(targetLabelAbove(above, below, emptyList()))
        assertTrue(targetLabelAbove(above, below, listOf(50f..60f)))
        assertFalse(targetLabelAbove(above, below, listOf(15f..25f)))
        // Both taken: stay above.
        assertTrue(targetLabelAbove(above, below, listOf(15f..25f, 35f..45f)))
    }
}
