package app.belajaryuk.android.lock

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import app.belajaryuk.android.R
import app.belajaryuk.android.sound.Sound
import app.belajaryuk.android.sound.SoundTrouble
import app.belajaryuk.android.sound.SoundView
import app.belajaryuk.android.ui.Muted
import app.belajaryuk.android.ui.PrimaryLabel
import app.belajaryuk.android.ui.RadioOption
import app.belajaryuk.android.ui.ScreenWithBottomBar
import app.belajaryuk.android.ui.rememberPolled
import app.belajaryuk.core.NoiseColor
import app.belajaryuk.core.RepeatMode
import app.belajaryuk.core.SoundSource
import kotlin.math.roundToInt

/** Runs one command on the session's [Sound] and rereads what the panel shows. */
private typealias Act = (Sound.() -> Unit) -> Unit

/**
 * Study sound controls, in place of the lock screen's content. Nothing here opens another app, a
 * picker or a link; back and the button at the top lead to the lock.
 */
@Composable
fun SoundPanel(onClose: () -> Unit) {
    // soundView() only: reading must never make a Sound.
    var view by rememberPolled { LockService.soundView() }
    val act: Act = { command ->
        // Asked for again each time: the service releases it with its session.
        LockService.sound()?.command()
        view = LockService.soundView()
    }
    BackHandler(onBack = onClose)

    // The sheet scrolls with its content at any font size; the way back to the lock (and so the emergency call) stays pinned.
    ScreenWithBottomBar(
        modifier = Modifier.safeDrawingPadding(),
        bottomBar = {
            Button(onClick = onClose, Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(R.string.browser_back_to_lock), style = PrimaryLabel)
            }
        },
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val shown = view
        if (shown == null) {
            Text(stringResource(R.string.sound_panel_not_ready))
        } else {
            FilesSection(shown, act)
            AmbienceSection(shown, act)
            NoiseSection(shown, act)
        }
    }
}

@Composable
private fun FilesSection(view: SoundView, act: Act) {
    val title = stringResource(R.string.sound_panel_files)
    SectionTitle(title)
    if (view.track != null) {
        Text(stringResource(R.string.sound_panel_track, view.track))
    } else if (view.loadingFiles) {
        Text(stringResource(R.string.sound_panel_loading))
    }
    Controls(view, SoundSource.FILES, title, view.settings.fileVolume, act) {
        TextButton(onClick = { act { next() } }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.sound_panel_next)) }
        TextButton(onClick = { act { cycleRepeat() } }, Modifier.heightIn(min = 48.dp)) {
            Text(
                stringResource(
                    when (view.settings.repeat) {
                        RepeatMode.OFF -> R.string.sound_panel_repeat_off
                        RepeatMode.ALL -> R.string.sound_panel_repeat_all
                        RepeatMode.ONE -> R.string.sound_panel_repeat_one
                    },
                ),
            )
        }
    }
}

@Composable
private fun AmbienceSection(view: SoundView, act: Act) {
    val title = stringResource(R.string.sound_panel_ambience)
    SectionTitle(title)
    if (view.ambience.isEmpty()) {
        Text(stringResource(R.string.sound_panel_no_ambience))
        return
    }
    Muted(R.string.sound_panel_internet)
    val language = stringResource(R.string.quiz_content_language)
    // The same fallback as Sound: no stored or a removed id means the first item.
    val chosen = view.ambience.firstOrNull { it.id == view.settings.ambience } ?: view.ambience.first()
    Column(Modifier.selectableGroup()) {
        for (item in view.ambience) {
            RadioOption(item.name.pick(language), item.id == chosen.id, enabled = true) {
                act { chooseAmbience(item.id) }
            }
        }
    }
    Controls(view, SoundSource.AMBIENCE, title, view.settings.ambienceVolume, act)
}

@Composable
private fun NoiseSection(view: SoundView, act: Act) {
    val title = stringResource(R.string.sound_panel_noise)
    SectionTitle(title)
    Column(Modifier.selectableGroup()) {
        for (color in NoiseColor.entries) {
            val name = when (color) {
                NoiseColor.BROWN -> R.string.sound_panel_brown
                NoiseColor.PINK -> R.string.sound_panel_pink
                NoiseColor.WHITE -> R.string.sound_panel_white
            }
            RadioOption(stringResource(name), color == view.settings.noise, enabled = true) {
                act { chooseNoise(color) }
            }
        }
    }
    Controls(view, SoundSource.NOISE, title, view.settings.noiseVolume, act)
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        title,
        Modifier.padding(top = 16.dp).semantics { heading() },
        style = MaterialTheme.typography.titleMedium,
    )
}

/** Play or pause, the section's [extra] buttons, what went wrong, and the volume. */
@Composable
private fun Controls(
    view: SoundView,
    source: SoundSource,
    title: String,
    volume: Int,
    act: Act,
    extra: @Composable () -> Unit = {},
) {
    // Waiting for focus (a call) counts: it comes back on its own, so Pause must be there to cancel that.
    val playing = source in view.board.playing || source in view.board.resumeOnGain
    val described = stringResource(if (playing) R.string.sound_panel_pause_named else R.string.sound_panel_play_named, title)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(
            onClick = { act { if (playing) pause(source) else play(source) } },
            modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = described },
        ) {
            Text(stringResource(if (playing) R.string.sound_panel_pause else R.string.sound_panel_play))
        }
        extra()
    }
    view.trouble[source]?.let {
        Text(
            stringResource(troubleText(it)),
            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            color = MaterialTheme.colorScheme.error,
        )
    }
    val volumeName = stringResource(R.string.sound_panel_volume, title)
    val percent = stringResource(R.string.sound_panel_percent, volume)
    // The value not yet stored. State, as a screen reader finishes a change before the next recomposition.
    var dragged by remember { mutableStateOf<Int?>(null) }
    val slider = rememberSliderState(volume.toFloat(), trackRange = 0f..100f)
    slider.value = volume.toFloat()
    Slider(
        state = slider,
        onValueChange = {
            val v = it.roundToInt()
            dragged = v
            act { setVolume(source, v, save = false) }
        },
        onValueChangeFinished = {
            dragged?.let { v -> act { setVolume(source, v, save = true) } }
            dragged = null
        },
        modifier = Modifier.semantics {
            contentDescription = volumeName
            stateDescription = percent
        },
    )
}

private fun troubleText(trouble: SoundTrouble): Int = when (trouble) {
    SoundTrouble.NO_FILES -> R.string.sound_trouble_no_files
    SoundTrouble.FILES_UNREADABLE -> R.string.sound_trouble_files_unreadable
    SoundTrouble.AMBIENCE_FAILED -> R.string.sound_trouble_ambience
    SoundTrouble.NOISE_FAILED -> R.string.sound_trouble_noise
    SoundTrouble.FOCUS_REFUSED -> R.string.sound_trouble_focus
}
