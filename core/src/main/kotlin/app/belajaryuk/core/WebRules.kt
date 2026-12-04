package app.belajaryuk.core

import java.net.URI
import java.net.URLDecoder

/** What a session lets the browser and the player open. */
data class WebAllow(
    val sites: Set<String> = emptySet(),
    val google: Boolean = false,
    val youtube: List<YouTubeItem> = emptyList(),
) {
    val isEmpty: Boolean get() = sites.isEmpty() && !google && youtube.isEmpty()

    fun youTubeAllow(): YouTubeAllow {
        val (playlists, videos) = youtube.partition { it.isPlaylist }
        return YouTubeAllow(videos.map { it.id }.toSet(), playlists.map { it.id }.toSet())
    }
}

/** What a typed site name registers. */
sealed interface DomainRegistration {
    data class Site(val domain: String, val broad: Boolean) : DomainRegistration
    data object Google : DomainRegistration
    data object YouTube : DomainRegistration
    data object Invalid : DomainRegistration
}

sealed interface PageDecision {
    data class Load(val url: String) : PageDecision
    data class Play(val play: YouTubeDecision) : PageDecision
    data object Block : PageDecision
}

// Proposal: country search pages such as google.co.id are not covered, so the Google button opens this one.
const val GOOGLE_HOME_URL = "https://www.google.com/"

// Second-level labels under which a two-letter ending is shared by unrelated owners, as in co.id.
private val BROAD_SECOND_LEVELS =
    "co com ac or go sch web my biz net org gov edu mil ne".split(' ').toSet()
private val COUNTRY_CODE = Regex("[a-z]{2}")
private val PLAIN_HTTP = Regex("^http://", RegexOption.IGNORE_CASE)

private fun String.asHttps(): String = replaceFirst(PLAIN_HTTP, "https://")

/** True when the domain covers a whole ending, not one owner's site. */
fun isBroadDomain(domain: String): Boolean {
    val labels = domain.split('.')
    return labels.size == 2 && labels[0] in BROAD_SECOND_LEVELS && COUNTRY_CODE.matches(labels[1])
}

fun registerDomain(input: String): DomainRegistration {
    val host = typedHost(input)
    return when {
        host == null || '.' !in host -> DomainRegistration.Invalid
        isGoogleHost(host) -> DomainRegistration.Google
        isYouTubeHost(host) -> DomainRegistration.YouTube
        else -> DomainRegistration.Site(host, isBroadDomain(host))
    }
}

/** A typed address as https with a punycode host, or null. It still has to pass [decidePage]. */
fun typedAddress(input: String): String? {
    val url = toAsciiAddress(input)?.asHttps() ?: return null
    if (!url.startsWith("https://", ignoreCase = true)) return null
    // User info means something else was typed, such as mailto:a@b.cd, which would read as a web login.
    return url.takeIf { typedHost(it)?.contains('.') == true && URI(it).rawUserInfo == null }
}

/** The gate for every navigation: YouTube only ever plays, everything else loads over https or not at all. */
fun decidePage(url: String, web: WebAllow): PageDecision {
    val target = unwrapGoogleRedirect(url.trim())
    val youTube = parseYouTube(target)
    if (youTube != null) {
        val play = decideYouTube(youTube, web.youTubeAllow())
        return if (play == YouTubeDecision.Block) PageDecision.Block else PageDecision.Play(play)
    }
    val secure = target.asHttps()
    // A wrapper inside a wrapper would pass on its inner target yet load another address.
    val allowed = unwrapGoogleRedirect(secure) == secure && isSiteAllowed(secure, web.sites, web.google)
    return if (allowed) PageDecision.Load(secure) else PageDecision.Block
}

/**
 * [decidePage] for an address a server redirected the main frame to. An http address is not upgraded
 * here: a server that sends https back to http would have the page reloaded forever.
 */
