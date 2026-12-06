package app.belajaryuk.core

import java.net.URI

private const val CHAPTER_PREFIX = "pearson:"
private val SUBJECT_ID = Regex("[a-z_]+")
private const val KIND_QUESTION_PAPER = "que"
private val KINDS = setOf(KIND_QUESTION_PAPER, "rms") // question paper, mark scheme
private val TRACKS = setOf(Track.IGCSE, Track.ALEVEL)

// Letters, digits, ".", "_", "-" and "/" only: no "%", "?", "#", "@", ":", space or backslash can appear after the prefix.
private val PDF_PATH = Regex("[A-Za-z0-9._/-]+\\.pdf")
private val PEARSON_HOST = URI(CoreConfig.PEARSON_URL_PREFIX).host

/** One official past-paper PDF; [kind] is "que" (question paper) or "rms" (mark scheme). */
data class PearsonLink(val id: String, val track: Track, val subject: String, val title: Bilingual, val url: String, val kind: String)

/**
 * The shape every shipped link must have: https on the Pearson host with no port or userinfo, a PDF under
 * [CoreConfig.PEARSON_URL_PREFIX], no query or fragment, and no "%" (so no encoded dot segments) or "..". Pearson's 2023+
 * addresses never need "%"; older ones that do are left out of the list.
 */
fun isPearsonPdfUrl(url: String): Boolean {
    if (!url.startsWith(CoreConfig.PEARSON_URL_PREFIX)) return false
    val path = url.removePrefix(CoreConfig.PEARSON_URL_PREFIX)
    if (!PDF_PATH.matches(path) || path.startsWith(".") || ".." in path || "//" in path) return false
    // Belt and braces: the prefix already fixes these, but a parser must agree too.
    val uri = runCatching { URI(url) }.getOrNull() ?: return false
    return uri.scheme == "https" && uri.host == PEARSON_HOST && uri.port == -1 && uri.rawUserInfo == null &&
        uri.rawQuery == null && uri.rawFragment == null
}

/** Fetched only if [url] equals (exactly) an address in the shipped [links] and that address has the official shape. */
fun isAllowedPearsonUrl(url: String, links: List<PearsonLink>): Boolean =
    links.any { it.url == url } && isPearsonPdfUrl(url)

/** Empty means the list may be shipped and used. */
fun pearsonProblems(links: List<PearsonLink>): List<String> = buildList {
    for (id in duplicates(links.map { it.id })) add("link id '$id' is used twice")
    for (url in duplicates(links.map { it.url })) add("address '$url' is listed twice")
    for (l in links) {
        val where = "link '${l.id}'"
        if (!CHAPTER_ID.matches(l.id)) add("$where: id is not 3-60 of a-z, 0-9 and '-'")
        if (l.track !in TRACKS) add("$where: track must be IGCSE or ALEVEL")
        if (!SUBJECT_ID.matches(l.subject)) add("$where: subject must be only a-z and _")
        if (l.kind !in KINDS) add("$where: kind must be ${KINDS.joinToString(" or ")}")
        for (text in listOf(l.title.indonesian, l.title.english)) {
            if (text.isBlank() || text.length > CoreConfig.PEARSON_MAX_TITLE) add("$where: title must be 1..${CoreConfig.PEARSON_MAX_TITLE} characters")
        }
        if (!isPearsonPdfUrl(l.url)) add("$where: address is not an official Pearson PDF")
    }
}

fun pearsonLinksFor(links: List<PearsonLink>, track: Track, subjectId: String): List<PearsonLink> =
    links.filter { it.track == track && it.subject == subjectId }

/**
 * The papers a score is typed for: question papers only. A sitting's mark scheme is a separate link, and scoring both
 * would count one exam as two practice chapters.
 */
fun scorablePearsonLinks(links: List<PearsonLink>): List<PearsonLink> = links.filter { it.kind == KIND_QUESTION_PAPER }

/** The practice-result chapter of a typed past-paper score; the ":" keeps it apart from pack chapter ids. */
fun pearsonChapter(link: PearsonLink): String = CHAPTER_PREFIX + link.id
