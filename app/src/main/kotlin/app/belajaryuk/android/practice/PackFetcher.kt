package app.belajaryuk.android.practice

import app.belajaryuk.core.CoreConfig
import app.belajaryuk.core.isAllowedRedirect
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream

private const val CHUNK_BYTES = 8 * 1024
private const val HTTP_OK = 200
private val REDIRECT_CODES = setOf(301, 302, 303, 307, 308)

sealed interface FetchResult {
    class Ok(val bytes: ByteArray) : FetchResult
    data object Offline : FetchResult
    class Failed(val reason: FetchFailure) : FetchResult
}

enum class FetchFailure { BLOCKED_HOST, TOO_LARGE, TOO_MANY_REDIRECTS, HTTP_ERROR, WRONG_TYPE }

/**
 * Downloads one file, treating the server, every redirect and the body as hostile: each hop is checked before it is
 * requested, and the body is counted as it is read (a Content-Length is never trusted).
 * [isRedirectAllowed] checks every hop after the first (`{ false }` refuses all redirects), and [isContentTypeAllowed]
 * is asked before the body is read, so a refused type is never downloaded.
 */
class PackFetcher(
    private val transport: PackTransport,
    private val isRedirectAllowed: (String) -> Boolean = ::isAllowedRedirect,
    private val isContentTypeAllowed: (String?) -> Boolean = { true },
) {
    /**
     * Runs on the caller's thread. A cancelled download returns [FetchResult.Offline]: the caller that cancelled it
     * has stopped listening, and nothing is kept.
     */
    fun fetch(url: String, maxBytes: Int, isFirstHopAllowed: (String) -> Boolean, cancelled: () -> Boolean): FetchResult {
        require(maxBytes > 0) { "maxBytes must be positive" }
        if (!isFirstHopAllowed(url)) return FetchResult.Failed(FetchFailure.BLOCKED_HOST)
        var current = url
        var redirects = 0
        while (true) {
            if (cancelled()) return FetchResult.Offline
            val response = try {
                transport.get(current)
            } catch (_: IOException) {
                return FetchResult.Offline
            } catch (_: RuntimeException) {
                return FetchResult.Failed(FetchFailure.HTTP_ERROR)
            }
            val body = response.body
            try {
                when (response.code) {
                    HTTP_OK -> return when {
                        body == null -> FetchResult.Failed(FetchFailure.HTTP_ERROR)
                        !isContentTypeAllowed(response.contentType) -> FetchResult.Failed(FetchFailure.WRONG_TYPE)
                        else -> readBody(body, maxBytes, cancelled)
                    }
                    in REDIRECT_CODES -> {
                        val next = response.location ?: return FetchResult.Failed(FetchFailure.HTTP_ERROR)
                        if (redirects >= CoreConfig.PRACTICE_MAX_REDIRECTS) return FetchResult.Failed(FetchFailure.TOO_MANY_REDIRECTS)
                        if (!isRedirectAllowed(next)) return FetchResult.Failed(FetchFailure.BLOCKED_HOST)
                        redirects++
                        current = next
                    }
                    else -> return FetchResult.Failed(FetchFailure.HTTP_ERROR)
                }
            } finally {
                runCatching { body?.close() }
            }
        }
    }

    private fun readBody(body: InputStream, maxBytes: Int, cancelled: () -> Boolean): FetchResult {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(CHUNK_BYTES)
        var total = 0L
        try {
            while (true) {
                if (cancelled()) return FetchResult.Offline
                val n = body.read(buffer)
                if (n < 0) break
                total += n
                if (total > maxBytes) return FetchResult.Failed(FetchFailure.TOO_LARGE)
                out.write(buffer, 0, n)
            }
        } catch (_: IOException) {
            return FetchResult.Offline
        } catch (_: RuntimeException) {
            return FetchResult.Failed(FetchFailure.HTTP_ERROR)
        }
        return FetchResult.Ok(out.toByteArray())
    }
}
