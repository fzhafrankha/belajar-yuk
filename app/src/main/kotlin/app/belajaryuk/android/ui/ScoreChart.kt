package app.belajaryuk.android.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import app.belajaryuk.android.R
import app.belajaryuk.android.data.SchoolScore
import app.belajaryuk.android.data.ScoreKind
import app.belajaryuk.core.ScoreScale
import java.time.LocalDate
import java.time.temporal.ChronoUnit

private const val CHART_HEIGHT_DP = 200
private const val CHART_INSET_DP = 20f
private const val LABEL_ROOM_DP = 24f
private const val LABEL_MIN_GAP_DP = 28f
private const val LABEL_LIFT_DP = 3f
private const val LINE_STROKE_DP = 2f
private const val GRID_STROKE_DP = 1f
private const val DOT_RADIUS_DP = 4f
private const val RING_FACTOR = 1.9f
private const val BAND_HALF_WIDTH_DP = 10f
private const val BAND_ALPHA = 0.2f
private const val DASH_ON_DP = 8f
private const val DASH_OFF_DP = 6f
private const val PERCENT_MAX = 100.0
private val GRID_PERCENTS = listOf(0.0, 50.0, 100.0)

/** Where [day] falls across the period, 0 at the start and 1 at the end; a day outside stays on the chart. */
internal fun xFraction(day: LocalDate, start: LocalDate, end: LocalDate): Float {
    val span = ChronoUnit.DAYS.between(start, end)
    if (span <= 0) return 0.5f
    return (ChronoUnit.DAYS.between(start, day).toFloat() / span).coerceIn(0f, 1f)
}

/** The axis is a fixed 0-100, so a lone score or equal scores need no special case. */
internal fun yFraction(percent: Double): Float =
    if (percent.isNaN()) 0f else (percent / PERCENT_MAX).toFloat().coerceIn(0f, 1f)

/** Which labels to draw: the last one always, then earlier ones that stay [minGap] clear of the next one kept. */
internal fun labelledIndices(xs: List<Float>, minGap: Float): Set<Int> {
    val kept = mutableSetOf<Int>()
    var nextX = Float.POSITIVE_INFINITY
    for (i in xs.indices.reversed()) {
        if (nextX - xs[i] >= minGap) {
            kept += i
            nextX = xs[i]
        }
    }
    return kept
}

/** The estimate cannot sit before the last score, or its dashed line would run backwards. */
internal fun forecastDay(forecastDate: LocalDate, lastScoreDate: LocalDate?): LocalDate =
    if (lastScoreDate != null && forecastDate < lastScoreDate) lastScoreDate else forecastDate

/** The target label sits above its line, unless a label is already there and the slot below is free. */
internal fun targetLabelAbove(
    above: ClosedFloatingPointRange<Float>,
    below: ClosedFloatingPointRange<Float>,
    occupied: List<ClosedFloatingPointRange<Float>>,
): Boolean {
    fun taken(slot: ClosedFloatingPointRange<Float>) = occupied.any { it.start <= slot.endInclusive && slot.start <= it.endInclusive }
    return !taken(above) || taken(below)
}

/**
 * School [scores] (by date) on a fixed 0-100 axis across the period, the [target] as a dashed amber line, and for an
 * estimate its marker with the range as a band at [forecastDate]. The caller gives the chart its spoken summary.
 */
