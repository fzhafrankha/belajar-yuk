package app.belajaryuk.android.data

import app.belajaryuk.core.CoreConfig
import app.belajaryuk.core.Note
import app.belajaryuk.core.Scan
import app.belajaryuk.core.isNoteId
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** The server answered [status] with `{"error":[error]}`, or with something that could not be read. */
class ApiException(val status: Int, val error: String?) : IOException("HTTP $status ${error.orEmpty()}")

/** No account, or the server ended the session: the refresh token was refused. */
class SignedOutException : IOException("Signed out")

sealed interface Analysis {
    data object Waiting : Analysis
    data class Done(val scan: Scan) : Analysis
    data object Failed : Analysis
}

/** [more]: the server has further pages; ask again with since = [seq]. */
class SyncReply(val seq: Long, val notes: List<Note>, val more: Boolean = false)

private class Reply(val status: Int, val body: ByteArray) {
    val json: JSONObject? get() = runCatching { JSONObject(String(body)) }.getOrNull()
    val error: String? get() = json?.let { o -> runCatching { typed<String>(o, "error") }.getOrNull() }
}

private const val JSON = "application/json"
private const val JPEG = "image/jpeg"
private const val USER_AGENT = "BelajarYuk"

/**
 * The app's own server (contract in docs/superpowers/plans/2026-12-20-foto-ke-catatan-bagian2-4.md). Blocking: call off the
 * main thread. Every reply is untrusted: sizes are capped, ids checked, and broken JSON is an [ApiException], never a crash.
 * Redirects are never followed, so the bearer token only goes to [baseUrl]. Passwords and tokens are never logged.
 */
class ApiClient(baseUrl: String, private val auth: AuthStore) {
    private val base = baseUrl.trimEnd('/')

    fun googleEnabled(): Boolean = parse(expect(send("GET", "/config"), 200)) { typed(it, "google") }

    fun register(email: String, password: String) {
        expect(send("POST", "/auth/register", JSONObject().put("email", email).put("password", password).put("adult", true)), 201)
    }

    fun login(email: String, password: String): Account =
        account(expect(send("POST", "/auth/login", JSONObject().put("email", email).put("password", password)), 200), email, google = false)

    fun forgot(email: String) {
        expect(send("POST", "/auth/forgot", JSONObject().put("email", email)), 200)
    }

    /** Opened in the browser. [adult] only when the person declared it: Google sign-in can create the account. */
    fun googleStartUrl(challenge: String, adult: Boolean): String =
        "$base/auth/google/start?challenge=${URLEncoder.encode(challenge, "UTF-8")}" + if (adult) "&adult=1" else ""

    fun googleExchange(code: String, verifier: String): Account =
        account(expect(send("POST", "/auth/google/exchange", JSONObject().put("code", code).put("verifier", verifier)), 200), null, google = true)

    /** Ends the session on the server; the caller forgets it here whatever the answer. */
    fun logout() {
        val account = auth.account ?: return
        send("POST", "/auth/logout", JSONObject().put("refreshToken", account.refreshToken))
    }

    /** [password] for an email account, null for a Google one. */
    fun deleteAccount(password: String?) {
        expect(authed("DELETE", "/account", JSONObject().apply { password?.let { put("password", it) } }), 204)
    }

    fun sync(since: Long, notes: List<Note>): SyncReply {
        val body = JSONObject().put("since", since).put("notes", JSONArray(notes.map(NoteJson::encode)))
        return parse(expect(authed("POST", "/sync", body), 200)) { o ->
            val seq = typed<Number>(o, "seq").toLong().also { require(it >= 0) }
            val array = o.getJSONArray("notes")
            // A broken note is left out, not the whole reply.
            val more = if (o.has("more")) typed<Boolean>(o, "more") else false
            SyncReply(seq, (0 until array.length()).mapNotNull { i -> array.optJSONObject(i)?.let(NoteJson::decode) }, more)
        }
    }

    fun putImage(id: String, jpeg: ByteArray) {
        require(isNoteId(id))
        expect(authed("PUT", "/images/$id", jpeg, JPEG), 204)
    }

    /** Only a JPEG within [CoreConfig.API_MAX_IMAGE_BYTES] is returned. */
    fun getImage(id: String): ByteArray {
        require(isNoteId(id))
        val bytes = expect(authed("GET", "/images/$id", max = CoreConfig.API_MAX_IMAGE_BYTES), 200).body
        if (!isJpeg(bytes)) throw ApiException(200, "not_jpeg")
        return bytes
    }

    /** Returns the job id; `quota_exceeded` and `too_large` come as [ApiException]. */
    fun startAnalysis(jpeg: ByteArray): String =
        parse(expect(authed("POST", "/analyses", jpeg, JPEG), 202)) { o -> typed<String>(o, "jobId").also { require(isNoteId(it)) } }

