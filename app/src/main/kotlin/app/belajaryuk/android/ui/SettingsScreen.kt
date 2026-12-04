package app.belajaryuk.android.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import app.belajaryuk.android.R
import app.belajaryuk.android.data.AppSettings
import app.belajaryuk.android.data.Store
import app.belajaryuk.android.data.ThemeChoice
import app.belajaryuk.android.lock.formatRemaining
import app.belajaryuk.android.session.SessionController
import app.belajaryuk.android.system.alwaysAllowedApps
import app.belajaryuk.core.CoreConfig
import java.time.Duration
import kotlin.math.roundToInt

/** What may be stored of [new]: nothing during a session; from a warning on, only language and theme. */
internal fun permittedChange(old: AppSettings, new: AppSettings, running: Boolean, settled: Boolean): AppSettings = when {
    running -> old
    settled -> old.copy(language = new.language, theme = new.theme)
    else -> new
}

/** [settled] is [SessionController.lockSettled]. */
private data class SettingsState(val settings: AppSettings, val running: Boolean, val settled: Boolean)

/** Changes are saved at once. [onRecreate] applies a new language or theme. */
@Composable
fun SettingsScreen(onRecreate: () -> Unit, onSetup: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val store = remember { Store(context) }
    fun read() = SettingsState(store.settings, store.session != null, SessionController(context).lockSettled())
    var state by rememberPolled(::read)
    // The lock is read again here: a warning or session may have begun since the screen was drawn.
    fun change(edit: (AppSettings) -> AppSettings): Boolean {
        val old = store.settings
        val new = permittedChange(old, edit(old), store.session != null, SessionController(context).lockSettled())
        if (new != old) store.settings = new
        state = read()
        return new != old
    }
    BackHandler(onBack = onBack)
    val (settings, running, settled) = state

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            stringResource(R.string.home_settings),
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
        )
        if (running) Text(stringResource(R.string.settings_locked))

        SectionTitle(R.string.settings_language)
        LanguageChoice(enabled = !running) { language ->
            if (change { it.copy(language = language) }) onRecreate()
        }

        SectionTitle(R.string.settings_theme)
        RadioCard {
            for (theme in ThemeChoice.entries) {
                val label = when (theme) {
                    ThemeChoice.SYSTEM -> R.string.theme_system
                    ThemeChoice.LIGHT -> R.string.theme_light
                    ThemeChoice.DARK -> R.string.theme_dark
                }
                RadioOption(stringResource(label), settings.theme == theme, !running) {
                    if (change { it.copy(theme = theme) }) onRecreate()
                }
            }
        }

        SectionTitle(R.string.settings_exit_wait)
        // Said once: at the top while a session runs, here when only the lock's own settings are fixed.
        if (settled && !running) Text(stringResource(R.string.messenger_locked))
        ExitWait(settings.exitWaitSeconds, enabled = !settled) { seconds ->
            change { it.copy(exitWaitSeconds = seconds) }
            store.settings.exitWaitSeconds
        }

        MessengerChoice(settings.messenger, settled) { messenger -> change { it.copy(messenger = messenger) } }

        SectionTitle(R.string.settings_always)
        Muted(R.string.settings_always_intro)
        rememberLoaded(settings.messenger) { alwaysAllowedApps(context, settings.messenger) }?.let { apps ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    apps.forEach { Text(it.label) }
                }
            }
        }

        SectionTitle(R.string.setup_title)
        OutlinedButton(
            { if (store.session == null) onSetup() },
            Modifier.fillMaxWidth(),
            enabled = !running,
        ) { Text(stringResource(R.string.start_now_open_setup)) }

        Button(onBack, Modifier.fillMaxWidth().padding(top = 16.dp)) { Text(stringResource(R.string.done_home)) }
    }
}

/** A slider, so no value outside the bounds can be entered. Saved when the finger lifts. [onSave] returns what is stored. */
@Composable
private fun ExitWait(stored: Int, enabled: Boolean, onSave: (Int) -> Int) {
    val slider = rememberSliderState(
        stored.toFloat(),
        // The stops between the two ends.
        steps = (CoreConfig.MAX_EXIT_WAIT_SECONDS - CoreConfig.MIN_EXIT_WAIT_SECONDS) / CoreConfig.EXIT_WAIT_STEP_SECONDS - 1,
        trackRange = CoreConfig.MIN_EXIT_WAIT_SECONDS.toFloat()..CoreConfig.MAX_EXIT_WAIT_SECONDS.toFloat(),
    )
    // Also drops a half-done drag when the lock begins.
    LaunchedEffect(stored, enabled) { slider.value = stored.toFloat() }
    val title = stringResource(R.string.settings_exit_wait)
    val time = formatRemaining(Duration.ofSeconds(slider.value.roundToInt().toLong()))
    Muted(R.string.settings_exit_wait_intro)
    Text(time, style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"))
    Slider(
        state = slider,
        onValueChange = { slider.value = it },
        modifier = Modifier.semantics {
            contentDescription = title
            stateDescription = time
        },
        enabled = enabled,
        onValueChangeFinished = { slider.value = onSave(slider.value.roundToInt()).toFloat() },
    )
}
