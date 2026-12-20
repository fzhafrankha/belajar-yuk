package app.belajaryuk.android.ui

import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.belajaryuk.android.R
import app.belajaryuk.android.data.Sync
import app.belajaryuk.android.data.noteStoreOf
import java.io.IOException
import java.text.DateFormat
import java.util.Date
import java.util.UUID

/**
 * The notes of [ownerId] and those made without an account. Inside the lock ([inLock]) a note cannot be deleted.
 * [onCapture], when given, offers a photo of the board.
 */
@Composable
fun NotesScreen(ownerId: String?, onOpen: (String) -> Unit, onBack: () -> Unit, inLock: Boolean = false, onCapture: (() -> Unit)? = null) {
    val context = LocalContext.current
    val store = remember(context) { noteStoreOf(context) }
    val sync = remember(context) { Sync(context) }
    // Polled, so notes brought in by a sync show up.
    // shortcut: every note is parsed each second on the main thread; keep a summary index if long lists stutter.
    var notes by rememberPolled { store.list(ownerId) }
    var failed by rememberPolled { sync.failedPhotos().size }
    // Opening the list sends and fetches changes; without an account or internet it does nothing.
    LaunchedEffect(Unit) {
        sync.run()
        notes = store.list(ownerId)
    }
    var deleting by rememberSaveable { mutableStateOf<String?>(null) }
    var deletingPhotos by rememberSaveable { mutableStateOf(false) }
    BackHandler(onBack = onBack)

    ScreenWithBottomBar(
        bottomBar = {
            // A new note is written only on its first edit, so one left empty never shows here.
            Button({ onOpen(UUID.randomUUID().toString()) }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(R.string.notes_new), style = PrimaryLabel)
            }
            if (onCapture != null) {
                OutlinedButton(onCapture, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(stringResource(R.string.capture_title)) }
            }
            TextButton(onBack, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(stringResource(R.string.course_back)) }
        },
    ) {
        Text(stringResource(R.string.notes_title), Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
        // Photos the server could not read are kept until the student decides; nothing sends them again on its own.
        if (failed > 0) {
            Column {
                Text(pluralStringResource(R.plurals.notes_photos_failed, failed, failed), style = MaterialTheme.typography.bodyLarge)
                Row {
                    TextButton({
                        sync.retryFailed()
                        failed = 0
                        Sync.start(context)
                    }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.notes_photos_retry)) }
                    TextButton({ deletingPhotos = true }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.notes_delete)) }
                }
            }
        }
        if (notes.isEmpty()) {
            Text(stringResource(R.string.notes_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Column {
            val format = remember { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT) }
            for (stored in notes) {
                val note = stored.note
                HairlineRow(Modifier.clickable { onOpen(note.id) }) {
                    Column(Modifier.weight(1f)) {
                        Text(note.title.ifBlank { stringResource(R.string.notes_untitled) }, style = MaterialTheme.typography.bodyLarge)
                        val edited = maxOf(note.updatedAt, note.blocks.maxOfOrNull { it.updatedAt } ?: 0L)
                        Text(format.format(Date(edited)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (!inLock) {
                        TextButton({ deleting = note.id }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.notes_delete)) }
                    }
                }
            }
        }
    }

    val target = deleting
    if (target != null && !inLock) {
        AlertDialog(
            onDismissRequest = { deleting = null },
            text = { Text(stringResource(R.string.notes_delete_confirm)) },
            confirmButton = {
                TextButton({
                    deleting = null
                    // Kept as a tombstone, so that sync removes it on the other devices too.
                    try {
                        store.update(target) { s ->
                            s?.copy(note = s.note.copy(deleted = true, updatedAt = maxOf(System.currentTimeMillis(), s.note.updatedAt + 1)), dirty = true)
                        }
                    } catch (e: IOException) {
                        Log.w("Notes", "Note not deleted", e) // it stays in the list
                    }
                    notes = store.list(ownerId)
                }) { Text(stringResource(R.string.notes_delete)) }
            },
            dismissButton = { TextButton({ deleting = null }) { Text(stringResource(R.string.notes_cancel)) } },
        )
    }
    if (deletingPhotos) {
        AlertDialog(
            onDismissRequest = { deletingPhotos = false },
            text = { Text(stringResource(R.string.notes_photos_delete_confirm)) },
            confirmButton = {
                TextButton({
                    deletingPhotos = false
                    sync.deleteFailed()
                    failed = sync.failedPhotos().size
                }) { Text(stringResource(R.string.notes_delete)) }
            },
            dismissButton = { TextButton({ deletingPhotos = false }) { Text(stringResource(R.string.notes_cancel)) } },
        )
    }
}
