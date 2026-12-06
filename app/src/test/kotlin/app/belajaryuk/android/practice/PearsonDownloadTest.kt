package app.belajaryuk.android.practice

import app.belajaryuk.core.Bilingual
import app.belajaryuk.core.CoreConfig
import app.belajaryuk.core.PearsonLink
import app.belajaryuk.core.Track
import kotlinx.coroutines.runBlocking
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.io.InputStream
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val QUE = CoreConfig.PEARSON_URL_PREFIX + "International-GCSE/Mathematics-A/2016/Exam-materials/4ma1-1h-que-20240517.pdf"
private const val RMS = CoreConfig.PEARSON_URL_PREFIX + "International-GCSE/Mathematics-A/2016/Exam-materials/4ma1-1h-rms-20240822.pdf"
private const val PDF_TYPE = "application/pdf"

private class Transport(private val routes: Map<String, () -> TransportResponse>) : PackTransport {
    val requested = mutableListOf<String>()
    override fun get(url: String): TransportResponse {
        requested += url
        return (routes[url] ?: throw AssertionError("unexpected request: $url")).invoke()
    }
}

/** Fails the test if read; remembers being closed. */
private class Unread : InputStream() {
    var closed = false
    override fun read(): Int = throw AssertionError("body must not be read")
    override fun read(b: ByteArray, off: Int, len: Int): Int = throw AssertionError("body must not be read")
    override fun close() { closed = true }
}

private class Endless : InputStream() {
    var served = 0L
    override fun read(): Int { served++; return '%'.code }
    override fun read(b: ByteArray, off: Int, len: Int): Int { served += len; b.fill('%'.code.toByte(), off, off + len); return len }
}

private fun link(id: String, url: String) =
    PearsonLink(id, Track.IGCSE, "mathematics", Bilingual("Paper 1H Juni 2024 – soal", "Paper 1H June 2024 – question paper"), url, "que")

private val queLink = link("igcse-4ma1-1h-2024-06-que", QUE)
private val rmsLink = link("igcse-4ma1-1h-2024-06-rms", RMS)
private val pdf = "%PDF-1.7\n".toByteArray() + ByteArray(5000) { (it % 251).toByte() }

private fun ok(body: InputStream, type: String? = PDF_TYPE, code: Int = 200): () -> TransportResponse =
    { TransportResponse(code, null, body, type) }

private fun download(transport: PackTransport, link: PearsonLink = queLink, shipped: List<PearsonLink> = listOf(queLink, rmsLink)) =
    runBlocking { PearsonDownloader(pearsonFetcher(transport), shipped).download(link) }

class PearsonDownloadTest {
    @Test
    fun anOfficialPdfIsReturned() {
        val t = Transport(mapOf(QUE to ok(ByteArrayInputStream(pdf))))
        assertContentEquals(pdf, assertIs<PdfDownload.Ok>(download(t)).bytes)
        assertEquals(listOf(QUE), t.requested)
    }

    @Test
    fun aContentTypeWithParametersIsStillAPdf() {
        val t = Transport(mapOf(QUE to ok(ByteArrayInputStream(pdf), "Application/PDF; qs=0.001")))
        assertIs<PdfDownload.Ok>(download(t))
    }

    @Test
    fun aRedirectIsRefusedEvenToAnotherOfficialPaper() {
        for (code in listOf(301, 302, 303, 307, 308)) {
            val t = Transport(mapOf(QUE to { TransportResponse(code, RMS, null, null) }))
            assertEquals(PdfDownload.Failed, download(t), "code $code")
            assertEquals(listOf(QUE), t.requested)
        }
    }

    @Test
    fun aWrongContentTypeIsRefusedWithoutReadingTheBody() {
        for (type in listOf("text/html", "application/pdfx", "application/octet-stream", "", null)) {
            val body = Unread()
            val t = Transport(mapOf(QUE to ok(body, type)))
            assertEquals(PdfDownload.Failed, download(t), "type $type")
            assertTrue(body.closed, "type $type")
        }
    }

