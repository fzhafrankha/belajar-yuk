package app.belajaryuk.android.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import app.belajaryuk.android.R
import app.belajaryuk.core.Forecast
import app.belajaryuk.android.data.gradeScale
import app.belajaryuk.core.GradeScale
import app.belajaryuk.core.LabelledScale
import app.belajaryuk.core.NumericScale
import app.belajaryuk.core.ScoreScale
import app.belajaryuk.core.Track
import java.util.Locale

private const val CHIP_BACKGROUND_ALPHA = 0.14f
private const val CHIP_CORNER_DP = 8

internal fun scoreText(track: Track, percent: Double): String = scoreText(GradeScale.of(track), percent)

/** Merdeka and 0-100 show the whole number, other number scales up to two decimals, the grade scales the grade. */
internal fun scoreText(scale: ScoreScale, percent: Double, locale: Locale = Locale.ROOT): String = scale.toLabel(percent, locale)

internal fun rangeText(track: Track, forecast: Forecast): String = rangeText(GradeScale.of(track), forecast)

/** "point (low–high)"; a range inside one grade shows the grade alone. On a lower-is-better scale the numbers still go up: "1.4 (1–3.5)". */
internal fun rangeText(scale: ScoreScale, forecast: Forecast, locale: Locale = Locale.ROOT): String {
    val point = scoreText(scale, forecast.point, locale)
    val reversed = scale is NumericScale && !scale.higherIsBetter
    val low = scoreText(scale, if (reversed) forecast.high else forecast.low, locale)
    val high = scoreText(scale, if (reversed) forecast.low else forecast.high, locale)
    return if (low == high) point else "$point ($low–$high)"
}

internal sealed interface TargetStatus {
    /** A real result at or above the target; the only state shown in green. */
    data object Reached : TargetStatus

    /** A forecast whose low end is at or above the target. */
    data object OnTrack : TargetStatus

    /** [by] is whole points on a 0-100 or wider number scale, else whole grades; never below 1. */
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
        false -> shortBy(row.course.gradeScale, target, value)?.let { TargetStatus.Short(it) }
            ?: if (outlook is Outlook.Actual) TargetStatus.Below else TargetStatus.MayFall
    }
}

/**
 * Whole points on a whole-number scale, whole grades on a grade scale, both from the shown values; null when they do
 * not differ, and on a decimal scale (GPA 0-4), whose gap is not a whole number.
 */
private fun shortBy(scale: ScoreScale, target: Double, value: Double): Int? {
    val shown = when (scale) {
        is LabelledScale -> scale.labels.indexOf(scoreText(scale, value)) - scale.labels.indexOf(scoreText(scale, target))
        is NumericScale -> {
            if (!scale.wholeNumbers) return null
            val gap = scoreText(scale, target).toInt() - scoreText(scale, value).toInt()
            if (scale.higherIsBetter) gap else -gap
        }
    }
    return shown.takeIf { it > 0 }
}

internal fun actualText(track: Track, percent: Double, status: TargetStatus?, locale: Locale): String =
    actualText(GradeScale.of(track), percent, status, locale)

/** A real result as shown: rounded, except under its target while the rounded number would equal the target. */
internal fun actualText(scale: ScoreScale, percent: Double, status: TargetStatus?, locale: Locale): String =
    if (status == TargetStatus.Below) scale.toExact(percent, locale) else scoreText(scale, percent, locale)

internal fun targetValueText(track: Track, target: Double, status: TargetStatus?, locale: Locale): String =
    targetValueText(GradeScale.of(track), target, status, locale)

/** The target as shown: rounded, except beside a [TargetStatus.Below] result, which is exact, so both numbers have the same precision. */
internal fun targetValueText(scale: ScoreScale, target: Double, status: TargetStatus?, locale: Locale): String =
    if (status == TargetStatus.Below) scale.toExact(target, locale) else scoreText(scale, target, locale)

/** No score at all: the card says so and draws no line. */
internal fun hasNoScores(row: CourseRow): Boolean = row.outlook == Outlook.NotEnough && row.scores.isEmpty()

internal fun tabular(style: TextStyle) = style.copy(fontFeatureSettings = "tnum")

/** Amber for target and forecast markers; the darker shade on light backgrounds keeps it readable. */
internal val markerAmber: Color
    @Composable get() =
        if (MaterialTheme.colorScheme.background == DarkColors.background) DarkAmber else AmberOnLight

