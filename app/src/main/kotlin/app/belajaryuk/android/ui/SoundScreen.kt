package app.belajaryuk.android.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.belajaryuk.android.R
import app.belajaryuk.android.data.Store
import app.belajaryuk.android.session.SessionController
import app.belajaryuk.android.sound.addPicks
import app.belajaryuk.android.sound.displayName
import app.belajaryuk.android.sound.folderEntries
import app.belajaryuk.android.sound.grantsToRelease
import app.belajaryuk.core.AudioPick
import app.belajaryuk.core.CoreConfig

/** The files and folders offered as study sound. Choosing is closed while the lock is settled. */
@Composable
fun SoundScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    fun read() = SessionController(context).lockSettled() to Store(context).sound.picks
    var state by rememberPolled(::read)
    val (settled, picks) = state
    var refused by rememberSaveable { mutableIntStateOf(0) }
    var full by rememberSaveable { mutableStateOf(false) }

    // A result may reach a recreated screen, or arrive after a warning began: everything is read again here.
    fun add(added: List<AudioPick>) {
        if (added.isEmpty() || SessionController(context).lockSettled()) return
        val store = Store(context)
        val old = store.sound.picks
        val change = addPicks(old, added, CoreConfig.MAX_AUDIO_PICKS)
        // Also taken for one already listed, so choosing it again repairs a lost grant.
        val taken = added.filter { it in change.picks && takeRead(context, it.uri) }
        val kept = change.picks.filter { it in old || it in taken }
        store.sound = store.sound.copy(picks = kept)
        refused = change.refused.size + change.picks.size - kept.size
        full = change.refused.isNotEmpty()
        state = read()
    }
    val files = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        add(uris.map { AudioPick(it.toString(), folder = false) })
    }
    val folder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        add(listOfNotNull(uri?.let { AudioPick(it.toString(), folder = true) }))
    }
    fun choose(launch: () -> Unit) {
        // Checked again at the tap: a warning may have begun since the screen was drawn.
        if (SessionController(context).lockSettled()) {
            state = read()
            return
        }
        try {
            launch()
        } catch (_: ActivityNotFoundException) {
            // No system picker on this phone: nothing can be chosen.
        }
    }

    // Grants left behind by picks that are gone.
    LaunchedEffect(Unit) {
        val persisted = context.contentResolver.persistedUriPermissions.map { it.uri.toString() }
        grantsToRelease(persisted, Store(context).sound.picks).forEach { releaseRead(context, it) }
    }
    BackHandler(onBack = onBack)

    ScreenWithBottomBar(
        bottomBar = {
            Button(onBack, Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(R.string.done_home), style = PrimaryLabel)
            }
        },
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            stringResource(R.string.sound_files_title),
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(stringResource(R.string.sound_files_intro))
        if (settled) Muted(R.string.sound_pick_locked)
        TextButton({ choose { files.launch(arrayOf("audio/*")) } }, Modifier.heightIn(min = 48.dp), enabled = !settled) {
            Text(stringResource(R.string.sound_pick_files))
        }
        TextButton({ choose { folder.launch(null) } }, Modifier.heightIn(min = 48.dp), enabled = !settled) {
            Text(stringResource(R.string.sound_pick_folder))
        }
        if (refused > 0) {
            val limit = if (full) "\n" + stringResource(R.string.sound_pick_full, CoreConfig.MAX_AUDIO_PICKS) else ""
            Text(
                stringResource(R.string.sound_pick_refused, refused) + limit,
                Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                color = MaterialTheme.colorScheme.error,
            )
        }
        if (picks.isEmpty()) {
            Text(stringResource(R.string.sound_files_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        for (pick in picks) {
            key(pick.uri) {
                PickRow(pick) {
                    val store = Store(context)
                    store.sound = store.sound.copy(picks = store.sound.picks - pick)
                    releaseRead(context, pick.uri)
                    refused = 0
                    state = read()
                }
            }
        }
    }
}

private data class PickInfo(val name: String?, val readable: Boolean)

@Composable
private fun PickRow(pick: AudioPick, onRemove: () -> Unit) {
    val context = LocalContext.current
    // Null while loading, which is not yet "cannot be opened".
    val info = rememberLoaded(pick.uri) {
        val name = displayName(context, pick.uri)
        val granted = context.contentResolver.persistedUriPermissions.any { it.uri.toString() == pick.uri }
        PickInfo(name, granted && name != null && (!pick.folder || folderEntries(context, pick.uri) != null))
    }
    val name = info?.name ?: Uri.parse(pick.uri).lastPathSegment ?: pick.uri
    val removeLabel = stringResource(R.string.web_remove_named, name)
    HairlineRow {
        Column(Modifier.weight(1f)) {
            Text(if (pick.folder) stringResource(R.string.sound_folder_named, name) else name)
            if (info?.readable == false) {
                Text(
                    stringResource(R.string.sound_pick_unreadable),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
        TextButton(onRemove, Modifier.heightIn(min = 48.dp).semantics { contentDescription = removeLabel }) {
            Text(stringResource(R.string.web_remove))
        }
    }
}

private fun takeRead(context: Context, uri: String): Boolean = try {
    context.contentResolver.takePersistableUriPermission(Uri.parse(uri), Intent.FLAG_GRANT_READ_URI_PERMISSION)
    true
} catch (_: SecurityException) {
    false
}

private fun releaseRead(context: Context, uri: String) {
    try {
        context.contentResolver.releasePersistableUriPermission(Uri.parse(uri), Intent.FLAG_GRANT_READ_URI_PERMISSION)
    } catch (_: SecurityException) {
        // No such grant is held, which is what releasing wants.
    }
}
