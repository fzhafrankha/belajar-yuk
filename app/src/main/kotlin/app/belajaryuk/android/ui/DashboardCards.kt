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
import java.util.Locale

private const val LINE_HEIGHT_DP = 40
private const val LINE_STROKE_DP = 2f
private const val DOT_RADIUS_DP = 4f
private const val LINE_PERCENT_MAX = 100f

// Where the school-score points end; the rest of the width is for the forecast dot.
private const val SCORES_WIDTH_FRACTION = 0.85f

/** Merdeka and Other show the 0-100 number, IGCSE and A Level show the grade. */
internal fun scoreText(track: Track, percent: Double): String = GradeScale.toLabel(track, percent)

/** "point (low–high)"; a range inside one grade shows the grade alone. */
internal fun rangeText(track: Track, forecast: Forecast): String {
    val point = scoreText(track, forecast.point)
    val low = scoreText(track, forecast.low)
    val high = scoreText(track, forecast.high)
    return if (low == high) point else "$point ($low–$high)"
}

internal sealed interface TargetStatus {
    /** A real result at or above the target; the only state shown in green. */
    data object Reached : TargetStatus

    /** A forecast whose low end is at or above the target. */
    data object OnTrack : TargetStatus

    /** [by] is points for the 0-100 tracks, grades for IGCSE and A Level; never below 1. */
    data class Short(val by: Int) : TargetStatus

    /** A real result under the target that rounds to it, so the exact value is shown. */
    data object Below : TargetStatus

    /** Below the target by the number, but not by a whole shown grade, or the low end of the range is under it. */
    data object MayFall : TargetStatus
}

/** Null when there is no target or nothing to judge it against. */
internal fun targetStatus(row: CourseRow): TargetStatus? {
    val target = row.course.target ?: return null
    val outlook = row.outlook
    val value = when (outlook) {
        is Outlook.Actual -> outlook.percent
        is Outlook.Estimate -> outlook.forecast.point
        Outlook.NotEnough -> return null
    }
    return when (row.reaches) {
        null -> null
        true -> if (outlook is Outlook.Actual) TargetStatus.Reached else TargetStatus.OnTrack
        false -> shortBy(row.course.track, target, value)?.let { TargetStatus.Short(it) }
            ?: if (outlook is Outlook.Actual) TargetStatus.Below else TargetStatus.MayFall
    }
}

/** Points for the 0-100 tracks, whole grades for the others, both from the shown values; null when they do not differ. */
private fun shortBy(track: Track, target: Double, value: Double): Int? {
    val labels = GradeScale.labels(track)
    val shown = if (labels.isEmpty()) {
        scoreText(track, target).toInt() - scoreText(track, value).toInt()
    } else {
        labels.indexOf(scoreText(track, value)) - labels.indexOf(scoreText(track, target))
    }
    return shown.takeIf { it > 0 }
}

/** A real result as shown: rounded, except under its target while the rounded number would equal the target. */
internal fun actualText(track: Track, percent: Double, status: TargetStatus?, locale: Locale): String =
    if (status == TargetStatus.Below) formatNumber(percent, locale) else scoreText(track, percent)

/** The target as shown: rounded, except beside a [TargetStatus.Below] result, which is exact, so both numbers have the same precision. */
internal fun targetValueText(track: Track, target: Double, status: TargetStatus?, locale: Locale): String =
    if (status == TargetStatus.Below) formatNumber(target, locale) else scoreText(track, target)

/** No score at all: the card says so and draws no line. */
internal fun hasNoScores(row: CourseRow): Boolean = row.outlook == Outlook.NotEnough && row.scores.isEmpty()

internal fun tabular(style: TextStyle) = style.copy(fontFeatureSettings = "tnum")

/** Amber for target and forecast markers; the darker shade on light backgrounds keeps it readable. */
internal val markerAmber: Color
    @Composable get() =
        if (MaterialTheme.colorScheme.background == DarkColors.background) DarkAmber else AmberOnLight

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

/** "Result: 83", "Estimate: 78 (72–84)" or how few scores there are; the same words on the card and the detail. */
@Composable
internal fun resultText(row: CourseRow): String = when (val outlook = row.outlook) {
    is Outlook.Actual -> stringResource(
        R.string.dash_result,
        actualText(row.course.track, outlook.percent, targetStatus(row), LocalLocale.current.platformLocale),
    )
    is Outlook.Estimate -> stringResource(R.string.dash_estimate, rangeText(row.course.track, outlook.forecast))
    Outlook.NotEnough ->
        if (hasNoScores(row)) stringResource(R.string.dash_no_scores)
        else pluralStringResource(R.plurals.dash_not_enough, row.scores.size, row.scores.size)
}

/** "target 80" and, when it can be judged, "reached", "on track", "short by 3" or "may fall short". */
@Composable
internal fun targetParts(row: CourseRow, status: TargetStatus?): List<String> {
    val locale = LocalLocale.current.platformLocale
    val target = row.course.target?.let {
        stringResource(R.string.dash_target, targetValueText(row.course.track, it, status, locale))
    }
    val statusText = when (status) {
        TargetStatus.Reached -> stringResource(R.string.dash_reached)
        TargetStatus.OnTrack -> stringResource(R.string.dash_on_track)
        is TargetStatus.Short -> stringResource(R.string.dash_short_by, status.by)
        TargetStatus.MayFall -> stringResource(R.string.dash_may_fall_short)
        TargetStatus.Below -> stringResource(R.string.dash_below_target)
        null -> null
    }
    return listOfNotNull(target, statusText)
}

/** Green only for a real reached result; indigo is for buttons and links, so the rest is muted text. */
@Composable
internal fun targetColor(status: TargetStatus?): Color = when (status) {
    TargetStatus.Reached -> doneGreen
    else -> MaterialTheme.colorScheme.onSurfaceVariant
}

/** Layer 2: one subject. Tapping opens it. */
@Composable
fun CourseCard(row: CourseRow, onClick: () -> Unit) {
    val result = resultText(row)
    val status = targetStatus(row)
    val targetParts = targetParts(row, status)
    val targetLine = targetParts.joinToString(" · ")
    val description = (listOf(row.course.name, result) + targetParts).joinToString(", ")

    Card(onClick, Modifier.fillMaxWidth()) {
        // One spoken summary instead of the pieces and the unlabelled line.
        Column(
            Modifier.padding(16.dp).clearAndSetSemantics { contentDescription = description },
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(row.course.name, style = MaterialTheme.typography.titleMedium)
            if (row.scores.isNotEmpty()) ScoreLine(row)
            Text(result, style = tabular(MaterialTheme.typography.bodyMedium))
            if (targetLine.isNotEmpty()) {
                Text(targetLine, color = targetColor(status), style = tabular(MaterialTheme.typography.bodyMedium))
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
        // Start at the dot radius so a single dot is not clipped at the edge.
        val xs = values.indices.map {
            if (values.size == 1) radius else radius + (size.width * SCORES_WIDTH_FRACTION - radius) * it / (values.size - 1)
        }
        for (i in 1 until values.size) {
            drawLine(lineColor, Offset(xs[i - 1], y(values[i - 1])), Offset(xs[i], y(values[i])), stroke, StrokeCap.Round)
        }
        values.forEachIndexed { i, value -> drawCircle(lineColor, radius, Offset(xs[i], y(value))) }
        forecast?.let { drawCircle(amber, radius, Offset(size.width - radius, y(it.point.toFloat()))) }
    }
}
