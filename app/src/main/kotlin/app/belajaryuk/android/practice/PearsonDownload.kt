package app.belajaryuk.android.practice

import app.belajaryuk.core.CoreConfig
import app.belajaryuk.core.PearsonLink
import app.belajaryuk.core.isAllowedPearsonUrl
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.job
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import kotlin.coroutines.coroutineContext
import kotlin.math.roundToInt

private const val PDF_TYPE = "application/pdf"
private val PDF_MAGIC = "%PDF-".toByteArray(Charsets.US_ASCII)
private const val TEMP_PREFIX = "pdf"
private const val TEMP_SUFFIX = ".tmp"

sealed interface PdfDownload {
    class Ok(val bytes: ByteArray) : PdfDownload
    data object Offline : PdfDownload
    data object Failed : PdfDownload
}

/** Only `application/pdf` (parameters allowed), asked before any of the body is read. */
internal fun isPdfContentType(type: String?): Boolean =
    type?.substringBefore(';')?.trim()?.equals(PDF_TYPE, ignoreCase = true) == true

/** The pack fetcher's hardening, plus: no redirect at all, and nothing but a PDF content type. */
fun pearsonFetcher(transport: PackTransport): PackFetcher =
    PackFetcher(transport, isRedirectAllowed = { false }, isContentTypeAllowed = ::isPdfContentType)

/**
 * Downloads one past paper, only if its address equals an entry of the [shipped] list (the app's own asset) and has the
 * official shape. The answer must be a 200 with a PDF content type and a body that starts like a PDF, within
 * [CoreConfig.PEARSON_PDF_MAX_BYTES] counted while it streams. Anything else is [PdfDownload.Failed] and nothing is kept.
 */
class PearsonDownloader(private val fetcher: PackFetcher, private val shipped: List<PearsonLink>) {
    /** Throws [CancellationException] when the caller cancelled (leaving the screen, or the session ending). */
    suspend fun download(link: PearsonLink): PdfDownload = withContext(Dispatchers.IO) {
        val url = link.url
        val allowed = { u: String -> isAllowedPearsonUrl(u, shipped) }
        if (!allowed(url)) return@withContext PdfDownload.Failed
        val job = coroutineContext.job
        val result = try {
            fetcher.fetch(url, CoreConfig.PEARSON_PDF_MAX_BYTES, allowed) { job.isCancelled }
        } catch (e: CancellationException) {
            throw e
        } catch (_: RuntimeException) {
            FetchResult.Failed(FetchFailure.HTTP_ERROR)
        }
        // A cancelled fetch looks like Offline; it must not be shown as no network.
        coroutineContext.ensureActive()
        when (result) {
            is FetchResult.Ok -> if (startsLikeAPdf(result.bytes)) PdfDownload.Ok(result.bytes) else PdfDownload.Failed
            FetchResult.Offline -> PdfDownload.Offline
            is FetchResult.Failed -> PdfDownload.Failed
        }
    }

    private fun startsLikeAPdf(bytes: ByteArray): Boolean =
        bytes.size >= PDF_MAGIC.size && PDF_MAGIC.indices.all { bytes[it] == PDF_MAGIC[it] }
}

/**
 * Writes [bytes] to a new file in [dir], hands the file to [open], and deletes the file whatever happens. What [open]
 * returns (a file descriptor) keeps the data readable after the delete, so nothing named stays on disk: once the
 * descriptor is closed the space is freed. A process killed between the write and the delete leaves a file that
 * [clearFolder] removes on the next start.
 */
@Throws(IOException::class)
fun <T> openThenUnlink(dir: File, bytes: ByteArray, open: (File) -> T): T {
    if (!dir.isDirectory && !dir.mkdirs()) throw IOException("cannot create the past-paper folder")
    val file = File.createTempFile(TEMP_PREFIX, TEMP_SUFFIX, dir)
    try {
        file.writeBytes(bytes)
        return open(file)
    } finally {
        file.delete()
    }
}

/** Removes every file in [dir]; a missing folder is fine. */
fun clearFolder(dir: File) {
    dir.listFiles()?.forEach { it.delete() }
}

/**
 * The bitmap size for a page of [pageWidth] x [pageHeight] points shown [viewWidthPx] wide: the width is capped at
 * [CoreConfig.PEARSON_RENDER_MAX_WIDTH_PX] and the height at [CoreConfig.PEARSON_PAGE_MAX_ASPECT] times the width, so a
 * hostile page size cannot ask for a huge bitmap. Null for a size that is not positive.
 */
fun pageBitmapSize(pageWidth: Int, pageHeight: Int, viewWidthPx: Int): Pair<Int, Int>? {
    if (pageWidth <= 0 || pageHeight <= 0 || viewWidthPx <= 0) return null
    val width = minOf(viewWidthPx, CoreConfig.PEARSON_RENDER_MAX_WIDTH_PX)
    val maxHeight = (width * CoreConfig.PEARSON_PAGE_MAX_ASPECT).toInt()
    val height = (width.toDouble() * pageHeight / pageWidth).roundToInt().coerceIn(1, maxHeight)
    return width to height
}
