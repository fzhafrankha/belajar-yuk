package app.belajaryuk.android.ui

import app.belajaryuk.android.R
import app.belajaryuk.android.data.Codec
import app.belajaryuk.core.WebAllow
import app.belajaryuk.core.YouTubeItem
import kotlin.test.Test
import kotlin.test.assertEquals

class WebAllowAddTest {
    private val video = "https://youtu.be/jNQXAC9IVRw"

    @Test fun addsWhatRegistrationAcceptsAndSaysWhyNot() {
        var web = addSite(WebAllow(), "https://www.example.org/a").web
        web = addSite(web, "co.id").web
        web = addYouTube(web, video, "first").web
        web = addYouTube(web, video, "renamed").web
        web = addYouTube(web, "https://www.youtube.com/playlist?list=PLabc123", "").web
        assertEquals(setOf("example.org", "co.id"), web.sites)
        assertEquals(listOf(YouTubeItem("jNQXAC9IVRw", false, "renamed"), YouTubeItem("PLabc123", true)), web.youtube)
        assertEquals(4, web.entryCount)
        assertEquals(5, web.copy(google = true).entryCount)
        // The screens keep the list as this text, so nothing added may be lost in it.
        assertEquals(web, Codec.decodeWeb(Codec.encodeWeb(web)))

        assertEquals(WebAdd(web, R.string.web_site_google), addSite(web, "google.com"))
        assertEquals(WebAdd(web, R.string.web_site_youtube), addSite(web, "youtube.com"))
        assertEquals(WebAdd(web, R.string.web_site_invalid), addSite(web, "halo"))
        assertEquals(WebAdd(web, R.string.web_youtube_channel), addYouTube(web, "youtube.com/@jawed", ""))
        assertEquals(WebAdd(web, R.string.web_youtube_invalid), addYouTube(web, "example.org", ""))
    }

    @Test fun doneAddsWhatIsStillTypedAndStaysOnARefusal() {
        val start = WebAllow(sites = setOf("example.org"))
        val clip = YouTubeItem("jNQXAC9IVRw", false, "clip")
        // Blank fields add nothing, and a name without a link is no entry.
        assertEquals(PendingAdd(start), addPending(start, " ", "", "name only"))
        assertEquals(
            PendingAdd(start.copy(sites = start.sites + "wikipedia.org", youtube = listOf(clip))),
            addPending(start, "wikipedia.org", video, "clip"),
        )
        // What was accepted is kept; the refused field is reported so the editor stays open.
        assertEquals(
            PendingAdd(start.copy(sites = start.sites + "wikipedia.org"), linkRefusal = R.string.web_youtube_invalid),
            addPending(start, "wikipedia.org", "example.org", ""),
        )
        assertEquals(
            PendingAdd(start.copy(youtube = listOf(clip)), siteRefusal = R.string.web_site_google),
            addPending(start, "google.com", video, "clip"),
        )
    }
}
