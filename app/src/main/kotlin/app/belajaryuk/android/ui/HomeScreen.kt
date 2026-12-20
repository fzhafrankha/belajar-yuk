package app.belajaryuk.android.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.belajaryuk.android.BuildConfig
import app.belajaryuk.android.R
import app.belajaryuk.android.data.Schedule
import app.belajaryuk.android.data.Store
import app.belajaryuk.android.session.ScheduleChange
import app.belajaryuk.android.session.SessionController
import app.belajaryuk.android.system.permissionStatus
import app.belajaryuk.core.FeatureFlags
import java.time.LocalDate
import java.time.ZoneId

private const val MENU_ICON_DP = 24
private const val MENU_DOT_RADIUS_DP = 2

private data class HomeState(
    val schedules: List<Schedule>,
    val frozen: Set<String>,
    val permitted: Boolean,
    val dashboard: Dashboard,
)

@Composable
fun HomeScreen(
    onNew: () -> Unit,
    onEdit: (String) -> Unit,
    onStartNow: () -> Unit,
    onSetup: () -> Unit,
    onSettings: () -> Unit,
    onQuiz: () -> Unit,
    onSound: () -> Unit,
    onPictureNote: () -> Unit,
    onNotes: () -> Unit,
    onAccount: () -> Unit,
    onCourse: (String) -> Unit,
    onNewCourse: () -> Unit,
) {
    val context = LocalContext.current
    // Polled every second, but the dashboard is rebuilt only when its stored data, the day or the zone changes.
    val dashboardFor = remember {
        memoizeLast<List<Any?>, Dashboard> {
            val store = Store(context)
            buildDashboard(store.courses, store.scores, store.practice, store.history, LocalDate.now(), ZoneId.systemDefault())
        }
    }
    fun read(): HomeState {
        val store = Store(context)
        return HomeState(
            store.schedules,
            SessionController(context).frozenSchedules().toSet(),
            permissionStatus(context).requiredGranted,
            dashboardFor(dashboardKey(store, LocalDate.now(), ZoneId.systemDefault())),
        )
    }
    var state by rememberPolled(::read)
    var refused by remember { mutableStateOf<ScheduleChange?>(null) }

    ScreenWithBottomBar(
        bottomBar = {
            Button(onStartNow, Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(R.string.home_start_now), style = PrimaryLabel)
            }
            TextButton(onNew, Modifier.fillMaxWidth()) { Text(stringResource(R.string.home_new_schedule)) }
        },
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.home_title),
                Modifier.weight(1f).semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
            )
            OverflowMenu(onQuiz, onSound, onPictureNote, onNotes, onAccount, onSettings)
        }
        StatusSentence(state.dashboard)
        if (!state.permitted) {
            Column {
                Text(stringResource(R.string.home_permissions_missing), style = MaterialTheme.typography.bodyMedium)
                TextButton(onSetup) { Text(stringResource(R.string.start_now_open_setup)) }
            }
        }
        if (state.dashboard.rows.isNotEmpty()) DashboardSection(state.dashboard, onCourse, onNewCourse)
        else TextButton(onNewCourse, Modifier.fillMaxWidth()) { Text(stringResource(R.string.dash_add_course)) }
        Column {
            Text(
                stringResource(R.string.home_schedules_heading),
                Modifier.padding(bottom = 4.dp).semantics { heading() },
                style = MaterialTheme.typography.titleMedium,
            )
            if (state.schedules.isEmpty()) {
                Text(stringResource(R.string.home_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            for (schedule in state.schedules.sortedBy { it.state.time.start }) {
                val id = schedule.state.time.id
                ScheduleRow(schedule, frozen = id in state.frozen, onOpen = { onEdit(id) }) { on ->
                    val change = SessionController(context).setScheduleEnabled(id, on)
                    if (change !is ScheduleChange.Applied) refused = change
                    state = read()
                }
            }
        }
    }

    refused?.let { change ->
        AlertDialog(
            onDismissRequest = { refused = null },
            text = { Text(refusalText(change).orEmpty()) },
            confirmButton = { TextButton({ refused = null }) { Text(stringResource(R.string.dialog_ok)) } },
            dismissButton = if (change == ScheduleChange.NoPermissions) {
                { TextButton(onSetup) { Text(stringResource(R.string.start_now_open_setup)) } }
            } else {
                null
            },
        )
    }
}

/** Tapping the text opens the editor; a frozen schedule opens read-only. */
@Composable
private fun ScheduleRow(schedule: Schedule, frozen: Boolean, onOpen: () -> Unit, onSwitch: (Boolean) -> Unit) {
    val subject = schedule.subject.ifBlank { stringResource(R.string.session_untitled) }
    val summary = scheduleSummary(schedule.state.time)
    val switchLabel = stringResource(R.string.schedule_switch, subject, summary)
    HairlineRow(Modifier.clickable(role = Role.Button, onClick = onOpen)) {
        Column(Modifier.weight(1f)) {
            Text(subject, style = MaterialTheme.typography.titleMedium)
            Text(summary, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            if (frozen) Text(stringResource(R.string.schedule_locked_row), style = MaterialTheme.typography.bodySmall)
        }
        Switch(
            schedule.state.time.enabled,
            onSwitch,
            Modifier.semantics { contentDescription = switchLabel },
            enabled = !frozen,
            // The default off state uses the line colour, too faint to see on the page.
            colors = SwitchDefaults.colors(
                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                uncheckedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        )
    }
}

/** The three-dot menu in the title row; which items show follows [FeatureFlags.CURRENT]. */
@Composable
private fun OverflowMenu(onQuiz: () -> Unit, onSound: () -> Unit, onPictureNote: () -> Unit, onNotes: () -> Unit, onAccount: () -> Unit, onSettings: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    val label = stringResource(R.string.home_menu)
    val dots = MaterialTheme.colorScheme.onSurface
    Box {
        IconButton({ open = true }, Modifier.semantics { contentDescription = label }) {
            Canvas(Modifier.size(MENU_ICON_DP.dp)) {
                val radius = MENU_DOT_RADIUS_DP.dp.toPx()
                for (i in 0..2) drawCircle(dots, radius, Offset(size.width / 2, size.height * (2 * i + 1) / 6))
            }
        }
        DropdownMenu(open, { open = false }) {
            for (item in homeMenuItems(FeatureFlags.CURRENT, account = BuildConfig.SERVER_URL.isNotBlank())) {
                val (text, action) = when (item) {
                    HomeMenuItem.Quiz -> R.string.quiz_title to onQuiz
                    HomeMenuItem.Sound -> R.string.sound_files_title to onSound
                    HomeMenuItem.Notes -> R.string.notes_title to onNotes
                    HomeMenuItem.PictureNote -> R.string.picture_note_menu to onPictureNote
                    HomeMenuItem.Account -> R.string.account_title to onAccount
                    HomeMenuItem.Settings -> R.string.home_settings to onSettings
                }
                DropdownMenuItem(
                    text = { Text(stringResource(text)) },
                    onClick = { open = false; action() },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }
    }
}
