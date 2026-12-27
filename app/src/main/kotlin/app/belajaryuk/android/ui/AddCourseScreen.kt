package app.belajaryuk.android.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import app.belajaryuk.android.R
import app.belajaryuk.android.data.Store
import app.belajaryuk.android.data.loadSubjects
import app.belajaryuk.core.CoreConfig
import app.belajaryuk.core.Track
import java.time.LocalDate
import java.util.UUID

/**
 * Step one picks the curriculum, step two the subjects (check rows, plus a typed name; Other has only the
 * typed name). [onCreated] gets the ids of the subjects added, which may be none.
 */
@Composable
fun AddCourseScreen(onBack: () -> Unit, onCreated: (List<String>) -> Unit) {
    val context = LocalContext.current
    val curricula = remember { loadSubjects(context) }
    val existing = remember { Store(context).courses }
    val language = stringResource(R.string.course_content_language)
    val today = remember { LocalDate.now() }
    var trackName by rememberSaveable { mutableStateOf<String?>(null) }
    // Subject ids are only a-z and _, so a comma joins them safely and the state stays a saveable String.
    var pickedText by rememberSaveable { mutableStateOf("") }
    val picked = pickedText.split(',').filter(String::isNotEmpty)
    var typed by rememberSaveable { mutableStateOf("") }
    var scaleChoice by rememberSaveable(stateSaver = ScaleChoiceSaver) { mutableStateOf(ScaleChoice()) }
    val track = trackName?.let(Track::valueOf)
    BackHandler { if (track != null) trackName = null else onBack() }

    if (track == null) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                stringResource(R.string.course_add_title),
                Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineMedium,
            )
            ChoiceGroup(stringResource(R.string.course_pick_curriculum)) {
                for (choice in Track.entries) {
                    ChoiceRow(stringResource(trackNameRes(choice)), false, { trackName = choice.name; pickedText = "" })
                }
            }
            TextButton(onBack) { Text(stringResource(R.string.start_now_cancel)) }
        }
        return
    }
    val subjects = curricula.firstOrNull { it.track == track }?.subjects.orEmpty()
    val picks = subjects.filter { it.id in picked }.map { PickedSubject(it.name.pick(language), it.id) } + PickedSubject(typed, null)
    val addable = pickedCourses(picks, track, existing, today) { "" }.isNotEmpty() && (track != Track.OTHER || scaleChoice.error == null)
    ScreenWithBottomBar(
        bottomBar = {
            Button(
                {
                    val store = Store(context)
                    val made = pickedCourses(picks, track, store.courses, today, scaleChoice.spec) { UUID.randomUUID().toString() }
                    store.courses = store.courses + made
                    onCreated(made.map { it.id })
                },
                Modifier.fillMaxWidth(),
                enabled = addable,
            ) { Text(stringResource(R.string.course_create), style = PrimaryLabel) }
        },
    ) {
        Text(
            stringResource(R.string.course_add_title),
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(stringResource(trackNameRes(track)), style = MaterialTheme.typography.titleLarge)
        if (subjects.isNotEmpty()) {
            ChoiceGroup(stringResource(R.string.course_pick_subjects)) {
                for (subject in subjects) {
                    val name = subject.name.pick(language)
                    val added = existing.any { sameSubject(it.name, name) }
                    val on = !added && subject.id in picked
                    ChoiceRow(
                        if (added) "$name (${stringResource(R.string.course_added)})" else name,
                        on,
                        { pickedText = (if (on) picked - subject.id else picked + subject.id).joinToString(",") },
                        enabled = !added,
                        multi = true,
                    )
                }
            }
        }
        SoftTextField(
            stringResource(if (track == Track.OTHER) R.string.course_subject_name else R.string.course_other_subject),
            typed,
            { typed = it.take(CoreConfig.MAX_COURSE_NAME) },
            keyboardOptions = KeyboardOptions(KeyboardCapitalization.Words, imeAction = ImeAction.Done),
        )
        if (track == Track.OTHER) ScalePicker(scaleChoice, { scaleChoice = it })
        TextButton({ trackName = null }) { Text(stringResource(R.string.course_back)) }
    }
}
