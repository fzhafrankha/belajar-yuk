package app.belajaryuk.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class YouTubeRulesTest {
    private val v = "jNQXAC9IVRw"
    private val other = "dQw4w9WgXcQ"
    private val allow = YouTubeAllow(videoIds = setOf(v), playlistIds = setOf("PL1"))
    private fun decide(url: String) = decideYouTube(parseYouTube(url)!!, allow)

    @Test fun parsesForms() {
        listOf("https://www.youtube.com/watch?v=$v", "https://youtu.be/$v?t=3",
               "https://m.youtube.com/live/$v", "https://www.youtube-nocookie.com/embed/$v")
            .forEach { assertEquals(YouTubeTarget.Video(v), parseYouTube(it), it) }
        assertEquals(YouTubeTarget.Playlist("PL1"), parseYouTube("https://youtube.com/playlist?list=PL1"))
        assertEquals(YouTubeTarget.Channel("@jawed"), parseYouTube("https://www.youtube.com/@Jawed/videos"))
        assertEquals(YouTubeTarget.Channel("channel/UCabc"), parseYouTube("https://www.youtube.com/channel/UCabc"))
        listOf("https://www.youtube.com/", "https://www.youtube.com/results?search_query=x",
               "https://www.youtube.com/shorts/$v", "https://www.youtube.com/@jawed/shorts",
               "https://music.youtube.com/watch?v=$v", "https://www.youtube.com/watch?v=short",
               "https://www.youtube.com/playlist?list=a%26b")
            .forEach { assertEquals(YouTubeTarget.Other, parseYouTube(it), it) }
        listOf("https://youtube.com.evil.com/watch?v=$v", "intent://youtube.com/watch?v=$v", "not a url")
            .forEach { assertNull(parseYouTube(it), it) }
    }
    @Test fun registeredItemsPlay() {
        assertEquals(YouTubeDecision.PlayVideo(v), decide("https://youtu.be/$v"))
        assertEquals(YouTubeDecision.PlayPlaylist("PL1"), decide("https://youtube.com/playlist?list=PL1"))
        assertEquals(YouTubeDecision.Block, decide("https://youtube.com/@Jawed"))
    }
    @Test fun everythingElseBlocked() {
        listOf("https://youtu.be/$other", "https://youtube.com/playlist?list=PL2",
               "https://youtube.com/@other", "https://youtube.com/")
            .forEach { assertEquals(YouTubeDecision.Block, decide(it), it) }
    }
    @Test fun allowedPlaylistNeverUnlocksArbitraryVideo() {
        assertEquals(YouTubeDecision.PlayPlaylist("PL1"),
                     decide("https://www.youtube.com/watch?v=$other&list=PL1&index=3"))
    }
    @Test fun arabicHandleRawOrEncoded() {
        val raw = parseYouTube("https://www.youtube.com/@نحو")
        val enc = parseYouTube("https://www.youtube.com/@%D9%86%D8%AD%D9%88")
        assertEquals(YouTubeTarget.Channel("@نحو"), raw)
        assertEquals(raw, enc)
    }
    // Extra to the brief: lock bypass attempts.
    @Test fun bypassTricksFailClosed() {
        listOf("https://www.youtube.com/%73horts/$v", "https://www.youtube.com/@jawed%2Fshorts",
               "https://www.youtube.com/@jawed/videos/x", "https://www.youtube.com/@",
               "https://www.youtube.com/@%FF", "https://www.youtube.com/@%zz",
               "https://youtu.be/$v/x", "https://www.youtube.com/watch?v=${v}x")
            .forEach { assertNotAllowed(it) }
        listOf("https://youtube.com@evil.com/watch?v=$v", "https://evil.com\\@youtube.com/watch?v=$v")
            .forEach { assertNull(parseYouTube(it), it) }
    }
    private fun assertNotAllowed(url: String) {
        val target = parseYouTube(url)
        if (target != null) assertEquals(YouTubeTarget.Other, target, url)
    }

    @Test fun playerKeywordsAreNotVideoIds() {
        listOf("https://www.youtube.com/embed/videoseries", "https://www.youtube.com/live/videoseries?list=PL1",
               "https://www.youtube.com/embed/live_stream?channel=UCabc",
               "https://www.youtube.com/watch?v=videoseries", "https://youtu.be/live_stream")
            .forEach { assertEquals(YouTubeTarget.Other, parseYouTube(it), it) }
    }
    @Test fun registeredVideoWithUnregisteredListPlaysTheVideo() {
        assertEquals(YouTubeDecision.PlayVideo(v), decide("https://www.youtube.com/watch?v=$v&list=PL2"))
    }
    @Test fun malformedListIsDroppedFromVideo() {
        assertEquals(YouTubeTarget.Video(v), parseYouTube("https://www.youtube.com/watch?v=$v&list=a%26b"))
    }

    @Test fun videoseriesEmbedIsItsPlaylist() = assertEquals(
        YouTubeTarget.Playlist("PL1"), parseYouTube("https://www.youtube.com/embed/videoseries?list=PL1"))
    @Test fun registrationTakesPastedLinks() {
        val video = YouTubeRegistration.Item(YouTubeItem(v, isPlaylist = false, label = "Bab 1"))
        assertEquals(video, registerYouTube("  youtu.be/$v?si=abc ", " Bab 1 "))
        assertEquals(video, registerYouTube("https://www.google.com/url?q=https://youtu.be/$v", "Bab 1"))
        // Pasted without a scheme: the "://" inside the query is not the link's own scheme.
        assertEquals(video, registerYouTube("google.com/url?q=https://youtu.be/$v", "Bab 1"))
        assertEquals(YouTubeRegistration.Item(YouTubeItem(v, false)), registerYouTube("https://www.youtube.com/watch?v=$v&list=PL1"))
        assertEquals(YouTubeRegistration.Item(YouTubeItem("PL1", true)), registerYouTube("https://www.youtube.com/playlist?list=PL1"))
    }
    @Test fun registrationRefusesChannelsShortsAndOthers() {
        assertEquals(YouTubeRegistration.Channel, registerYouTube("https://youtube.com/@jawed"))
        for (bad in listOf("https://youtube.com/shorts/$v", "https://example.com/watch?v=$v", "halo", ""))
            assertEquals(YouTubeRegistration.Invalid, registerYouTube(bad), bad)
    }
    @Test fun videoseriesOfAnotherListTypeIsNotAPlaylist() {
        listOf("listType=user_uploads&list=tedtalksdirector", "listType=search&list=cats").forEach {
            val url = "https://www.youtube.com/embed/videoseries?$it"
            assertEquals(YouTubeTarget.Other, parseYouTube(url), url)
            assertEquals(YouTubeRegistration.Invalid, registerYouTube(url), url)
        }
        assertEquals(YouTubeTarget.Playlist("PL1"),
                     parseYouTube("https://www.youtube.com/embed/videoseries?listType=playlist&list=PL1"))
    }
    @Test fun registrationTreatsUploadsListsAsChannels() {
        listOf("https://www.youtube.com/playlist?list=UUAuUUnT6oDeKwE6v1NGQxug",
               "https://www.youtube.com/embed/videoseries?list=UUabc",
               "https://www.youtube.com/playlist?list=UUSHAuUUnT6oDeKwE6v1NGQxug")
            .forEach { assertEquals(YouTubeRegistration.Channel, registerYouTube(it), it) }
        assertEquals(YouTubeRegistration.Item(YouTubeItem(v, false)),
                     registerYouTube("https://www.youtube.com/watch?v=$v&list=UUabc"))
    }
}
