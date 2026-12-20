package app.belajaryuk.android.data

import app.belajaryuk.core.Block
import app.belajaryuk.core.BlockKind
import app.belajaryuk.core.Note
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NoteStoreTest {
    private val dir: File = createTempDirectory("notes").toFile()
    private val store = NoteStore(dir)

    private fun note(id: String, image: String? = null, at: Long = 1, deleted: Boolean = false) = Note(
        id,
        "t-$id",
        at,
        listOfNotNull(image?.let { Block("b", BlockKind.IMAGE, 0f, 0f, 1f, 1f, image = it, updatedAt = at) }),
        deleted,
    )

    private fun List<StoredNote>.ids() = map { it.note.id }

    private fun image(name: String) = File(store.imageDir, name).also { store.imageDir.mkdirs(); it.writeText("x") }

    @Test fun savedNoteIsReadByANewInstance() {
        store.save(note("a"), "u1", dirty = false)
        store.save(note("a", at = 2), "u1")
        assertEquals(StoredNote(note("a", at = 2), "u1", true), NoteStore(dir).get("a"))
        assertEquals(listOf("a.json"), dir.list()!!.toList())
        assertNull(store.get("missing"))
    }

    @Test fun listShowsOwnAndUnownedNewestFirstWithoutDeleted() {
        store.save(note("mine", at = 2), "u1")
        store.save(note("free", image = "i", at = 3), null)
        store.save(note("other"), "u2")
        store.save(note("gone", deleted = true), "u1")
        assertEquals(listOf("free", "mine"), store.list("u1").ids())
        assertEquals(listOf("free"), store.list(null).ids())
    }

    @Test fun dirtyHoldsOnlyTheOwnersUnsentNotesIncludingDeleted() {
        store.save(note("sent"), "u1", dirty = false)
        store.save(note("gone", deleted = true), "u1")
        store.save(note("free"), null)
        store.save(note("other"), "u2")
        assertEquals(listOf("gone"), store.dirty("u1").ids())
    }

    @Test fun adoptGivesUnownedNotesToTheOwnerAsUnsent() {
        store.save(note("free"), null, dirty = false)
        store.save(note("other"), "u2")
        store.adopt("u1")
        assertEquals(listOf("free"), store.dirty("u1").ids())
        assertEquals("u2", store.get("other")?.ownerId)
        assertTrue(store.list(null).isEmpty())
    }

    @Test fun wipeRemovesTheOwnersNotesAndImagesOnly() {
        store.save(note("mine", image = "only"), "u1")
        store.save(note("gone", image = "shared", deleted = true), "u1")
        store.save(note("free", image = "shared"), null)
        val only = image("only.jpg")
        val shared = image("shared.jpg")
        val unfinished = File(dir, "mine.json123.part").apply { writeText("x") }
        store.wipe("u1")
        assertNull(store.get("mine"))
        assertNull(store.get("gone"))
        assertFalse(only.exists())
        assertFalse(unfinished.exists())
        assertTrue(shared.exists())
        assertEquals(listOf("free"), store.list("u1").ids())
    }

    @Test fun corruptAndForeignFilesAreSkipped() {
        store.save(note("good"), null)
        File(dir, "broken.json").writeText("{not json")
        File(dir, "empty.json").writeText("")
        File(dir, "half.json123.part").writeText("{}")
        File(dir, "folder.json").mkdirs()
        File(dir, "good.json").copyTo(File(dir, "renamed.json"))
        assertEquals(listOf("good"), store.list(null).ids())
        store.adopt("u1")
        store.wipe("u1")
        assertTrue(File(dir, "broken.json").exists())
    }

    @Test fun badIdsNeverReachTheFileSystem() {
        val inner = NoteStore(File(dir, "inner"))
        assertFailsWith<IllegalArgumentException> { inner.save(note("../evil"), null) }
        assertFailsWith<IllegalArgumentException> { inner.save(note("ok", image = "../evil"), null) }
        NoteStore(dir).save(note("outside"), null)
        assertNull(inner.get("../outside"))
        assertEquals(listOf("outside.json"), dir.list()!!.toList())
    }

    // Two stores on one folder, as the canvas and the sync have: no read-merge-write may lose another's write.
    @Test fun updatesFromTwoStoresNeverLoseAWrite() {
        val other = NoteStore(dir)
        store.save(Note("n", "", 1, emptyList()), null)
        val perThread = 50
        val threads = listOf(store, other).mapIndexed { t, s ->
            Thread {
                repeat(perThread) { i ->
                    s.update("n") { cur ->
                        val n = cur!!.note
                        cur.copy(note = n.copy(blocks = n.blocks + Block("b$t-$i", BlockKind.TEXT, 0f, 0f, 1f, 1f, updatedAt = 1)))
                    }
                }
            }.apply { start() }
        }
        threads.forEach { it.join() }
        assertEquals(2 * perThread, store.get("n")!!.note.blocks.size)
    }

    @Test fun updateWritesNothingWhenToldNot() {
        assertNull(store.update("n") { null })
        assertNull(store.get("n"))
    }
}
