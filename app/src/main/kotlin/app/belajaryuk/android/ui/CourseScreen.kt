package app.belajaryuk.android.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.belajaryuk.android.R
import app.belajaryuk.android.data.Course
import app.belajaryuk.android.data.Store
import app.belajaryuk.android.data.gradeScale
import app.belajaryuk.android.practice.loadPearson
import app.belajaryuk.core.FeatureFlags
import app.belajaryuk.core.GradeScale
import app.belajaryuk.core.Mastery
import app.belajaryuk.core.NumericScale
import app.belajaryuk.core.PearsonLink
import app.belajaryuk.core.Track
import app.belajaryuk.core.pearsonLinksFor
import app.belajaryuk.core.scorablePearsonLinks
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.math.roundToInt

private const val BAR_AREA_HEIGHT_DP = 80
private const val BAR_WIDTH_DP = 24
private const val BAR_MIN_HEIGHT_DP = 2
private const val BAR_LABEL_HEIGHT_DP = 36
private const val MUTED_BAR_ALPHA = 0.4f
private const val MINUTES_PER_HOUR = 60

internal enum class WeekLabel { THIS, LAST, NONE }

/** Only the current and the previous week are named; [index] 0 is the oldest of [count]. */
internal fun weekLabel(index: Int, count: Int): WeekLabel = when (count - 1 - index) {
    0 -> WeekLabel.THIS
    1 -> WeekLabel.LAST
    else -> WeekLabel.NONE
}

/** Each week as a share of the longest one; all zero when nothing was studied. */
internal fun barFractions(minutes: List<Int>): List<Float> {
    val longest = minutes.maxOrNull()?.takeIf { it > 0 } ?: return minutes.map { 0f }
    return minutes.map { it.toFloat() / longest }
}

/** "2" for whole hours, else one decimal ("1.5", or "1,5" in Indonesian). */
internal fun hoursText(minutes: Int, locale: Locale): String =
    if (minutes % MINUTES_PER_HOUR == 0) (minutes / MINUTES_PER_HOUR).toString()
    else String.format(locale, "%.1f", minutes.toDouble() / MINUTES_PER_HOUR)

