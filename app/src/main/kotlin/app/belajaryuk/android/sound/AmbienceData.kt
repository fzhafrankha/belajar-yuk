package app.belajaryuk.android.sound

import android.content.Context
import app.belajaryuk.core.Bilingual
import org.json.JSONException
import org.json.JSONObject
import java.net.URI

private const val AMBIENCE_ASSET = "ambience.json"
private const val AMBIENCE_VERSION = 1
private const val AMBIENCE_LICENSE = "CC0-1.0"
private val ID_PATTERN = Regex("[a-z_]+")

/** One downloadable recording; [source] is the page it came from. */
data class Ambience(val id: String, val name: Bilingual, val url: String, val license: String, val source: String)

private var loaded: List<Ambience>? = null

/** The shipped list, read once per process. */
@Synchronized
fun loadAmbience(context: Context): List<Ambience> = loaded ?: ambienceOrEmpty(
    runCatching { context.assets.open(AMBIENCE_ASSET).bufferedReader().use { it.readText() } }.getOrNull(),
).also { loaded = it }

/** Never throws: a broken file is an empty list, so sound trouble never reaches the lock. */
fun ambienceOrEmpty(json: String?): List<Ambience> =
    json?.let { runCatching { parseAmbience(it) }.getOrNull() }.orEmpty()

/** Throws [IllegalArgumentException] listing the problems; a value of the wrong type is one, never a default. */
fun parseAmbience(json: String): List<Ambience> {
    val problems = mutableListOf<String>()
    val items = try {
        val root = JSONObject(json)
        if (typed<Int>(root, "version") != AMBIENCE_VERSION) problems += "version must be $AMBIENCE_VERSION"
        val array = root.getJSONArray("items")
        // A broken element is reported and left out, so the ones after it are still checked.
        (0 until array.length()).mapNotNull { i ->
            runCatching { item(array.getJSONObject(i)) }
                .onSuccess { item -> problems += itemProblems(item).map { "items[$i]: $it" } }
                .onFailure { problems += "items[$i]: ${it.message}" }
                .getOrNull()
        }
    } catch (e: JSONException) {
        problems += e.message.orEmpty()
        emptyList()
    }
    problems += items.groupBy { it.id }.filterValues { it.size > 1 }.keys.map { "duplicate id $it" }
    require(problems.isEmpty()) { "$AMBIENCE_ASSET: ${problems.joinToString("; ")}" }
    return items
}

private fun item(o: JSONObject): Ambience {
    val name = o.getJSONObject("name")
    return Ambience(
        id = typed(o, "id"),
        name = Bilingual(indonesian = typed(name, "id"), english = typed(name, "en")),
        url = typed(o, "url"),
        license = typed(o, "license"),
        source = typed(o, "source"),
    )
}

private fun itemProblems(item: Ambience): List<String> = buildList {
    if (!ID_PATTERN.matches(item.id)) add("id must be only a-z and _")
    if (item.name.indonesian.isBlank() || item.name.english.isBlank()) add("name must not be empty")
    if (!isHttps(item.url)) add("url must be an https address")
    if (!isHttps(item.source)) add("source must be an https address")
    if (item.license != AMBIENCE_LICENSE) add("license must be $AMBIENCE_LICENSE")
}

// URI throws on text it cannot read, "https://" included.
private fun isHttps(address: String): Boolean =
    address.startsWith("https://") && !runCatching { URI(address).host }.getOrNull().isNullOrEmpty()

// Read with get and type-checked, as in Codec: getString and getInt coerce.
private inline fun <reified T> typed(o: JSONObject, key: String): T =
    o.get(key) as? T ?: throw JSONException("$key must be ${T::class.simpleName}")