fun decideRedirect(url: String, web: WebAllow): PageDecision {
    val decision = decidePage(url, web)
    val upgradeOnly = decision is PageDecision.Load && decision.url != url && decision.url == url.asHttps()
    return if (upgradeOnly) PageDecision.Block else decision
}

/**
 * What a frame may load: an address [decidePage] loads as it is, or a registered embed. Google search and
 * consent pages never load in a frame, where they could redirect onward without the gate seeing it.
 */
fun isFrameAllowed(url: String, web: WebAllow): Boolean =
    decidePage(url, web.copy(google = false)) == PageDecision.Load(url) || isAllowedEmbed(url, web.youTubeAllow())

private val EMBED_HOSTS = setOf("youtube.com", "www.youtube.com", "youtube-nocookie.com", "www.youtube-nocookie.com")
// Parameters that make an embed play something other than the one item in its path.
private val LIST_KEYS = setOf("list", "listtype", "playlist")

/**
 * The one iframe exception: the embed player of a registered video, or of a registered playlist.
 * Strict on purpose: any extra, repeated or encoded list parameter could start something unregistered.
 */
fun isAllowedEmbed(url: String, allow: YouTubeAllow): Boolean {
    val uri = runCatching { URI(url) }.getOrNull() ?: return false
    if (uri.scheme?.lowercase() != "https" || uri.rawUserInfo != null || uri.port != -1) return false
    if (uri.host?.lowercase() !in EMBED_HOSTS) return false
    val path = uri.rawPath.orEmpty().removePrefix("/embed/").takeIf { it != uri.rawPath } ?: return false
    val params = uri.rawQuery?.split('&').orEmpty().filter { it.isNotEmpty() }.map {
        // Keys compare decoded, trimmed and in lower case, so LIST= and %6Cist= count as list=.
        val key = decodeParam(it.substringBefore('='))?.trim()?.lowercase() ?: return false
        key to (decodeParam(it.substringAfter('=', "")) ?: return false)
    }
    if (params.map { it.first }.toSet().size != params.size) return false
    val lists = params.filter { it.first in LIST_KEYS }.toMap()
    return when (path) {
        "videoseries" -> lists["list"] in allow.playlistIds && "playlist" !in lists &&
            lists["listtype"].let { it == null || it == "playlist" }
        else -> lists.isEmpty() && path in allow.videoIds
    }
}

private fun decodeParam(raw: String): String? =
    runCatching { URLDecoder.decode(raw, "UTF-8") }.getOrNull()

/** The IFrame player page, or null when there is nothing safe to play. [origin] is the app's own, never input. */
fun playerHtml(play: YouTubeDecision, origin: String): String? {
    val id = when (play) {
        is YouTubeDecision.PlayVideo -> play.videoId
        is YouTubeDecision.PlayPlaylist -> play.playlistId
        YouTubeDecision.Block -> return null
    }
    // The ID goes inside a quoted JavaScript string.
    if (!PLAYLIST_ID.matches(id)) return null
    val isPlaylist = play is YouTubeDecision.PlayPlaylist
    val video = if (isPlaylist) "" else "videoId: '$id',"
    val list = if (isPlaylist) ", listType: 'playlist', list: '$id'" else ""
    return """
        <!DOCTYPE html>
        <html><head><meta charset="utf-8">
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <style>html, body { margin: 0; height: 100%; background: #000; }</style>
        </head><body><div id="player"></div>
        <script src="https://www.youtube.com/iframe_api"></script>
        <script>
        function onYouTubeIframeAPIReady() {
          new YT.Player('player', {
            width: '100%', height: '100%', $video
            playerVars: { rel: 0, origin: '$origin'$list }
          });
        }
        </script></body></html>
    """.trimIndent()
}

fun webViewSupportsPlayer(versionName: String?): Boolean {
    val major = versionName?.substringBefore('.')?.toIntOrNull() ?: return false
    return major >= CoreConfig.MIN_WEBVIEW_MAJOR
}
