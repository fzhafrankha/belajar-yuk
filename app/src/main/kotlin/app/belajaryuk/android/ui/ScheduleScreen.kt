package app.belajaryuk.android.ui

import android.app.TimePickerDialog
import android.content.Context
import android.text.format.DateFormat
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
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.belajaryuk.android.R
import app.belajaryuk.android.data.Codec
import app.belajaryuk.android.data.Schedule
import app.belajaryuk.android.data.Store
import app.belajaryuk.android.quiz.loadQuiz
import app.belajaryuk.android.quiz.suggestionFor
import app.belajaryuk.android.session.ScheduleChange
import app.belajaryuk.android.session.SessionController
import app.belajaryuk.core.CoreConfig
import app.belajaryuk.core.ScheduleState
import app.belajaryuk.core.ScheduleTime
import app.belajaryuk.core.WebAllow
import app.belajaryuk.core.intentionMatches
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.UUID

/** [read] again every second while the screen is resumed, so a lock that begins is shown. */
@Composable
internal fun <T> rememberPolled(read: () -> T): MutableState<T> {
    val state = remember { mutableStateOf(read()) }
    val scope = rememberCoroutineScope()
    LifecycleResumeEffect(Unit) {
        val ticker = scope.launch {
            while (true) {
                state.value = read()
                delay(CoreConfig.SCREEN_REFRESH_MS)
            }
        }
        onPauseOrDispose { ticker.cancel() }
    }
    return state
}

/** One row of the registered course names under a subject field; tapping one fills the field. Nothing when there are none. */
@Composable
internal fun CourseNameChips(subject: String, enabled: Boolean, onPick: (String) -> Unit) {
    val context = LocalContext.current
    val names = remember { Store(context).courses.map { it.name } }
    if (names.isEmpty()) return
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (name in names) {
            val selected = sameSubject(subject, name)
            FilterChip(
                selected = selected,
                onClick = { onPick(name) },
                label = { Text(name) },
                enabled = enabled,
                // The mark keeps the choice visible without relying on the soft fill alone.
                leadingIcon = if (selected) { { Text("✓") } } else null,
            )
        }
    }
}

/** The week in the order of this context's language. */
private fun Context.weekDays(): List<DayOfWeek> {
    val first = WeekFields.of(resources.configuration.locales[0]).firstDayOfWeek
    return (0L..6L).map(first::plus)
}

private fun Context.dayName(day: DayOfWeek, style: TextStyle): String =
    day.getDisplayName(style, resources.configuration.locales[0])

/** "Monday, Wednesday · 19:30 · 60 minutes". */
@Composable
internal fun scheduleSummary(time: ScheduleTime): String {
    val context = LocalContext.current
    val days = if (time.days.size == DayOfWeek.entries.size) {
        stringResource(R.string.schedule_every_day)
    } else {
        context.weekDays().filter { it in time.days }.joinToString { context.dayName(it, TextStyle.FULL) }
    }
    val minutes = pluralStringResource(R.plurals.schedule_minutes, time.durationMinutes, time.durationMinutes)
    return "$days · ${context.formatTime(time.start)} · $minutes"
}

@Composable
private fun frozenText(): String =
    pluralStringResource(R.plurals.schedule_frozen, CoreConfig.WARNING_MINUTES, CoreConfig.WARNING_MINUTES)

/** Why a change was refused, or null for [ScheduleChange.Applied]. */
@Composable
internal fun refusalText(change: ScheduleChange): String? = when (change) {
    is ScheduleChange.Applied -> null
    ScheduleChange.Frozen -> frozenText()
    ScheduleChange.Invalid -> stringResource(
        R.string.schedule_invalid, CoreConfig.MIN_DURATION_MINUTES, CoreConfig.MAX_DURATION_MINUTES,
    )
    ScheduleChange.NoIntention -> stringResource(R.string.schedule_no_intention)
    is ScheduleChange.Conflict -> stringResource(
        R.string.schedule_conflict,
        change.other.subject.ifBlank { stringResource(R.string.session_untitled) },
        scheduleSummary(change.other.state.time),
    )
    ScheduleChange.NoPermissions -> stringResource(R.string.schedule_no_permissions)
}

