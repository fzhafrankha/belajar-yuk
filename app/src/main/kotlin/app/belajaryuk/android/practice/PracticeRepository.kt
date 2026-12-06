package app.belajaryuk.android.practice

import android.content.Context
import app.belajaryuk.core.CoreConfig
import app.belajaryuk.core.PracticeChapter
import app.belajaryuk.core.PracticeIndex
import app.belajaryuk.core.PracticePack
import app.belajaryuk.core.isAllowedPackUrl
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.job
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import kotlin.coroutines.coroutineContext

private const val PACK_DIR = "latihan"
private var shared: PracticeRepository? = null

/** One per process, as its lock is what serializes store access. Temp files left by a killed download go once, here. */
@Synchronized
fun practiceRepository(context: Context): PracticeRepository = shared ?: PackStore(File(context.applicationContext.filesDir, PACK_DIR))
    .also { it.clearTemp() }
    .let { PracticeRepository(PackFetcher(UrlTransport()), it) }
    .also { shared = it }

sealed interface IndexResult {
    /** Downloaded now and checked. */
    class Fresh(val index: PracticeIndex) : IndexResult

    /** The saved copy; [offline] is true when the reason is no network (false: the download was refused or broken). */
    class Stored(val index: PracticeIndex, val offline: Boolean) : IndexResult
    class Unavailable(val offline: Boolean) : IndexResult
}

sealed interface ChapterResult {
    class Ready(val pack: PracticePack) : ChapterResult
    data object Offline : ChapterResult
    data object Failed : ChapterResult
    data object Blocked : ChapterResult
}

/**
 * The chapter list and one chapter's questions, each fetched only when asked for (no prefetch). Everything from the
 * network is hostile: the index is accepted only if it parses and passes the core checks, a pack only if its size and
 * SHA-256 match the index and it names the chapter that was asked for. A refused download never replaces saved data.
 * Store access is serialized so two opens of the same chapter cannot delete each other's file.
 */
class PracticeRepository(private val fetcher: PackFetcher, private val store: PackStore) {
    private val lock = Mutex()

    suspend fun loadIndex(): IndexResult = lock.withLock {
        withContext(Dispatchers.IO) {
            val saved = store.readIndex()?.let(::practiceIndexOrNull)
            val offline = when (val r = download(CoreConfig.PRACTICE_INDEX_URL, CoreConfig.PRACTICE_INDEX_MAX_BYTES) { it == CoreConfig.PRACTICE_INDEX_URL }) {
                is FetchResult.Ok -> {
                    val fresh = practiceIndexOrNull(r.bytes)
                    if (fresh != null) {
                        // A failed save still leaves a good index to show now.
                        try { store.writeIndex(r.bytes) } catch (_: IOException) { }
                        return@withContext IndexResult.Fresh(fresh)
                    }
                    false
                }
                FetchResult.Offline -> true
                is FetchResult.Failed -> false
            }
            if (saved != null) IndexResult.Stored(saved, offline) else IndexResult.Unavailable(offline)
        }
    }

    suspend fun openChapter(chapter: PracticeChapter): ChapterResult = lock.withLock {
        withContext(Dispatchers.IO) {
            if (!isAllowedPackUrl(chapter.url)) return@withContext ChapterResult.Blocked
            if (chapter.bytes !in 1..CoreConfig.PRACTICE_PACK_MAX_BYTES) return@withContext ChapterResult.Failed
            savedPack(chapter)?.let { return@withContext ChapterResult.Ready(it) }
            when (val r = download(chapter.url, chapter.bytes, ::isAllowedPackUrl)) {
                FetchResult.Offline -> ChapterResult.Offline
                is FetchResult.Failed -> ChapterResult.Failed
                is FetchResult.Ok -> verified(chapter, r.bytes)?.let { ChapterResult.Ready(it) } ?: ChapterResult.Failed
            }
        }
    }

    // Damaged, swapped or unreadable files all read as missing, so the chapter is simply downloaded again.
    private fun savedPack(chapter: PracticeChapter): PracticePack? =
        store.readPack(chapter)?.let(::practicePackOrNull)?.takeIf { it.chapter == chapter.id }

    /** Size and hash first, so hostile bytes are only parsed once they are exactly what the index promised. */
    private fun verified(chapter: PracticeChapter, bytes: ByteArray): PracticePack? {
        if (bytes.size != chapter.bytes || sha256Hex(bytes) != chapter.sha256) return null
        val pack = practicePackOrNull(bytes)?.takeIf { it.chapter == chapter.id } ?: return null
        // False means the chapter id or hash is not a valid file name: hostile index, so refuse. A failed save
        // (IOException) still leaves a verified pack to practise with now.
        val saved = try { store.writePack(chapter, bytes) } catch (_: IOException) { true }
        return pack.takeIf { saved }
    }

    /**
     * Throws [CancellationException] when the caller cancelled (a cancelled fetch looks like [FetchResult.Offline], and
     * must not be reported as no network or saved). A bug in the transport is a failure, never a crash.
     */
    private suspend fun download(url: String, maxBytes: Int, firstHop: (String) -> Boolean): FetchResult {
        val job = coroutineContext.job
        val result = try {
            fetcher.fetch(url, maxBytes, firstHop) { job.isCancelled }
        } catch (e: CancellationException) {
            throw e
        } catch (_: RuntimeException) {
            FetchResult.Failed(FetchFailure.HTTP_ERROR)
        }
        coroutineContext.ensureActive()
        return result
    }
}
