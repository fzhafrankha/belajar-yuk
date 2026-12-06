package app.belajaryuk.android.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.belajaryuk.android.R
import app.belajaryuk.android.data.Schedule
import app.belajaryuk.android.data.Store
import app.belajaryuk.android.session.ScheduleChange
import app.belajaryuk.android.session.SessionController
import app.belajaryuk.android.system.permissionStatus
import java.time.LocalDate
import java.time.ZoneId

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

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            stringResource(R.string.home_title),
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
        )
        if (!state.permitted) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("⚠ " + stringResource(R.string.home_permissions_missing))
                    OutlinedButton(onSetup, Modifier.fillMaxWidth()) { Text(stringResource(R.string.start_now_open_setup)) }
                }
            }
        }
        DashboardSection(state.dashboard, onCourse, onNewCourse)
        Text(
            stringResource(R.string.home_schedules_heading),
            Modifier.padding(top = 8.dp).semantics { heading() },
            style = MaterialTheme.typography.titleLarge,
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
        Spacer(Modifier.height(16.dp))
        Button(onStartNow, Modifier.fillMaxWidth()) { Text(stringResource(R.string.home_start_now)) }
        FilledTonalButton(onNew, Modifier.fillMaxWidth()) { Text(stringResource(R.string.home_new_schedule)) }
        OutlinedButton(onQuiz, Modifier.fillMaxWidth()) { Text(stringResource(R.string.quiz_title)) }
        OutlinedButton(onSound, Modifier.fillMaxWidth()) { Text(stringResource(R.string.sound_files_title)) }
        OutlinedButton(onSettings, Modifier.fillMaxWidth()) { Text(stringResource(R.string.home_settings)) }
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
    Card(onOpen, Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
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
                // The default off state uses the line colour, too faint to see on a card.
                colors = SwitchDefaults.colors(
                    uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    uncheckedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
        }
    }
}
