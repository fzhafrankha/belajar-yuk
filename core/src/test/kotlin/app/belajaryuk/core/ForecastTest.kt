package app.belajaryuk.core

import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ForecastTest {
    private val tolerance = 1e-9
    private val weight = CoreConfig.PRACTICE_WEIGHT

    private fun line(vararg points: Pair<Long, Double>) = points.map { ScorePoint(it.first, it.second) }

    private val risingTo90 = line(0L to 60.0, 10L to 70.0, 20L to 80.0)

    @Test
    fun fewerThanThreeScoresGiveNothing() {
        assertNull(forecastAt(emptyList(), 10))
        assertNull(forecastAt(line(0L to 60.0, 10L to 70.0), 20))
    }

    @Test
    fun perfectLineExtrapolates() {
        val forecast = forecastAt(risingTo90, 30)!!

        assertEquals(90.0, forecast.point, tolerance)
        assertTrue(forecast.low <= forecast.point && forecast.point <= forecast.high)
        assertEquals(CoreConfig.FORECAST_MIN_HALF_WIDTH, (forecast.high - forecast.low) / 2, tolerance)
    }

    @Test
    fun aWiderMinimumHalfWidthWidensAPerfectLine() {
        val forecast = forecastAt(risingTo90, 30, minHalfWidth = CoreConfig.GRADE_HALF_BAND)!!

        assertEquals(CoreConfig.GRADE_HALF_BAND, (forecast.high - forecast.low) / 2, tolerance)
        assertEquals(CoreConfig.FORECAST_MIN_HALF_WIDTH, (forecastAt(risingTo90, 30)!!.high - forecastAt(risingTo90, 30)!!.low) / 2, tolerance)
    }

    @Test
    fun rangeWidthFollowsThePredictionIntervalFormula() {
        // Scores 50, 51, 50 on days 0, 10, 20: flat line at 50.33; residuals -1/3, 2/3, -1/3; sse 2/3.
        val forecast = forecastAt(line(0L to 50.0, 10L to 51.0, 20L to 50.0), 10, minHalfWidth = 0.0)!!
        val s = sqrt((2.0 / 3) / (3 - 2))
        val expected = TQuantiles.twoSided95(1) * s * sqrt(1.0 + 1.0 / 3)

        assertEquals(50.0 + 1.0 / 3, forecast.point, tolerance)
        assertEquals(expected, (forecast.high - forecast.low) / 2, tolerance)
        assertEquals(11.98, expected, 0.01)
    }

    @Test
    fun threeScoresGetAWiderRangeThanTwoSigma() {
        val forecast = forecastAt(line(0L to 50.0, 10L to 51.0, 20L to 50.0), 10, minHalfWidth = 0.0)!!
        val twoSigma = 2.0 * sqrt((2.0 / 3) / (3 - 2)) * sqrt(1.0 + 1.0 / 3)

        assertTrue((forecast.high - forecast.low) / 2 > 6 * twoSigma, forecast.toString())
    }

    @Test
    fun manyScoresApproachTheOldTwoSigmaBand() {
        // 40 scores: 38 degrees of freedom, taken from the df 40 entry, within 3% of 2.
        assertEquals(2.021, TQuantiles.twoSided95(40 - 2), 0.0)
        assertTrue(kotlin.math.abs(TQuantiles.twoSided95(40 - 2) - 2.0) / 2.0 < 0.03)
        val scores = (0 until 40).map { ScorePoint(it.toLong(), 50.0 + 0.5 * it + if (it % 2 == 0) 2.0 else -2.0) }
        val forecast = forecastAt(scores, 20, minHalfWidth = 0.0)!!

        assertTrue((forecast.high - forecast.low) / 2 in 3.0..6.0, forecast.toString())
    }

    @Test
    fun tableMatchesTheStandardTTable() {
        val firstTable = listOf(
            12.706, 4.303, 3.182, 2.776, 2.571, 2.447, 2.365, 2.306, 2.262, 2.228,
            2.201, 2.179, 2.160, 2.145, 2.131, 2.120, 2.110, 2.101, 2.093, 2.086,
            2.080, 2.074, 2.069, 2.064, 2.060, 2.056, 2.052, 2.048, 2.045, 2.042,
        )

        firstTable.forEachIndexed { index, value -> assertEquals(value, TQuantiles.twoSided95(index + 1), 0.0, "df ${index + 1}") }
    }

    @Test
    fun dfBetweenThirtyAndOneTwentyTakesTheNextTableEntryUp() {
        assertEquals(2.021, TQuantiles.twoSided95(31), 0.0)
        assertEquals(2.021, TQuantiles.twoSided95(40), 0.0)
        assertEquals(2.000, TQuantiles.twoSided95(41), 0.0)
        assertEquals(2.000, TQuantiles.twoSided95(60), 0.0)
        assertEquals(1.980, TQuantiles.twoSided95(61), 0.0)
        assertEquals(1.980, TQuantiles.twoSided95(120), 0.0)
        assertEquals(1.96, TQuantiles.twoSided95(121), 0.0)
        assertEquals(1.96, TQuantiles.twoSided95(10_000), 0.0)
    }

    @Test
    fun dfBelowOneIsRejected() {
        assertFailsWith<IllegalArgumentException> { TQuantiles.twoSided95(0) }
        assertFailsWith<IllegalArgumentException> { TQuantiles.twoSided95(-3) }
    }

    @Test
    fun multiplierNeverGrowsWithMoreDegreesOfFreedom() {
        val values = (1..130).map { TQuantiles.twoSided95(it) }

        assertTrue(values.zipWithNext().all { (a, b) -> a >= b }, values.toString())
        assertTrue(values.all { it >= 1.96 })
    }

    @Test
    fun moreScoresNeverWidenTheRangeForTheSameSpread() {
        // Residuals of +-s alternate around the line, so s stays about the same; the multiplier must carry the narrowing.
        fun width(count: Int): Double {
            val scores = (0 until count).map { ScorePoint(it.toLong(), 50.0 + it + if (it % 2 == 0) 2.0 else -2.0) }
            val f = forecastAt(scores, (count - 1) / 2L, minHalfWidth = 0.0)!!
            return f.high - f.low
        }
        val widths = listOf(4, 6, 8, 12, 20, 40).map { width(it) }

        assertTrue(widths.zipWithNext().all { (a, b) -> a >= b }, widths.toString())
    }

    @Test
    fun zeroSpreadCollapsesToThePoint() {
        val forecast = forecastAt(risingTo90, 30, minHalfWidth = 0.0)!!

        assertEquals(90.0, forecast.low, tolerance)
        assertEquals(90.0, forecast.high, tolerance)
    }

    @Test
    fun duplicateDatesStillGetTheTwoParameterQuantile() {
        // Days 0, 0, 10: a slope is fitted (sxx > 0), so degrees of freedom are 3 - 2 = 1.
        val forecast = forecastAt(line(0L to 50.0, 0L to 50.4, 10L to 51.0), 10, minHalfWidth = 0.0)!!
        // Line through (0, 50.2) and (10, 51): residuals -0.2, 0.2, 0; sse 0.08.
        val meanX = 10.0 / 3
        val sxx = 2 * meanX * meanX + (10 - meanX) * (10 - meanX)
        val x0 = 10 - meanX
        val expected = 12.706 * sqrt(0.08 / 1) * sqrt(1.0 + 1.0 / 3 + x0 * x0 / sxx)

        assertEquals(expected, (forecast.high - forecast.low) / 2, tolerance)
    }

    @Test
    fun sameDayScoresUseOneDegreeFewer() {
        // All on one day: only the mean is fitted, so df = n - 1 = 2 for three scores.
        val forecast = forecastAt(line(5L to 70.0, 5L to 70.5, 5L to 71.0), 12, minHalfWidth = 0.0)!!
        val expected = 4.303 * 0.5 * sqrt(1.0 + 1.0 / 3)

        assertEquals(expected, (forecast.high - forecast.low) / 2, tolerance)
    }

    @Test
    fun resultIsClampedTo0And100() {
        assertEquals(100.0, forecastAt(line(0L to 80.0, 10L to 90.0, 20L to 100.0), 40)!!.high, tolerance)
        assertEquals(0.0, forecastAt(line(0L to 20.0, 10L to 10.0, 20L to 0.0), 40)!!.low, tolerance)
    }

    @Test
    fun fewerScoresGiveWiderRange() {
        // Same trend with errors of +2 and -2 taking turns.
        fun noisy(count: Int) = (0 until count).map { ScorePoint(it.toLong(), 50.0 + it + if (it % 2 == 0) 2.0 else -2.0) }

        val few = forecastAt(noisy(3), 10)!!
        val many = forecastAt(noisy(8), 10)!!

        assertTrue(few.high - few.low > many.high - many.low)
    }

    @Test
    fun sameDayScoresUseTheMean() {
        val forecast = forecastAt(line(5L to 60.0, 5L to 70.0, 5L to 80.0), 12)!!

        assertEquals(70.0, forecast.point, tolerance)
        assertTrue(forecast.low.isFinite() && forecast.high.isFinite())
        assertTrue(forecast.low <= forecast.point && forecast.point <= forecast.high)
    }

    @Test
    fun practiceBlendsAt15Percent() {
        val forecast = forecastAt(risingTo90, 30, Mastery(50.0, CoreConfig.PRACTICE_MIN_CHAPTERS))!!

        assertEquals(84.0, forecast.point, tolerance)
        assertEquals((1 - weight) * 87.0 + weight * 50.0, forecast.low, tolerance)
        assertEquals((1 - weight) * 93.0 + weight * 50.0, forecast.high, tolerance)
    }

    @Test
    fun clampingAndPracticeBlendKeepTheOrder() {
        val mastery = Mastery(0.0, CoreConfig.PRACTICE_MIN_CHAPTERS)
        val rising = forecastAt(line(0L to 80.0, 10L to 90.0, 20L to 100.0), 40, mastery)!!
        val falling = forecastAt(line(0L to 20.0, 10L to 10.0, 20L to 0.0), 40, Mastery(100.0, CoreConfig.PRACTICE_MIN_CHAPTERS))!!

        for (forecast in listOf(rising, falling)) {
            assertTrue(forecast.low <= forecast.point && forecast.point <= forecast.high, forecast.toString())
        }
        assertEquals((1 - weight) * 100.0, rising.high, tolerance)
        assertEquals(weight * 100.0, falling.low, tolerance)
    }

    @Test
    fun masteryFromOneChapterIsIgnored() {
        assertEquals(90.0, forecastAt(risingTo90, 30, Mastery(50.0, 1))!!.point, tolerance)
    }

    @Test
    fun gainIsLastMinusFirstByDate() {
        assertEquals(15.0, gainSinceStart(line(20L to 75.0, 0L to 60.0, 10L to 90.0))!!, tolerance)
        assertNull(gainSinceStart(line(0L to 60.0)))
    }

    @Test
    fun reachesUsesTheLowerBound() {
        val forecast = Forecast(85.0, 78.0, 92.0)

        assertFalse(forecast.reaches(80.0))
        assertTrue(forecast.reaches(78.0))
    }
}
