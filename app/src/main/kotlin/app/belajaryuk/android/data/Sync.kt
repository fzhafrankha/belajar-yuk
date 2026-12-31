package app.belajaryuk.android.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapRegionDecoder
import android.graphics.Rect
import android.os.Build
import app.belajaryuk.android.BuildConfig
import app.belajaryuk.android.ui.pendingPhotos
import app.belajaryuk.core.CoreConfig
import app.belajaryuk.core.Note
import app.belajaryuk.core.Scan
import app.belajaryuk.core.mergeNote
import app.belajaryuk.core.noteFromScan
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.UUID

/**
 * [OFFLINE]: the server could not be reached or answered wrongly; everything waits for the next sync.
 * [KEPT_LOCAL]: the rest went, but the server refused some notes or pictures (too large); they stay on this phone.
 */
enum class SyncResult { DONE, OFFLINE, SIGNED_OUT, QUOTA_EXCEEDED, KEPT_LOCAL }

/** The folder of [NoteStore]; the canvas reads the same one. */
fun noteStoreOf(context: Context) = NoteStore(File(context.filesDir, "notes"))

/**
 * Sends waiting photos for analysis and turns each result into a note, then uploads pictures, swaps changed notes with
 * `/sync` and downloads missing pictures. Without an account or a server it does nothing; without internet it fails
 * quietly and the next run picks everything up. The notes list starts one on open: `LaunchedEffect(Unit) { Sync(context).run() }`.
 */
