package app.belajaryuk.android.practice

import app.belajaryuk.core.Bilingual
import app.belajaryuk.core.CoreConfig
import app.belajaryuk.core.PracticeChapter
import app.belajaryuk.core.Track
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val INDEX_URL = CoreConfig.PRACTICE_INDEX_URL
private const val URL_A = CoreConfig.PRACTICE_URL_PREFIX + "latihan-v1/bab-a.json"
private const val URL_B = CoreConfig.PRACTICE_URL_PREFIX + "latihan-v1/bab-b.json"

private fun sha(bytes: ByteArray) = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

private fun question(id: String) = JSONObject()
    .put("id", id).put("kind", "mcq").put("text", "1 + 1 = ?")
    .put("options", JSONArray(listOf("1", "2", "3"))).put("key", 1)
    .put("explanation", "Dua.").put("ditinjau_guru", false)

private fun packBytes(chapter: String = "bab-a", questions: Int = 5, version: Int = 1): ByteArray =
    JSONObject().put("version", version).put("chapter", chapter).put("language", "id")
        .put("questions", JSONArray((1..questions).map { question("q$it") })).toString().toByteArray()

private fun chapterFor(bytes: ByteArray, id: String = "bab-a", url: String = URL_A) = PracticeChapter(
    id = id, track = Track.MERDEKA, subject = "matematika", grade = 7, title = Bilingual("Bab", "Chapter"),
    url = url, bytes = bytes.size, sha256 = sha(bytes),
)

private fun indexBytes(vararg chapters: PracticeChapter): ByteArray =
    JSONObject().put("version", 1).put(
        "chapters",
        JSONArray(chapters.map {
            JSONObject().put("id", it.id).put("track", it.track.name).put("subject", it.subject).put("grade", it.grade)
                .put("title", JSONObject().put("id", it.title.indonesian).put("en", it.title.english))
                .put("url", it.url).put("bytes", it.bytes).put("sha256", it.sha256)
        }),
    ).toString().toByteArray()

private class RepoTransport : PackTransport {
    val requested = java.util.Collections.synchronizedList(mutableListOf<String>())
    val routes = mutableMapOf<String, () -> TransportResponse>()
    var failWith: RuntimeException? = null
    var offline = false

    fun serve(url: String, bytes: ByteArray) { routes[url] = { TransportResponse(200, null, ByteArrayInputStream(bytes)) } }

    override fun get(url: String): TransportResponse {
        requested += url
        failWith?.let { throw it }
        if (offline) throw IOException("offline")
        return (routes[url] ?: throw AssertionError("unexpected request: $url")).invoke()
    }
}

/** Cancels [job] on the first read, then hands out [data]. */
private fun cancellingBody(data: ByteArray, job: () -> Deferred<*>) = object : InputStream() {
    private val inner = ByteArrayInputStream(data)
    override fun read(): Int = inner.read()
    override fun read(b: ByteArray, off: Int, len: Int): Int { job().cancel(); return inner.read(b, off, len) }
}

// JUnit 4 needs a Unit test method, and runBlocking returns the last expression.
private fun blocking(block: suspend CoroutineScope.() -> Unit) = runBlocking { block() }

class PracticeRepositoryTest {
    private lateinit var dir: File
    private lateinit var transport: RepoTransport
    private lateinit var store: PackStore
    private lateinit var repo: PracticeRepository

    @BeforeTest
    fun setUp() {
        dir = createTempDirectory("repo").toFile()
        transport = RepoTransport()
        store = PackStore(dir)
        repo = PracticeRepository(PackFetcher(transport), store)
    }

    @AfterTest fun tearDown() { dir.deleteRecursively() }

    private fun names() = dir.list().orEmpty().sorted()

    // ---- loadIndex ----

    @Test
    fun freshIndexIsStoredAndOnlyTheIndexUrlIsRequested() = blocking {
        val bytes = indexBytes(chapterFor(packBytes()))
        transport.serve(INDEX_URL, bytes)
        val r = assertIs<IndexResult.Fresh>(repo.loadIndex())
        assertEquals(listOf("bab-a"), r.index.chapters.map { it.id })
        assertContentEquals(bytes, store.readIndex())
        assertEquals(listOf(INDEX_URL), transport.requested)
    }

    @Test
    fun offlineWithAStoredIndexGivesStoredOffline() = blocking {
        store.writeIndex(indexBytes(chapterFor(packBytes())))
        transport.offline = true
        val r = assertIs<IndexResult.Stored>(repo.loadIndex())
        assertTrue(r.offline)
        assertEquals(1, r.index.chapters.size)
    }

