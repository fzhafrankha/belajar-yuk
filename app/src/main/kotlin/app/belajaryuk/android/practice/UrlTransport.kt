package app.belajaryuk.android.practice

import app.belajaryuk.core.CoreConfig
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

private const val HTTP_OK = 200
private const val USER_AGENT = "BelajarYuk"

/** Never follows a redirect: [PackFetcher] checks every hop itself. [body] is null unless the status is 200. */
class TransportResponse(val code: Int, val location: String?, val body: InputStream?, val contentType: String? = null)

interface PackTransport {
    @Throws(IOException::class)
    fun get(url: String): TransportResponse
}

/**
 * Plain GET over [HttpURLConnection]. Sends no cookies, no credentials and nothing about the user: only the
 * generic user agent. Not unit tested (no network in unit tests); it is exercised on a device.
 */
class UrlTransport : PackTransport {
    override fun get(url: String): TransportResponse {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.instanceFollowRedirects = false
            conn.useCaches = false
            conn.connectTimeout = CoreConfig.PRACTICE_CONNECT_TIMEOUT_MS
            conn.readTimeout = CoreConfig.PRACTICE_READ_TIMEOUT_MS
            conn.requestMethod = "GET"
            conn.setRequestProperty("User-Agent", USER_AGENT)
            val code = conn.responseCode
            if (code != HTTP_OK) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                return TransportResponse(code, location, null)
            }
            val body = object : FilterInputStream(conn.inputStream) {
                override fun close() {
                    try { super.close() } finally { conn.disconnect() }
                }
            }
            return TransportResponse(code, null, body, conn.contentType)
        } catch (e: Exception) {
            conn.disconnect()
            throw e
        }
    }
}
