package app.belajaryuk.core

import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** A score as percent 0..100 on a day counted from the epoch. */
data class ScorePoint(val epochDay: Long, val percent: Double)

/** Practice mastery as percent 0..100, over this many chapters. */
data class Mastery(val percent: Double, val chapters: Int)

/** A predicted percent with the range it is likely to fall in. */
data class Forecast(val point: Double, val low: Double, val high: Double)

private fun clampPercent(value: Double) = min(100.0, max(0.0, value))

/** Forecast for [targetDay] from a least squares line, or null with too few scores. [minHalfWidth] is the narrowest range shown. */
fun forecastAt(
    scores: List<ScorePoint>,
    targetDay: Long,
    mastery: Mastery? = null,
    minHalfWidth: Double = CoreConfig.FORECAST_MIN_HALF_WIDTH,
): Forecast? {
    val n = scores.size
    if (n < CoreConfig.FORECAST_MIN_SCORES) return null

    val meanX = scores.sumOf { it.epochDay.toDouble() } / n
    val meanY = scores.sumOf { it.percent } / n
    val sxx = scores.sumOf { (it.epochDay - meanX) * (it.epochDay - meanX) }
    val sxy = scores.sumOf { (it.epochDay - meanX) * (it.percent - meanY) }
    val x0 = targetDay - meanX

    // All scores on one day: no slope, so the mean and its spread stand in for the line.
    val slope = if (sxx == 0.0) 0.0 else sxy / sxx
    val point = meanY + slope * x0
    val sse = scores.sumOf { val r = it.percent - (meanY + slope * (it.epochDay - meanX)); r * r }
    val df = if (sxx == 0.0) n - 1 else n - 2 // the mean alone, or mean and slope, were fitted
    val s = sqrt(sse / df)
    val leverage = if (sxx == 0.0) 0.0 else x0 * x0 / sxx
    val halfWidth = max(minHalfWidth, TQuantiles.twoSided95(df) * s * sqrt(1.0 + 1.0 / n + leverage))

    val trend = Forecast(clampPercent(point), clampPercent(point - halfWidth), clampPercent(point + halfWidth))
    if (mastery == null || mastery.chapters < CoreConfig.PRACTICE_MIN_CHAPTERS) return trend

    val weight = CoreConfig.PRACTICE_WEIGHT
    fun blend(value: Double) = (1 - weight) * value + weight * clampPercent(mastery.percent)
    return Forecast(blend(trend.point), blend(trend.low), blend(trend.high))
}

/** Last score minus first by date, or null with fewer than two scores. */
fun gainSinceStart(scores: List<ScorePoint>): Double? {
    if (scores.size < 2) return null
    val byDay = scores.sortedBy { it.epochDay }
    return byDay.last().percent - byDay.first().percent
}

/** Whether even the low end of the range reaches [target]. */
fun Forecast.reaches(target: Double): Boolean = low >= target