/** Creates a schedule ([scheduleId] null) or edits one. A frozen schedule is shown but cannot be changed. */
@Composable
fun ScheduleScreen(scheduleId: String?, onDone: () -> Unit, onSetup: () -> Unit) {
    val context = LocalContext.current
    val old = remember { Store(context).schedules.firstOrNull { it.state.time.id == scheduleId } }
    // Fixed for the life of the screen, so saving twice cannot add two schedules.
    val id = rememberSaveable { scheduleId ?: UUID.randomUUID().toString() }
    var subject by rememberSaveable { mutableStateOf(old?.subject.orEmpty()) }
    var intention by rememberSaveable { mutableStateOf(old?.intention.orEmpty()) }
    var days by rememberSaveable { mutableStateOf(ArrayList(old?.state?.time?.days.orEmpty().map { it.value })) }
    var startMinute by rememberSaveable {
        mutableIntStateOf(old?.state?.time?.start?.let { it.toSecondOfDay() / 60 } ?: CoreConfig.DEFAULT_SCHEDULE_START_MINUTE)
    }
    var minutesText by rememberSaveable {
        mutableStateOf((old?.state?.time?.durationMinutes ?: CoreConfig.DEFAULT_SCHEDULE_MINUTES).toString())
    }
    var apps by rememberSaveable { mutableStateOf(ArrayList(old?.allowedApps.orEmpty())) }
    var picking by rememberSaveable { mutableStateOf(false) }
    var webText by rememberSaveable { mutableStateOf(Codec.encodeWeb(old?.web ?: WebAllow())) }
    var editingWeb by rememberSaveable { mutableStateOf(false) }
    val quiz = remember { loadQuiz(context) }
    // Only a new schedule starts from the quiz suggestion: an existing one keeps its choice, even none.
    var technique by rememberSaveable {
        mutableStateOf(if (old != null) old.technique else suggestionFor(quiz, Store(context).quizAnswers)?.main?.id)
    }
    val plan = old?.breakPlan ?: quiz.technique(technique)?.breakPlan
    var studyText by rememberSaveable { mutableStateOf(plan?.studyMinutes?.toString().orEmpty()) }
    var restText by rememberSaveable { mutableStateOf(plan?.breakMinutes?.toString().orEmpty()) }
    var pickingTime by rememberSaveable { mutableStateOf(false) }
    var confirmingDelete by rememberSaveable { mutableStateOf(false) }
    var savedOff by rememberSaveable { mutableStateOf(false) }
    var refused by remember { mutableStateOf<ScheduleChange?>(null) }
    val frozen by rememberPolled { id in SessionController(context).frozenSchedules() }
    val start = LocalTime.ofSecondOfDay(startMinute * 60L)
    val web = remember(webText) { Codec.decodeWeb(webText) }
    val breakPlan = breakPlanFrom(quiz.technique(technique), studyText, restText)
    val planOk = quiz.technique(technique)?.breakPlan == null || breakPlan != null

    if (picking) {
        AppPicker(apps, { apps = ArrayList(it) }, onDone = { picking = false })
        return
    }
    if (editingWeb) {
        WebAllowEditor(web, { webText = Codec.encodeWeb(it) }, onDone = { editingWeb = false })
        return
    }
    BackHandler(onBack = onDone)

    if (pickingTime && !frozen) {
        // Shown again after a rotation, and dismissed with the screen so no window leaks.
        DisposableEffect(Unit) {
            val dialog = TimePickerDialog(
                context,
                { _, hour, minute -> startMinute = hour * 60 + minute },
                startMinute / 60,
                startMinute % 60,
                DateFormat.is24HourFormat(context),
            )
            dialog.setOnDismissListener { pickingTime = false }
            dialog.show()
            onDispose {
                dialog.setOnDismissListener(null)
                dialog.dismiss()
            }
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            stringResource(if (old == null) R.string.schedule_new else R.string.schedule_edit),
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
        )
        if (frozen) Text(frozenText())
        OutlinedTextField(
            subject,
            { subject = it },
            Modifier.fillMaxWidth(),
            enabled = !frozen,
            label = { Text(stringResource(R.string.start_now_subject)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
        )
        CourseNameChips(subject, enabled = !frozen) { subject = it }
        Text(stringResource(R.string.schedule_days), style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (day in context.weekDays()) {
                val on = day.value in days
                val full = context.dayName(day, TextStyle.FULL)
                FilterChip(
                    selected = on,
                    onClick = { days = ArrayList(if (on) days - day.value else days + day.value) },
                    label = { Text(context.dayName(day, TextStyle.SHORT), Modifier.semantics { contentDescription = full }) },
                    enabled = !frozen,
                    // The mark keeps the choice visible without relying on the soft fill alone.
                    leadingIcon = if (on) { { Text("✓") } } else null,
                )
            }
        }
        Text(stringResource(R.string.schedule_start), style = MaterialTheme.typography.titleMedium)
        OutlinedButton({ pickingTime = true }, enabled = !frozen) { Text(context.formatTime(start)) }
        val minutes = minutesText.toIntOrNull()
        OutlinedTextField(
            minutesText,
            { minutesText = it.filter(Char::isDigit).take(4) },
            Modifier.fillMaxWidth(),
            enabled = !frozen,
            label = { Text(stringResource(R.string.start_now_minutes)) },
            supportingText = {
                Text(stringResource(R.string.start_now_minutes_range, CoreConfig.MIN_DURATION_MINUTES, CoreConfig.MAX_DURATION_MINUTES))
            },
            isError = minutes == null || minutes !in CoreConfig.MIN_DURATION_MINUTES..CoreConfig.MAX_DURATION_MINUTES,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
        )
        TechniqueField(
            technique, studyText, restText,
            enabled = !frozen,
            onTechnique = { technique = it },
            onStudy = { studyText = it },
            onRest = { restText = it },
        )
        OutlinedTextField(
            intention,
            { intention = it },
            Modifier.fillMaxWidth(),
            enabled = !frozen,
            label = { Text(stringResource(R.string.start_now_intention)) },
            supportingText = { Text(stringResource(R.string.start_now_intention_hint)) },
            isError = intention.isNotEmpty() && !intentionMatches(intention, intention),
            keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
        )
        Text(pluralStringResource(R.plurals.apps_allowed_count, apps.size, apps.size), style = MaterialTheme.typography.titleMedium)
        OutlinedButton({ picking = true }, Modifier.fillMaxWidth(), enabled = !frozen) {
            Text(stringResource(R.string.apps_choose))
        }
        Text(stringResource(R.string.apps_always), color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedButton({ editingWeb = true }, Modifier.fillMaxWidth(), enabled = !frozen) {
            Text(stringResource(R.string.web_button, web.entryCount))
        }
        refused?.let { change ->
            refusalText(change)?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
        Button(
            {
                val time = ScheduleTime(id, days.map(DayOfWeek::of).toSet(), start, minutes ?: 0)
                val draft = Schedule(
                    ScheduleState(time, Instant.EPOCH, null),
                    subject.trim(), intention.trim(), apps.toSet(), web, technique, breakPlan,
                )
                when (val change = SessionController(context).saveSchedule(draft)) {
                    is ScheduleChange.Applied -> if (change.switchedOff) savedOff = true else onDone()
                    else -> refused = change
                }
            },
            Modifier.fillMaxWidth(),
            enabled = !frozen && planOk,
        ) { Text(stringResource(R.string.schedule_save)) }
        OutlinedButton(onDone, Modifier.fillMaxWidth()) { Text(stringResource(R.string.start_now_cancel)) }
        if (old != null) {
            TextButton({ confirmingDelete = true }, enabled = !frozen) { Text(stringResource(R.string.schedule_delete)) }
        }
    }

    if (confirmingDelete) {
        AlertDialog(
            onDismissRequest = { confirmingDelete = false },
            text = { Text(stringResource(R.string.schedule_delete_confirm)) },
            confirmButton = {
                TextButton({
                    confirmingDelete = false
                    when (val change = SessionController(context).deleteSchedule(id)) {
                        is ScheduleChange.Applied -> onDone()
                        else -> refused = change
                    }
                }) { Text(stringResource(R.string.schedule_delete)) }
            },
            dismissButton = {
                TextButton({ confirmingDelete = false }) { Text(stringResource(R.string.start_now_cancel)) }
            },
        )
    }
    if (savedOff) {
        AlertDialog(
            onDismissRequest = onDone,
            text = { Text(stringResource(R.string.schedule_saved_off)) },
            confirmButton = { TextButton(onSetup) { Text(stringResource(R.string.start_now_open_setup)) } },
            dismissButton = { TextButton(onDone) { Text(stringResource(R.string.dialog_ok)) } },
        )
    }
}