class Sync(
    private val api: ApiClient?,
    private val auth: AuthStore,
    private val notes: NoteStore,
    private val photos: PendingPhotos,
    private val crop: (photo: File, box: List<Float>) -> ByteArray?,
    private val pollMs: Long = CoreConfig.ANALYSIS_POLL_MS,
    private val waitMs: Long = CoreConfig.ANALYSIS_WAIT_MS,
) {
    constructor(context: Context) : this(context.applicationContext, AuthStore(context))

    private constructor(app: Context, auth: AuthStore) : this(
        BuildConfig.SERVER_URL.takeIf { it.isNotBlank() }?.let { ApiClient(it, auth) },
        auth,
        noteStoreOf(app),
        pendingPhotos(app),
        ::cropJpeg,
    )

    suspend fun run(): SyncResult = LOCK.withLock {
        withContext(Dispatchers.IO) {
            val api = api ?: return@withContext SyncResult.SIGNED_OUT
            val user = auth.userId ?: return@withContext SyncResult.SIGNED_OUT
            refused = false
            try {
                // Notes made without an account, or before it was known, belong to whoever is signed in.
                notes.adopt(user)
                val quotaHit = analysePhotos(api, user)
                uploadImages(api, user)
                swapNotes(api, user)
                downloadImages(api, user)
                when {
                    refused -> SyncResult.KEPT_LOCAL
                    quotaHit -> SyncResult.QUOTA_EXCEEDED
                    else -> SyncResult.DONE
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: SignedOutException) {
                SyncResult.SIGNED_OUT
            } catch (_: Exception) {
                // IOException, and whatever an odd reply still manages to break: a sync must never crash the app.
                SyncResult.OFFLINE
            }
        }
    }

    /**
     * Photos whose analysis failed [CoreConfig.ANALYSIS_MAX_TRIES] times; no sync sends them again on its own.
     * Retry and delete take no [LOCK], which a run can hold for minutes: a run skips these photos and never writes their job.
     * Narrow race, harmless: a run reaching a photo between its job and its file being deleted sends it once more, or ends OFFLINE.
     */
    fun failedPhotos(): List<File> = mine().filter { readJob(jobFile(it)).tries >= CoreConfig.ANALYSIS_MAX_TRIES }

    /** Lets the next sync send the failed photos again, with all their tries; the owner stays. */
    fun retryFailed() = failedPhotos().forEach { writeJob(jobFile(it), Job(null, 0, auth.userId)) }

    /** Photos taken while nobody was signed in: sent only once the person signed in says so ([adoptPhotos]). */
    fun unownedPhotos(): Int = unowned().size

    /** Gives the photos taken signed out to the signed-in account; the next sync sends them. */
    suspend fun adoptPhotos() = LOCK.withLock {
        withContext(Dispatchers.IO) {
            val user = auth.userId ?: return@withContext
            for (photo in unowned()) writeJob(jobFile(photo), readJob(jobFile(photo)).copy(owner = user))
        }
    }

    fun deleteUnownedPhotos() = unowned().forEach {
        jobFile(it).delete()
        photos.delete(it)
    }

    private fun mine(): List<File> = auth.userId?.let { user -> photos.list().filter { readJob(jobFile(it)).owner == user } }.orEmpty()

    private fun unowned(): List<File> = photos.list().filter { readJob(jobFile(it)).owner == null }

    fun deleteFailed() = failedPhotos().forEach {
        // The job first: a job left alone would pass its tries on to a new photo given the same name.
        jobFile(it).delete()
        photos.delete(it)
    }

    /** Notes and photos of this account not yet on the server. */
    fun unsynced(): Int = (auth.userId?.let { notes.dirty(it).size } ?: 0) + mine().size

    /** Ends the session and removes this account's notes, pictures and waiting photos (not other accounts' or unowned ones). */
    suspend fun signOut() = LOCK.withLock {
        withContext(Dispatchers.IO) {
            runCatching { api?.logout() } // best effort: offline, the server lets the session expire
            forget()
        }
    }

    /** Deletes the account on the server, then everything of it here. Throws [ApiException] on a wrong password. */
    suspend fun deleteAccount(password: String?) = LOCK.withLock {
        withContext(Dispatchers.IO) {
            (api ?: throw SignedOutException()).deleteAccount(password)
            forget()
        }
    }

    private fun forget() {
        auth.userId?.let(notes::wipe)
        for (photo in mine()) {
            photos.delete(photo)
            jobFile(photo).delete()
        }
        auth.signOut()
    }

    /** Returns true when the daily quota stopped it; the photos left wait for another day. */
    private suspend fun analysePhotos(api: ApiClient, user: String): Boolean {
        for (photo in photos.list()) {
            val jobFile = jobFile(photo)
            val job = readJob(jobFile)
            // Never another account's photo, nor one taken signed out that the person has not given to this account.
            if (job.owner != user || job.tries >= CoreConfig.ANALYSIS_MAX_TRIES) continue
            // The job id is kept before waiting: a photo whose job outlived the app is not sent (and paid for) twice.
            val id = job.id ?: try {
                if (photo.length() > CoreConfig.API_MAX_IMAGE_BYTES) throw ApiException(HttpURLConnection.HTTP_ENTITY_TOO_LARGE, "too_large")
                api.startAnalysis(photo.readBytes()).also { writeJob(jobFile, job.copy(id = it)) }
            } catch (e: ApiException) {
                when {
                    e.error == "quota_exceeded" -> return true
                    e.status == HttpURLConnection.HTTP_UNAVAILABLE -> return false // busy: photos wait, the notes still go
                    e.status == HttpURLConnection.HTTP_ENTITY_TOO_LARGE -> {
                        writeJob(jobFile, job.copy(id = null, tries = CoreConfig.ANALYSIS_MAX_TRIES))
                        continue
                    }
                    else -> throw e
                }
            }
            when (val result = waitFor(api, id)) {
                null -> Unit // still running: the next sync asks again
                is Analysis.Done -> if (result.scan.hasNothingToStudy()) {
                    // No empty note: the photo joins the unreadable ones, for the person to retry or delete.
                    writeJob(jobFile, job.copy(id = null, tries = CoreConfig.ANALYSIS_MAX_TRIES))
                } else {
                    // The note is saved before the photo goes, so a crash in between costs a duplicate, never the note.
                    notes.save(noteFrom(photo, result.scan), user)
                    photos.delete(photo)
                    jobFile.delete()
                }
                else -> writeJob(jobFile, job.copy(id = null, tries = job.tries + 1))
            }
        }
        return false
    }

    private suspend fun waitFor(api: ApiClient, id: String): Analysis? {
        var waited = 0L
        while (true) {
            val status = try {
                api.analysis(id)
            } catch (e: ApiException) {
                // A job the server no longer knows, after a restart or for another account.
                if (e.status == HttpURLConnection.HTTP_NOT_FOUND) Analysis.Failed else throw e
            }
            if (status != Analysis.Waiting) return status
            if (waited >= waitMs) return null
            delay(pollMs)
            waited += pollMs
        }
    }

    private fun Scan.hasNothingToStudy() = topics.none { topic -> topic.items.any { it.text.isNotBlank() || it.box != null || it.graph?.functions?.any(String::isNotBlank) == true } }

    private fun noteFrom(photo: File, scan: Scan): Note =
        noteFromScan(scan, newId(), System.currentTimeMillis(), ::newId) { box ->
            crop(photo, box)?.let { jpeg -> newId().also { writeAtomic(imageFile(it), jpeg) } }
        }

    private fun uploadImages(api: ApiClient, user: String) {
        val sent = auth.sentImages()
        val ids = notes.dirty(user).flatMapTo(LinkedHashSet()) { s -> s.note.blocks.filterNot { it.deleted }.mapNotNull { it.image } } - sent
        for (id in ids) {
            val file = imageFile(id).takeIf { it.isFile } ?: continue
            try {
                api.putImage(id, file.readBytes())
            } catch (_: ApiException) {
                refused = true
                continue // refused (too large, say): the notes still go, and this picture is tried again next time
            }
            auth.markSent(id)
        }
    }

    /** Dirty notes go in batches the server takes; `since` moves on with each reply. Without changes, one call still pulls. */
    private fun swapNotes(api: ApiClient, user: String) {
        val batches = batches(notes.dirty(user).map { it.note }.filter(::fitsServer))
        for (batch in batches.ifEmpty { listOf(emptyList()) }) {
            try {
                send(api, user, batch)
            } catch (e: ApiException) {
                if (!isRefusal(e)) throw e
                // One note spoils the whole batch: alone, each good one still goes, and a refused one stays here, still dirty.
                refused = true
                if (batch.size > 1) for (note in batch) {
                    try {
                        send(api, user, listOf(note))
                    } catch (single: ApiException) {
                        if (!isRefusal(single)) throw single
                    }
                }
            }
        }
    }

    /** The server rolled the whole request back: a bad note (400) or one too large (413), never worth sending again as is. */
    private fun isRefusal(e: ApiException) =
        e.status == HttpURLConnection.HTTP_BAD_REQUEST || e.status == HttpURLConnection.HTTP_ENTITY_TOO_LARGE

    /** Sends [batch], then follows the reply's pages; `seq` is kept after each page is saved. */
    private fun send(api: ApiClient, user: String, batch: List<Note>) {
        val sent = batch.associateBy { it.id }
        var reply = api.sync(auth.seq, batch)
        apply(reply, user, sent)
        while (reply.more) {
            val before = reply.seq
            reply = api.sync(before, emptyList())
            apply(reply, user, sent)
            if (reply.seq <= before) break // a server that does not move on must not keep the app asking forever
        }
    }

    private fun apply(reply: SyncReply, user: String, sent: Map<String, Note>) {
        for (remote in reply.notes) {
            // Read again under the store's lock: the canvas may have saved since the request left, and may save again.
            notes.update(remote.id) { local ->
                if (local?.ownerId != null && local.ownerId != user) return@update null // never let a reply overwrite another account's note
                val merged = local?.let { mergeNote(it.note, remote) } ?: remote
                val editedSince = local != null && local.dirty && local.note != sent[remote.id]
                StoredNote(merged, user, dirty = editedSince || !sameContent(merged, remote))
            }
        }
        auth.setSeq(reply.seq)
    }

    private fun downloadImages(api: ApiClient, user: String) {
        val missing = notes.list(user).flatMapTo(LinkedHashSet()) { s ->
            s.note.blocks.filter { !it.deleted && it.image != null && !imageFile(it.image!!).exists() }.map { it.image!! }
        }
        for (id in missing) {
            val jpeg = try {
                api.getImage(id)
            } catch (_: ApiException) {
                continue // missing, too large or not a JPEG: the block shows no picture
            }
            writeAtomic(imageFile(id), jpeg)
            auth.markSent(id)
        }
    }

    private fun imageFile(id: String) = notes.imageFile(id)

    // Set during a run, which holds LOCK.
    private var refused = false

    companion object {
        /** One sync, sign-out or account deletion at a time in the whole app. */
        private val LOCK = Mutex()
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        /** Records who took [photo]: [AuthStore.captureOwner] at capture, or null when nobody is signed in. */
        fun recordOwner(photo: File, owner: String?) = writeJob(jobFile(photo), Job(null, 0, owner))

        /** Removes a waiting photo and its record. */
        fun forgetPhoto(photo: File) {
            jobFile(photo).delete()
            photo.delete()
        }

        /** Starts a sync that outlives the screen asking for it, as after "Use photo". */
        fun start(context: Context) {
            val app = context.applicationContext
            scope.launch { Sync(app).run() }
        }
    }
}

private fun newId() = UUID.randomUUID().toString()

private const val JOB_SUFFIX = ".job" // beside a waiting photo: its owner, analysis job and failed tries

/** [owner] null: taken signed out (or before owners were recorded). */
private data class Job(val id: String?, val tries: Int, val owner: String?)

private fun jobFile(photo: File) = File(photo.path + JOB_SUFFIX)

private fun readJob(file: File): Job = runCatching {
    val o = JSONObject(file.readText())
    Job(
        if (o.isNull("id")) null else typed<String>(o, "id"),
        typed<Number>(o, "tries").toInt(),
        if (o.isNull("owner")) null else typed<String>(o, "owner"),
    )
}.getOrDefault(Job(null, 0, null))

private fun writeJob(file: File, job: Job) = writeAtomic(
    file,
    JSONObject().put("id", job.id ?: JSONObject.NULL).put("tries", job.tries).put("owner", job.owner ?: JSONObject.NULL)
        .toString().toByteArray(),
)

/** Within the server's limits; a note past them is kept on the phone and never sent. */
internal fun fitsServer(note: Note): Boolean =
    note.title.length <= CoreConfig.NOTE_MAX_TITLE_CHARS && note.updatedAt >= 0 && note.blocks.size <= CoreConfig.NOTE_MAX_BLOCKS &&
        note.blocks.all { it.text.length <= CoreConfig.NOTE_MAX_TEXT_CHARS && it.points.size <= CoreConfig.NOTE_MAX_POINTS && it.updatedAt >= 0 } &&
        encodedSize(note) <= CoreConfig.SYNC_MAX_BODY_BYTES

private fun encodedSize(note: Note) = NoteJson.encode(note).toString().toByteArray().size

/** Up to [CoreConfig.SYNC_MAX_NOTES] notes and [CoreConfig.SYNC_MAX_BODY_BYTES] per batch. */
internal fun batches(notes: List<Note>): List<List<Note>> {
    val out = mutableListOf<MutableList<Note>>()
    var bytes = 0
    for (note in notes) {
        val size = encodedSize(note) + 1 // and its comma
        val last = out.lastOrNull()
        if (last == null || last.size >= CoreConfig.SYNC_MAX_NOTES || bytes + size > CoreConfig.SYNC_MAX_BODY_BYTES) {
            out += mutableListOf(note)
            bytes = size
        } else {
            last += note
            bytes += size
        }
    }
    return out
}

private fun sameContent(a: Note, b: Note) =
    a.id == b.id && a.title == b.title && a.deleted == b.deleted && a.updatedAt == b.updatedAt && a.blocks.toSet() == b.blocks.toSet()

/** Written aside and renamed, so a cut-off write never leaves half a file under the real name. */
private fun writeAtomic(file: File, bytes: ByteArray) {
    file.parentFile?.mkdirs()
    val part = File.createTempFile(file.name, UNFINISHED_SUFFIX, file.parentFile)
    try {
        FileOutputStream(part).use {
            it.write(bytes)
            it.fd.sync()
        }
        Files.move(part.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
    } finally {
        part.delete()
    }
}

/** The part of [photo] in [box] (0..1 of its size) as a JPEG, or null if it cannot be read. */
private fun cropJpeg(photo: File, box: List<Float>): ByteArray? = runCatching {
    val decoder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        BitmapRegionDecoder.newInstance(photo.path)
    } else {
        @Suppress("DEPRECATION")
        BitmapRegionDecoder.newInstance(photo.path, false)
    } ?: return null
    try {
        val (x, y, w, h) = box
        val rect = Rect(
            (x * decoder.width).toInt(),
            (y * decoder.height).toInt(),
            ((x + w) * decoder.width).toInt().coerceAtMost(decoder.width),
            ((y + h) * decoder.height).toInt().coerceAtMost(decoder.height),
        )
        if (rect.isEmpty) return null
        val bitmap = decoder.decodeRegion(rect, null) ?: return null
        try {
            ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.JPEG, CoreConfig.PHOTO_JPEG_QUALITY, it) }.toByteArray()
        } finally {
            bitmap.recycle()
        }
    } finally {
        decoder.recycle()
    }
}.getOrNull()
