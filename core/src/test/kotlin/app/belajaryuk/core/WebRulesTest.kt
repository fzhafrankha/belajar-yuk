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
    @Test fun aRedirectIsNotUpgradedToHttpsAgain() {
        // A server sending https back to http would otherwise be reloaded forever.
        assertEquals(PageDecision.Block, decideRedirect("http://example.org/a", web))
        assertEquals(PageDecision.Block, decideRedirect("HTTP://example.org/a", web))
        // Typed or linked, the same address is still upgraded.
        assertEquals(PageDecision.Load("https://example.org/a"), decidePage("http://example.org/a", web))
        // Any other redirect is decided as a page.
        assertEquals(PageDecision.Load("https://example.org/a"), decideRedirect("https://example.org/a", web))
        assertEquals(PageDecision.Load("https://example.org/a"),
            decideRedirect("https://www.google.com/url?q=https://example.org/a", web))
        assertEquals(PageDecision.Play(YouTubeDecision.PlayVideo(v)), decideRedirect("https://youtu.be/$v", web))
        assertEquals(PageDecision.Block, decideRedirect("https://bad.example/", web))
    }
    @Test fun framesNeverHoldGoogleSearchOrConsentPages() {
        val google = web.copy(google = true)
        for (page in listOf("https://www.google.com/search?q=a", "https://www.google.com/", "https://google.com/",
                            "https://consent.google.com/m?continue=https://www.google.com/")) {
            assertFalse(isFrameAllowed(page, google), page)
            // As the page itself they still load.
            assertEquals(PageDecision.Load(page), decidePage(page, google), page)
        }
        assertTrue(isFrameAllowed("https://a.example.org/x", google))
        assertTrue(isFrameAllowed("https://www.youtube.com/embed/$v", google))
        assertFalse(isFrameAllowed("https://www.youtube.com/embed/aaaaaaaaaaa", google))
        assertFalse(isFrameAllowed("http://example.org/", google))
        assertFalse(isFrameAllowed("https://www.google.com/url?q=https://example.org/a", google))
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
    @Test fun broadSiteNeverOpensGoogleSearch() {
        val broad = WebAllow(sites = setOf("co.id", "com.au"))
        for (search in listOf("https://www.google.co.id/search?q=a", "https://www.google.com.au/",
                              "https://google.co.id./", "https://www.www.google.com.au/")) {
            assertEquals(PageDecision.Block, decidePage(search, broad), search)
            assertEquals(PageDecision.Block, decidePage(search, broad.copy(google = true)), search)
        }
        assertEquals(PageDecision.Load("https://www.google.com/search?q=a"),
            decidePage("https://www.google.com/search?q=a", broad.copy(google = true)))
        assertEquals(PageDecision.Load("https://toko.co.id/"), decidePage("https://toko.co.id/", broad))
        assertEquals(PageDecision.Load("https://scholar.google.com/"),
            decidePage("https://scholar.google.com/", WebAllow(sites = setOf("scholar.google.com"))))
    }
    @Test fun hostInsideAGoogleDomainNeedsAnEntryInsideIt() {
        val broad = WebAllow(sites = setOf("co.id"))
        for (host in listOf("images.google.co.id", "news.google.co.id", "scholar.google.co.id",
                            "a.m.google.co.id", "www.google.co.id", "google.co.id", "IMAGES.Google.CO.ID."))
            assertEquals(PageDecision.Block, decidePage("https://$host/search?q=a", broad), host)
        // An entry inside another Google domain does not count.
        assertFalse(hostAllowed("https://images.google.co.id/", setOf("co.id", "scholar.google.com")))
        for ((host, entry) in listOf("scholar.google.com" to "scholar.google.com",
                                     "a.scholar.google.com" to "scholar.google.com",
                                     "images.google.co.id" to "images.google.co.id",
                                     "notgoogle.co.id" to "co.id",
                                     "google.contoh.co.id" to "co.id"))
            assertEquals(PageDecision.Load("https://$host/"),
                decidePage("https://$host/", WebAllow(sites = setOf(entry))), host)
    }
    @Test fun typedAddressRefusesUserInfo() {
        for (bad in listOf("mailto:a@b.cd", "mailto:a@b.c", "sip:a@b.c", "xmpp:a@b.c", "skype:a@b.c",
                           "a@example.org", "https://a:b@example.org/", "@example.org"))
            assertNull(typedAddress(bad), bad)
        assertEquals("https://example.org:8080", typedAddress("example.org:8080"))
        assertEquals("https://example.org/a@b?c=d@e", typedAddress("example.org/a@b?c=d@e"))
    }
    @Test fun typedAddressKeepsSchemesApart() {
        assertEquals("https://example.org/?u=https://bad.example", typedAddress("example.org/?u=https://bad.example"))
        for (bad in listOf("intent://example.org", "file:///a.b", "javascript:alert(1)", "dua kata.com"))
            assertNull(typedAddress(bad), bad)
    }
    @Test fun iframeEmbedOnlyForTheRegisteredItemAlone() {
        val allow = YouTubeAllow(videoIds = setOf(v), playlistIds = setOf("PL1"))
        for (ok in listOf("https://www.youtube.com/embed/$v", "https://www.youtube-nocookie.com/embed/$v?rel=0&start=5",
                          "https://www.youtube.com/embed/videoseries?list=PL1",
                          "https://www.youtube.com/embed/videoseries?listType=playlist&list=PL1"))
            assertTrue(isAllowedEmbed(ok, allow), ok)
        for (bad in listOf(
            "https://www.youtube.com/embed/dQw4w9WgXcQ",
            "https://www.youtube.com/watch?v=$v",
            "http://www.youtube.com/embed/$v",
            "https://m.youtube.com/embed/$v",
            "https://www.youtube.com:444/embed/$v",
            "https://www.youtube.com/embed/$v/x",
            "https://www.youtube.com/embed/$v?list=",
            "https://www.youtube.com/embed/$v?list=PL1",
            "https://www.youtube.com/embed/$v?listType=user_uploads&list=jawed",
            "https://www.youtube.com/embed/$v?playlist=dQw4w9WgXcQ",
            "https://www.youtube.com/embed/$v?%6Cist=PLx",
            "https://www.youtube.com/embed/$v?LIST=PLx",
            "https://www.youtube.com/embed/$v?rel=0&rel=1",
            "https://www.youtube.com/embed/$v?a=%zz",
            "https://www.youtube.com/embed/videoseries",
            "https://www.youtube.com/embed/videoseries?list=",
            "https://www.youtube.com/embed/videoseries?list=PL2",
            "https://www.youtube.com/embed/videoseries?list=PL1&list=PL2",
            "https://www.youtube.com/embed/videoseries?list=PL1&%6Cist=PL2",
            "https://www.youtube.com/embed/videoseries?listType=user_uploads&list=PL1",
            "https://www.youtube.com/embed/videoseries?list=PL1&playlist=$v",
            "https://example.org/embed/$v"))
            assertFalse(isAllowedEmbed(bad, allow), bad)
    }
}
