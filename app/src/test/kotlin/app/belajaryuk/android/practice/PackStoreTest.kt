package app.belajaryuk.android.practice

import app.belajaryuk.core.Bilingual
import app.belajaryuk.core.CoreConfig
import app.belajaryuk.core.PracticeChapter
import app.belajaryuk.core.Track
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private fun sha(bytes: ByteArray) = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

private fun chapterFor(bytes: ByteArray, id: String = "math-ch1") = PracticeChapter(
    id = id, track = Track.MERDEKA, subject = "math", grade = 7, title = Bilingual("Bab", "Chapter"),
    url = "https://github.com/fzhafrankha/belajar-yuk/releases/download/latihan-v1/$id.json",
    bytes = bytes.size, sha256 = sha(bytes),
)

class PackStoreTest {
    private lateinit var dir: File

    @BeforeTest fun setUp() { dir = createTempDirectory("packs").toFile() }
    @AfterTest fun tearDown() { dir.deleteRecursively() }

    private fun names() = dir.list().orEmpty().sorted()

    @Test
    fun writeThenReadRoundTrips() {
        val data = """{"chapter":"x"}""".toByteArray()
        val c = chapterFor(data)
        val store = PackStore(dir)
        assertTrue(store.writePack(c, data))
        assertContentEquals(data, store.readPack(c))
        assertEquals(listOf("math-ch1.${c.sha256.take(8)}.json"), names())
    }

    @Test
    fun missingFileReadsNull() {
        assertNull(PackStore(dir).readPack(chapterFor(byteArrayOf(1, 2, 3))))
    }

    @Test
    fun oneChangedByteReadsNull() {
        val data = ByteArray(500) { it.toByte() }
        val c = chapterFor(data)
        val store = PackStore(dir)
        store.writePack(c, data)
        File(dir, names().single()).writeBytes(data.copyOf().also { it[100] = (it[100] + 1).toByte() })
        assertNull(store.readPack(c))
    }

    @Test
    fun differentSizeReadsNull() {
        val data = ByteArray(500) { it.toByte() }
        val c = chapterFor(data)
        val store = PackStore(dir)
        store.writePack(c, data)
        assertNull(store.readPack(c.copy(bytes = c.bytes - 1)))
        assertNull(store.readPack(c.copy(bytes = c.bytes + 1)))
        File(dir, names().single()).appendBytes(byteArrayOf(0))
        assertNull(store.readPack(c))
    }

    @Test
    fun failedWriteLeavesNoFinalFileAndNoTemp() {
        val data = ByteArray(300) { 5 }
        val c = chapterFor(data)
        val store = PackStore(dir) { file, bytes ->
            file.writeBytes(bytes.copyOf(bytes.size / 2))
            throw IOException("disk full")
        }
        assertFailsWith<IOException> { store.writePack(c, data) }
        assertEquals(emptyList(), names())
        assertNull(PackStore(dir).readPack(c))
    }

    @Test
    fun failedRenameLeavesNoTemp() {
        val data = ByteArray(300) { 5 }
        val c = chapterFor(data)
        // A non-empty directory in the place of the final file makes the rename fail.
        val blocker = File(dir, "math-ch1.${c.sha256.take(8)}.json")
        blocker.mkdir()
        File(blocker, "x").writeText("x")
        assertFailsWith<IOException> { PackStore(dir).writePack(c, data) }
        assertEquals(listOf(blocker.name), names())
    }

    @Test
    fun failedWriteKeepsTheOldVersion() {
        val old = ByteArray(100) { 1 }
        val oldC = chapterFor(old)
        PackStore(dir).writePack(oldC, old)
        val fresh = ByteArray(100) { 2 }
        val failing = PackStore(dir) { _, _ -> throw IOException("boom") }
        assertFailsWith<IOException> { failing.writePack(chapterFor(fresh), fresh) }
        assertContentEquals(old, PackStore(dir).readPack(oldC))
    }

    @Test
    fun newVersionRemovesTheOldOneOfTheSameChapterOnly() {
        val store = PackStore(dir)
        val old = ByteArray(100) { 1 }
        val other = ByteArray(100) { 9 }
        val otherC = chapterFor(other, id = "math-ch1-extra")
        store.writePack(chapterFor(old), old)
        store.writePack(otherC, other)
        val fresh = ByteArray(120) { 2 }
        val freshC = chapterFor(fresh)
        store.writePack(freshC, fresh)
        assertEquals(
            listOf("math-ch1.${freshC.sha256.take(8)}.json", "math-ch1-extra.${otherC.sha256.take(8)}.json").sorted(),
            names(),
        )
        assertContentEquals(fresh, store.readPack(freshC))
    }

    @Test
    fun badIdsNeverTouchTheDisk() {
        val data = ByteArray(50) { 3 }
        val store = PackStore(dir)
        for (id in listOf("../evil", "a/b", "ab", "UPPER", "a.b-c", "x".repeat(61), "", "..", "a\u0000b", "a b-c", "id-é")) {
            val c = chapterFor(data, id)
            assertFalse(store.writePack(c, data), id)
            assertNull(store.readPack(c), id)
        }
        assertEquals(emptyList(), names())
    }

    @Test
    fun badShaIsRefused() {
        val data = ByteArray(50) { 3 }
        val store = PackStore(dir)
        for (s in listOf("", "../../../../xx", sha(data).uppercase(), "g".repeat(64), sha(data).take(63))) {
            val c = chapterFor(data).copy(sha256 = s)
            assertFalse(store.writePack(c, data), s)
            assertNull(store.readPack(c), s)
        }
        assertEquals(emptyList(), names())
    }

    @Test
    fun bytesNotMatchingTheChapterAreNotStored() {
        val data = ByteArray(50) { 3 }
        val c = chapterFor(data)
        val store = PackStore(dir)
        assertFalse(store.writePack(c, data.copyOf().also { it[0] = 9 }))
        assertFalse(store.writePack(c, data + 1))
        assertEquals(emptyList(), names())
    }

    @Test
    fun indexRoundTripsAndMissingIsNull() {
        val store = PackStore(dir)
        assertNull(store.readIndex())
        store.writeIndex("""{"chapters":[]}""".toByteArray())
        assertContentEquals("""{"chapters":[]}""".toByteArray(), store.readIndex())
        store.writeIndex("new".toByteArray())
        assertContentEquals("new".toByteArray(), store.readIndex())
        assertEquals(listOf("index.json"), names())
    }

    @Test
    fun clearTempRemovesOnlyTempFiles() {
        val data = ByteArray(50) { 3 }
        val c = chapterFor(data)
        val store = PackStore(dir)
        store.writePack(c, data)
        store.writeIndex("i".toByteArray())
        File(dir, "pack123.tmp").writeText("half")
        store.clearTemp()
        assertEquals(listOf("index.json", "math-ch1.${c.sha256.take(8)}.json"), names())
    }

    @Test
    fun aChapterSizeOutsideTheLimitIsNotStored() {
        val store = PackStore(dir)
        val empty = ByteArray(0)
        assertFalse(store.writePack(chapterFor(empty), empty))
        val huge = ByteArray(CoreConfig.PRACTICE_PACK_MAX_BYTES + 1)
        assertFalse(store.writePack(chapterFor(huge), huge))
        assertEquals(emptyList(), names())
    }
}
