package app.belajaryuk.android.ui

import android.app.DatePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.belajaryuk.android.R
import app.belajaryuk.android.data.SCHOOL_GRADES
import app.belajaryuk.android.data.Store
import app.belajaryuk.android.data.loadSubjects
import app.belajaryuk.core.CoreConfig
import app.belajaryuk.core.GradeScale
import app.belajaryuk.core.Track
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import java.util.UUID

private const val MAX_NUMBER_CHARS = 6

internal fun trackNameRes(track: Track): Int = when (track) {
    Track.MERDEKA -> R.string.track_merdeka
    Track.IGCSE -> R.string.track_igcse
    Track.ALEVEL -> R.string.track_alevel
    Track.OTHER -> R.string.track_other
}

/** Why a form is refused; the scale of [track] decides how a bad score or target is described. */
@Composable
internal fun formErrorText(error: FormError, track: Track): String = when (error) {
    FormError.NameBlank -> stringResource(R.string.form_error_name_blank)
    FormError.NameTooLong -> pluralStringResource(R.plurals.form_error_name_long, CoreConfig.MAX_COURSE_NAME, CoreConfig.MAX_COURSE_NAME)
    FormError.NameTaken -> stringResource(R.string.form_error_name_taken)
    FormError.PeriodEndsBeforeStart -> stringResource(R.string.form_error_period)
    FormError.ExamOutsidePeriod -> stringResource(R.string.form_error_exam)
    FormError.TargetOutOfScale, FormError.ScoreOutOfScale ->
        stringResource(if (GradeScale.labels(track).isEmpty()) R.string.form_error_number else R.string.form_error_grade)
    FormError.DateInFuture -> stringResource(R.string.form_error_future)
    FormError.ScoreOutsidePeriod -> stringResource(R.string.form_error_score_period)
}

/** A date shown on a button that opens the system date picker; [earliest] and [latest] limit what can be picked. */
@Composable
internal fun DateField(
    label: String,
    date: LocalDate?,
    onDate: (LocalDate) -> Unit,
    earliest: LocalDate? = null,
    latest: LocalDate? = null,
) {
    val context = LocalContext.current
    val appLocale = LocalConfiguration.current.locales[0]
    var picking by rememberSaveable { mutableStateOf(false) }
    val shown = date?.let(context::formatDate).orEmpty()
    Text(label, style = MaterialTheme.typography.titleMedium)
    // The label is read from the text above the button, so the button itself carries the value and its action.
    val action = stringResource(R.string.date_pick_action)
    val description = if (shown.isEmpty()) action else "$shown, $action"
    OutlinedButton({ picking = canPickDate(earliest, latest) }, Modifier.semantics { contentDescription = description }) {
        Text(shown.ifEmpty { "–" })
    }
    if (picking) {
        // Shown again after a rotation, and dismissed with the screen so no window leaks.
        DisposableEffect(Unit) {
            val start = date ?: LocalDate.now()
            // The dialog names months and weekdays from the JVM default locale, not from [context]: use the app's language while it is built and shown.
            val phoneLocale = Locale.getDefault()
            Locale.setDefault(appLocale)
            val dialog = try {
                DatePickerDialog(
                    context,
                    { _, year, month, day -> onDate(LocalDate.of(year, month + 1, day)) },
                    start.year,
                    start.monthValue - 1,
                    start.dayOfMonth,
                ).apply {
                    earliest?.let { datePicker.minDate = it.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() }
                    latest?.let { datePicker.maxDate = it.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() - 1 }
                    setOnDismissListener { picking = false }
                    show()
                }
            } finally {
                Locale.setDefault(phoneLocale)
            }
            onDispose {
                dialog.setOnDismissListener(null)
                dialog.dismiss()
            }
        }
    }
}

/** Grades as chips for IGCSE and A Level, a number field otherwise. Tapping the chosen grade clears it. */
@Composable
internal fun ScaleField(label: String, track: Track, value: String, onValue: (String) -> Unit, isError: Boolean) {
    val labels = GradeScale.labels(track)
    if (labels.isEmpty()) {
        OutlinedTextField(
            value,
            { onValue(it.filter { c -> c.isDigit() || c == ',' || c == '.' }.take(MAX_NUMBER_CHARS)) },
            Modifier.fillMaxWidth(),
            label = { Text(label) },
            isError = isError,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
        )
    } else {
        Text(label, style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (grade in labels) {
                val on = grade == value
                FilterChip(
                    selected = on,
                    onClick = { onValue(if (on) "" else grade) },
                    label = { Text(grade) },
                    leadingIcon = if (on) { { Text("✓") } } else null,
                )
            }
        }
    }
}

