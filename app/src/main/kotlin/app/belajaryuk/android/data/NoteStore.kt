package app.belajaryuk.android.data

import app.belajaryuk.core.Note
import app.belajaryuk.core.isNoteId
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/** [ownerId] is null for a note made without an account. [dirty] means not yet sent to the server. */
data class StoredNote(val note: Note, val ownerId: String?, val dirty: Boolean)

/** One JSON file per note in [dir], so notes survive a restart. A broken file is skipped, never deleted. */
class NoteStore(private val dir: File) {
    val imageDir: File = File(dir, "images")

    /** Where the picture [id] of an IMAGE block is kept, as a JPEG. */
    fun imageFile(id: String): File = File(imageDir, "$id.jpg")

    /** The notes of [ownerId] and those with no owner, without deleted ones, last edited first. */
    fun list(ownerId: String?): List<StoredNote> = all()
        .filter { (it.ownerId == null || it.ownerId == ownerId) && !it.note.deleted }
        .sortedByDescending { s -> maxOf(s.note.updatedAt, s.note.blocks.maxOfOrNull { it.updatedAt } ?: 0L) }

    /** The unsent notes of [ownerId], deleted ones included. */
    fun dirty(ownerId: String): List<StoredNote> = all().filter { it.ownerId == ownerId && it.dirty }

    fun get(id: String): StoredNote? {
        if (!isNoteId(id)) return null
        return runCatching {
            val o = JSONObject(file(id).readText())
            val note = NoteJson.decode(o.getJSONObject("note"))?.takeIf { it.id == id } ?: return null
            StoredNote(note, if (o.has("ownerId")) typed<String>(o, "ownerId") else null, typed(o, "dirty"))
        }.getOrNull()
    }

    /** Throws on a bad id, and when the note cannot be written; the previous file then stays. */
    fun save(note: Note, ownerId: String?, dirty: Boolean = true) {
        require(isNoteId(note.id) && note.blocks.all { isNoteId(it.id) && it.image?.let(::isNoteId) != false }) {
            "Bad id in note ${note.id}"
        }
        val json = JSONObject().put("note", NoteJson.encode(note)).put("ownerId", ownerId).put("dirty", dirty)
        dir.mkdirs()
        // Written aside and renamed, so a cut-off write never replaces a good note.
        val part = File.createTempFile("${note.id}.json", UNFINISHED_SUFFIX, dir)
        try {
            FileOutputStream(part).use {
                it.write(json.toString().toByteArray())
                it.fd.sync()
            }
            Files.move(part.toPath(), file(note.id).toPath(), StandardCopyOption.ATOMIC_MOVE)
        } finally {
            part.delete()
        }
    }

    /**
     * Reads [id], lets [change] decide what to write (null writes nothing) and writes it, while no other [update] in the
     * process runs: the canvas and the sync both merge what is on disk before writing, and must not overwrite each other.
     * Returns what is on disk afterwards. Throws as [save] does; the previous file then stays.
     */
    fun update(id: String, change: (StoredNote?) -> StoredNote?): StoredNote? = synchronized(WRITE) {
        val current = get(id)
        val next = change(current) ?: return current
        save(next.note, next.ownerId, next.dirty)
        next
    }

    /** Gives every note without an owner to [ownerId], to be uploaded. */
    fun adopt(ownerId: String) {
        for (id in all().filter { it.ownerId == null }.map { it.note.id }) {
            // Read again under the lock: the canvas may have saved this note since the list was read.
            update(id) { s -> s?.takeIf { it.ownerId == null }?.copy(ownerId = ownerId, dirty = true) }
        }
    }

    /** Removes the notes of [ownerId] and the pictures that no other note uses. */
    fun wipe(ownerId: String) {
        synchronized(WRITE) {
            val (gone, kept) = all().partition { it.ownerId == ownerId }
            val ids = gone.mapTo(HashSet()) { it.note.id }
            val images = images(gone) - images(kept)
            ids.forEach { file(it).delete() }
            dir.listFiles { f -> f.name.endsWith(UNFINISHED_SUFFIX) && f.name.substringBefore('.') in ids }?.forEach { it.delete() }
            imageDir.listFiles { f -> f.nameWithoutExtension in images }?.forEach { it.delete() }
        }
    }

    private fun images(notes: List<StoredNote>): Set<String> =
        notes.flatMapTo(HashSet()) { s -> s.note.blocks.mapNotNull { it.image } }

    private fun all(): List<StoredNote> = dir.list().orEmpty()
        .filter { it.endsWith(SUFFIX) }
        .mapNotNull { get(it.removeSuffix(SUFFIX)) }

    private fun file(id: String) = File(dir, "$id$SUFFIX")

    private companion object {
        const val SUFFIX = ".json"

        // One for the process, not per instance: every screen and the sync make their own NoteStore on the same folder.
        val WRITE = Any()
    }
}
