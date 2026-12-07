package app.belajaryuk.android.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import app.belajaryuk.core.GradeScale
import app.belajaryuk.core.Track
import java.util.Locale

private const val CHIP_BACKGROUND_ALPHA = 0.14f
private const val CHIP_CORNER_DP = 8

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

/** The subjects as plain rows, then the add button; the status sentence above them is [StatusSentence]. */
@Composable
fun DashboardSection(dashboard: Dashboard, onCourse: (String) -> Unit, onNewCourse: () -> Unit) {
    Column {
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
        actualText(row.course.track, outlook.percent, targetStatus(row), LocalLocale.current.platformLocale),
    )
    is Outlook.Estimate -> stringResource(R.string.dash_estimate, rangeText(row.course.track, outlook.forecast))
    Outlook.NotEnough ->
        if (hasNoScores(row)) stringResource(R.string.dash_no_scores)
        else pluralStringResource(R.plurals.dash_not_enough, row.scores.size, row.scores.size)
}

/** "target 80", or null when the subject has no target. */
@Composable
internal fun targetLabel(row: CourseRow, status: TargetStatus?): String? =
    row.course.target?.let {
        stringResource(R.string.dash_target, targetValueText(row.course.track, it, status, LocalLocale.current.platformLocale))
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
        Text(mutedLine, color = MaterialTheme.colorScheme.onSurfaceVariant, style = tabular(MaterialTheme.typography.bodyMedium))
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

