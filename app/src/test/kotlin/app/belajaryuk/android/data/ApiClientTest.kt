package app.belajaryuk.android.data

import org.junit.After
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ApiClientTest {
    @get:Rule val folder = TemporaryFolder()
    private val server = FakeServer()
    private val auth by lazy { AuthStore(folder.newFile("auth.json")).also { it.signIn(Account("u1", "a1", "r1", "a@b.c", false)) } }
    private val api by lazy { ApiClient(server.url, auth) }

    @After fun stop() = server.close()

    private fun tokens(access: String, refresh: String) = """{"userId":"u1","accessToken":"$access","refreshToken":"$refresh"}"""

    private val emptySync = """{"seq":3,"notes":[]}"""

    @Test fun expiredAccessIsRefreshedOnceAndTheRequestSentAgain() {
        server.routes["POST /sync"] = { if (it.bearer == "a2") 200 to emptySync.toByteArray() else 401 to """{"error":"unauthorized"}""".toByteArray() }
        server.json("POST /auth/refresh") { tokens("a2", "r2") }

        assertEquals(3, api.sync(0, emptyList()).seq)

        assertEquals(1, server.count("POST /auth/refresh"))
        assertTrue("r1" in server.seen.single { it.path == "/auth/refresh" }.text)
        assertEquals("a2", auth.account?.accessToken)
        assertEquals("r2", auth.account?.refreshToken)
    }

    @Test fun aSecondUnauthorizedIsAnErrorNotAnotherRefresh() {
        server.json("POST /sync", 401) { """{"error":"unauthorized"}""" }
        server.json("POST /auth/refresh") { tokens("a2", "r2") }

        assertFailsWith<ApiException> { api.sync(0, emptyList()) }

        assertEquals(1, server.count("POST /auth/refresh"))
        assertEquals("u1", auth.userId)
    }

    @Test fun aRefusedRefreshSignsOut() {
        server.json("POST /sync", 401) { """{"error":"unauthorized"}""" }
        server.json("POST /auth/refresh", 401) { """{"error":"unauthorized"}""" }

        assertFailsWith<SignedOutException> { api.sync(0, emptyList()) }

        assertNull(auth.account)
        assertEquals("u1", auth.captureOwner) // photos taken now still belong to the account whose session ended
    }

    @Test fun moreIsReadAndMissingMeansNoMore() {
        server.json("POST /sync") { """{"seq":3,"notes":[],"more":true}""" }
        assertTrue(api.sync(0, emptyList()).more)
        server.json("POST /sync") { emptySync }
        assertEquals(false, api.sync(0, emptyList()).more)
    }

    @Test fun aRateLimitedRefreshKeepsTheSession() {
        server.json("POST /sync", 401) { """{"error":"unauthorized"}""" }
        server.json("POST /auth/refresh", 429) { """{"error":"locked"}""" }

        assertFailsWith<ApiException> { api.sync(0, emptyList()) }

        assertEquals("r1", auth.account?.refreshToken)
    }

    @Test fun wrongPasswordIsReportedWithoutRefreshing() {
        server.json("POST /auth/login", 401) { """{"error":"invalid_credentials"}""" }
        val e = assertFailsWith<ApiException> { api.login("a@b.c", "password1") }
        assertEquals("invalid_credentials", e.error)
        assertEquals(0, server.count("POST /auth/refresh"))
    }

    @Test fun loginReturnsAValidatedAccount() {
        server.json("POST /auth/login") { tokens("a9", "r9") }
        assertEquals(Account("u1", "a9", "r9", "x@y.z", false), api.login("x@y.z", "password1"))

        server.json("POST /auth/login") { """{"userId":"../etc","accessToken":"a","refreshToken":"r"}""" }
        assertFailsWith<ApiException> { api.login("x@y.z", "password1") }
        server.json("POST /auth/login") { """{"userId":"u1","accessToken":"a\r\nX: y","refreshToken":"r"}""" }
        assertFailsWith<ApiException> { api.login("x@y.z", "password1") }
    }

    @Test fun brokenRepliesAreErrorsNotCrashes() {
        for (body in listOf("not json", "{}", """{"seq":-1,"notes":[]}""", """{"seq":"1","notes":[]}""", """{"seq":1,"notes":{}}""")) {
            server.json("POST /sync") { body }
            assertFailsWith<ApiException>(body) { api.sync(0, emptyList()) }
        }
    }

    @Test fun aBrokenNoteIsLeftOutOfAGoodReply() {
        server.json("POST /sync") {
            """{"seq":5,"notes":[{"id":"../x","title":"","updatedAt":1,"blocks":[]},{"id":"n1","title":"T","updatedAt":1,"blocks":[]},7]}"""
        }
        assertEquals(listOf("n1"), api.sync(0, emptyList()).notes.map { it.id })
    }

    @Test fun anOversizedReplyIsRefused() {
        server.routes["GET /images/i1"] = { 200 to ByteArray(app.belajaryuk.core.CoreConfig.API_MAX_IMAGE_BYTES + 1) { 0xFF.toByte() } }
        assertFailsWith<ApiException> { api.getImage("i1") }
        server.routes["GET /images/i1"] = { 200 to "<html>".toByteArray() }
        assertFailsWith<ApiException> { api.getImage("i1") }
    }

    @Test fun aRedirectIsNotFollowed() {
        server.routes["POST /sync"] = { 302 to ByteArray(0) }
        assertEquals(302, assertFailsWith<ApiException> { api.sync(0, emptyList()) }.status)
        assertEquals(1, server.seen.size)
    }

    @Test fun badAnalysisRepliesAreHandled() {
        server.json("POST /analyses", 202) { """{"jobId":"../../x"}""" }
        assertFailsWith<ApiException> { api.startAnalysis(byteArrayOf(1)) }
        server.json("GET /analyses/j1") { """{"status":"done","scan":{"title":"t","topics":[{"name":"n","items":[{"text":"x","box":[0.5,0.5,0.9,0.1]}]}]}}""" }
        assertEquals(Analysis.Failed, api.analysis("j1"))
        server.json("GET /analyses/j1") { """{"status":"weird"}""" }
        assertFailsWith<ApiException> { api.analysis("j1") }
    }
}
