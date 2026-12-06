package app.belajaryuk.android.practice

import app.belajaryuk.core.CoreConfig
import app.belajaryuk.core.isAllowedPackUrl
import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue

private const val PACK = "https://github.com/fzhafrankha/belajar-yuk/releases/download/latihan-v1/a.json"
private const val ASSET = "https://release-assets.githubusercontent.com/github-production-release-asset/1/abc"
private const val CHUNK = 8 * 1024
private const val LIMIT = 100_000

/** A body that fails the test if anyone reads it; remembers being closed. */
private class ForbiddenBody : InputStream() {
    var closed = false
    override fun read(): Int = throw AssertionError("body must not be read")
    override fun read(b: ByteArray, off: Int, len: Int): Int = throw AssertionError("body must not be read")
    override fun close() { closed = true }
}

/** Endless zeros; counts what was handed out. */
private class EndlessBody : InputStream() {
    var served = 0L
    var closed = false
    override fun read(): Int { served++; return 0 }
    override fun read(b: ByteArray, off: Int, len: Int): Int { served += len; return len }
    override fun close() { closed = true }
}

private class TrackedBody(bytes: ByteArray) : ByteArrayInputStream(bytes) {
    var closed = false
    override fun close() { closed = true; super.close() }
}

private class FakeTransport(private val routes: Map<String, () -> TransportResponse>) : PackTransport {
    val requested = mutableListOf<String>()
    override fun get(url: String): TransportResponse {
        requested += url
        return (routes[url] ?: throw AssertionError("unexpected request: $url")).invoke()
    }
}

private fun redirect(to: String?, code: Int = 302): () -> TransportResponse = { TransportResponse(code, to, null) }
private fun ok(body: InputStream): () -> TransportResponse = { TransportResponse(200, null, body) }

private fun fetch(
    transport: PackTransport,
    max: Int = LIMIT,
    first: (String) -> Boolean = ::isAllowedPackUrl,
    cancelled: () -> Boolean = { false },
) = PackFetcher(transport).fetch(PACK, max, first, cancelled)

class PackFetcherTest {
    @Test
    fun githubThenReleaseAssetsReturnsTheBytes() {
        val data = ByteArray(20_000) { (it % 251).toByte() }
        val body = TrackedBody(data)
        val t = FakeTransport(mapOf(PACK to redirect(ASSET), ASSET to ok(body)))
        val r = fetch(t)
        assertContentEquals(data, assertIs<FetchResult.Ok>(r).bytes)
        assertEquals(listOf(PACK, ASSET), t.requested)
        assertTrue(body.closed)
    }

    @Test
    fun allRedirectCodesAreFollowed() {
        for (code in listOf(301, 302, 303, 307, 308)) {
            val t = FakeTransport(mapOf(PACK to redirect(ASSET, code), ASSET to ok(ByteArrayInputStream(byteArrayOf(1)))))
            assertIs<FetchResult.Ok>(fetch(t), "code $code")
        }
    }

    @Test
    fun blockedFirstHopMakesNoRequest() {
        val t = FakeTransport(emptyMap())
        assertEquals(FetchFailure.BLOCKED_HOST, assertIs<FetchResult.Failed>(fetch(t, first = { false })).reason)
        assertTrue(t.requested.isEmpty())
    }

    @Test
    fun badRedirectTargetsAreBlockedWithoutFollowingThem() {
        val bad = listOf(
            "http://release-assets.githubusercontent.com/x",
            "https://evil.example/x",
            "https://release-assets.githubusercontent.com.evil.com/x",
            "https://release-assets.githubusercontent.com@evil.example/x",
            "https://release-assets.githubusercontent.com:8443/x",
            "https://github.com/other-owner/repo/releases/download/v1/a.json",
            "/relative/path",
            "file:///etc/passwd",
            "",
        )
        for (target in bad) {
            val t = FakeTransport(mapOf(PACK to redirect(target)))
            val r = fetch(t)
            assertEquals(FetchFailure.BLOCKED_HOST, assertIs<FetchResult.Failed>(r, target).reason, target)
            assertEquals(listOf(PACK), t.requested, target)
        }
    }

    @Test
    fun redirectWithoutLocationIsAnHttpError() {
        val t = FakeTransport(mapOf(PACK to redirect(null)))
        assertEquals(FetchFailure.HTTP_ERROR, assertIs<FetchResult.Failed>(fetch(t)).reason)
    }

    @Test
    fun threeRedirectsAreAllowedMoreAreNot() {
        assertEquals(3, CoreConfig.PRACTICE_MAX_REDIRECTS)
        val a = "$ASSET/a"
        val b = "$ASSET/b"
        val okT = FakeTransport(mapOf(PACK to redirect(ASSET), ASSET to redirect(a), a to redirect(b), b to ok(ByteArrayInputStream(byteArrayOf(7)))))
        assertIs<FetchResult.Ok>(fetch(okT))

        val loop = FakeTransport(mapOf(PACK to redirect(ASSET), ASSET to redirect(ASSET)))
        assertEquals(FetchFailure.TOO_MANY_REDIRECTS, assertIs<FetchResult.Failed>(fetch(loop)).reason)
        assertEquals(CoreConfig.PRACTICE_MAX_REDIRECTS + 1, loop.requested.size)
    }

