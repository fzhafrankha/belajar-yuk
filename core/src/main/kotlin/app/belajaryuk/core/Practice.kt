package app.belajaryuk.core

import java.net.URI

private const val MAX_PERCENT = 100.0
private const val HTTPS = "https"
// Pack chapter ids, and the ids of shipped past papers (whose score chapter "pearson:<id>" can then never be one).
internal val CHAPTER_ID = Regex("[a-z0-9-]{3,60}")
private val SHA256 = Regex("[0-9a-f]{64}")
private val LANGUAGES = setOf("id", "en")

// Pack text is shown as plain text, so markup and anything link-like is refused. A "<" followed by a letter, "/" or "!" is
// markup; "x < 5" stays allowed because maths questions need it.
private val MARKUP = Regex("<[a-z/!]|://|www\\.", RegexOption.IGNORE_CASE)

data class PracticeQuestion(
    val id: String,
    val text: String,
    val options: List<String>,
    val key: Int, // index into options
    val explanation: String,
    val reviewed: Boolean,
)

/** [language] is "id" or "en". */
data class PracticePack(val chapter: String, val language: String, val questions: List<PracticeQuestion>)

/** [grade] is null for tracks without school grades (IGCSE, A Level). */
data class PracticeChapter(
    val id: String,
    val track: Track,
    val subject: String,
    val grade: Int?,
    val title: Bilingual,
    val url: String,
    val bytes: Int,
    val sha256: String,
)

data class PracticeIndex(val chapters: List<PracticeChapter>)

/** Empty means the pack may be used. */
fun packProblems(pack: PracticePack): List<String> = buildList {
    if (!CHAPTER_ID.matches(pack.chapter)) add("chapter id '${pack.chapter}' is not 3-60 of a-z, 0-9 and '-'")
    if (pack.language !in LANGUAGES) add("language '${pack.language}' is not id or en")
    if (pack.questions.size !in CoreConfig.PRACTICE_MIN_QUESTIONS..CoreConfig.PRACTICE_MAX_QUESTIONS) {
        add("pack has ${pack.questions.size} questions")
    }
    for (id in duplicates(pack.questions.map { it.id })) add("question id '$id' is used twice")
    for (q in pack.questions) addAll(questionProblems(q))
}

private fun questionProblems(q: PracticeQuestion): List<String> = buildList {
    val where = "question '${q.id}'"
    if (q.options.size !in CoreConfig.PRACTICE_MIN_OPTIONS..CoreConfig.PRACTICE_MAX_OPTIONS) add("$where has ${q.options.size} options")
    if (q.key !in q.options.indices) add("$where has key ${q.key} outside its options")
    if (q.options.toSet().size != q.options.size) add("$where has the same option twice")
    if (q.text.isBlank() || q.options.any { it.isBlank() }) add("$where has an empty text")
    for (text in listOf(q.text, q.explanation) + q.options) {
        if (text.length > CoreConfig.PRACTICE_MAX_TEXT) add("$where has a text over ${CoreConfig.PRACTICE_MAX_TEXT} characters")
        if (MARKUP.containsMatchIn(text)) add("$where has markup or a link")
    }
}

fun indexProblems(index: PracticeIndex): List<String> = buildList {
    for (id in duplicates(index.chapters.map { it.id })) add("chapter id '$id' is used twice")
    for (c in index.chapters) {
        if (!SHA256.matches(c.sha256)) add("chapter '${c.id}' has a bad sha256")
        if (c.bytes !in 1..CoreConfig.PRACTICE_PACK_MAX_BYTES) add("chapter '${c.id}' has ${c.bytes} bytes")
        if (!isAllowedPackUrl(c.url)) add("chapter '${c.id}' has a url outside the pack release")
    }
}

/**
 * Only the project's own GitHub release assets, under [CoreConfig.PRACTICE_URL_PREFIX] (which fixes https, host and port).
 * "%" is refused so encoded dot segments (%2e%2e) cannot climb out of the prefix; pack file names never need it.
 */
fun isAllowedPackUrl(url: String): Boolean =
    url.startsWith(CoreConfig.PRACTICE_URL_PREFIX) && !url.contains("..") && !url.contains('%') && parseHttps(url) != null

/** A pack URL, or the host GitHub moves release assets to. */
fun isAllowedRedirect(url: String): Boolean {
    if (isAllowedPackUrl(url)) return true
    val uri = parseHttps(url) ?: return false
    return uri.host in CoreConfig.PRACTICE_REDIRECT_HOSTS && uri.port == -1
}

/** Chapters without a grade (IGCSE, A Level) show for any [grade]; a null [grade] shows every grade. */
fun chaptersFor(index: PracticeIndex, track: Track, subjectId: String, grade: Int?): List<PracticeChapter> =
    index.chapters.filter {
        it.track == track && it.subject == subjectId && (grade == null || it.grade == null || it.grade == grade)
    }

/** [choices] maps question id to the chosen option; unanswered questions count as wrong and unknown ids are ignored. */
fun practicePercent(pack: PracticePack, choices: Map<String, Int>): Double {
    if (pack.questions.isEmpty()) return 0.0
    val correct = pack.questions.count { choices[it.id] == it.key }
    val scale = Math.pow(10.0, CoreConfig.SCORE_DECIMALS.toDouble())
    return Math.round(correct * MAX_PERCENT / pack.questions.size * scale) / scale
}

private fun parseHttps(url: String): URI? {
    val uri = runCatching { URI(url) }.getOrNull() ?: return null
    return uri.takeIf { it.scheme == HTTPS && it.rawUserInfo == null && it.host != null }
}

internal fun duplicates(ids: List<String>): Set<String> =
    ids.groupingBy { it }.eachCount().filterValues { it > 1 }.keys
