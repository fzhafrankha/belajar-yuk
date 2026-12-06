package app.belajaryuk.core

import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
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
        // Scores 60, 72, 78 on days 0, 10, 20: line 70 + 0.9 * (day - 10); residuals -1, 2, -1.
        val forecast = forecastAt(line(0L to 60.0, 10L to 72.0, 20L to 78.0), 30)!!
        val s = sqrt(6.0 / (3 - 2))
        val sxx = 200.0
        val expected = CoreConfig.FORECAST_SIGMAS * s * sqrt(1.0 + 1.0 / 3 + (30 - 10) * (30 - 10) / sxx)

        assertEquals(88.0, forecast.point, tolerance)
        assertEquals(expected, (forecast.high - forecast.low) / 2, tolerance)
        assertEquals(8.944, expected, 0.001)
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
