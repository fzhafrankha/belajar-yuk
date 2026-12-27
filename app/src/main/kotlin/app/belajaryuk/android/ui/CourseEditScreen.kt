package app.belajaryuk.android.ui

import android.app.DatePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import app.belajaryuk.android.R
import app.belajaryuk.android.data.SCHOOL_GRADES
import app.belajaryuk.android.data.Store
import app.belajaryuk.android.data.gradeScale
import app.belajaryuk.android.data.loadSubjects
import app.belajaryuk.core.CoreConfig
import app.belajaryuk.core.CustomScaleError
import app.belajaryuk.core.GradeScale
import app.belajaryuk.core.NumericScale
import app.belajaryuk.core.ScoreScale
import app.belajaryuk.core.Track
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import java.util.UUID

private const val MAX_NUMBER_CHARS = 7 // 9999.99, the widest custom scale
private const val DISABLED_ALPHA = 0.38f

internal fun trackNameRes(track: Track): Int = when (track) {
    Track.MERDEKA -> R.string.track_merdeka
    Track.IGCSE -> R.string.track_igcse
    Track.ALEVEL -> R.string.track_alevel
    Track.OTHER -> R.string.track_other
}

/** Why a form is refused; [scale] decides how a bad score or target is described. */
@Composable
internal fun formErrorText(error: FormError, scale: ScoreScale): String = when (error) {
    FormError.NameBlank -> stringResource(R.string.form_error_name_blank)
    FormError.NameTooLong -> pluralStringResource(R.plurals.form_error_name_long, CoreConfig.MAX_COURSE_NAME, CoreConfig.MAX_COURSE_NAME)
    FormError.NameTaken -> stringResource(R.string.form_error_name_taken)
    FormError.PeriodEndsBeforeStart -> stringResource(R.string.form_error_period)
    FormError.ExamOutsidePeriod -> stringResource(R.string.form_error_exam)
    FormError.TargetOutOfScale, FormError.ScoreOutOfScale ->
        if (scale is NumericScale) {
            val locale = LocalLocale.current.platformLocale
            stringResource(R.string.form_error_number, formatNumber(scale.min, locale), formatNumber(scale.max, locale))
        } else {
            stringResource(R.string.form_error_grade)
        }
    FormError.DateInFuture -> stringResource(R.string.form_error_future)
    FormError.ScoreOutsidePeriod -> stringResource(R.string.form_error_score_period)
}

/**
 * An underlined text field: the label above, the value under it, a line below (primary when focused). Hint and error text
 * go under the line; [supportingText] and the value turn red with [isError], so an error needs no symbol.
 */
