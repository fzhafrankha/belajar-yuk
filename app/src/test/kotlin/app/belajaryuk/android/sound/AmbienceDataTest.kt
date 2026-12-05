package app.belajaryuk.android.sound

import app.belajaryuk.core.Bilingual
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class AmbienceDataTest {
    private val rain = Ambience(
        id = "rain",
        name = Bilingual(indonesian = "Hujan", english = "Rain"),
        url = "https://example.com/rain.ogg",
        license = "CC0-1.0",
        source = "https://example.com/rain",
    )

    @Test
    fun shippedAmbienceIsValid() {
        val ids = parseAmbience(File("src/main/assets/ambience.json").readText()).map { it.id }

        assertEquals(ids.distinct(), ids)
        assertTrue(setOf("rain", "forest", "cafe").containsAll(ids), "ids: $ids")
    }

    @Test
    fun goodItemParses() {
        assertEquals(listOf(rain), parseAmbience(file(item())))
    }

    @Test
    fun brokenAmbienceIsRefused() {
        val broken = listOf(
            "{}",
            file(item(), version = 2),
            file(item().put("url", "http://example.com/rain.ogg")),
            file(item().put("url", "https://")),
            file(item().also { it.getJSONObject("name").remove("en") }),
            file(item().put("license", "CC-BY-4.0")),
            file(item(), item()),
            file(item().put("id", "Rain")),
            file(item().put("url", 5)),
            file(item().put("source", "http://example.com/rain")),
            file(item().also { it.getJSONObject("name").put("en", "") }),
            file(item().also { it.getJSONObject("name").put("id", "") }),
            file(item().put("url", "https:///x")),
            JSONObject(file(item())).put("version", "1").toString(),
            file(item().also { it.getJSONObject("name").put("en", 5) }),
            file(item().also { it.getJSONObject("name").put("id", 5) }),
        )

        for (json in broken) assertFailsWith<IllegalArgumentException>(json) { parseAmbience(json) }
    }

    @Test
    fun everyProblemIsReported() {
        val json = file(item().put("url", 5), item().put("license", "none"))

        val message = assertFailsWith<IllegalArgumentException> { parseAmbience(json) }.message.orEmpty()

        for (part in listOf("items[0]", "items[1]")) assertTrue(part in message, message)
    }

    @Test
    fun brokenFileGivesEmptyList() {
        for (json in listOf(null, "x", file(item(), version = 2))) assertEquals(emptyList(), ambienceOrEmpty(json))
    }

    private fun item(): JSONObject = JSONObject()
        .put("id", rain.id)
        .put("name", JSONObject().put("id", rain.name.indonesian).put("en", rain.name.english))
        .put("url", rain.url)
        .put("license", rain.license)
        .put("source", rain.source)

    private fun file(vararg items: JSONObject, version: Int = 1): String = JSONObject()
        .put("version", version)
        .put("items", JSONArray().also { array -> items.forEach { array.put(it) } })
        .toString()
}