/** The subjects as plain rows, then the add button; the status sentence above them is [StatusSentence]. */
@Composable
fun DashboardSection(dashboard: Dashboard, onCourse: (String) -> Unit, onNewCourse: () -> Unit) {
    Column {
        WeeklyBars(dashboard)
        Text(
            stringResource(R.string.dash_title),
            Modifier.padding(bottom = 4.dp).semantics { heading() },
            style = MaterialTheme.typography.titleMedium,
        )
        for (row in dashboard.rows) SubjectRow(row) { onCourse(row.course.id) }
        TextButton(onNewCourse, Modifier.fillMaxWidth()) { Text(stringResource(R.string.dash_add_course)) }
    }
}

/** The one sentence under the title: how many subjects reach the target, or what to do first when there are none. */
@Composable
fun StatusSentence(dashboard: Dashboard) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (dashboard.rows.isEmpty()) {
            Text(stringResource(R.string.dash_empty), style = MaterialTheme.typography.titleLarge)
        } else if (dashboard.withTarget > 0) {
            Text(
                pluralStringResource(R.plurals.dash_summary, dashboard.withTarget, dashboard.reaching, dashboard.withTarget),
                style = tabular(MaterialTheme.typography.headlineLarge),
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
        actualText(row.course.gradeScale, outlook.percent, targetStatus(row), LocalLocale.current.platformLocale),
    )
    is Outlook.Estimate -> stringResource(R.string.dash_estimate, rangeText(row.course.gradeScale, outlook.forecast, LocalLocale.current.platformLocale))
    Outlook.NotEnough ->
        if (hasNoScores(row)) stringResource(R.string.dash_no_scores)
        else pluralStringResource(R.plurals.dash_not_enough, row.scores.size, row.scores.size)
}

/** "target 80", or null when the subject has no target. */
@Composable
internal fun targetLabel(row: CourseRow, status: TargetStatus?): String? =
    row.course.target?.let {
        stringResource(R.string.dash_target, targetValueText(row.course.gradeScale, it, status, LocalLocale.current.platformLocale))
    }

/** "reached", "on track", "short by 3", "may fall short" or "below target"; null when it cannot be judged. */
@Composable
internal fun statusLabel(status: TargetStatus?): String? = when (status) {
    TargetStatus.Reached -> stringResource(R.string.dash_reached)
    TargetStatus.OnTrack -> stringResource(R.string.dash_on_track)
    is TargetStatus.Short -> stringResource(R.string.dash_short_by, status.by)
    TargetStatus.MayFall -> stringResource(R.string.dash_may_fall_short)
    TargetStatus.Below -> stringResource(R.string.dash_below_target)
    null -> null
}

/** "target 80" and, when it can be judged, its status. */
@Composable
internal fun targetParts(row: CourseRow, status: TargetStatus?): List<String> =
    listOfNotNull(targetLabel(row, status), statusLabel(status))

/** Green only for a real reached result; indigo is for buttons and links, so the rest is muted text. */
@Composable
internal fun targetColor(status: TargetStatus?): Color = when (status) {
    TargetStatus.Reached -> doneGreen
    else -> MaterialTheme.colorScheme.onSurfaceVariant
}

/** Green for a reached result, indigo when on track, amber when it may fall short; no status, no accent. */
@Composable
private fun statusAccent(status: TargetStatus?): Color = when (status) {
    TargetStatus.Reached -> doneGreen
    TargetStatus.OnTrack, null -> MaterialTheme.colorScheme.primary
    is TargetStatus.Short, TargetStatus.MayFall, TargetStatus.Below -> markerAmber
}

