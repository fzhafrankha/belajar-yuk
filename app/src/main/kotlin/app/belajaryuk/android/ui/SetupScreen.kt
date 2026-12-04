package app.belajaryuk.android.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.belajaryuk.android.R
import app.belajaryuk.android.system.autostartHint
import app.belajaryuk.android.system.isXiaomi
import app.belajaryuk.android.system.messengerCandidates
import app.belajaryuk.android.system.permissionStatus
import app.belajaryuk.core.CoreConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * [messengerLocked] is true from a warning to the end of a session, when the messaging app must not change.
 * [onMessenger] returns what is stored afterwards.
 */
@Composable
fun SetupScreen(
    messenger: String?,
    messengerLocked: Boolean,
    onMessenger: (String?) -> String?,
    onBack: () -> Unit,
    onDone: () -> Unit,
) {
    val context = LocalContext.current
    var status by remember { mutableStateOf(permissionStatus(context)) }
    val scope = rememberCoroutineScope()
    // Permissions are granted on system pages. Reading once on return is not enough: on Android 8 the
    // overlay permission still reads as off while the system page is closing.
    LifecycleResumeEffect(Unit) {
        val refresh = scope.launch {
            while (true) {
                status = permissionStatus(context)
                delay(CoreConfig.SCREEN_REFRESH_MS)
            }
        }
        onPauseOrDispose { refresh.cancel() }
    }
    var chosen by remember { mutableStateOf(messenger) }
    BackHandler(onBack = onBack)

    val ownPackage = Uri.fromParts("package", context.packageName, null)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            stringResource(R.string.setup_title),
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(stringResource(R.string.setup_intro), color = MaterialTheme.colorScheme.onSurfaceVariant)

        SectionTitle(R.string.setup_required)
        PermissionCard(R.string.permission_usage, R.string.permission_usage_reason, status.usage) {
            context.openSettings(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
        }
        PermissionCard(R.string.permission_overlay, R.string.permission_overlay_reason, status.overlay) {
            context.openSettings(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, ownPackage))
        }
        PermissionCard(R.string.permission_dnd, R.string.permission_dnd_reason, status.dnd) {
            context.openSettings(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
        }
        // Below Android 12 there is nothing to allow and no page to open.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PermissionCard(R.string.permission_alarm, R.string.permission_alarm_reason, status.exactAlarm) {
                context.openSettings(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, ownPackage))
            }
        }
        PermissionCard(R.string.permission_notifications, R.string.permission_notifications_reason, status.notifications) {
            context.openSettings(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
            )
        }

        SectionTitle(R.string.setup_recommended)
        val xiaomi = isXiaomi(Build.MANUFACTURER)
        val batteryReason =
            if (xiaomi) R.string.permission_battery_reason_xiaomi else R.string.permission_battery_reason
        PermissionCard(R.string.permission_battery, batteryReason, status.batteryUnrestricted) {
            if (xiaomi) {
                context.openAppInfo()
            } else {
                context.openSettings(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            }
        }
        InfoCard {
            Text(stringResource(R.string.autostart_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(autostartHint(Build.MANUFACTURER)))
            Muted(if (xiaomi) R.string.autostart_names_vary else R.string.autostart_untested)
        }

        MessengerChoice(chosen, messengerLocked) { chosen = onMessenger(it) }

        if (!status.requiredGranted) Muted(R.string.setup_incomplete)
        Button(onDone, Modifier.fillMaxWidth()) { Text(stringResource(R.string.setup_continue)) }
    }
}

@Composable
internal fun SectionTitle(title: Int) {
    Text(
        stringResource(title),
        Modifier.padding(top = 16.dp).semantics { heading() },
        style = MaterialTheme.typography.titleLarge,
    )
}

@Composable
internal fun Muted(text: Int) {
    Text(
        stringResource(text),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
    )
}

/** [load] off the main thread, again on each resume and when [key] changes; null until the first result. */
@Composable
internal fun <T> rememberLoaded(key: Any?, load: () -> T): T? {
    var resumes by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        resumes++
        onPauseOrDispose {}
    }
    val value by produceState<T?>(null, resumes, key) { value = withContext(Dispatchers.IO) { load() } }
    return value
}

/** WhatsApp or one other messaging app. [chosen] must be what is stored. */
@Composable
internal fun MessengerChoice(chosen: String?, locked: Boolean, onChoose: (String?) -> Unit) {
    SectionTitle(R.string.messenger_title)
    Muted(if (locked) R.string.messenger_locked else R.string.messenger_intro)
    val context = LocalContext.current
    val apps = rememberLoaded(Unit) { messengerCandidates(context) } ?: return
    // The same fallback as the lock: a choice that no longer qualifies means WhatsApp.
    val selected = chosen?.takeIf { pkg -> apps.any { it.packageName == pkg } }
    RadioCard {
        RadioOption(stringResource(R.string.messenger_whatsapp), selected == null, !locked) { onChoose(null) }
        apps.forEach { app ->
            RadioOption(app.label, selected == app.packageName, !locked) { onChoose(app.packageName) }
        }
    }
}

/** One group of [RadioOption]s. */
@Composable
internal fun RadioCard(options: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.selectableGroup()) { options() }
    }
}

@Composable
private fun InfoCard(content: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
    }
}

@Composable
private fun PermissionCard(name: Int, reason: Int, granted: Boolean, onAllow: () -> Unit) {
    InfoCard {
        Text(stringResource(name), style = MaterialTheme.typography.titleMedium)
        Muted(reason)
        if (granted) {
            // Not green: that colour is kept for finished sessions.
            Text("✓ " + stringResource(R.string.permission_granted), color = MaterialTheme.colorScheme.primary)
        } else {
            // Every card has the same button text, so a screen reader also needs the permission name.
            val description = stringResource(R.string.permission_allow_named, stringResource(name))
            OutlinedButton(onAllow, Modifier.semantics { contentDescription = description }) {
                Text(stringResource(R.string.permission_allow))
            }
        }
    }
}

@Composable
internal fun RadioOption(label: String, isSelected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .selectable(isSelected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RadioButton(isSelected, onClick = null, enabled = enabled)
        Text(label)
    }
}

/** Some phones lack a page or guard it; the app's own info page is the closest thing left. */
private fun Context.openSettings(page: Intent) {
    try {
        startActivity(page)
    } catch (e: ActivityNotFoundException) {
        openAppInfo()
    } catch (e: SecurityException) {
        openAppInfo()
    }
}

private fun Context.openAppInfo() {
    val own = Uri.fromParts("package", packageName, null)
    // Nothing is left to try if this page fails too, and a button that does nothing beats a crash.
    runCatching { startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, own)) }
}
