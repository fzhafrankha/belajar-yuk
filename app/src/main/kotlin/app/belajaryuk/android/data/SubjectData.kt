package app.belajaryuk.android.data

import android.content.Context
import app.belajaryuk.core.Bilingual
import app.belajaryuk.core.CoreConfig
import app.belajaryuk.core.Track
import org.json.JSONException
import org.json.JSONObject

private const val SUBJECTS_ASSET = "subjects.json"
private const val SUBJECTS_VERSION = 1
private val ID_PATTERN = Regex("[a-z_]+")

/** [hasPractice] is true only for subjects that get practice packs; the rest are for scores and the dashboard. */
data class Subject(val id: String, val name: Bilingual, val hasPractice: Boolean)

data class Curriculum(val track: Track, val subjects: List<Subject>)

private var loaded: List<Curriculum>? = null

/** The shipped list, read once per process. */
@Synchronized
fun loadSubjects(context: Context): List<Curriculum> = loaded ?: subjectsOrEmpty(
    runCatching { context.assets.open(SUBJECTS_ASSET).bufferedReader().use { it.readText() } }.getOrNull(),
).also { loaded = it }

/** Never throws: a broken file is an empty list, and the form still takes typed subjects. */
fun subjectsOrEmpty(json: String?): List<Curriculum> =
    json?.let { runCatching { parseSubjects(it) }.getOrNull() }.orEmpty()

/** Throws [IllegalArgumentException] listing the problems; a value of the wrong type is one, never a default. */
fun parseSubjects(json: String): List<Curriculum> {
    val problems = mutableListOf<String>()
    val curricula = try {
        val root = JSONObject(json)
        if (typed<Int>(root, "version") != SUBJECTS_VERSION) problems += "version must be $SUBJECTS_VERSION"
        val array = root.getJSONArray("curricula")
        (0 until array.length()).mapNotNull { i ->
            runCatching { curriculum(array.getJSONObject(i), "curricula[$i]", problems) }
                .onFailure { problems += "curricula[$i]: ${it.message}" }
                .getOrNull()
        }
    } catch (e: JSONException) {
        problems += e.message.orEmpty()
        emptyList()
    }
    problems += curricula.groupBy { it.track }.filterValues { it.size > 1 }.keys.map { "duplicate track $it" }
    require(problems.isEmpty()) { "$SUBJECTS_ASSET: ${problems.joinToString("; ")}" }
    return curricula
}

private fun curriculum(o: JSONObject, where: String, problems: MutableList<String>): Curriculum {
    val trackName = typed<String>(o, "track")
    // Other has no catalogue: the form only takes typed names for it.
    val track = Track.entries.firstOrNull { it.name == trackName && it != Track.OTHER }
    if (track == null) problems += "$where: track must be MERDEKA, IGCSE or ALEVEL"
    val array = o.getJSONArray("subjects")
    val subjects = (0 until array.length()).mapNotNull { i ->
        runCatching { subject(array.getJSONObject(i)) }
            .onSuccess { s -> problems += subjectProblems(s).map { "$where.subjects[$i]: $it" } }
            .onFailure { problems += "$where.subjects[$i]: ${it.message}" }
            .getOrNull()
    }
    problems += subjects.groupBy { it.id }.filterValues { it.size > 1 }.keys.map { "$where: duplicate id $it" }
    return Curriculum(track ?: Track.OTHER, subjects)
}

private fun subject(o: JSONObject): Subject {
    val name = o.getJSONObject("name")
    return Subject(
        typed(o, "id"),
        Bilingual(indonesian = typed(name, "id"), english = typed(name, "en")),
        typed(o, "punyaLatihan"),
    )
}

private fun subjectProblems(s: Subject): List<String> = buildList {
    if (!ID_PATTERN.matches(s.id)) add("id must be only a-z and _")
    for (text in listOf(s.name.indonesian, s.name.english)) {
        if (text.isBlank() || text.length > CoreConfig.MAX_COURSE_NAME) add("name must be 1..${CoreConfig.MAX_COURSE_NAME} characters")
    }
}

// Read with get and type-checked, as in Codec: getString and getBoolean coerce.
private inline fun <reified T> typed(o: JSONObject, key: String): T =
    o.get(key) as? T ?: throw JSONException("$key must be ${T::class.simpleName}")
