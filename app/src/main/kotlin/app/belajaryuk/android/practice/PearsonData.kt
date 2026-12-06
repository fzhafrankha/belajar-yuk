package app.belajaryuk.android.practice

import android.content.Context
import app.belajaryuk.android.data.typed
import app.belajaryuk.core.Bilingual
import app.belajaryuk.core.PearsonLink
import app.belajaryuk.core.Track
import app.belajaryuk.core.pearsonProblems
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

private const val PEARSON_ASSET = "pearson.json"
private const val PEARSON_VERSION = 1
private var loaded: List<PearsonLink>? = null

/**
 * The shipped list of official past papers, read once per process. It is only ever read from the app's own assets, never
 * from the network: it is the whole list of addresses the past-paper viewer may fetch.
 */
@Synchronized
fun loadPearson(context: Context): List<PearsonLink> = loaded ?: pearsonOrEmpty(
    runCatching { context.assets.open(PEARSON_ASSET).bufferedReader().use { it.readText() } }.getOrNull(),
).also { loaded = it }

/** Never throws: a missing or broken file is an empty list, so no past paper is offered. */
fun pearsonOrEmpty(json: String?): List<PearsonLink> =
    json?.let { runCatching { parsePearson(it) }.getOrNull() }.orEmpty()

/**
 * Throws [IllegalArgumentException] listing the problems; a value of the wrong type is one, never a default. One bad
 * entry refuses the whole list, so a damaged file cannot ship half of it.
 */
fun parsePearson(json: String): List<PearsonLink> {
    val problems = mutableListOf<String>()
    val links = try {
        val root = JSONObject(json)
        if (typed<Int>(root, "version") != PEARSON_VERSION) problems += "version must be $PEARSON_VERSION"
        val array = typed<JSONArray>(root, "links")
        (0 until array.length()).mapNotNull { i ->
            runCatching { link(array.get(i) as? JSONObject ?: throw JSONException("must be an object")) }
                .onFailure { problems += "links[$i]: ${it.message}" }
                .getOrNull()
        }
    } catch (e: JSONException) {
        problems += e.message.orEmpty()
        emptyList()
    }
    if (problems.isEmpty()) problems += pearsonProblems(links)
    require(problems.isEmpty()) { "$PEARSON_ASSET: ${problems.joinToString("; ")}" }
    return links
}

private fun link(o: JSONObject): PearsonLink {
    val title = typed<JSONObject>(o, "title")
    val track = typed<String>(o, "track")
    return PearsonLink(
        id = typed(o, "id"),
        track = Track.entries.firstOrNull { it.name == track } ?: throw JSONException("track '$track' is unknown"),
        subject = typed(o, "subject"),
        title = Bilingual(indonesian = typed(title, "id"), english = typed(title, "en")),
        url = typed(o, "url"),
        kind = typed(o, "kind"),
    )
}
