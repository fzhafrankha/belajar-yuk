package app.belajaryuk.android.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import app.belajaryuk.android.R
import app.belajaryuk.core.Forecast
import app.belajaryuk.core.GradeScale
import app.belajaryuk.core.Track
import kotlin.math.roundToInt

// IGCSE and A Level grades sit in 10-point bands (see GradeScale).
private const val GRADE_STEP = 10.0
private const val LINE_HEIGHT_DP = 40
private const val LINE_STROKE_DP = 2f
private const val DOT_RADIUS_DP = 4f
private const val LINE_PERCENT_MAX = 100f

// Where the school-score points end; the rest of the width is for the forecast dot.
private const val SCORES_WIDTH_FRACTION = 0.85f

/** Merdeka shows the 0-100 number, IGCSE and A Level show the grade. */
internal fun scoreText(track: Track, percent: Double): String = GradeScale.toLabel(track, percent)

/** "point (low–high)"; a range inside one grade shows the grade alone. */
internal fun rangeText(track: Track, forecast: Forecast): String {
    val point = scoreText(track, forecast.point)
    val low = scoreText(track, forecast.low)
    val high = scoreText(track, forecast.high)
    return if (low == high) point else "$point ($low–$high)"
}

internal sealed interface TargetStatus {
    data object Reached : TargetStatus

    /** [by] is points for Merdeka, grades for IGCSE and A Level; never below 1. */
    data class Short(val by: Int) : TargetStatus

    /** The point estimate is at the target but the low end of the range is not. */
    data object MayFall : TargetStatus
}

/** Null when there is no target or nothing to judge it against. */
internal fun targetStatus(row: CourseRow): TargetStatus? = when {
    row.course.target == null -> null
    row.reaches == null -> null
    row.reaches -> TargetStatus.Reached
    else -> row.gap?.takeIf { it > 0 }?.let { TargetStatus.Short(shortBy(row.course.track, it)) } ?: TargetStatus.MayFall
}

private fun shortBy(track: Track, gap: Double): Int {
    val amount = if (track == Track.MERDEKA) gap else gap / GRADE_STEP
    return amount.roundToInt().coerceAtLeast(1)
}

private fun tabular(style: TextStyle) = style.copy(fontFeatureSettings = "tnum")

/** Amber for target and forecast markers; the darker shade on light backgrounds keeps it readable. */
private val markerAmber: Color
    @Composable get() =
        if (MaterialTheme.colorScheme.background == DarkColors.background) DarkAmber else Color(0xFF8F5600)

/** Layers 1 and 2 of the dashboard, or the empty state when there are no subjects. */
@Composable
fun DashboardSection(dashboard: Dashboard, onCourse: (String) -> Unit, onNewCourse: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.dash_title),
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleLarge,
        )
        if (dashboard.rows.isEmpty()) {
            Text(stringResource(R.string.dash_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            if (dashboard.withTarget > 0) SummaryCard(dashboard)
            for (row in dashboard.rows) CourseCard(row) { onCourse(row.course.id) }
        }
        FilledTonalButton(onNewCourse, Modifier.fillMaxWidth()) { Text(stringResource(R.string.dash_add_course)) }
    }
}

/** Layer 1; the caller hides it when no course has a target. */
@Composable
fun SummaryCard(dashboard: Dashboard) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                pluralStringResource(R.plurals.dash_summary, dashboard.withTarget, dashboard.reaching, dashboard.withTarget),
                style = tabular(MaterialTheme.typography.titleMedium),
            )
            dashboard.averageGain?.let { gain ->
                Text(
                    stringResource(R.string.dash_average_gain, String.format(LocalLocale.current.platformLocale, "%+.1f", gain)),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = tabular(MaterialTheme.typography.bodyMedium),
                )
            }
        }
    }
}

/** Layer 2: one subject. Tapping opens it. */
@Composable
fun CourseCard(row: CourseRow, onClick: () -> Unit) {
    val track = row.course.track
    val result = when (val outlook = row.outlook) {
        is Outlook.Actual -> stringResource(R.string.dash_result, scoreText(track, outlook.percent))
        is Outlook.Estimate -> stringResource(R.string.dash_estimate, rangeText(track, outlook.forecast))
        Outlook.NotEnough -> pluralStringResource(R.plurals.dash_not_enough, row.scores.size, row.scores.size)
    }
    val target = row.course.target?.let { stringResource(R.string.dash_target, scoreText(track, it)) }
    val status = targetStatus(row)
    val statusText = when (status) {
        TargetStatus.Reached -> stringResource(R.string.dash_reached)
        is TargetStatus.Short -> stringResource(R.string.dash_short_by, status.by)
        TargetStatus.MayFall -> stringResource(R.string.dash_may_fall_short)
        null -> null
    }
    val targetLine = listOfNotNull(target, statusText).joinToString(" · ")
    val description = listOf(row.course.name, result, targetLine).filter { it.isNotBlank() }.joinToString(". ")

    Card(onClick, Modifier.fillMaxWidth()) {
        // One spoken summary instead of the pieces and the unlabelled line.
        Column(
            Modifier.padding(16.dp).clearAndSetSemantics { contentDescription = description },
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(row.course.name, style = MaterialTheme.typography.titleMedium)
            ScoreLine(row)
            Text(result, style = tabular(MaterialTheme.typography.bodyMedium))
            if (targetLine.isNotEmpty()) {
                Text(
                    targetLine,
                    color = if (status == TargetStatus.Reached) doneGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                    style = tabular(MaterialTheme.typography.bodyMedium),
                )
            }
        }
    }
}

/** School scores as a small line on a fixed 0-100 scale, the target as an amber line, the forecast as an amber dot. */
@Composable
private fun ScoreLine(row: CourseRow) {
    val lineColor = MaterialTheme.colorScheme.primary
    val amber = markerAmber
    val target = row.course.target
    val forecast = (row.outlook as? Outlook.Estimate)?.forecast
    val values = row.scores.map { it.percent.toFloat() }
    Canvas(Modifier.fillMaxWidth().height(LINE_HEIGHT_DP.dp)) {
        val stroke = LINE_STROKE_DP.dp.toPx()
        val radius = DOT_RADIUS_DP.dp.toPx()
        fun y(percent: Float) = radius + (size.height - 2 * radius) * (1f - percent / LINE_PERCENT_MAX)
        target?.let { drawLine(amber, Offset(0f, y(it.toFloat())), Offset(size.width, y(it.toFloat())), stroke) }
        val xs = values.indices.map { if (values.size == 1) 0f else size.width * SCORES_WIDTH_FRACTION * it / (values.size - 1) }
        for (i in 1 until values.size) {
            drawLine(lineColor, Offset(xs[i - 1], y(values[i - 1])), Offset(xs[i], y(values[i])), stroke, StrokeCap.Round)
        }
        values.forEachIndexed { i, value -> drawCircle(lineColor, radius, Offset(xs[i], y(value))) }
        forecast?.let { drawCircle(amber, radius, Offset(size.width - radius, y(it.point.toFloat()))) }
    }
}