/** Layer 3: one subject with its chart, study hours, chapter mastery and scores. */
@Composable
fun CourseScreen(courseId: String, onBack: () -> Unit, onEditCourse: () -> Unit, onAddScore: () -> Unit) {
    val context = LocalContext.current
    val rowFor = remember(courseId) {
        memoizeLast<List<Any?>, CourseRow?> {
            val store = Store(context)
            buildDashboard(
                store.courses.filter { it.id == courseId }, store.scores, store.practice, store.history,
                LocalDate.now(), ZoneId.systemDefault(),
            ).rows.singleOrNull()
        }
    }
    // Read here so a saved past-paper score redraws this screen, and with it the mastery line.
    var pearsonSaves by remember { mutableIntStateOf(0) }
    val row = rowFor(dashboardKey(Store(context), LocalDate.now(), ZoneId.systemDefault()) + pearsonSaves)
    BackHandler(onBack = onBack)
    if (row == null) {
        // Deleted since this screen was saved.
        LaunchedEffect(Unit) { onBack() }
        return
    }
    val course = row.course
    val track = course.track
    val scale = course.gradeScale
    val status = targetStatus(row)
    val result = resultText(row)
    val targetParts = targetParts(row, status)
    val chartHeading = stringResource(R.string.detail_chart_heading)
    val locale = LocalLocale.current.platformLocale
    val latest = row.scores.lastOrNull()?.let { stringResource(R.string.detail_cd_latest, scaleText(scale, it.percent, locale)) }
    val chartDescription = (listOfNotNull(chartHeading, latest, result) + targetParts).joinToString(", ")

    // The axis shows the result against the target: a dot for a real result, a band and dot for an estimate.
    val forecast = (row.outlook as? Outlook.Estimate)?.forecast
    val actual = when (val outlook = row.outlook) {
        is Outlook.Actual -> outlook.percent
        is Outlook.Estimate -> outlook.forecast.point
        Outlook.NotEnough -> null
    }
    val mayFall = status == TargetStatus.MayFall || status is TargetStatus.Short || status == TargetStatus.Below
    ScreenWithBottomBar(
        bottomBar = {
            Button(onAddScore, Modifier.fillMaxWidth()) { Text(stringResource(R.string.detail_add_score), style = PrimaryLabel) }
        },
    ) {
        Text(course.name, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
        Text(curriculumText(course), color = MaterialTheme.colorScheme.onSurfaceVariant)

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(chartHeading, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
            if (row.scores.isEmpty()) {
                Text(stringResource(R.string.detail_chart_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                // The ruler is decoration over the same facts the chart's description already speaks.
                RuleAxis(
                    Modifier.clearAndSetSemantics { },
                    target = course.target?.toFloat(),
                    low = forecast?.low?.toFloat(),
                    high = forecast?.high?.toFloat(),
                    actual = actual?.toFloat(),
                    band = if (mayFall) markerAmber else MaterialTheme.colorScheme.primary,
                )
                ScoreChart(
                    row.scores, row.outlook, course.target, scale, course.periodStart, course.periodEnd,
                    course.examDate ?: course.periodEnd, status,
                    Modifier.clearAndSetSemantics { contentDescription = chartDescription },
                )
            }
            Text(result, style = tabular(MaterialTheme.typography.bodyLarge))
            if (targetParts.isNotEmpty()) {
                Text(targetParts.joinToString(" · "), color = targetColor(status), style = tabular(MaterialTheme.typography.bodyLarge))
            }
        }
        if (row.outlook is Outlook.Estimate) {
            Text(
                stringResource(R.string.detail_estimate_note),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }

        Text(
            stringResource(R.string.detail_study_heading),
            Modifier.padding(top = 8.dp).semantics { heading() },
            style = MaterialTheme.typography.titleMedium,
        )
        StudyBars(row.weeklyMinutes)

        if (FeatureFlags.CURRENT.practiceQuestions) {
            Text(
                stringResource(R.string.detail_mastery_heading),
                Modifier.padding(top = 8.dp).semantics { heading() },
                style = MaterialTheme.typography.titleMedium,
            )
            MasteryText(row.mastery)
            val papers = remember(course.track, course.catalogId) {
                course.catalogId?.let { scorablePearsonLinks(pearsonLinksFor(loadPearson(context), course.track, it)) }.orEmpty()
            }
            if (papers.isNotEmpty()) PearsonScoreRow(course.id, papers) { pearsonSaves++ }
        }

        if (row.scores.isNotEmpty()) {
            Column {
                Text(
                    stringResource(R.string.score_list_heading),
                    Modifier.padding(top = 8.dp).semantics { heading() },
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    stringResource(R.string.detail_scores_hint),
                    Modifier.padding(bottom = 4.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
                // Deleting lives on the score screen, so a row opens that.
                val openLabel = stringResource(R.string.detail_score_open)
                for (score in row.scores.asReversed()) {
                    HairlineRow(Modifier.clickable(onClickLabel = openLabel, role = Role.Button, onClick = onAddScore)) {
                        Text(
                            "${kindLabel(score.kind, track)} · ${scaleText(scale, score.percent, locale)} · ${context.formatDate(score.date)}",
                            style = tabular(MaterialTheme.typography.bodyMedium),
                        )
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onEditCourse) { Text(stringResource(R.string.course_edit_title)) }
            TextButton(onBack) { Text(stringResource(R.string.course_back)) }
        }
    }
}

/** The curriculum, and for Other its grading scale: "Other · GPA 0–4". */
@Composable
private fun curriculumText(course: Course): String {
    val curriculum = stringResource(trackNameRes(course.track))
    if (course.track != Track.OTHER) return curriculum
    val choice = ScaleChoice.of(course.scale, LocalLocale.current.platformLocale)
    val preset = GradeScale.PRESETS.firstOrNull { it.id == choice.key }?.name?.pick(stringResource(R.string.course_content_language))
    val scale = preset ?: (course.gradeScale as? NumericScale)?.let { "${stringResource(R.string.scale_custom)} (${rangeHint(it)})" }
    return listOfNotNull(curriculum, scale).joinToString(" · ")
}

/**
 * A past-paper score, typed outside the session after the paper was done inside it: a percent (also on the Edexcel
 * tracks), saved as a manual practice result of that paper.
 */
@Composable
private fun PearsonScoreRow(courseId: String, papers: List<PearsonLink>, onSaved: () -> Unit) {
    val context = LocalContext.current
    val locale = LocalLocale.current.platformLocale
    val language = stringResource(R.string.quiz_content_language)
    var paperId by rememberSaveable { mutableStateOf(papers.first().id) }
    var input by rememberSaveable { mutableStateOf("") }
    var saved by rememberSaveable { mutableStateOf<String?>(null) }
    val paper = papers.firstOrNull { it.id == paperId } ?: papers.first()
    val valid = GradeScale.parsePercent(input) != null
    Text(
        stringResource(R.string.pearson_score_heading),
        Modifier.padding(top = 8.dp).semantics { heading() },
        style = MaterialTheme.typography.titleMedium,
    )
    Text(stringResource(R.string.pearson_score_hint), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
    Column(Modifier.selectableGroup()) {
        for (p in papers) {
            ChoiceRow(p.title.pick(language), p.id == paper.id, {
                paperId = p.id
                saved = null
            })
        }
    }
    val invalid = input.isNotBlank() && !valid
    // The plain 0..100 number field, whatever this course's own scale.
    ScaleField(stringResource(R.string.pearson_score_value), GradeScale.PERCENT, input, {
        input = it
        saved = null
    }, invalid)
    if (invalid) Text(stringResource(R.string.pearson_score_invalid), color = MaterialTheme.colorScheme.error)
    TextButton(
        {
            pearsonScore(courseId, paper, input, Instant.now())?.let {
                Store(context).addPractice(it)
                saved = formatNumber(it.percent, locale)
                input = ""
                onSaved()
            }
        },
        enabled = valid,
    ) { Text(stringResource(R.string.pearson_score_save)) }
    saved?.let { Text(stringResource(R.string.pearson_score_saved, it), color = MaterialTheme.colorScheme.onSurfaceVariant) }
}

@Composable
private fun MasteryText(mastery: Mastery?) {
    if (mastery == null) {
        Text(stringResource(R.string.detail_mastery_none), color = MaterialTheme.colorScheme.onSurfaceVariant)
    } else {
        Text(
            pluralStringResource(R.plurals.detail_mastery_value, mastery.chapters, mastery.percent.roundToInt(), mastery.chapters),
            style = tabular(MaterialTheme.typography.bodyLarge),
        )
    }
}

/** Five weeks, oldest first; the current week is full indigo and named, as is the previous one. */
@Composable
private fun StudyBars(weeklyMinutes: List<Int>) {
    val locale = LocalLocale.current.platformLocale
    val values = weeklyMinutes.map { stringResource(R.string.detail_study_value, hoursText(it, locale)) }
    val description = stringResource(R.string.detail_cd_study, values.joinToString(", "))
    val fractions = barFractions(weeklyMinutes)
    val color = MaterialTheme.colorScheme.primary
    Row(
        Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        values.forEachIndexed { i, value ->
            val current = weekLabel(i, values.size) == WeekLabel.THIS
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(value, style = tabular(MaterialTheme.typography.labelSmall), textAlign = TextAlign.Center)
                Box(Modifier.height(BAR_AREA_HEIGHT_DP.dp), contentAlignment = Alignment.BottomCenter) {
                    Box(
                        Modifier.width(BAR_WIDTH_DP.dp)
                            .height((BAR_AREA_HEIGHT_DP * fractions[i]).dp.coerceAtLeast(BAR_MIN_HEIGHT_DP.dp))
                            .background(if (current) color else color.copy(alpha = MUTED_BAR_ALPHA), RoundedCornerShape(4.dp)),
                    )
                }
                Text(
                    when (weekLabel(i, values.size)) {
                        WeekLabel.THIS -> stringResource(R.string.detail_week_this)
                        WeekLabel.LAST -> stringResource(R.string.detail_week_last)
                        WeekLabel.NONE -> ""
                    },
                    Modifier.height(BAR_LABEL_HEIGHT_DP.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
