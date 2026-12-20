package app.belajaryuk.android.data

import app.belajaryuk.core.CoreConfig
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AuthStoreTest {
    @get:Rule val folder = TemporaryFolder()

    private fun store() = AuthStore(java.io.File(folder.root, "account/auth.json"))

    @Test fun challengeMatchesTheRfc7636Example() {
        assertEquals("E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM", pkceChallenge("dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk"))
    }

    @Test fun onlyAPlainAuthLinkGivesACode() {
        assertEquals(AuthRedirect.Code("abc-123_x.y~"), parseAuthRedirect("belajaryuk://auth?code=abc-123_x.y~"))
        assertEquals(AuthRedirect.Failed("adult_required"), parseAuthRedirect("belajaryuk://auth?error=adult_required"))
        assertEquals(AuthRedirect.Failed("google_failed"), parseAuthRedirect("belajaryuk://auth?error=%3Cb%3E"))
        for (link in listOf(
            null, "", "belajaryuk://auth", "belajaryuk://auth?code=", "belajaryuk://other?code=a", "https://auth?code=a",
            "belajaryuk://auth/x?code=a", "belajaryuk://auth?code=a&next=b", "belajaryuk://auth?code=a%0A", "belajaryuk://auth?code=a#f",
            "belajaryuk://auth?token=a",
        )) assertNull(parseAuthRedirect(link), link)
    }

    @Test fun theVerifierIsUsedOnceAndOnlyWhileFresh() {
        val store = store()
        val challenge = store.newGoogleVerifier(now = 1_000)
        val verifier = store.takeGoogleVerifier(now = 2_000)
        assertEquals(challenge, verifier?.let(::pkceChallenge))
        assertNull(store.takeGoogleVerifier(now = 2_000))

        store.newGoogleVerifier(now = 1_000)
        assertNull(store().takeGoogleVerifier(now = 1_000 + CoreConfig.GOOGLE_SIGN_IN_TTL_MS + 1))
    }

    @Test fun tokensSurviveANewInstanceAndSignOutForgetsAll() {
        store().signIn(Account("u1", "a", "r", null, true))
        store().replaceTokens("a2", "r2")
        store().setSeq(9)
        store().markSent("i1")
        assertEquals(Account("u1", "a2", "r2", null, true), store().account)
        assertEquals(9, store().seq)
        assertEquals(setOf("i1"), store().sentImages())

        store().signOut()
        assertNull(store().account)
        assertEquals(0, store().seq)
        assertEquals(emptySet(), store().sentImages())
    }
}