@Composable
internal fun ScoreChart(
    scores: List<SchoolScore>,
    outlook: Outlook,
    target: Double?,
    scale: ScoreScale,
    periodStart: LocalDate,
    periodEnd: LocalDate,
    forecastDate: LocalDate,
    targetStatus: TargetStatus?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val locale = LocalLocale.current.platformLocale
    val lineColor = MaterialTheme.colorScheme.primary
    val amber = markerAmber
    val gridColor = MaterialTheme.colorScheme.outline
    val labelColor = MaterialTheme.colorScheme.onSurface
    val labelStyle = tabular(MaterialTheme.typography.labelMedium)
    val measurer = rememberTextMeasurer()
    val targetLabel = target?.let { stringResource(R.string.dash_target, targetValueText(scale, it, targetStatus, locale)) }
    val forecast = (outlook as? Outlook.Estimate)?.forecast
    val actualIndex = if (outlook is Outlook.Actual) scores.indexOfLast { it.kind == ScoreKind.SAS } else -1

    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Canvas(Modifier.fillMaxWidth().height(CHART_HEIGHT_DP.dp)) {
            val inset = CHART_INSET_DP.dp.toPx()
            val radius = DOT_RADIUS_DP.dp.toPx()
            val stroke = LINE_STROKE_DP.dp.toPx()
            val top = LABEL_ROOM_DP.dp.toPx()
            val bottom = size.height - radius
            val width = size.width - 2 * inset
            val dashed = PathEffect.dashPathEffect(floatArrayOf(DASH_ON_DP.dp.toPx(), DASH_OFF_DP.dp.toPx()))
            // drawPath, not drawLine: a dash effect on drawLine is ignored on API 26-27.
            fun dashedLine(color: Color, from: Offset, to: Offset) =
                drawPath(Path().apply { moveTo(from.x, from.y); lineTo(to.x, to.y) }, color, style = Stroke(stroke, pathEffect = dashed))
            fun x(day: LocalDate) = inset + width * xFraction(day, periodStart, periodEnd)
            fun y(percent: Double) = top + (bottom - top) * (1f - yFraction(percent))

            val lift = LABEL_LIFT_DP.dp.toPx()
            val drawn = mutableListOf<Rect>()
            fun label(text: String, centerX: Float, anchorY: Float) {
                val layout = measurer.measure(text, labelStyle)
                val labelX = (centerX - layout.size.width / 2f).coerceIn(0f, size.width - layout.size.width)
                val topLeft = Offset(labelX, anchorY - layout.size.height - lift)
                drawText(layout, labelColor, topLeft)
                drawn += Rect(topLeft, Size(layout.size.width.toFloat(), layout.size.height.toFloat()))
            }

            for (percent in GRID_PERCENTS) {
                drawLine(gridColor, Offset(inset, y(percent)), Offset(inset + width, y(percent)), GRID_STROKE_DP.dp.toPx())
            }
            target?.let {
                dashedLine(amber, Offset(inset, y(it)), Offset(inset + width, y(it)))
            }

            val xs = scores.map { x(it.date) }
            val points = scores.mapIndexed { i, score -> Offset(xs[i], y(score.percent)) }
            for (i in 1 until points.size) drawLine(lineColor, points[i - 1], points[i], stroke, StrokeCap.Round)

            val forecastX = x(forecastDay(forecastDate, scores.lastOrNull()?.date))
            forecast?.let {
                val band = BAND_HALF_WIDTH_DP.dp.toPx()
                drawRect(
                    amber.copy(alpha = BAND_ALPHA),
                    Offset(forecastX - band, y(it.high)),
                    Size(2 * band, y(it.low) - y(it.high)),
                )
                points.lastOrNull()?.let { last ->
                    dashedLine(amber, last, Offset(forecastX, y(it.point)))
                }
                drawCircle(amber, radius, Offset(forecastX, y(it.point)))
            }
            points.forEach { drawCircle(lineColor, radius, it) }
            points.getOrNull(actualIndex)?.let { drawCircle(lineColor, radius * RING_FACTOR, it, style = Stroke(stroke)) }

            val shown = labelledIndices(xs + listOfNotNull(forecast?.let { forecastX }), LABEL_MIN_GAP_DP.dp.toPx())
            for (i in shown) {
                if (i < scores.size) {
                    label(scaleText(scale, scores[i].percent, locale), xs[i], points[i].y - radius)
                } else if (forecast != null) {
                    label(scoreText(scale, forecast.point, locale), forecastX, y(forecast.point) - radius)
                }
            }
            // Last, at the right edge, on whichever side of the line is clear of the labels already drawn.
            target?.let {
                val layout = measurer.measure(targetLabel.orEmpty(), labelStyle)
                val height = layout.size.height.toFloat()
                val left = size.width - layout.size.width
                val aboveTop = y(it) - radius - lift - height
                val belowTop = y(it) + radius + lift
                val occupied = drawn.filter { rect -> rect.right > left }.map { rect -> rect.top..rect.bottom }
                val above = targetLabelAbove(aboveTop..aboveTop + height, belowTop..belowTop + height, occupied)
                drawText(layout, amber, Offset(left, if (above) aboveTop else belowTop))
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = CHART_INSET_DP.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            val muted = MaterialTheme.colorScheme.onSurfaceVariant
            Text(context.formatDate(periodStart), color = muted, style = tabular(MaterialTheme.typography.labelSmall))
            Text(context.formatDate(periodEnd), color = muted, style = tabular(MaterialTheme.typography.labelSmall))
        }
    }
}
