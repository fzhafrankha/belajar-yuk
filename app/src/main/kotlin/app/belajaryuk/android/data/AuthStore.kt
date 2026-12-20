package app.belajaryuk.android.data

import android.content.Context
import app.belajaryuk.core.CoreConfig
import app.belajaryuk.core.isNoteId
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.URI
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

/** The signed-in account. [email] is null for a Google account, which deletes itself without a password. */
data class Account(val userId: String, val accessToken: String, val refreshToken: String, val email: String?, val google: Boolean)

private val TOKEN = Regex("[\\x21-\\x7E]{1,${CoreConfig.API_MAX_TOKEN_CHARS}}") // printable ASCII: no header injection
private val AUTH_CODE = Regex("[A-Za-z0-9._~-]{1,${CoreConfig.API_MAX_TOKEN_CHARS}}")

fun isToken(value: String): Boolean = TOKEN.matches(value)

/** PKCE (RFC 7636, S256): base64url of the SHA-256 of [verifier], without padding. */
fun pkceChallenge(verifier: String): String =
    Base64.getUrlEncoder().withoutPadding().encodeToString(MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray()))

/** What the server's Google callback sent back to the app. */
sealed interface AuthRedirect {
    data class Code(val code: String) : AuthRedirect

    /** [error] is `adult_required` or `google_failed` (any other error is read as the latter). */
    data class Failed(val error: String) : AuthRedirect
}

/** A `belajaryuk://auth?code=` or `?error=` link, or null for anything else. */
fun parseAuthRedirect(link: String?): AuthRedirect? = runCatching {
    val uri = URI(link ?: return null)
    if (uri.scheme != "belajaryuk" || uri.host != "auth" || !uri.path.isNullOrEmpty() || uri.fragment != null) return null
    val (key, value) = uri.rawQuery?.split('&')?.singleOrNull()?.split('=', limit = 2)?.takeIf { it.size == 2 } ?: return null
    when (key) {
        "code" -> value.takeIf(AUTH_CODE::matches)?.let(AuthRedirect::Code)
        "error" -> AuthRedirect.Failed(if (value == "adult_required") value else "google_failed")
        else -> null
    }
}.getOrNull()

/**
 * Tokens and sync state, as one JSON file in app-private storage ([Context.getFilesDir]); never in logs.
 * allowBackup is off and data_extraction_rules.xml excludes every domain, so the file never leaves the phone.
 * Every write goes aside and is renamed, so a rotated refresh token is never lost to a cut-off write
 * (the server takes the old one again as theft and ends the session).
 */
class AuthStore(private val file: File) {
    constructor(context: Context) : this(File(context.filesDir, "account/auth.json"))

    val account: Account?
        get() = read().let { o ->
            runCatching {
                Account(
                    typed(o, "userId"), typed(o, "accessToken"), typed(o, "refreshToken"),
                    if (o.has("email")) typed<String>(o, "email") else null, typed(o, "google"),
                )
            }.getOrNull()
        }

    val userId: String? get() = account?.userId

    /** Server sequence of the last sync; 0 before the first. */
    val seq: Long get() = runCatching { typed<Number>(read(), "seq").toLong() }.getOrDefault(0L)

    /** Starts a fresh account state: sync from the beginning, nothing marked sent. */
    fun signIn(account: Account) {
        require(isNoteId(account.userId) && isToken(account.accessToken) && isToken(account.refreshToken))
        update {
            JSONObject().put("userId", account.userId).put("accessToken", account.accessToken).put("refreshToken", account.refreshToken)
                .put("email", account.email).put("google", account.google).put("seq", 0L)
        }
    }

    fun replaceTokens(accessToken: String, refreshToken: String) {
        require(isToken(accessToken) && isToken(refreshToken))
        update { it.put("accessToken", accessToken).put("refreshToken", refreshToken) }
    }

    fun setSeq(seq: Long) = update { it.put("seq", seq) }

    fun sentImages(): Set<String> = runCatching {
        val a = read().getJSONArray("sent")
        (0 until a.length()).mapTo(HashSet()) { a.getString(it) }
    }.getOrDefault(emptySet())

    fun markSent(imageId: String) = update { it.put("sent", JSONArray(sentImages() + imageId)) }

    /** Forgets the account and its sync state; the notes are wiped by the caller. */
    fun signOut() = update { JSONObject() }

    /**
     * The server ended the session (refresh refused). Like [signOut], but photos taken from now on still belong to this
     * account, so they go when the same person signs in again and never to anyone else.
     */
    fun expire() {
        val last = captureOwner
        update { JSONObject().put("lastUserId", last) }
    }

    /** Owner of a photo taken now: the signed-in account, else the one whose session expired, else nobody. */
    val captureOwner: String?
        get() = userId ?: runCatching { typed<String>(read(), "lastUserId") }.getOrNull()

    /** Starts a Google sign-in; returns the challenge for the start link. Kept on disk: the browser may outlive this process. */
    fun newGoogleVerifier(now: Long): String {
        val bytes = ByteArray(VERIFIER_BYTES).also(SecureRandom()::nextBytes)
        val verifier = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
        update { it.put("verifier", verifier).put("verifierAt", now) }
        return pkceChallenge(verifier)
    }

    /**
     * The verifier of a sign-in this app started less than [CoreConfig.GOOGLE_SIGN_IN_TTL_MS] ago. It stays until
     * [clearGoogleVerifier] after a successful exchange, so a failed or forged link cannot use it up; an expired one is dropped.
     */
    fun googleVerifier(now: Long): String? {
        val o = read()
        val verifier = runCatching { typed<String>(o, "verifier") }.getOrNull()
        val at = runCatching { typed<Number>(o, "verifierAt").toLong() }.getOrNull()
        if (verifier != null && at != null && now >= at && now - at <= CoreConfig.GOOGLE_SIGN_IN_TTL_MS) return verifier
        if (verifier != null) clearGoogleVerifier()
        return null
    }

    fun clearGoogleVerifier() = update { it.apply { remove("verifier"); remove("verifierAt") } }

    private fun read(): JSONObject = synchronized(LOCK) { runCatching { JSONObject(file.readText()) }.getOrDefault(JSONObject()) }

    private fun update(change: (JSONObject) -> JSONObject): Unit = synchronized(LOCK) {
        val json = change(read())
        file.parentFile?.mkdirs()
        val part = File.createTempFile(file.name, UNFINISHED_SUFFIX, file.parentFile)
        try {
            FileOutputStream(part).use {
                it.write(json.toString().toByteArray())
                it.fd.sync()
            }
            Files.move(part.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE)
        } finally {
            part.delete()
        }
        Unit
    }

    companion object {
        private val LOCK = Any()
        private const val VERIFIER_BYTES = 32

        /** The last `belajaryuk://auth` link; in memory only, taken once by the account screen. */
        @Volatile var redirect: AuthRedirect? = null
    }
}
