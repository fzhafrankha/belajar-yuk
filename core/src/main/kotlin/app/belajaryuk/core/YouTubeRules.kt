package app.belajaryuk.core

import java.net.URI
import java.net.URISyntaxException
import java.net.URLDecoder
import java.text.Normalizer

sealed interface YouTubeTarget {
    data class Video(val id: String, val playlistId: String? = null) : YouTubeTarget
    data class Playlist(val id: String) : YouTubeTarget
    data class Channel(val key: String) : YouTubeTarget
    data object Other : YouTubeTarget
}

data class YouTubeAllow(
    val videoIds: Set<String> = emptySet(),
    val playlistIds: Set<String> = emptySet(),
)

sealed interface YouTubeDecision {
    data class PlayVideo(val videoId: String) : YouTubeDecision
    data class PlayPlaylist(val playlistId: String) : YouTubeDecision
    data object Block : YouTubeDecision
}

data class YouTubeItem(val id: String, val isPlaylist: Boolean, val label: String = "")

sealed interface YouTubeRegistration {
    data class Item(val item: YouTubeItem) : YouTubeRegistration
    data object Channel : YouTubeRegistration
    data object Invalid : YouTubeRegistration
}

private val YOUTUBE_HOSTS = setOf(
    "youtube.com", "www.youtube.com", "m.youtube.com", "music.youtube.com",
    "youtube-nocookie.com", "www.youtube-nocookie.com", "youtu.be",
)
private val VIDEO_ID = Regex("[A-Za-z0-9_-]{11}")
// Embed keywords that happen to be 11 characters long.
private val NOT_VIDEO_IDS = setOf("videoseries", "live_stream")
internal val PLAYLIST_ID = Regex("[A-Za-z0-9_-]+")
private val CHANNEL_SUBPAGES = setOf("videos", "playlists", "streams")
// A channel's uploads lists (UU, UUSH, ...) are the channel itself, which cannot be registered.
private const val UPLOADS_PLAYLIST_PREFIX = "UU"

/** False for an item [registerYouTube] could never have produced, so stored data cannot add one. */
fun isStorable(item: YouTubeItem): Boolean =
    PLAYLIST_ID.matches(item.id) && !(item.isPlaylist && item.id.startsWith(UPLOADS_PLAYLIST_PREFIX))

/** Null means "not recognised as YouTube", never "allowed". */
fun parseYouTube(url: String): YouTubeTarget? {
    val uri = try {
        URI(url)
    } catch (_: URISyntaxException) {
        return null
    }
    val scheme = uri.scheme?.lowercase()
    if (scheme != "http" && scheme != "https") return null
    val host = uri.host?.lowercase() ?: return null
    if (host !in YOUTUBE_HOSTS) return null
    if (host == "music.youtube.com") return YouTubeTarget.Other

    // Split the raw forms first: decoding earlier would turn %2F and %26 into separators.
    val path = uri.rawPath.orEmpty().split('/').filter { it.isNotEmpty() }
        .map { decodeSegment(it) ?: return YouTubeTarget.Other }
    if ("shorts" in path) return YouTubeTarget.Other

    val query = uri.rawQuery.orEmpty().split('&')
    fun param(name: String) = query.firstOrNull { it.startsWith("$name=") }?.substringAfter('=')
    val playlistId = param("list")?.takeIf { PLAYLIST_ID.matches(it) }
    fun video(id: String?) =
        if (id != null && VIDEO_ID.matches(id) && id !in NOT_VIDEO_IDS) YouTubeTarget.Video(id, playlistId)
        else YouTubeTarget.Other

    return when {
        host == "youtu.be" -> video(path.singleOrNull())
        // Before the /embed/<id> form: "videoseries" is the playlist player, not a video.
        // With another listType, "list" names a user or a search, not a playlist.
        path == listOf("playlist") ||
            path == listOf("embed", "videoseries") && param("listType").let { it == null || it == "playlist" } ->
            playlistId?.let { YouTubeTarget.Playlist(it) } ?: YouTubeTarget.Other
        path == listOf("watch") -> video(param("v"))
        path.size == 2 && (path[0] == "embed" || path[0] == "live") -> video(path[1])
        else -> channelKey(path)?.let { YouTubeTarget.Channel(it) } ?: YouTubeTarget.Other
    }
}

fun decideYouTube(target: YouTubeTarget, allow: YouTubeAllow): YouTubeDecision = when (target) {
    // A registered playlist plays the playlist itself, never the video named in the address.
    is YouTubeTarget.Video -> when {
        target.id in allow.videoIds -> YouTubeDecision.PlayVideo(target.id)
        target.playlistId != null && target.playlistId in allow.playlistIds ->
            YouTubeDecision.PlayPlaylist(target.playlistId)
        else -> YouTubeDecision.Block
    }
    is YouTubeTarget.Playlist ->
        if (target.id in allow.playlistIds) YouTubeDecision.PlayPlaylist(target.id) else YouTubeDecision.Block
    // Channels never play: their playlists are registered instead.
    is YouTubeTarget.Channel, YouTubeTarget.Other -> YouTubeDecision.Block
}

/** What a pasted link registers. A video inside a list registers the video alone. */
fun registerYouTube(input: String, label: String = ""): YouTubeRegistration {
    val url = withScheme(input)
    fun item(id: String, isPlaylist: Boolean) =
        YouTubeRegistration.Item(YouTubeItem(id, isPlaylist, label.trim()))
    return when (val target = parseYouTube(unwrapGoogleRedirect(url))) {
        is YouTubeTarget.Video -> item(target.id, isPlaylist = false)
        is YouTubeTarget.Playlist ->
            if (target.id.startsWith(UPLOADS_PLAYLIST_PREFIX)) YouTubeRegistration.Channel
            else item(target.id, isPlaylist = true)
        is YouTubeTarget.Channel -> YouTubeRegistration.Channel
        YouTubeTarget.Other, null -> YouTubeRegistration.Invalid
    }
}

/** Percent-decoded and NFC-normalised, or null if the segment is malformed or hides a slash. */
private fun decodeSegment(raw: String): String? {
    val decoded = try {
        // URLDecoder is for forms and would turn a literal + into a space.
        URLDecoder.decode(raw.replace("+", "%2B"), "UTF-8")
    } catch (_: IllegalArgumentException) {
        return null
    }
    // U+FFFD marks invalid UTF-8; different bad bytes would otherwise share one key.
    if ('/' in decoded || '\uFFFD' in decoded) return null
    return Normalizer.normalize(decoded, Normalizer.Form.NFC)
}

private fun channelKey(path: List<String>): String? {
    val first = path.firstOrNull() ?: return null
    val nameParts = when {
        first.startsWith("@") && first.length > 1 -> 1
        first == "channel" || first == "c" || first == "user" -> 2
        else -> return null
    }
    if (path.size < nameParts) return null
    val rest = path.drop(nameParts)
    if (rest.size > 1 || rest.any { it !in CHANNEL_SUBPAGES }) return null
    val key = path.take(nameParts).joinToString("/")
    return if (first == "channel") key else key.lowercase()
}