/** One subject as a plain row: name and status, the rule axis, then a muted line. Tapping opens it. */
@Composable
private fun SubjectRow(row: CourseRow, onClick: () -> Unit) {
    val result = resultText(row)
    val status = targetStatus(row)
    val targetParts = targetParts(row, status)
    val mutedLine = listOfNotNull(result, targetLabel(row, status)).joinToString(" · ")
    val description = (listOf(row.course.name, result) + targetParts).joinToString(", ")
    val accent = statusAccent(status)
    val outlook = row.outlook
    val estimate = (outlook as? Outlook.Estimate)?.forecast

    // One spoken summary instead of the pieces and the unlabelled axis.
    Column(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).bottomHairline().padding(vertical = 12.dp)
            .clearAndSetSemantics { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(Modifier.heightIn(min = 32.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(row.course.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            statusLabel(status)?.let { StatusChip(it, accent) }
        }
        if (row.course.target != null || outlook !is Outlook.NotEnough) {
            RuleAxis(
                target = row.course.target?.toFloat(),
                low = estimate?.low?.toFloat(),
                high = estimate?.high?.toFloat(),
                actual = (outlook as? Outlook.Actual)?.percent?.toFloat(),
                band = accent,
            )
        }
        if (row.scores.size >= 2) ScoreLine(row, accent)
        Text(mutedLine, color = MaterialTheme.colorScheme.onSurfaceVariant, style = tabular(MaterialTheme.typography.bodyMedium))
    }
}

private const val LINE_HEIGHT_DP = 40
private const val LINE_STROKE_DP = 2f
private const val DOT_RADIUS_DP = 3f
private const val LINE_MIN_SPAN = 20f

/** School scores as a small trend line, scaled to the scores and target with a minimum span so small moves stay readable; the forecast is the band on the axis above. */
@Composable
private fun ScoreLine(row: CourseRow, accent: Color) {
    val lineColor = MaterialTheme.colorScheme.primary
    val targetColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
    val target = row.course.target
    val values = row.scores.map { it.percent.toFloat() }
    val shown = values + listOfNotNull(target?.toFloat())
    val mid = (shown.min() + shown.max()) / 2f
    val half = maxOf(shown.max() - shown.min(), LINE_MIN_SPAN) / 2f
    Canvas(Modifier.fillMaxWidth().padding(bottom = 4.dp).height(LINE_HEIGHT_DP.dp)) {
        val stroke = LINE_STROKE_DP.dp.toPx()
        val radius = DOT_RADIUS_DP.dp.toPx()
        fun y(percent: Float) = radius + (size.height - 2 * radius) * (1f - (percent - (mid - half)) / (2 * half))
        target?.let { drawLine(targetColor, Offset(0f, y(it.toFloat())), Offset(size.width, y(it.toFloat())), 1.dp.toPx()) }
        val xs = values.indices.map { radius + (size.width - 2 * radius) * it / (values.size - 1) }
        for (i in 1 until values.size) {
            drawLine(lineColor, Offset(xs[i - 1], y(values[i - 1])), Offset(xs[i], y(values[i])), stroke, StrokeCap.Round)
        }
        values.forEachIndexed { i, value -> drawCircle(if (i == values.lastIndex) accent else lineColor, radius, Offset(xs[i], y(value))) }
    }
}

/** Study hours per week across every subject: one bar per week, the latest in the primary colour, the rest muted. */
@Composable
fun WeeklyBars(dashboard: Dashboard) {
    val weeks = dashboard.rows.maxOfOrNull { it.weeklyMinutes.size } ?: 0
    if (weeks == 0) return
    val totals = List(weeks) { week -> dashboard.rows.sumOf { it.weeklyMinutes.getOrElse(week) { 0 } } }
    if (totals.all { it == 0 }) return
    val peak = totals.max().toFloat()
    val heading = stringResource(R.string.detail_study_heading)
    val bar = MaterialTheme.colorScheme.outline
    val latest = MaterialTheme.colorScheme.primary
    Column(
        Modifier.fillMaxWidth().padding(top = 8.dp).clearAndSetSemantics { contentDescription = heading },
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(heading, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        Canvas(Modifier.fillMaxWidth().height(48.dp)) {
            val gap = 8.dp.toPx()
            val width = (size.width - gap * (totals.size - 1)) / totals.size
            totals.forEachIndexed { i, minutes ->
                val h = (size.height * minutes / peak).coerceAtLeast(2.dp.toPx())
                drawRoundRect(if (i == totals.lastIndex) latest else bar, Offset(i * (width + gap), size.height - h), Size(width, h), CornerRadius(1.dp.toPx()))
            }
        }
    }
}

@Composable
private fun StatusChip(text: String, accent: Color) {
    Text(
        text,
        Modifier.background(accent.copy(alpha = CHIP_BACKGROUND_ALPHA), RoundedCornerShape(CHIP_CORNER_DP.dp))
            .padding(horizontal = 8.dp, vertical = 2.dp),
        color = accent,
        style = MaterialTheme.typography.labelMedium,
    )
}