    @Test
    fun offlineWithoutAStoredIndexIsUnavailableOffline() = blocking {
        transport.offline = true
        assertTrue(assertIs<IndexResult.Unavailable>(repo.loadIndex()).offline)
    }

    @Test
    fun aBadIndexKeepsTheOldOneAndIsNotOffline() = blocking {
        val old = indexBytes(chapterFor(packBytes()))
        store.writeIndex(old)
        val bad = listOf(
            "not json".toByteArray(),
            """{"version":1,"chapters":[]}""".toByteArray() + 0xC3.toByte(), // broken UTF-8 at the end
            indexBytes(chapterFor(packBytes(), url = "https://evil.example/x.json")), // fails indexProblems
            indexBytes(chapterFor(packBytes()), chapterFor(packBytes())), // duplicate ids
        )
        for (b in bad) {
            transport.serve(INDEX_URL, b)
            val r = assertIs<IndexResult.Stored>(repo.loadIndex())
            assertEquals(false, r.offline)
            assertContentEquals(old, store.readIndex())
        }
    }

    @Test
    fun aBadIndexWithNothingStoredIsUnavailableNotOffline() = blocking {
        transport.serve(INDEX_URL, "not json".toByteArray())
        assertEquals(false, assertIs<IndexResult.Unavailable>(repo.loadIndex()).offline)
        assertNull(store.readIndex())
    }

    @Test
    fun aBrokenStoredIndexIsTreatedAsMissing() = blocking {
        store.writeIndex("garbage".toByteArray())
        transport.offline = true
        assertTrue(assertIs<IndexResult.Unavailable>(repo.loadIndex()).offline)
    }

    @Test
    fun anIndexTooLargeIsNotUsed() = blocking {
        transport.serve(INDEX_URL, ByteArray(CoreConfig.PRACTICE_INDEX_MAX_BYTES + 1))
        assertIs<IndexResult.Unavailable>(repo.loadIndex())
        assertNull(store.readIndex())
    }

    @Test
    fun aRuntimeErrorFromTheTransportDoesNotCrashTheIndex() = blocking {
        transport.failWith = IllegalStateException("bug")
        assertEquals(false, assertIs<IndexResult.Unavailable>(repo.loadIndex()).offline)
    }

    // ---- openChapter ----

    @Test
    fun aStoredPackOpensWithoutTheNetwork() = blocking {
        val bytes = packBytes()
        val c = chapterFor(bytes)
        store.writePack(c, bytes)
        val r = assertIs<ChapterResult.Ready>(repo.openChapter(c))
        assertEquals("bab-a", r.pack.chapter)
        assertTrue(transport.requested.isEmpty())
    }

    @Test
    fun aDamagedStoredPackIsDownloadedAgain() = blocking {
        val bytes = packBytes()
        val c = chapterFor(bytes)
        store.writePack(c, bytes)
        File(dir, names().single()).writeBytes(bytes.copyOf().also { it[10] = (it[10] + 1).toByte() })
        transport.serve(URL_A, bytes)
        assertIs<ChapterResult.Ready>(repo.openChapter(c))
        assertEquals(listOf(URL_A), transport.requested)
        assertContentEquals(bytes, store.readPack(c))
    }

    @Test
    fun aGoodDownloadIsReadyAndStored() = blocking {
        val bytes = packBytes()
        val c = chapterFor(bytes)
        transport.serve(URL_A, bytes)
        assertIs<ChapterResult.Ready>(repo.openChapter(c))
        assertContentEquals(bytes, store.readPack(c))
        assertEquals(listOf(URL_A), transport.requested)
    }

    @Test
    fun wrongSizeOrHashFailsAndStoresNothing() = blocking {
        val bytes = packBytes()
        val c = chapterFor(bytes)
        transport.serve(URL_A, bytes)
        assertIs<ChapterResult.Failed>(repo.openChapter(c.copy(sha256 = sha(byteArrayOf(1)))))
        assertIs<ChapterResult.Failed>(repo.openChapter(c.copy(bytes = bytes.size - 1))) // body is longer than the index says
        transport.serve(URL_A, bytes.copyOf(bytes.size - 1))
        assertIs<ChapterResult.Failed>(repo.openChapter(c))
        assertEquals(emptyList(), names())
    }

    @Test
    fun aPackForAnotherChapterFails() = blocking {
        val bytes = packBytes(chapter = "bab-b")
        transport.serve(URL_A, bytes)
        assertIs<ChapterResult.Failed>(repo.openChapter(chapterFor(bytes, id = "bab-a")))
        assertEquals(emptyList(), names())
    }

