package app.belajaryuk.android.practice

import app.belajaryuk.android.data.typed
import app.belajaryuk.core.Bilingual
import app.belajaryuk.core.PracticeChapter
import app.belajaryuk.core.PracticeIndex
import app.belajaryuk.core.PracticePack
import app.belajaryuk.core.PracticeQuestion
import app.belajaryuk.core.Track
import app.belajaryuk.core.indexProblems
import app.belajaryuk.core.packProblems
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction

private const val PRACTICE_VERSION = 1
private const val KIND_MCQ = "mcq"
private val TRACKS = Track.entries - Track.OTHER

/** Throws [IllegalArgumentException] listing the problems; a value of the wrong type is one, never a default. */
fun parsePracticeIndex(json: String): PracticeIndex {
    val problems = mutableListOf<String>()
    val index = try {
        val root = JSONObject(json)
        checkVersion(root, problems)
        PracticeIndex(elements(typed<JSONArray>(root, "chapters"), "chapters", problems, ::chapter))
    } catch (e: JSONException) {
        problems += e.message.orEmpty()
        null
    }
    // The core checks only run on a fully read value, so a left-out element cannot cause or hide a problem.
    if (index != null && problems.isEmpty()) problems += indexProblems(index)
    require(problems.isEmpty()) { "practice index: ${problems.joinToString("; ")}" }
    return checkNotNull(index)
}

/** Throws [IllegalArgumentException] listing the problems; a value of the wrong type is one, never a default. */
fun parsePracticePack(json: String): PracticePack {
    val problems = mutableListOf<String>()
    val pack = try {
        val root = JSONObject(json)
        checkVersion(root, problems)
        PracticePack(
            chapter = typed(root, "chapter"),
            language = typed(root, "language"),
            questions = elements(typed<JSONArray>(root, "questions"), "questions", problems, ::question),
        )
    } catch (e: JSONException) {
        problems += e.message.orEmpty()
        null
    }
    if (pack != null && problems.isEmpty()) problems += packProblems(pack)
    require(problems.isEmpty()) { "practice pack: ${problems.joinToString("; ")}" }
    return checkNotNull(pack)
}

/** Never throws: bytes that are not valid UTF-8, or not a valid index, give null. */
fun practiceIndexOrNull(bytes: ByteArray): PracticeIndex? =
    utf8OrNull(bytes)?.let { runCatching { parsePracticeIndex(it) }.getOrNull() }

/** Never throws: bytes that are not valid UTF-8, or not a valid pack, give null. */
fun practicePackOrNull(bytes: ByteArray): PracticePack? =
    utf8OrNull(bytes)?.let { runCatching { parsePracticePack(it) }.getOrNull() }

// String(bytes) would swallow bad bytes as U+FFFD, so a corrupted download could still parse.
private fun utf8OrNull(bytes: ByteArray): String? = runCatching {
    Charsets.UTF_8.newDecoder()
        .onMalformedInput(CodingErrorAction.REPORT)
        .onUnmappableCharacter(CodingErrorAction.REPORT)
        .decode(ByteBuffer.wrap(bytes))
        .toString()
}.getOrNull()

private fun checkVersion(root: JSONObject, problems: MutableList<String>) {
    if (typed<Int>(root, "version") != PRACTICE_VERSION) problems += "version must be $PRACTICE_VERSION"
}

// A broken element is reported and left out, so the ones after it are still checked.
private fun <T> elements(array: JSONArray, name: String, problems: MutableList<String>, read: (JSONObject) -> T): List<T> =
    (0 until array.length()).mapNotNull { i ->
        runCatching { read(array.get(i) as? JSONObject ?: throw JSONException("must be an object")) }
            .onFailure { problems += "$name[$i]: ${it.message}" }
            .getOrNull()
    }

private fun chapter(o: JSONObject): PracticeChapter {
    val title = typed<JSONObject>(o, "title")
    val track = typed<String>(o, "track")
    return PracticeChapter(
        id = typed(o, "id"),
        track = TRACKS.firstOrNull { it.name == track } ?: throw JSONException("track must be one of ${TRACKS.joinToString()}"),
        subject = typed(o, "subject"),
        grade = if (o.has("grade") && o.isNull("grade")) null else typed<Int>(o, "grade"),
        title = Bilingual(indonesian = typed(title, "id"), english = typed(title, "en")),
        url = typed(o, "url"),
        bytes = typed(o, "bytes"),
        sha256 = typed(o, "sha256"),
    )
}

private fun question(o: JSONObject): PracticeQuestion {
    if (typed<String>(o, "kind") != KIND_MCQ) throw JSONException("kind must be $KIND_MCQ")
    val options = typed<JSONArray>(o, "options")
    return PracticeQuestion(
        id = typed(o, "id"),
        text = typed(o, "text"),
        options = (0 until options.length()).map { options.get(it) as? String ?: throw JSONException("options[$it] must be String") },
        key = typed(o, "key"),
        explanation = typed(o, "explanation"),
        reviewed = typed(o, "ditinjau_guru"),
    )
}