@Composable
internal fun SoftTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isError: Boolean = false,
    supportingText: String? = null,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
) {
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val colors = MaterialTheme.colorScheme
    val textColor = when {
        isError -> colors.error
        enabled -> colors.onSurface
        else -> colors.onSurface.copy(alpha = DISABLED_ALPHA)
    }
    Column(modifier.fillMaxWidth()) {
        BasicTextField(
            value,
            onValueChange,
            // Merged so a screen reader reads the label with the value, as it does for a boxed field.
            Modifier.fillMaxWidth().semantics(mergeDescendants = true) { if (isError && supportingText != null) error(supportingText) },
            enabled = enabled,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = textColor),
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            singleLine = singleLine,
            visualTransformation = visualTransformation,
            interactionSource = source,
            cursorBrush = SolidColor(colors.primary),
            decorationBox = { inner -> UnderlinedFieldFrame(label, focused) { inner() } },
        )
        supportingText?.let {
            Text(
                it,
                Modifier.padding(top = 4.dp),
                color = if (isError) colors.error else colors.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

/** A field that opens a picker: label above, value under it, a line below. [description] is what a screen reader says in place of the visible text. */
@Composable
internal fun PickerField(
    label: String,
    value: String,
    description: String,
    enabled: Boolean = true,
    onClickLabel: String? = null,
    onClick: () -> Unit,
) {
    UnderlinedFieldFrame(
        label, false,
        Modifier.clickable(enabled = enabled, onClickLabel = onClickLabel, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
    ) {
        Text(
            value,
            style = MaterialTheme.typography.bodyLarge,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = DISABLED_ALPHA),
        )
    }
}

/**
 * One choice as a hairline row: a radio button, or a check box when [multi]. The selected row has a primary line.
 * Put radio rows in a [ChoiceGroup].
 */
@Composable
internal fun ChoiceRow(label: String, selected: Boolean, onClick: () -> Unit, enabled: Boolean = true, multi: Boolean = false) {
    val line = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    val click = if (multi) {
        Modifier.toggleable(selected, enabled = enabled, role = Role.Checkbox, onValueChange = { onClick() })
    } else {
        Modifier.selectable(selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
    }
    Row(
        Modifier.fillMaxWidth().then(click).heightIn(min = 56.dp).bottomHairline(line).padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (multi) Checkbox(selected, null, enabled = enabled) else RadioButton(selected, null, enabled = enabled)
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** A title over a list of [ChoiceRow]s. */
@Composable
internal fun ChoiceGroup(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column {
        Text(title, Modifier.padding(bottom = 4.dp), style = MaterialTheme.typography.titleMedium)
        Column(Modifier.selectableGroup(), content = content)
    }
}

/** A chip for a short choice; the selected one has a thicker primary border, so the choice does not rest on colour alone. */
@Composable
internal fun SoftChip(label: String, selected: Boolean, onClick: () -> Unit, enabled: Boolean = true, description: String? = null) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, Modifier.semantics { description?.let { contentDescription = it } }) },
        enabled = enabled,
        border = FilterChipDefaults.filterChipBorder(
            enabled = enabled,
            selected = selected,
            selectedBorderColor = MaterialTheme.colorScheme.primary,
            selectedBorderWidth = 2.dp,
        ),
    )
}

/** A date shown in a field that opens the system date picker; [earliest] and [latest] limit what can be picked. */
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
    // The field carries label, value and action itself.
    val action = stringResource(R.string.date_pick_action)
    PickerField(label, shown.ifEmpty { "–" }, if (shown.isEmpty()) "$label, $action" else "$label, $shown", onClickLabel = action) {
        picking = canPickDate(earliest, latest)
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

private fun numberInput(text: String) = text.filter { c -> c.isDigit() || c == ',' || c == '.' }.take(MAX_NUMBER_CHARS)

/** "From 0 to 4", and for a lower-is-better scale that it is. */
@Composable
internal fun rangeHint(scale: NumericScale): String {
    val locale = LocalLocale.current.platformLocale
    return stringResource(
        if (scale.higherIsBetter) R.string.scale_range else R.string.scale_range_lower,
        formatNumber(scale.min, locale),
        formatNumber(scale.max, locale),
    )
}

/**
 * Grades as chips on a grade scale, a number field otherwise, with its range under it unless it is the usual 0-100.
 * Tapping the chosen grade clears it.
 */
@Composable
internal fun ScaleField(label: String, scale: ScoreScale, value: String, onValue: (String) -> Unit, isError: Boolean) {
    val labels = scale.labels
    if (labels.isEmpty()) {
        SoftTextField(
            label,
            value,
            { onValue(numberInput(it)) },
            isError = isError,
            supportingText = (scale as? NumericScale)?.takeIf { it != GradeScale.PERCENT }?.let { rangeHint(it) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
        )
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(label, style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (grade in labels) {
                    val on = grade == value
                    SoftChip(grade, on, { onValue(if (on) "" else grade) })
                }
            }
        }
    }
}

internal val ScaleChoiceSaver = listSaver<ScaleChoice, Any>(
    { listOf(it.key, it.min, it.max, it.higherIsBetter) },
    { ScaleChoice(it[0] as String, it[1] as String, it[2] as String, it[3] as Boolean) },
)

/**
 * The grading scale of an Other subject: a field that opens the presets and Custom, and for Custom its two numbers and
 * which way is better. With [enabled] false it is shown read-only.
 */
@Composable
internal fun ScalePicker(choice: ScaleChoice, onChoice: (ScaleChoice) -> Unit, enabled: Boolean = true) {
    val language = stringResource(R.string.course_content_language)
    val label = stringResource(R.string.course_scale)
    val customName = stringResource(R.string.scale_custom)
    val name = GradeScale.PRESETS.firstOrNull { it.id == choice.key }?.name?.pick(language) ?: customName
    var picking by rememberSaveable { mutableStateOf(false) }
    PickerField(label, name, "$label, $name", enabled = enabled, onClickLabel = stringResource(R.string.scale_pick_action)) { picking = true }
    if (picking) {
        fun pick(key: String) {
            picking = false
            onChoice(choice.copy(key = key))
        }
        AlertDialog(
            onDismissRequest = { picking = false },
            title = { Text(label) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()).selectableGroup()) {
                    for (preset in GradeScale.PRESETS) ChoiceRow(preset.name.pick(language), preset.id == choice.key, { pick(preset.id) })
                    ChoiceRow(customName, choice.key == ScaleChoice.CUSTOM, { pick(ScaleChoice.CUSTOM) })
                }
            },
            confirmButton = { TextButton({ picking = false }) { Text(stringResource(R.string.start_now_cancel)) } },
        )
    }
    if (choice.key != ScaleChoice.CUSTOM) return
    // A blank field is not an error yet; the save button stays off until both are filled.
    val error = choice.error
    val minError = error == CustomScaleError.MIN_NOT_A_NUMBER && choice.min.isNotBlank()
    val maxError = (error == CustomScaleError.MAX_NOT_A_NUMBER && choice.max.isNotBlank()) || error == CustomScaleError.MIN_NOT_BELOW_MAX
    val numberError = pluralStringResource(R.plurals.scale_error_number, CoreConfig.MAX_SCALE_DIGITS, CoreConfig.MAX_SCALE_DIGITS)
    val numberKeys = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next)
    SoftTextField(
        stringResource(R.string.scale_custom_min), choice.min, { onChoice(choice.copy(min = numberInput(it))) },
        enabled = enabled, isError = minError, supportingText = numberError.takeIf { minError }, keyboardOptions = numberKeys,
    )
    SoftTextField(
        stringResource(R.string.scale_custom_max), choice.max, { onChoice(choice.copy(max = numberInput(it))) },
        enabled = enabled, isError = maxError, keyboardOptions = numberKeys,
        supportingText = if (error == CustomScaleError.MIN_NOT_BELOW_MAX) stringResource(R.string.scale_error_order) else numberError.takeIf { maxError },
    )
    ChoiceGroup(stringResource(R.string.scale_direction)) {
        ChoiceRow(stringResource(R.string.scale_higher_better), choice.higherIsBetter, { onChoice(choice.copy(higherIsBetter = true)) }, enabled)
        ChoiceRow(stringResource(R.string.scale_lower_better), !choice.higherIsBetter, { onChoice(choice.copy(higherIsBetter = false)) }, enabled)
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
    var target by rememberSaveable { mutableStateOf(old?.let { c -> c.target?.let { scaleText(c.gradeScale, it, locale) } }.orEmpty()) }
    var scaleChoice by rememberSaveable(stateSaver = ScaleChoiceSaver) { mutableStateOf(ScaleChoice.of(old?.scale, locale)) }
    // Scores are stored as percents of the scale they were typed in, so the scale stays while there are any.
    val hasScores = remember { courseId != null && Store(context).scores.any { it.courseId == courseId } }
    var confirmingDelete by rememberSaveable { mutableStateOf(false) }
    val track = Track.valueOf(trackName)
    fun scaleOf(t: Track, choice: ScaleChoice) = GradeScale.of(t, storedScale(t, choice.spec))
    val scale = scaleOf(track, scaleChoice)
    // A target means nothing on another scale; Merdeka and Other at 0-100 share one, so the number is kept.
    fun changeScale(t: Track, choice: ScaleChoice) {
        if (scaleOf(t, choice) != scale) target = ""
        trackName = t.name
        scaleChoice = choice
    }
    val periodStart = LocalDate.parse(start)
    val otherNames = remember { Store(context).courses.filter { it.id != id }.map { it.name } }
    // The name does not change the link; a track that does not list the subject drops it.
    val curricula = remember { loadSubjects(context) }
    val catalogId = old?.catalogId?.takeIf { linked -> curricula.firstOrNull { it.track == track }?.subjects.orEmpty().any { it.id == linked } }
    val result = validateCourse(
        id, name, track, grade.takeIf { it != 0 }, periodStart, LocalDate.parse(end),
        exam.takeIf { it.isNotEmpty() }?.let(LocalDate::parse), target, otherNames, catalogId, scaleChoice.spec,
    )
    val scaleError = track == Track.OTHER && scaleChoice.error != null
    val nameError = (result as? Checked.Invalid)?.error
        ?.takeIf { it == FormError.NameBlank || it == FormError.NameTooLong || it == FormError.NameTaken }
    BackHandler(onBack = onDone)

    ScreenWithBottomBar(
        bottomBar = {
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
                enabled = result is Checked.Valid && !scaleError,
            ) { Text(stringResource(R.string.schedule_save), style = PrimaryLabel) }
        },
    ) {
        Text(
            stringResource(if (old == null) R.string.course_new_title else R.string.course_edit_title),
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
        )
        SoftTextField(
            stringResource(R.string.start_now_subject),
            name,
            { name = it },
            isError = nameError != null,
            supportingText = nameError?.let { formErrorText(it, scale) },
            keyboardOptions = KeyboardOptions(KeyboardCapitalization.Words, imeAction = ImeAction.Next),
        )
        ChoiceGroup(stringResource(R.string.course_track)) {
            for (choice in Track.entries) {
                ChoiceRow(stringResource(trackNameRes(choice)), choice == track, { changeScale(choice, scaleChoice) })
            }
        }
        if (track == Track.OTHER) {
            ScalePicker(scaleChoice, { changeScale(track, it) }, enabled = !hasScores)
            if (hasScores) Text(stringResource(R.string.scale_locked), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
        if (track == Track.MERDEKA) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.course_grade), style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (year in SCHOOL_GRADES) {
                        val on = year == grade
                        SoftChip(year.toString(), on, { grade = if (on) 0 else year })
                    }
                }
            }
        }
        DateField(stringResource(R.string.course_period_start), periodStart, { start = it.toString() })
        DateField(stringResource(R.string.course_period_end), LocalDate.parse(end), { end = it.toString() })
        DateField(
            stringResource(if (track == Track.MERDEKA) R.string.course_exam_date_sas else R.string.course_exam_date_exam),
            exam.takeIf { it.isNotEmpty() }?.let(LocalDate::parse),
            { exam = it.toString() },
        )
        if (exam.isNotEmpty()) TextButton({ exam = "" }) { Text(stringResource(R.string.course_clear_date)) }
        val targetError = (result as? Checked.Invalid)?.error == FormError.TargetOutOfScale
        ScaleField(stringResource(R.string.course_target), scale, target, { target = it }, targetError)
        // A name error is shown on the name field.
        (result as? Checked.Invalid)?.takeIf { it.error != nameError }?.let {
            Text(formErrorText(it.error, scale), color = MaterialTheme.colorScheme.error)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onDone) { Text(stringResource(R.string.start_now_cancel)) }
            if (old != null) TextButton({ confirmingDelete = true }) { Text(stringResource(R.string.course_delete)) }
        }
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
