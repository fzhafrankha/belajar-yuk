package app.belajaryuk.core

import java.net.IDN
import java.net.URI
import java.net.URLDecoder

private val youtubeDomains =
    listOf("youtube.com", "youtu.be", "youtube-nocookie.com", "youtubekids.com", "youtube.googleapis.com")
// google.com and country domains such as google.de, google.co.id, google.com.au, google.cat.
private val googleCountryHost = Regex("google\\.(com|cat|[a-z]{2}|com?\\.[a-z]{2})")
private val googleAliasHosts = setOf("ipv4.google.com", "ipv6.google.com", "encrypted.google.com", "www2.google.com")
private val googleSearchHosts = setOf("google.com", "www.google.com")
private const val GOOGLE_CONSENT_HOST = "consent.google.com"
private val googleSearchPaths = setOf("", "/", "/search")
private val leadingWww = Regex("^(www\\.)+")
// Anchored: a "://" further in, as in a redirect's query, is not the link's own scheme.
private val leadingScheme = Regex("^[A-Za-z][A-Za-z0-9+.-]*://")
// java.net.IDN (IDNA2003) rewrites or drops these, naming another domain than the one a browser opens.
private const val IDN_DEVIATIONS = "ßẞς\u200C\u200D"

private fun parse(url: String): URI? = runCatching { URI(url) }.getOrNull()

private val URI.cleanHost: String? get() = host?.lowercase()?.removeSuffix(".")

private fun URI.hasScheme(vararg allowed: String): Boolean = scheme?.lowercase() in allowed

private fun String.isWithin(domain: String): Boolean = this == domain || endsWith(".$domain")

internal fun isYouTubeHost(host: String): Boolean = youtubeDomains.any { host.isWithin(it) }

internal fun isGoogleHost(host: String): Boolean = googleCountryHost.matches(host) || host in googleAliasHosts

/** The Google domain [host] is or sits under, such as google.co.id for images.google.co.id. */
private fun googleDomainOf(host: String): String? =
    generateSequence(host) { it.substringAfter('.', "").ifEmpty { null } }
        .firstOrNull { googleCountryHost.matches(it) }

/** Typed or pasted text as an address: https is added when it names no scheme of its own. */
internal fun withScheme(input: String): String {
    val text = input.trim()
    return if (leadingScheme.containsMatchIn(text)) text else "https://$text"
}

/** [withScheme] with a non-Latin host as punycode, which java.net.URI needs; null if it cannot convert. */
internal fun toAsciiAddress(input: String): String? {
    val url = withScheme(input)
    val start = url.indexOf("://") + 3
    val end = url.indexOfAny(charArrayOf('/', '?', '#'), start).takeIf { it >= 0 } ?: url.length
    val host = url.substring(start, end)
    if (host.all { it.code < 128 }) return url
    if (host.any { it in IDN_DEVIATIONS }) return null
    // STD3 rules refuse "@", ":" and "/", including full-width forms that would fold into them.
    val ascii = runCatching { IDN.toASCII(host, IDN.USE_STD3_ASCII_RULES) }.getOrNull() ?: return null
    return url.substring(0, start) + ascii + url.substring(end)
}

/** The host a typed address names, without any leading "www.". */
internal fun typedHost(input: String): String? =
    // Every leading "www." goes, so "www.www.google.com" cannot slip past the Google check.
    toAsciiAddress(input)?.let { parse(it) }?.cleanHost?.replace(leadingWww, "")

fun normalizeDomain(input: String): String? = (registerDomain(input) as? DomainRegistration.Site)?.domain

fun hostAllowed(url: String, domains: Set<String>): Boolean {
    val uri = parse(url) ?: return false
    if (!uri.hasScheme("http", "https")) return false
    // shortcut: host dengan garis bawah ditolak, ganti pengurai bila ada situs nyata yang terkena
    val host = uri.cleanHost ?: return false
    // YouTube goes through YouTubeRules only, whatever the stored list says.
    if (isYouTubeHost(host)) return false
    // Google search comes only through the Google switch, even under a broad entry such as co.id.
    if (isGoogleHost(host.replace(leadingWww, ""))) return false
    // Nor may a broad entry reach inside a Google domain: images.google.co.id searches too.
    val google = googleDomainOf(host)
    return domains.any { host.isWithin(it) && (google == null || it.endsWith(".$google")) }
}

fun unwrapGoogleRedirect(url: String): String {
    val uri = parse(url) ?: return url
    if (!uri.hasScheme("http", "https") || uri.cleanHost !in googleSearchHosts || uri.rawPath != "/url") return url
    val targets = uri.rawQuery.orEmpty().split('&')
        // The String overload: the Charset one needs Android API 33.
        // Keys are decoded too, so %71= counts as q=. URI already rejected malformed escapes.
        .filter { URLDecoder.decode(it.substringBefore('='), "UTF-8") in setOf("q", "url") }
        .map { URLDecoder.decode(it.substringAfter('=', ""), "UTF-8") }
        .filter { parse(it)?.hasScheme("http", "https") == true }
        .distinct()
    // Two different targets are ambiguous: stay on /url, which is not a search page.
    return targets.singleOrNull() ?: url
}

fun isGoogleSearchPage(url: String): Boolean {
    val uri = parse(url) ?: return false
    if (!uri.hasScheme("https")) return false
    val host = uri.cleanHost
    return host == GOOGLE_CONSENT_HOST || (host in googleSearchHosts && uri.rawPath in googleSearchPaths)
}

fun isSiteAllowed(url: String, domains: Set<String>, googleEnabled: Boolean): Boolean {
    val target = unwrapGoogleRedirect(url)
    return hostAllowed(target, domains) || (googleEnabled && isGoogleSearchPage(target))
}
