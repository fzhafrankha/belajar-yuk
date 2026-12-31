package app.belajaryuk.android.data

import app.belajaryuk.core.Block
import app.belajaryuk.core.BlockKind
import app.belajaryuk.core.Note
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SyncTest {
    @get:Rule val folder = TemporaryFolder()
    private val server = FakeServer()
    private val auth by lazy { AuthStore(File(folder.root, "auth.json")).also { it.signIn(Account("u1", "a1", "r1", "a@b.c", false)) } }
    private val notes by lazy { NoteStore(File(folder.root, "notes")) }
    private val photos by lazy { PendingPhotos(File(folder.root, "photos")) }
    private val jpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 1)
    private val sync by lazy { Sync(ApiClient(server.url, auth), auth, notes, photos, crop = { _, _ -> jpeg }, pollMs = 1, waitMs = 50) }

    @After fun stop() = server.close()

    private fun block(id: String, at: Long, image: String? = null) =
        Block(id, if (image == null) BlockKind.TEXT else BlockKind.IMAGE, 0f, 0f, 10f, 10f, "t$id", image, updatedAt = at)

    private fun note(vararg blocks: Block) = Note("n1", "Title", 1, blocks.toList())

    private fun reply(seq: Long, vararg notes: Note) =
        JSONObject().put("seq", seq).put("notes", org.json.JSONArray(notes.map(NoteJson::encode))).toString()

    private fun photo(owner: String? = "u1", at: Long = 1): File =
        photos.newFile(at).also { it.writeBytes(jpeg); Sync.recordOwner(it, owner) }

    private fun noSync() = server.json("POST /sync") { reply(0) }

    @Test fun syncSendsDirtyNotesMergesTheReplyAndClearsDirty() {
        notes.save(note(block("a", 5)), "u1")
        val fromServer = note(block("a", 5), block("b", 7))
        server.json("POST /sync") { reply(42, fromServer) }

        assertEquals(SyncResult.DONE, runBlocking { sync.run() })

        val sent = JSONObject(server.seen.single { it.path == "/sync" }.text)
        assertEquals(0, sent.getLong("since"))
        assertEquals("n1", sent.getJSONArray("notes").getJSONObject(0).getString("id"))
        val stored = notes.get("n1")!!
        assertEquals(setOf("a", "b"), stored.note.blocks.map { it.id }.toSet())
        assertFalse(stored.dirty)
        assertEquals(42, auth.seq)
    }

    @Test fun aRefusedBatchGoesNoteByNoteAndTheBadNoteStaysHere() {
        notes.save(note(block("a", 1)), "u1")
        notes.save(Note("n2", "spoilt", 1, emptyList()), "u1")
        server.routes["POST /sync"] = { seen ->
            val sent = JSONObject(seen.text).getJSONArray("notes")
            val list = (0 until sent.length()).map { NoteJson.decode(sent.getJSONObject(it))!! }
            if (list.any { it.title == "spoilt" }) 400 to """{"error":"invalid_note"}""".toByteArray()
            else 200 to reply(list.size.toLong(), *list.toTypedArray()).toByteArray()
        }

        assertEquals(SyncResult.KEPT_LOCAL, runBlocking { sync.run() })

        assertFalse(notes.get("n1")!!.dirty)
        assertTrue(notes.get("n2")!!.dirty)
        assertEquals(3, server.count("POST /sync"))
    }

    @Test fun aTooLargeNoteStaysDirtyWithoutLooping() {
        notes.save(note(block("a", 1)), "u1")
        server.json("POST /sync", 413) { """{"error":"too_large"}""" }

        assertEquals(SyncResult.KEPT_LOCAL, runBlocking { sync.run() })

        assertTrue(notes.get("n1")!!.dirty)
        assertEquals(1, server.count("POST /sync"))
    }

    @Test fun aRefusedPictureDoesNotStopTheNotes() {
        File(notes.imageDir, "i1.jpg").also { notes.imageDir.mkdirs() }.writeBytes(jpeg)
        notes.save(note(block("a", 1, image = "i1")), "u1")
        server.json("PUT /images/i1", 413) { """{"error":"too_large"}""" }
        server.json("POST /sync") { reply(1, note(block("a", 1, image = "i1"))) }

        assertEquals(SyncResult.KEPT_LOCAL, runBlocking { sync.run() })

        assertFalse(notes.get("n1")!!.dirty)
        assertTrue("i1" !in auth.sentImages())
    }

    @Test fun aBusyServerKeepsThePhotoAndStillSyncsNotes() {
        val photo = photo()
        notes.save(note(block("a", 1)), "u1")
        server.json("POST /analyses", 503) { """{"error":"busy"}""" }
        server.json("POST /sync") { reply(1, note(block("a", 1))) }

        assertEquals(SyncResult.DONE, runBlocking { sync.run() })

        assertTrue(photo.exists())
        assertTrue(JSONObject(File(photo.path + ".job").readText()).isNull("id")) // no job started, owner kept
        assertFalse(notes.get("n1")!!.dirty)
    }

    @Test fun batchesKeepToTheServerLimitsAndOversizedNotesStayHere() {
        val many = (1..app.belajaryuk.core.CoreConfig.SYNC_MAX_NOTES + 1).map { Note("n$it", "", 1, emptyList()) }
        assertEquals(listOf(app.belajaryuk.core.CoreConfig.SYNC_MAX_NOTES, 1), batches(many).map { it.size })
        assertFalse(fitsServer(Note("n1", "x".repeat(app.belajaryuk.core.CoreConfig.NOTE_MAX_TITLE_CHARS + 1), 1, emptyList())))
        assertFalse(fitsServer(note(block("a", 1).copy(text = "x".repeat(app.belajaryuk.core.CoreConfig.NOTE_MAX_TEXT_CHARS + 1)))))
        assertTrue(fitsServer(note(block("a", 1))))
    }

    @Test fun aNewerLocalBlockWinsAndStaysDirty() {
        notes.save(note(block("a", 9)), "u1")
        server.json("POST /sync") { reply(1, note(block("a", 3))) }

        runBlocking { sync.run() }

        val stored = notes.get("n1")!!
        assertEquals(9, stored.note.blocks.single().updatedAt)
        assertTrue(stored.dirty)
    }

    @Test fun aReplyNeverOverwritesAnotherAccountsNote() {
        notes.save(note(block("a", 1)), "u2", dirty = false)
        server.json("POST /sync") { reply(1, note(block("x", 9))) }

        runBlocking { sync.run() }

        assertEquals(listOf("a"), notes.get("n1")!!.note.blocks.map { it.id })
        assertEquals("u2", notes.get("n1")!!.ownerId)
    }

    @Test fun unownedNotesAreAdoptedAndSent() {
        notes.save(note(block("a", 1)), null)
        noSync()

        runBlocking { sync.run() }

        assertTrue("\"n1\"" in server.seen.single { it.path == "/sync" }.text)
    }

    @Test fun picturesGoUpBeforeTheSyncAndMissingOnesComeDown() {
        File(notes.imageDir, "i1.jpg").also { notes.imageDir.mkdirs() }.writeBytes(jpeg)
        notes.save(note(block("a", 1, image = "i1")), "u1")
        server.routes["PUT /images/i1"] = { 204 to ByteArray(0) }
        server.json("POST /sync") { reply(1, note(block("a", 1, image = "i1"), block("b", 1, image = "i2"))) }
        server.routes["GET /images/i2"] = { 200 to jpeg }

        assertEquals(SyncResult.DONE, runBlocking { sync.run() })

        assertTrue(server.seen.indexOfFirst { it.path == "/images/i1" } < server.seen.indexOfFirst { it.path == "/sync" })
        assertTrue(File(notes.imageDir, "i2.jpg").readBytes().contentEquals(jpeg))
        assertEquals(setOf("i1", "i2"), auth.sentImages())

        // Sent once: a later edit of the note does not send the picture again.
        notes.save(notes.get("n1")!!.note.copy(title = "New", updatedAt = 5), "u1")
        runBlocking { sync.run() }
        assertEquals(1, server.count("PUT /images/i1"))
    }

    @Test fun aFinishedAnalysisBecomesANoteWithItsPicturesAndThePhotoGoes() {
        val photo = photo()
        server.json("POST /analyses", 202) { """{"jobId":"j1"}""" }
        server.json("GET /analyses/j1") {
            """{"status":"done","scan":{"title":"Bab 1","topics":[{"name":"Sel","items":[{"text":"Inti","box":null},{"text":"","box":[0.1,0.1,0.5,0.5]}]}]}}"""
        }
        server.json("POST /sync") { reply(1) }

        runBlocking { sync.run() }

        assertFalse(photo.exists())
        assertFalse(File(photo.path + ".job").exists())
        val made = notes.list("u1").single()
        assertEquals("Bab 1", made.note.title)
        assertEquals("u1", made.ownerId)
        val image = made.note.blocks.single { it.kind == BlockKind.IMAGE }.image!!
        assertTrue(File(notes.imageDir, "$image.jpg").exists())
        assertTrue(server.seen.any { it.method == "PUT" && it.path == "/images/$image" })
        assertTrue(made.note.id in JSONObject(server.seen.single { it.path == "/sync" }.text).getJSONArray("notes").toString())
    }

    @Test fun aScanHoldingOnlyAGraphMakesANote() {
        val photo = photo()
        server.json("POST /analyses", 202) { """{"jobId":"j1"}""" }
        server.json("GET /analyses/j1") {
            """{"status":"done","scan":{"title":"","topics":[{"name":"","items":[{"text":"","box":null,"graph":{"functions":["x^2-4"]}}]}]}}"""
        }
        server.json("POST /sync") { reply(1) }

        runBlocking { sync.run() }

        assertFalse(photo.exists())
        assertEquals(1, notes.list("u1").single().note.blocks.count { it.kind == BlockKind.GRAPH })
    }

    @Test fun aFailedAnalysisKeepsThePhotoAndStopsAfterTheLastTry() {
        val photo = photo()
        server.json("POST /analyses", 202) { """{"jobId":"j1"}""" }
        server.json("GET /analyses/j1") { """{"status":"failed","error":"model"}""" }
        noSync()

        repeat(app.belajaryuk.core.CoreConfig.ANALYSIS_MAX_TRIES + 1) { assertEquals(SyncResult.DONE, runBlocking { sync.run() }) }

        assertTrue(photo.exists())
        assertTrue(notes.list("u1").isEmpty())
        assertEquals(app.belajaryuk.core.CoreConfig.ANALYSIS_MAX_TRIES, server.count("POST /analyses"))
    }

    @Test fun aPhotoThatFailedEveryTryCanBeSentAgainOrDeleted() {
        val failed = photo()
        server.json("POST /analyses", 202) { """{"jobId":"j1"}""" }
        server.json("GET /analyses/j1") { """{"status":"failed","error":"model"}""" }
        noSync()
        repeat(app.belajaryuk.core.CoreConfig.ANALYSIS_MAX_TRIES) { runBlocking { sync.run() } }
        val waiting = photo(at = 2) // not tried yet: neither failed nor touched

        assertEquals(listOf(failed), sync.failedPhotos())
        sync.retryFailed()
        assertEquals(emptyList(), sync.failedPhotos())
        runBlocking { sync.run() } // both are sent once more
        assertEquals(app.belajaryuk.core.CoreConfig.ANALYSIS_MAX_TRIES + 2, server.count("POST /analyses"))

        repeat(app.belajaryuk.core.CoreConfig.ANALYSIS_MAX_TRIES) { runBlocking { sync.run() } }
        assertEquals(setOf(failed, waiting), sync.failedPhotos().toSet())
        sync.deleteFailed()
        assertEquals(emptyList(), photos.list())
        assertEquals(emptyList(), File(folder.root, "photos").list()!!.toList()) // no job file left behind
    }

    @Test fun onlyTheSignedInAccountsPhotosAreSent() {
        val other = photo(owner = "u2")
        val unowned = photo(owner = null, at = 2)
        val legacy = photos.newFile(3).also { it.writeBytes(jpeg) } // no owner recorded at all
        noSync()

        assertEquals(SyncResult.DONE, runBlocking { sync.run() })

        assertEquals(0, server.count("POST /analyses"))
        assertTrue(other.exists() && unowned.exists() && legacy.exists())
        assertEquals(2, sync.unownedPhotos())
        assertEquals(0, sync.unsynced())
    }

    @Test fun photosTakenSignedOutGoOnlyOnceAdopted() {
        val unowned = photo(owner = null)
        server.json("POST /analyses", 202) { """{"jobId":"j1"}""" }
        server.json("GET /analyses/j1") { """{"status":"running"}""" }
        noSync()

        runBlocking { sync.adoptPhotos() }
        assertEquals(0, sync.unownedPhotos())
        runBlocking { sync.run() }

        assertEquals(1, server.count("POST /analyses"))
        assertTrue(unowned.exists())
    }

    @Test fun unownedPhotosCanBeDeleted() {
        photo(owner = null)
        val mine = photo(at = 2)
        sync.deleteUnownedPhotos()
        assertEquals(listOf(mine), photos.list())
    }

    @Test fun signingOutLeavesOtherAccountsAndUnownedPhotos() {
        val mine = photo()
        val other = photo(owner = "u2", at = 2)
        val unowned = photo(owner = null, at = 3)
        server.routes["POST /auth/logout"] = { 204 to ByteArray(0) }

        runBlocking { sync.signOut() }

        assertFalse(mine.exists())
        assertTrue(other.exists() && unowned.exists())
    }

    @Test fun aPhotoWithNothingToStudyMakesNoNoteAndWaitsForThePerson() {
        val photo = photo()
        server.json("POST /analyses", 202) { """{"jobId":"j1"}""" }
        server.json("GET /analyses/j1") {
            """{"status":"done","scan":{"title":"Room","topics":[{"name":"Room","items":[{"text":" ","box":null}]}]}}"""
        }
        noSync()

        repeat(2) { runBlocking { sync.run() } }

        assertTrue(notes.list("u1").isEmpty())
        assertEquals(listOf(photo), sync.failedPhotos())
        assertEquals(1, server.count("POST /analyses"))
    }

    @Test fun aRetriedPhotoKeepsItsOwner() {
        val failed = photo()
        server.json("POST /analyses", 202) { """{"jobId":"j1"}""" }
        server.json("GET /analyses/j1") { """{"status":"failed","error":"analysis_failed"}""" }
        noSync()
        repeat(app.belajaryuk.core.CoreConfig.ANALYSIS_MAX_TRIES) { runBlocking { sync.run() } }

        sync.retryFailed()

        assertEquals(0, sync.unownedPhotos())
        assertTrue(failed.exists())
    }

    @Test fun aPagedReplyIsFollowedToTheEnd() {
        server.routes["POST /sync"] = { seen ->
            val since = JSONObject(seen.text).getLong("since")
            val body = if (since == 0L) {
                JSONObject(reply(5, note(block("a", 1)))).put("more", true)
            } else {
                JSONObject(reply(9, Note("n2", "Two", 1, emptyList())))
            }
            200 to body.toString().toByteArray()
        }

        assertEquals(SyncResult.DONE, runBlocking { sync.run() })

        assertEquals(2, server.count("POST /sync"))
        assertTrue(notes.get("n1") != null && notes.get("n2") != null)
        assertEquals(9, auth.seq)
        assertEquals(0, JSONObject(server.seen.last { it.path == "/sync" }.text).getJSONArray("notes").length())
    }

    @Test fun aPageThatDoesNotMoveOnEndsTheLoop() {
        server.json("POST /sync") { JSONObject(reply(5)).put("more", true).toString() }

        runBlocking { sync.run() }

        assertTrue(server.count("POST /sync") <= 2)
        assertEquals(5, auth.seq)
    }

    @Test fun aJobStillRunningIsAskedAgainNotSentAgain() {
        val photo = photo()
        server.json("POST /analyses", 202) { """{"jobId":"j1"}""" }
        server.json("GET /analyses/j1") { """{"status":"running"}""" }
        noSync()

        runBlocking { sync.run() }
        runBlocking { sync.run() }

        assertTrue(photo.exists())
        assertEquals(1, server.count("POST /analyses"))
    }

    @Test fun theQuotaStopsPhotosButNotNotes() {
        val photo = photo()
        notes.save(note(block("a", 1)), "u1")
        server.json("POST /analyses", 429) { """{"error":"quota_exceeded"}""" }
        server.json("POST /sync") { reply(1, note(block("a", 1))) }

        assertEquals(SyncResult.QUOTA_EXCEEDED, runBlocking { sync.run() })

        assertTrue(photo.exists())
        assertFalse(notes.get("n1")!!.dirty)
    }

    @Test fun withoutTheServerEverythingWaits() {
        val photo = photo()
        notes.save(note(block("a", 1)), "u1")
        server.close()

        assertEquals(SyncResult.OFFLINE, runBlocking { sync.run() })

        assertTrue(photo.exists())
        assertTrue(notes.get("n1")!!.dirty)
        assertEquals("u1", auth.userId)
    }

    @Test fun withoutAnAccountNothingIsSent() {
        auth.signOut()
        photo()
        assertEquals(SyncResult.SIGNED_OUT, runBlocking { sync.run() })
        assertTrue(server.seen.isEmpty())
    }

    @Test fun signingOutRemovesThisAccountsNotesAndPhotos() {
        val photo = photo()
        notes.save(note(block("a", 1)), "u1")
        notes.save(Note("n2", "Other", 1, emptyList()), "u2")
        server.routes["POST /auth/logout"] = { 204 to ByteArray(0) }

        assertEquals(2, sync.unsynced())
        runBlocking { sync.signOut() }

        assertNull(notes.get("n1"))
        assertEquals("u2", notes.get("n2")?.ownerId)
        assertFalse(photo.exists())
        assertNull(auth.account)
        assertTrue("r1" in server.seen.single { it.path == "/auth/logout" }.text)
    }
}
