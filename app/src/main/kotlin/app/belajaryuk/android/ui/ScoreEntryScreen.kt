package app.belajaryuk.android.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.belajaryuk.android.R
import app.belajaryuk.android.data.SchoolScore
import app.belajaryuk.android.data.ScoreKind
import app.belajaryuk.android.data.Store
import app.belajaryuk.android.data.gradeScale
import app.belajaryuk.core.GradeScale
import app.belajaryuk.core.Track
import java.time.LocalDate
import java.util.UUID

/** UH, PTS and SAS are Merdeka's words; every other curriculum gets plain ones for the same kinds. */
@Composable
internal fun kindLabel(kind: ScoreKind, track: Track): String {
    val merdeka = track == Track.MERDEKA
    return stringResource(
        when (kind) {
            ScoreKind.UH -> if (merdeka) R.string.kind_uh else R.string.kind_quiz
            ScoreKind.TUGAS -> R.string.kind_task
            ScoreKind.PTS -> if (merdeka) R.string.kind_pts else R.string.kind_midterm
            ScoreKind.SAS -> if (merdeka) R.string.kind_sas else R.string.kind_exam
        },
    )
}

/** Adds a school score to the subject [courseId], and lists its scores so one can be deleted. */
@Composable
fun ScoreEntryScreen(courseId: String, onDone: () -> Unit, onEditCourse: () -> Unit) {
    val context = LocalContext.current
    val course = remember { Store(context).courses.firstOrNull { it.id == courseId } }
    if (course == null) {
        // Deleted since this screen was saved.
        LaunchedEffect(Unit) { onDone() }
        return
    }
    val today = remember { LocalDate.now() }
    val track = course.track
    val scale = course.gradeScale
    val locale = LocalLocale.current.platformLocale
    // Fixed for the life of the screen, so saving twice cannot add two scores.
    val scoreId = rememberSaveable { UUID.randomUUID().toString() }
    val latestDate = minOf(today, course.periodEnd)
    val canPick = canPickDate(course.periodStart, latestDate)
    var kindName by rememberSaveable { mutableStateOf(ScoreKind.UH.name) }
    var input by rememberSaveable { mutableStateOf("") }
    var date by rememberSaveable { mutableStateOf(minOf(today, course.periodEnd).toString()) }
    var deleting by rememberSaveable { mutableStateOf<String?>(null) }
    var scores by remember { mutableStateOf(Store(context).scores.filter { it.courseId == courseId }.sortedByDescending(SchoolScore::date)) }
    val result = validateScore(scale, input, LocalDate.parse(date), today, course.periodStart, course.periodEnd)
    BackHandler(onBack = onDone)

    ScreenWithBottomBar(
        bottomBar = {
            Button(
                {
                    val store = Store(context)
                    store.scores = withScore(
                        store.scores,
                        SchoolScore(scoreId, courseId, ScoreKind.valueOf(kindName), (result as Checked.Valid).value, LocalDate.parse(date)),
                    )
                    onDone()
                },
                Modifier.fillMaxWidth(),
                enabled = canPick && result is Checked.Valid,
            ) { Text(stringResource(R.string.score_save), style = PrimaryLabel) }
        },
    ) {
        Text(
            stringResource(R.string.score_title),
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(course.name, style = MaterialTheme.typography.titleMedium)
        ChoiceGroup(stringResource(R.string.score_kind)) {
            for (kind in ScoreKind.entries) {
                ChoiceRow(kindLabel(kind, track), kind.name == kindName, { kindName = kind.name })
            }
        }
        // An empty field is not an error yet; Save stays off until it is filled.
        val error = (result as? Checked.Invalid)?.error
        val inputError = error == FormError.ScoreOutOfScale && input.isNotBlank()
        ScaleField(
            stringResource(
                when {
                    scale.labels.isNotEmpty() -> R.string.score_value_grade
                    scale == GradeScale.PERCENT -> R.string.score_value_number
                    else -> R.string.score_value
                },
            ),
            scale, input, { input = it }, inputError,
        )
        Text(
            stringResource(R.string.score_period, context.formatDate(course.periodStart), context.formatDate(course.periodEnd)),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(onEditCourse) { Text(stringResource(R.string.score_edit_period)) }
        if (canPick) {
            DateField(stringResource(R.string.score_date), LocalDate.parse(date), { date = it.toString() },
                earliest = course.periodStart, latest = latestDate)
        } else {
            Text(
                stringResource(R.string.score_period_not_started, context.formatDate(course.periodStart)),
                color = MaterialTheme.colorScheme.error,
            )
        }
        if (canPick && error != null && (error != FormError.ScoreOutOfScale || inputError)) {
            Text(formErrorText(error, scale), color = MaterialTheme.colorScheme.error)
        }
        TextButton(onDone) { Text(stringResource(R.string.start_now_cancel)) }
        if (scores.isNotEmpty()) {
            Column {
                Text(
                    stringResource(R.string.score_list_heading),
                    Modifier.padding(bottom = 4.dp).semantics { heading() },
                    style = MaterialTheme.typography.titleMedium,
                )
                for (score in scores) {
                    HairlineRow {
                        Text(
                            "${kindLabel(score.kind, track)} · ${scaleText(scale, score.percent, locale)} · ${context.formatDate(score.date)}",
                            Modifier.weight(1f),
                            style = tabular(MaterialTheme.typography.bodyMedium),
                        )
                        TextButton({ deleting = score.id }) { Text(stringResource(R.string.score_delete)) }
                    }
                }
            }
        }
    }

    deleting?.let { scoreId ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            text = { Text(stringResource(R.string.score_delete_confirm)) },
            confirmButton = {
                TextButton({
                    deleting = null
                    val store = Store(context)
                    store.scores = store.scores.filterNot { it.id == scoreId }
                    scores = scores.filterNot { it.id == scoreId }
                }) { Text(stringResource(R.string.score_delete)) }
            },
            dismissButton = { TextButton({ deleting = null }) { Text(stringResource(R.string.start_now_cancel)) } },
        )
    }
}
