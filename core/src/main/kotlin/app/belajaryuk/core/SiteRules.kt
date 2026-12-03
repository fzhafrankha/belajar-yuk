package app.belajaryuk.core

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

private fun parse(url: String): URI? = runCatching { URI(url) }.getOrNull()

private val URI.cleanHost: String? get() = host?.lowercase()?.removeSuffix(".")

private fun URI.hasScheme(vararg allowed: String): Boolean = scheme?.lowercase() in allowed

private fun String.isWithin(domain: String): Boolean = this == domain || endsWith(".$domain")

private fun isYouTubeHost(host: String): Boolean = youtubeDomains.any { host.isWithin(it) }

fun normalizeDomain(input: String): String? {
    val text = input.trim()
    val url = if ("://" in text) text else "https://$text"
    // Every leading "www." goes, so "www.www.google.com" cannot slip past the Google check.
    val host = parse(url)?.cleanHost?.replace(leadingWww, "") ?: return null
    val isGoogle = googleCountryHost.matches(host) || host in googleAliasHosts
    val blocked = '.' !in host || isGoogle || isYouTubeHost(host)
    return host.takeUnless { blocked }
}

fun hostAllowed(url: String, domains: Set<String>): Boolean {
    val uri = parse(url) ?: return false
    if (!uri.hasScheme("http", "https")) return false
    // shortcut: host dengan garis bawah ditolak, ganti pengurai bila ada situs nyata yang terkena
    val host = uri.cleanHost ?: return false
    // YouTube goes through YouTubeRules only, whatever the stored list says.
    if (isYouTubeHost(host)) return false
    return domains.any { host.isWithin(it) }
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