    @Test
    fun aPackWithProblemsOrBrokenContentFailsEvenWithAMatchingHash() = blocking {
        for (bytes in listOf(packBytes(questions = 2), packBytes(version = 2), "not json".toByteArray(), ByteArray(40) { 0xFF.toByte() })) {
            transport.serve(URL_A, bytes)
            assertIs<ChapterResult.Failed>(repo.openChapter(chapterFor(bytes)))
        }
        assertEquals(emptyList(), names())
    }

    @Test
    fun aChapterIdThatIsNotAFileNameFailsEvenWithAGoodPack() = blocking {
        val bytes = packBytes(chapter = "../evil")
        transport.serve(URL_A, bytes)
        assertIs<ChapterResult.Failed>(repo.openChapter(chapterFor(bytes, id = "../evil")))
        assertEquals(emptyList(), names())
    }

    @Test
    fun aUrlOutsideTheListIsBlockedWithoutARequest() = blocking {
        val c = chapterFor(packBytes(), url = "https://evil.example/bab-a.json")
        assertIs<ChapterResult.Blocked>(repo.openChapter(c))
        assertTrue(transport.requested.isEmpty())
    }

    @Test
    fun aSizeOutsideTheLimitFailsWithoutARequest() = blocking {
        val c = chapterFor(packBytes()).copy(bytes = CoreConfig.PRACTICE_PACK_MAX_BYTES + 1)
        assertIs<ChapterResult.Failed>(repo.openChapter(c))
        assertIs<ChapterResult.Failed>(repo.openChapter(c.copy(bytes = 0)))
        assertTrue(transport.requested.isEmpty())
    }

    @Test
    fun offlineGivesOffline() = blocking {
        transport.offline = true
        assertIs<ChapterResult.Offline>(repo.openChapter(chapterFor(packBytes())))
    }

    @Test
    fun aRuntimeErrorFromTheTransportFailsTheChapterWithoutCrashing() = blocking {
        transport.failWith = IllegalStateException("bug")
        assertIs<ChapterResult.Failed>(repo.openChapter(chapterFor(packBytes())))
    }

    @Test
    fun onlyTheTappedChapterIsEverRequested() = blocking {
        val a = packBytes("bab-a")
        val b = packBytes("bab-b")
        val ca = chapterFor(a)
        val cb = chapterFor(b, id = "bab-b", url = URL_B)
        transport.serve(INDEX_URL, indexBytes(ca, cb))
        transport.serve(URL_A, a)
        transport.serve(URL_B, b)
        repo.loadIndex()
        repo.openChapter(ca)
        assertEquals(listOf(INDEX_URL, URL_A), transport.requested.toList())
    }

    @Test
    fun twoOpensOfTheSameChapterAtOnceDoNotHurtEachOther() = blocking {
        val bytes = packBytes()
        val c = chapterFor(bytes)
        transport.serve(URL_A, bytes)
        val results = (1..4).map { async(Dispatchers.Default) { repo.openChapter(c) } }.awaitAll()
        results.forEach { assertIs<ChapterResult.Ready>(it) }
        assertEquals(1, transport.requested.size) // the later ones find the stored pack
        assertContentEquals(bytes, store.readPack(c))
        assertEquals(1, names().size)
    }

    // ---- cancellation ----

    @Test
    fun cancelMidDownloadStoresNothingAndPropagates() = blocking {
        val bytes = packBytes(questions = 60)
        val c = chapterFor(bytes)
        lateinit var job: Deferred<ChapterResult>
        transport.routes[URL_A] = { TransportResponse(200, null, cancellingBody(bytes) { job }) }
        job = async(Dispatchers.Default) { repo.openChapter(c) }
        assertFailsWith<CancellationException> { job.await() }
        assertEquals(emptyList(), names())
    }

    @Test
    fun cancelDuringTheIndexDownloadKeepsTheOldIndexAndPropagates() = blocking {
        val old = indexBytes(chapterFor(packBytes()))
        store.writeIndex(old)
        lateinit var job: Deferred<IndexResult>
        val fresh = indexBytes(chapterFor(packBytes(), id = "bab-z"))
        transport.routes[INDEX_URL] = { TransportResponse(200, null, cancellingBody(fresh) { job }) }
        job = async(Dispatchers.Default) { repo.loadIndex() }
        assertFailsWith<CancellationException> { job.await() }
        assertContentEquals(old, store.readIndex())
        assertEquals(listOf("index.json"), names())
    }
}
