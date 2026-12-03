package app.belajaryuk.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SiteRulesTest {
    private val sites = setOf("example.org")

    @Test fun domainInput() {
        assertEquals("example.org", normalizeDomain(" https://WWW.Example.org./a?b=1 "))
        assertEquals("scholar.google.com", normalizeDomain("scholar.google.com"))
        listOf("", "localhost", "youtube.com", "m.youtube.com", "youtu.be", "google.com", "www.google.com")
            .forEach { assertNull(normalizeDomain(it), it) }
    }
    @Test fun hostAndSubdomain() {
        assertTrue(hostAllowed("https://example.org/x", sites))
        assertTrue(hostAllowed("http://a.b.EXAMPLE.org", sites))
    }
    @Test fun lookalikesRejected() {
        listOf("https://evilexample.org", "https://example.org.evil.com", "https://example.org@evil.com",
               "https://evil.com/?u=example.org", "intent://example.org", "file:///example.org",
               "javascript:alert(1)", "https://exa mple.org", "")
            .forEach { assertFalse(hostAllowed(it, sites), it) }
    }
    @Test fun googleOnlyWhenEnabledAndOnlySearch() {
        val q = "https://www.google.com/search?q=nahwu"
        assertTrue(isSiteAllowed(q, sites, true))
        assertFalse(isSiteAllowed(q, sites, false))
        assertFalse(isSiteAllowed("https://mail.google.com/", sites, true))
        assertFalse(isSiteAllowed("https://www.google.com/maps", sites, true))
    }
    @Test fun resultLinksFollowTheirTarget() {
        assertTrue(isSiteAllowed("https://www.google.com/url?q=https%3A%2F%2Fexample.org%2Fa", sites, true))
        assertFalse(isSiteAllowed("https://www.google.com/url?q=https%3A%2F%2Fevil.com", sites, true))
    }

    @Test fun parsingTricks() {
        // Repeated "www." must not sneak the Google or YouTube hosts into the allow list.
        assertNull(normalizeDomain("www.www.google.com"))
        assertNull(normalizeDomain("www.youtube-nocookie.com"))
        assertTrue(hostAllowed("HTTPS://EXAMPLE.ORG./", sites))
        assertFalse(hostAllowed("https://evil.com\\@example.org", sites))
        assertFalse(hostAllowed("https://exa%6Dple.org", sites))

        val target = "https%3A%2F%2Fexample.org%2Fa"
        val unwrapped = "https://example.org/a"
        // Real result links often carry an empty or non-URL q next to url.
        assertEquals(unwrapped, unwrapGoogleRedirect("https://www.google.com/url?q=&url=$target"))
        assertEquals(unwrapped, unwrapGoogleRedirect("https://google.com/url?q=nahwu&url=$target"))
        // Two different targets are ambiguous, so nothing is unwrapped.
        val ambiguous = "https://www.google.com/url?q=$target&url=https%3A%2F%2Fevil.com"
        assertEquals(ambiguous, unwrapGoogleRedirect(ambiguous))
        assertFalse(isSiteAllowed(ambiguous, sites, true))
        val elsewhere = "https://evil.com/url?q=$target"
        assertEquals(elsewhere, unwrapGoogleRedirect(elsewhere))

        assertTrue(isGoogleSearchPage("https://consent.google.com/ml?continue=x"))
        assertTrue(isGoogleSearchPage("https://www.google.com"))
        assertFalse(isGoogleSearchPage("http://www.google.com/search?q=a"))
        assertFalse(isGoogleSearchPage("https://www.google.com/search/../maps"))
        assertFalse(isGoogleSearchPage("https://www.google.com.evil.com/search"))
    }
}