    @Test
    fun aBodyThatIsNotAPdfIsRefused() {
        for (body in listOf("<html>login</html>", "", "%PDF", " %PDF-1.7", "%pdf-1.7")) {
            val t = Transport(mapOf(QUE to ok(ByteArrayInputStream(body.toByteArray()))))
            assertEquals(PdfDownload.Failed, download(t), body)
        }
    }

    @Test
    fun anOversizeBodyIsRefusedWhileStreaming() {
        val body = Endless()
        val t = Transport(mapOf(QUE to ok(body)))
        assertEquals(PdfDownload.Failed, download(t))
        assertTrue(body.served <= CoreConfig.PEARSON_PDF_MAX_BYTES + 64L * 1024, "served ${body.served}")
    }

    @Test
    fun onlyA200IsAccepted() {
        for (code in listOf(206, 204, 403, 404, 500)) {
            val t = Transport(mapOf(QUE to ok(ByteArrayInputStream(pdf), code = code)))
            assertEquals(PdfDownload.Failed, download(t), "code $code")
        }
    }

    @Test
    fun anAddressOutsideTheShippedListIsNeverRequested() {
        val t = Transport(emptyMap())
        // Shaped like an official paper, but not in the list.
        assertEquals(PdfDownload.Failed, download(t, shipped = listOf(rmsLink)))
        // A forged link that reuses a listed id with another address.
        assertEquals(PdfDownload.Failed, download(t, link = link(queLink.id, QUE.replace("1h-que", "2h-que"))))
        // A bad address that slipped into the list.
        val bad = link("bad-entry", "http://qualifications.pearson.com/content/dam/pdf/x.pdf")
        assertEquals(PdfDownload.Failed, download(t, link = bad, shipped = listOf(bad)))
        assertEquals(emptyList(), t.requested)
    }

    @Test
    fun noNetworkIsOffline() {
        val t = Transport(mapOf(QUE to { throw IOException("connection reset") }))
        assertEquals(PdfDownload.Offline, download(t))
    }

    @Test
    fun aBrokenTransportIsAFailureNotACrash() {
        val t = Transport(mapOf(QUE to { throw IllegalStateException("bug") }))
        assertEquals(PdfDownload.Failed, download(t))
    }
}

class PearsonTempFileTest {
    private fun tempDir(): File = Files.createTempDirectory("pearson-test").toFile().also { it.deleteOnExit() }

    @Test
    fun theFileIsGoneOnceOpenedAndStillReadable() {
        val dir = File(tempDir(), "pearson-tmp")
        val bytes = "%PDF-1.4 test".toByteArray()
        val stream = openThenUnlink(dir, bytes) { FileInputStream(it) }
        stream.use {
            assertEquals(emptyList(), dir.listFiles()!!.toList())
            assertContentEquals(bytes, it.readBytes())
        }
    }

    @Test
    fun aFailedOpenLeavesNothingBehind() {
        val dir = tempDir()
        assertFailsWith<IOException> { openThenUnlink(dir, ByteArray(10)) { throw IOException("cannot open") } }
        assertEquals(emptyList(), dir.listFiles()!!.toList())
    }

    @Test
    fun clearingRemovesLeftoversFromAKilledProcess() {
        val dir = tempDir()
        File(dir, "pdf123.tmp").writeText("x")
        File(dir, "other").writeText("y")
        clearFolder(dir)
        assertEquals(emptyList(), dir.listFiles()!!.toList())
        clearFolder(File(dir, "missing")) // no crash
    }

    @Test
    fun pageBitmapsFitTheScreenWidthWithinTheCaps() {
        assertEquals(1080 to 1528, pageBitmapSize(595, 842, 1080))
        assertEquals(CoreConfig.PEARSON_RENDER_MAX_WIDTH_PX, pageBitmapSize(595, 842, 5000)!!.first)
        val tall = pageBitmapSize(100, 100_000, 1000)!!
        assertEquals(1000, tall.first)
        assertEquals((1000 * CoreConfig.PEARSON_PAGE_MAX_ASPECT).toInt(), tall.second)
        assertEquals(1000 to 1, pageBitmapSize(100_000, 1, 1000))
        assertNull(pageBitmapSize(0, 842, 1080))
        assertNull(pageBitmapSize(595, -1, 1080))
        assertNull(pageBitmapSize(595, 842, 0))
    }
}