    @Test
    fun errorCodesFailWithoutReadingTheBody() {
        for (code in listOf(204, 206, 300, 304, 400, 403, 404, 429, 500, 503)) {
            val body = ForbiddenBody()
            val t = FakeTransport(mapOf(PACK to { TransportResponse(code, null, body) }))
            assertEquals(FetchFailure.HTTP_ERROR, assertIs<FetchResult.Failed>(fetch(t), "code $code").reason)
            assertTrue(body.closed, "code $code")
        }
    }

    @Test
    fun redirectBodyIsClosedUnread() {
        val body = ForbiddenBody()
        val t = FakeTransport(mapOf(PACK to { TransportResponse(302, ASSET, body) }, ASSET to ok(ByteArrayInputStream(byteArrayOf(1)))))
        assertIs<FetchResult.Ok>(fetch(t))
        assertTrue(body.closed)
    }

    @Test
    fun successWithoutBodyIsAnHttpError() {
        val t = FakeTransport(mapOf(PACK to { TransportResponse(200, null, null) }))
        assertEquals(FetchFailure.HTTP_ERROR, assertIs<FetchResult.Failed>(fetch(t)).reason)
    }

    @Test
    fun ioProblemsMeanOffline() {
        for (e in listOf(UnknownHostException("x"), SocketTimeoutException("x"), IOException("x"))) {
            val t = FakeTransport(mapOf(PACK to { throw e }))
            assertEquals(FetchResult.Offline, fetch(t))
        }
    }

    @Test
    fun ioProblemMidBodyMeansOfflineAndClosesTheBody() {
        var closed = false
        val broken = object : InputStream() {
            override fun read(): Int = throw SocketTimeoutException("slow")
            override fun read(b: ByteArray, off: Int, len: Int): Int = throw SocketTimeoutException("slow")
            override fun close() { closed = true }
        }
        assertEquals(FetchResult.Offline, fetch(FakeTransport(mapOf(PACK to ok(broken)))))
        assertTrue(closed)
    }

    @Test
    fun streamingPastTheLimitStopsEarly() {
        // The transport gives no Content-Length, and a lying one would be ignored the same way: only bytes read count.
        val body = EndlessBody()
        val r = fetch(FakeTransport(mapOf(PACK to ok(body))), max = LIMIT)
        assertEquals(FetchFailure.TOO_LARGE, assertIs<FetchResult.Failed>(r).reason)
        assertTrue(body.served <= LIMIT + CHUNK, "read ${body.served} bytes")
        assertTrue(body.closed)
    }

    @Test
    fun exactlyTheLimitIsAccepted() {
        val atLimit = fetch(FakeTransport(mapOf(PACK to ok(ByteArrayInputStream(ByteArray(LIMIT))))), max = LIMIT)
        assertEquals(LIMIT, assertIs<FetchResult.Ok>(atLimit).bytes.size)
        val over = fetch(FakeTransport(mapOf(PACK to ok(ByteArrayInputStream(ByteArray(LIMIT + 1))))), max = LIMIT)
        assertEquals(FetchFailure.TOO_LARGE, assertIs<FetchResult.Failed>(over).reason)
    }

    @Test
    fun cancelledIsPolledEveryChunkAndStopsTheRead() {
        val body = TrackedBody(ByteArray(10 * CHUNK))
        var polls = 0
        val r = fetch(FakeTransport(mapOf(PACK to ok(body))), cancelled = { polls++ >= 1 })
        assertEquals(FetchResult.Offline, r)
        assertEquals(2, polls)
        assertTrue(body.available() >= 8 * CHUNK, "read only about one chunk")
        assertTrue(body.closed)
    }

    @Test
    fun cancelledBeforeAnyHopMakesNoRequest() {
        val t = FakeTransport(emptyMap())
        assertEquals(FetchResult.Offline, fetch(t, cancelled = { true }))
        assertTrue(t.requested.isEmpty())
    }

    @Test
    fun cancelledBetweenHopsStopsBeforeTheNextRequest() {
        val t = FakeTransport(mapOf(PACK to redirect(ASSET)))
        assertEquals(FetchResult.Offline, fetch(t, cancelled = { t.requested.isNotEmpty() }))
        assertEquals(listOf(PACK), t.requested)
    }

    @Test
    fun aLimitOfZeroOrLessIsRefused() {
        for (max in listOf(0, -1)) assertFailsWith<IllegalArgumentException> { fetch(FakeTransport(emptyMap()), max = max) }
    }

    @Test
    fun aRuntimeErrorFromTheTransportIsAFailureNotACrash() {
        val t = FakeTransport(mapOf(PACK to { throw IllegalStateException("bug") }))
        assertEquals(FetchFailure.HTTP_ERROR, assertIs<FetchResult.Failed>(fetch(t)).reason)
    }

    @Test
    fun aRuntimeErrorWhileReadingFailsAndClosesTheBody() {
        var closed = false
        val broken = object : InputStream() {
            override fun read(): Int = throw IllegalStateException("bug")
            override fun read(b: ByteArray, off: Int, len: Int): Int = throw IllegalStateException("bug")
            override fun close() { closed = true }
        }
        assertEquals(FetchFailure.HTTP_ERROR, assertIs<FetchResult.Failed>(fetch(FakeTransport(mapOf(PACK to ok(broken))))).reason)
        assertTrue(closed)
    }
}
