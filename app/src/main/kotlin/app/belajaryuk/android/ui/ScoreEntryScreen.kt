package app.belajaryuk.android.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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
import app.belajaryuk.core.Track
import java.time.LocalDate
import java.util.UUID

/** Edexcel has no "SAS"; the same kind is its final exam. */
@Composable
internal fun kindLabel(kind: ScoreKind, track: Track): String = stringResource(
    when (kind) {
        ScoreKind.UH -> R.string.kind_uh
        ScoreKind.TUGAS -> R.string.kind_task
        ScoreKind.PTS -> R.string.kind_pts
        ScoreKind.SAS -> if (track == Track.IGCSE || track == Track.ALEVEL) R.string.kind_exam else R.string.kind_sas
    },
)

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
    val result = validateScore(track, input, LocalDate.parse(date), today, course.periodStart, course.periodEnd)
    BackHandler(onBack = onDone)

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            stringResource(R.string.score_title),
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(course.name, style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.score_kind), style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (kind in ScoreKind.entries) {
                val on = kind.name == kindName
                FilterChip(
                    selected = on,
                    onClick = { kindName = kind.name },
                    label = { Text(kindLabel(kind, track)) },
                    leadingIcon = if (on) { { Text("✓") } } else null,
                )
            }
        }
        // An empty field is not an error yet; Save stays off until it is filled.
        val error = (result as? Checked.Invalid)?.error
        val inputError = error == FormError.ScoreOutOfScale && input.isNotBlank()
        ScaleField(
            stringResource(if (track == Track.IGCSE || track == Track.ALEVEL) R.string.score_value_grade else R.string.score_value_number),
            track, input, { input = it }, inputError,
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
            Text(formErrorText(error, track), color = MaterialTheme.colorScheme.error)
        }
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
        ) { Text(stringResource(R.string.score_save)) }
        OutlinedButton(onDone, Modifier.fillMaxWidth()) { Text(stringResource(R.string.start_now_cancel)) }
        if (scores.isNotEmpty()) {
            Text(
                stringResource(R.string.score_list_heading),
                Modifier.padding(top = 8.dp).semantics { heading() },
                style = MaterialTheme.typography.titleMedium,
            )
            for (score in scores) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${kindLabel(score.kind, track)} · ${scaleText(track, score.percent, locale)} · ${context.formatDate(score.date)}",
                        Modifier.weight(1f),
                    )
                    TextButton({ deleting = score.id }) { Text(stringResource(R.string.score_delete)) }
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
