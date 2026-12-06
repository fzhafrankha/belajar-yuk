package app.belajaryuk.android.practice

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.core.graphics.createBitmap
import app.belajaryuk.core.CoreConfig
import app.belajaryuk.core.PearsonLink
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

private const val TEMP_DIR = "pearson-tmp"
private var shared: PearsonPdfSource? = null

// Outlives any screen, so a document left mid-render is still closed once that page is done.
private val closer = CoroutineScope(SupervisorJob() + Dispatchers.IO)

/** One per process. A file left by a process killed mid-open is removed once, here, before anything is opened. */
@Synchronized
fun pearsonPdfSource(context: Context): PearsonPdfSource = shared ?: File(context.applicationContext.cacheDir, TEMP_DIR)
    .also(::clearFolder)
    .let { PearsonPdfSource(PearsonDownloader(pearsonFetcher(UrlTransport()), loadPearson(context)), it) }
    .also { shared = it }

sealed interface PdfOpen {
    /** The caller owns [document] and must close it. */
    class Ready(val document: PearsonDocument) : PdfOpen
    data object Offline : PdfOpen
    data object Failed : PdfOpen
}

/**
 * Downloads one past paper (see [PearsonDownloader]) and opens it for drawing. The bytes go to a file in [tempDir] only
 * long enough to open a descriptor on it; the file is deleted at once, while the descriptor stays open, so nothing named
 * stays on disk and closing the document frees the space.
 */
class PearsonPdfSource(private val downloader: PearsonDownloader, private val tempDir: File) {
    /** Throws [CancellationException] when the caller left; a document opened meanwhile is closed first. */
    suspend fun open(link: PearsonLink): PdfOpen {
        val bytes = when (val d = downloader.download(link)) {
            is PdfDownload.Ok -> d.bytes
            PdfDownload.Offline -> return PdfOpen.Offline
            PdfDownload.Failed -> return PdfOpen.Failed
        }
        var opened: PearsonDocument? = null
        try {
            withContext(Dispatchers.IO) { opened = openDocument(bytes) }
        } catch (e: CancellationException) {
            opened?.close()
            throw e
        }
        return opened?.let { PdfOpen.Ready(it) } ?: PdfOpen.Failed
    }

    private fun openDocument(bytes: ByteArray): PearsonDocument? {
        val fd = try {
            openThenUnlink(tempDir, bytes) { ParcelFileDescriptor.open(it, ParcelFileDescriptor.MODE_READ_ONLY) }
        } catch (_: IOException) {
            return null
        }
        // The renderer owns the descriptor once made; before that, it is ours to close. A broken or password-protected
        // file throws IOException or SecurityException.
        val renderer = try {
            PdfRenderer(fd)
        } catch (_: Exception) {
            runCatching { fd.close() }
            return null
        }
        if (renderer.pageCount !in 1..CoreConfig.PEARSON_MAX_PAGES) {
            runCatching { renderer.close() }
            return null
        }
        return PearsonDocument(renderer)
    }
}

/**
 * One open past paper. [PdfRenderer] allows one open page at a time and is not thread safe, so every page is drawn
 * under one lock, and [close] takes the same lock: closing while a page is drawn waits for that page.
 */
class PearsonDocument internal constructor(private val renderer: PdfRenderer) {
    val pageCount: Int = renderer.pageCount
    private val lock = Mutex()
    private var closed = false

    /**
     * Page [index] drawn [viewWidthPx] wide (within the caps of [pageBitmapSize]) on white: pages are transparent and the
     * lock is dark. Null once closed, or when the page cannot be drawn.
     */
    suspend fun render(index: Int, viewWidthPx: Int): Bitmap? = withContext(Dispatchers.IO) {
        lock.withLock {
            if (closed || index !in 0 until pageCount) return@withLock null
            try {
                renderer.openPage(index).use { page ->
                    val (width, height) = pageBitmapSize(page.width, page.height, viewWidthPx) ?: return@use null
                    createBitmap(width, height, Bitmap.Config.ARGB_8888).also {
                        it.eraseColor(Color.WHITE)
                        page.render(it, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    }
                }
            } catch (_: RuntimeException) {
                null
            } catch (_: OutOfMemoryError) {
                null
            }
        }
    }

    /** Safe to call more than once, and from the main thread: the close itself runs after any page being drawn. */
    fun close() {
        closer.launch {
            lock.withLock {
                if (!closed) {
                    closed = true
                    runCatching { renderer.close() }
                }
            }
        }
    }
}