    fun analysis(jobId: String): Analysis {
        require(isNoteId(jobId))
        return parse(expect(authed("GET", "/analyses/$jobId"), 200)) { o ->
            when (typed<String>(o, "status")) {
                "queued", "running" -> Analysis.Waiting
                // A scan that does not read as one counts as a failed analysis.
                "done" -> NoteJson.decodeScan(o.getJSONObject("scan"))?.let(Analysis::Done) ?: Analysis.Failed
                "failed" -> Analysis.Failed
                else -> throw IllegalArgumentException("status")
            }
        }
    }

    private fun account(reply: Reply, email: String?, google: Boolean): Account = parse(reply) { o ->
        Account(typed(o, "userId"), typed(o, "accessToken"), typed(o, "refreshToken"), email, google).also {
            require(isNoteId(it.userId) && isToken(it.accessToken) && isToken(it.refreshToken))
        }
    }

    /** Sends with the access token; on `unauthorized` refreshes once and sends again. */
    private fun authed(method: String, path: String, body: Any? = null, type: String = JSON, max: Int = CoreConfig.API_MAX_JSON_BYTES): Reply {
        val used = auth.account?.accessToken ?: throw SignedOutException()
        val first = send(method, path, body, type, used, max)
        if (!isExpired(first)) return first
        return send(method, path, body, type, refreshAfter(used), max)
    }

    /**
     * One refresh at a time in the whole app: the server ends the session when a refresh token is used twice. A caller that
     * waited here finds the token already replaced and only sends again.
     */
    private fun refreshAfter(used: String): String = synchronized(REFRESH_LOCK) {
        val current = auth.account ?: throw SignedOutException()
        if (current.accessToken != used) return current.accessToken
        val reply = send("POST", "/auth/refresh", JSONObject().put("refreshToken", current.refreshToken))
        when {
            reply.status == 200 -> {
                val next = account(reply, current.email, current.google)
                auth.replaceTokens(next.accessToken, next.refreshToken)
                next.accessToken
            }
            // Refused: the session is over. Notes stay on the phone under their owner, for when the person signs in again.
            // Only 401: a 429 from the per-address limit is no reason to end the session.
            reply.status == HttpURLConnection.HTTP_UNAUTHORIZED -> {
                auth.expire()
                throw SignedOutException()
            }
            else -> throw ApiException(reply.status, reply.error)
        }
    }

    private fun isExpired(reply: Reply) = reply.status == 401 && reply.error == "unauthorized"

    private fun expect(reply: Reply, status: Int): Reply =
        if (reply.status == status) reply else throw ApiException(reply.status, reply.error)

    private fun <T> parse(reply: Reply, read: (JSONObject) -> T): T =
        runCatching { read(reply.json!!) }.getOrElse { throw ApiException(reply.status, "bad_reply") }

    private fun send(
        method: String,
        path: String,
        body: Any? = null,
        type: String = JSON,
        token: String? = null,
        max: Int = CoreConfig.API_MAX_JSON_BYTES,
    ): Reply {
        val bytes = when (body) {
            null -> null
            is ByteArray -> body
            else -> body.toString().toByteArray()
        }
        val conn = URL(base + path).openConnection() as HttpURLConnection
        try {
            conn.instanceFollowRedirects = false
            conn.useCaches = false
            conn.connectTimeout = CoreConfig.API_CONNECT_TIMEOUT_MS
            conn.readTimeout = CoreConfig.API_READ_TIMEOUT_MS
            conn.requestMethod = method
            conn.setRequestProperty("User-Agent", USER_AGENT)
            token?.let { conn.setRequestProperty("Authorization", "Bearer $it") }
            if (bytes != null) {
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", type)
                conn.outputStream.use { it.write(bytes) }
            }
            val status = conn.responseCode
            val stream = if (status >= HttpURLConnection.HTTP_BAD_REQUEST) conn.errorStream else conn.inputStream
            return Reply(status, stream?.use { readCapped(it, max) } ?: ByteArray(0))
        } finally {
            conn.disconnect()
        }
    }

    private fun readCapped(input: InputStream, max: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(CHUNK_BYTES)
        while (true) {
            val n = input.read(buffer)
            if (n < 0) return out.toByteArray()
            if (out.size() + n > max) throw ApiException(0, "too_large")
            out.write(buffer, 0, n)
        }
    }

    private companion object {
        val REFRESH_LOCK = Any()
        const val CHUNK_BYTES = 8 * 1024
    }
}

fun isJpeg(bytes: ByteArray): Boolean =
    bytes.size > 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() && bytes[2] == 0xFF.toByte()
