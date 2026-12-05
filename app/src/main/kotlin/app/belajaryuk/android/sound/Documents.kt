package app.belajaryuk.android.sound

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import app.belajaryuk.core.AudioPick
import app.belajaryuk.core.CoreConfig

/** One child of a picked folder; [uri] is already a document URI under the folder's grant. */
data class DocEntry(val uri: String, val name: String, val mime: String?)

data class Track(val uri: String, val title: String)

/** Audio only, by name ignoring case, at most [limit]. */
internal fun folderTracks(entries: List<DocEntry>, limit: Int): List<Track> = entries
    .filter { it.mime?.startsWith("audio/") == true }
    .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
    .take(limit)
    .map { Track(it.uri, it.name) }

/** The name shown for a picked file or folder; null when unreadable. Reads the disk: not on the main thread. */
fun displayName(context: Context, uri: String): String? = readOrNull {
    context.contentResolver.query(documentUri(Uri.parse(uri)), arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { if (it.moveToFirst()) it.getString(0) else null }
}

/** The direct children of a picked folder; null when unreadable. Reads the disk: not on the main thread. */
fun folderEntries(context: Context, treeUri: String): List<DocEntry>? = readOrNull {
    val tree = Uri.parse(treeUri)
    val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
    val columns = arrayOf(
        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
        DocumentsContract.Document.COLUMN_MIME_TYPE,
    )
    context.contentResolver.query(children, columns, null, null, null)?.use { c ->
        buildList {
            while (c.moveToNext()) {
                val id = c.getString(0) ?: continue
                // UsingTree, not buildDocumentUri: only a URI under the tree carries the folder's grant.
                val uri = DocumentsContract.buildDocumentUriUsingTree(tree, id).toString()
                add(DocEntry(uri, c.getString(1) ?: id, c.getString(2)))
            }
        }
    }
}

/** Every pick in order, a folder as its audio files; unreadable folders are left out. Reads the disk: not on the main thread. */
fun playlist(context: Context, picks: List<AudioPick>): List<Track> = picks.flatMap { pick ->
    if (pick.folder) {
        folderTracks(folderEntries(context, pick.uri).orEmpty(), CoreConfig.MAX_FOLDER_TRACKS)
    } else {
        // A file whose name cannot be read stays: if it cannot be played either, playing reports it.
        listOf(Track(pick.uri, displayName(context, pick.uri) ?: Uri.parse(pick.uri).lastPathSegment ?: pick.uri))
    }
}

// A picked folder is tree/<id>; tree/<id>/document/<child> is already a document and also counts as a tree URI.
private fun documentUri(uri: Uri): Uri =
    if (DocumentsContract.isTreeUri(uri) && uri.pathSegments.size == 2) {
        DocumentsContract.buildDocumentUriUsingTree(uri, DocumentsContract.getTreeDocumentId(uri))
    } else {
        uri
    }

// Providers throw SecurityException, IllegalArgumentException, IllegalStateException, FileNotFoundException
// and more; none may reach the lock.
private inline fun <T> readOrNull(read: () -> T?): T? = try {
    read()
} catch (_: Exception) {
    null
}
