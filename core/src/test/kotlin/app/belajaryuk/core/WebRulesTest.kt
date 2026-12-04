package app.belajaryuk.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WebRulesTest {
    private val v = "jNQXAC9IVRw"
    private val web = WebAllow(sites = setOf("example.org"), youtube = listOf(YouTubeItem(v, false)))

    @Test fun allowedSiteAndSubdomainLoad() {
        assertEquals(PageDecision.Load("https://a.example.org/x"), decidePage("https://a.example.org/x", web))
        assertEquals(PageDecision.Load("https://example.org/"), decidePage("http://example.org/", web))
        assertEquals(PageDecision.Block, decidePage("https://notexample.org/", web))
    }
    @Test fun googleWrapperLoadsItsTargetOrIsBlocked() {
        assertEquals(PageDecision.Load("https://example.org/a"),
            decidePage("https://www.google.com/url?q=https://example.org/a", web))
        assertEquals(PageDecision.Block, decidePage("https://www.google.com/url?q=https://bad.example/", web))
    }
    @Test fun googleSearchOnlyWhenChosen() {
        assertEquals(PageDecision.Block, decidePage("https://www.google.com/search?q=a", web))
        assertEquals(PageDecision.Load("https://www.google.com/search?q=a"),
            decidePage("https://www.google.com/search?q=a", web.copy(google = true)))
        assertEquals(PageDecision.Block, decidePage("https://accounts.google.com/", web.copy(google = true)))
    }
    @Test fun youTubeNeverLoadsAsAPage() {
        assertEquals(PageDecision.Play(YouTubeDecision.PlayVideo(v)), decidePage(" https://youtu.be/$v ", web))
        for (bad in listOf("https://youtu.be/aaaaaaaaaaa", "https://youtube.com/shorts/$v",
                           "https://youtube.com/@jawed", "https://www.youtube.com/", "https://youtubekids.com/"))
            assertEquals(PageDecision.Block, decidePage(bad, web.copy(sites = web.sites + "youtube.com")), bad)
    }
    @Test fun onlyWebAddressesLoad() {
        for (bad in listOf("intent://example.org#Intent;end", "market://details?id=a", "tel:123",
                           "file:///sdcard/a", "data:text/html,a", "javascript:alert(1)", "about:blank", ""))
            assertEquals(PageDecision.Block, decidePage(bad, web), bad)
    }
    @Test fun domainRegistration() {
        assertEquals(DomainRegistration.Site("example.org", false), registerDomain("https://www.example.org/a"))
        assertEquals(DomainRegistration.Site("co.id", true), registerDomain("co.id"))
        assertEquals(DomainRegistration.Site("xn--e1afmkfd.xn--p1ai", false), registerDomain("пример.рф"))
        assertEquals(DomainRegistration.Google, registerDomain("google.co.id"))
        assertEquals(DomainRegistration.YouTube, registerDomain("youtu.be"))
        assertEquals(DomainRegistration.Invalid, registerDomain("halo"))
    }
    @Test fun typedAddresses() {
        assertEquals("https://example.org/a", typedAddress(" example.org/a "))
        assertEquals("https://example.org/", typedAddress("http://example.org/"))
        assertEquals("https://xn--e1afmkfd.xn--p1ai", typedAddress("пример.рф"))
        assertNull(typedAddress("  "))
        assertNull(typedAddress("halo"))
        assertTrue(isBroadDomain("co.id"))
        assertFalse(isBroadDomain("example.org"))
    }
    @Test fun playerPageCarriesOnlyTheChosenId() {
        val html = checkNotNull(playerHtml(YouTubeDecision.PlayVideo(v), "https://app.belajaryuk.android"))
        assertTrue("videoId: '$v'" in html && "rel: 0" in html && "origin: 'https://app.belajaryuk.android'" in html)
        assertNull(playerHtml(YouTubeDecision.Block, "https://a"))
        assertNull(playerHtml(YouTubeDecision.PlayVideo("a'b"), "https://a"))
    }
    @Test fun oldWebViewCannotPlay() {
        assertTrue(webViewSupportsPlayer("124.0.6367.219"))
        assertFalse(webViewSupportsPlayer("58.0.3029.125"))
        assertFalse(webViewSupportsPlayer(null))
        assertFalse(webViewSupportsPlayer("beta"))
    }

    @Test fun loadedAddressIsAlwaysTheCheckedOne() {
        val inner = "https%3A%2F%2Fwww.google.com%2Furl%3Fq%3Dhttps%3A%2F%2Fexample.org%2Fa"
        val doubled = "https://www.google.com/url?q=$inner"
        assertEquals(PageDecision.Block, decidePage(doubled, web))
        assertEquals(PageDecision.Block, decidePage(doubled, web.copy(google = true)))
        for (hostile in listOf("https://example.org@bad.example/", "https://bad.example\\@example.org/",
                               "https://bad.example#@example.org", "//example.org/", "http:example.org"))
            assertEquals(PageDecision.Block, decidePage(hostile, web), hostile)
    }
    @Test fun playlistPlayerPage() {
        val html = checkNotNull(playerHtml(YouTubeDecision.PlayPlaylist("PL_a-1"), "https://a"))
        assertTrue("listType: 'playlist', list: 'PL_a-1'" in html)
        assertFalse("videoId" in html)
        assertFalse("events" in html)
        assertNull(playerHtml(YouTubeDecision.PlayPlaylist("a</script>"), "https://a"))
        assertNull(playerHtml(YouTubeDecision.PlayVideo(""), "https://a"))
    }
    @Test fun lookalikeHostsAreClassifiedAfterPunycode() {
        for (google in listOf("ｇｏｏｇｌｅ.com", "google。com", "ｗｗｗ.google.com"))
            assertEquals(DomainRegistration.Google, registerDomain(google), google)
        assertEquals(DomainRegistration.YouTube, registerDomain("ｙｏｕｔｕｂｅ.com"))
        // java.net.IDN would turn these into another domain than the one a browser opens.
        for (other in listOf("faß.de", "βόλος.gr", "a‍b.рф", "user@пример.рф", "пример..рф")) {
            assertEquals(DomainRegistration.Invalid, registerDomain(other), other)
            assertNull(typedAddress(other), other)
        }
    }
    @Test fun typedAddressKeepsSchemesApart() {
        assertEquals("https://example.org/?u=https://bad.example", typedAddress("example.org/?u=https://bad.example"))
        for (bad in listOf("intent://example.org", "file:///a.b", "javascript:alert(1)", "dua kata.com"))
            assertNull(typedAddress(bad), bad)
    }
}