/** Edits one subject ([courseId]), or creates one when it is null. */
@Composable
fun CourseEditScreen(courseId: String?, onDone: () -> Unit) {
    val context = LocalContext.current
    val old = remember { Store(context).courses.firstOrNull { it.id == courseId } }
    if (courseId != null && old == null) {
        // Deleted since this screen was saved.
        LaunchedEffect(Unit) { onDone() }
        return
    }
    val today = remember { LocalDate.now() }
    val locale = LocalLocale.current.platformLocale
    // Fixed for the life of the screen, so saving twice cannot add two subjects.
    val id = rememberSaveable { courseId ?: UUID.randomUUID().toString() }
    var name by rememberSaveable { mutableStateOf(old?.name.orEmpty()) }
    var trackName by rememberSaveable { mutableStateOf((old?.track ?: Track.MERDEKA).name) }
    var grade by rememberSaveable { mutableIntStateOf(old?.grade ?: 0) }
    val semester = remember { defaultPeriod(today) }
    var start by rememberSaveable { mutableStateOf((old?.periodStart ?: semester.first).toString()) }
    var end by rememberSaveable { mutableStateOf((old?.periodEnd ?: semester.second).toString()) }
    var exam by rememberSaveable { mutableStateOf(old?.examDate?.toString().orEmpty()) }
    var target by rememberSaveable { mutableStateOf(old?.let { c -> c.target?.let { scaleText(c.track, it, locale) } }.orEmpty()) }
    var confirmingDelete by rememberSaveable { mutableStateOf(false) }
    val track = Track.valueOf(trackName)
    val periodStart = LocalDate.parse(start)
    val otherNames = remember { Store(context).courses.filter { it.id != id }.map { it.name } }
    // The name does not change the link; a track that does not list the subject drops it.
    val curricula = remember { loadSubjects(context) }
    val catalogId = old?.catalogId?.takeIf { linked -> curricula.firstOrNull { it.track == track }?.subjects.orEmpty().any { it.id == linked } }
    val result = validateCourse(
        id, name, track, grade.takeIf { it != 0 }, periodStart, LocalDate.parse(end),
        exam.takeIf { it.isNotEmpty() }?.let(LocalDate::parse), target, otherNames, catalogId,
    )
    val nameError = (result as? Checked.Invalid)?.error
        ?.takeIf { it == FormError.NameBlank || it == FormError.NameTooLong || it == FormError.NameTaken }
    BackHandler(onBack = onDone)

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            stringResource(if (old == null) R.string.course_new_title else R.string.course_edit_title),
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
        )
        OutlinedTextField(
            name,
            { name = it },
            Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.start_now_subject)) },
            isError = nameError != null,
            supportingText = nameError?.let { { Text(formErrorText(it, track)) } },
            singleLine = true,
            keyboardOptions = KeyboardOptions(KeyboardCapitalization.Words, imeAction = ImeAction.Next),
        )
        Text(stringResource(R.string.course_track), style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (choice in Track.entries) {
                val on = choice == track
                FilterChip(
                    selected = on,
                    onClick = {
                        // A grade means nothing on the other scale; Merdeka and Other share one, so keep the number.
                        if (GradeScale.labels(choice) != GradeScale.labels(track)) target = ""
                        trackName = choice.name
                    },
                    label = { Text(stringResource(trackNameRes(choice))) },
                    leadingIcon = if (on) { { Text("✓") } } else null,
                )
            }
        }
        if (track == Track.MERDEKA) {
            Text(stringResource(R.string.course_grade), style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (year in SCHOOL_GRADES) {
                    val on = year == grade
                    FilterChip(
                        selected = on,
                        onClick = { grade = if (on) 0 else year },
                        label = { Text(year.toString()) },
                        leadingIcon = if (on) { { Text("✓") } } else null,
                    )
                }
            }
        }
        DateField(stringResource(R.string.course_period_start), periodStart, { start = it.toString() })
        DateField(stringResource(R.string.course_period_end), LocalDate.parse(end), { end = it.toString() })
        DateField(
            stringResource(if (track == Track.IGCSE || track == Track.ALEVEL) R.string.course_exam_date_exam else R.string.course_exam_date_sas),
            exam.takeIf { it.isNotEmpty() }?.let(LocalDate::parse),
            { exam = it.toString() },
        )
        if (exam.isNotEmpty()) TextButton({ exam = "" }) { Text(stringResource(R.string.course_clear_date)) }
        val targetError = (result as? Checked.Invalid)?.error == FormError.TargetOutOfScale
        ScaleField(stringResource(R.string.course_target), track, target, { target = it }, targetError)
        // A name error is shown on the name field.
        (result as? Checked.Invalid)?.takeIf { it.error != nameError }?.let {
            Text(formErrorText(it.error, track), color = MaterialTheme.colorScheme.error)
        }
        Button(
            {
                val saved = (result as Checked.Valid).value
                val store = Store(context)
                store.courses = store.courses.let { list ->
                    if (list.any { it.id == id }) list.map { if (it.id == id) saved else it } else list + saved
                }
                onDone()
            },
            Modifier.fillMaxWidth(),
            enabled = result is Checked.Valid,
        ) { Text(stringResource(R.string.schedule_save)) }
        OutlinedButton(onDone, Modifier.fillMaxWidth()) { Text(stringResource(R.string.start_now_cancel)) }
        if (old != null) TextButton({ confirmingDelete = true }) { Text(stringResource(R.string.course_delete)) }
    }

    if (confirmingDelete) {
        AlertDialog(
            onDismissRequest = { confirmingDelete = false },
            text = { Text(stringResource(R.string.course_delete_confirm)) },
            confirmButton = {
                TextButton({
                    val store = Store(context)
                    val left = Records(store.courses, store.scores, store.practice).without(id)
                    store.courses = left.courses
                    store.scores = left.scores
                    store.practice = left.practice
                    onDone()
                }) { Text(stringResource(R.string.course_delete)) }
            },
            dismissButton = { TextButton({ confirmingDelete = false }) { Text(stringResource(R.string.start_now_cancel)) } },
        )
    }
}
