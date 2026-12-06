package app.belajaryuk.android.practice

import app.belajaryuk.core.CoreConfig
import app.belajaryuk.core.Track
import app.belajaryuk.core.isPearsonPdfUrl
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class PearsonDataTest {
    private val url = CoreConfig.PEARSON_URL_PREFIX + "International-GCSE/Mathematics-A/2016/Exam-materials/4ma1-1h-que-20240517.pdf"

    private fun link(id: String = "igcse-4ma1-1h-2024-06-que", url: String = this.url) = JSONObject()
        .put("id", id).put("track", "IGCSE").put("subject", "mathematics").put("kind", "que")
        .put("title", JSONObject().put("id", "Paper 1H Juni 2024 – soal").put("en", "Paper 1H June 2024 – question paper"))
        .put("url", url)

    private fun file(vararg links: Any, version: Any = 1) =
        JSONObject().put("version", version).put("links", JSONArray(links.toList())).toString()

    @Test
    fun aValidFileIsRead() {
        val links = parsePearson(file(link()))
        assertEquals(1, links.size)
        val l = links.single()
        assertEquals("igcse-4ma1-1h-2024-06-que", l.id)
        assertEquals(Track.IGCSE, l.track)
        assertEquals("mathematics", l.subject)
        assertEquals("que", l.kind)
        assertEquals("Paper 1H June 2024 – question paper", l.title.english)
        assertEquals(url, l.url)
    }

    @Test
    fun hostileOrBrokenFilesAreRefusedAndNeverCrash() {
        val bad = listOf(
            "", "not json", "[]", "{}", "null", "{\"version\":1}", "{\"version\":1,\"links\":{}}",
            file(link(), version = 2), file(link(), version = "1"),
            file("a string"), file(JSONObject.NULL), file(JSONArray()),
            file(link().put("track", "OTHER")), file(link().put("track", "MERDEKA")), file(link().put("track", 1)),
            file(link().put("url", url.replace("International-GCSE", "International%20GCSE"))),
            file(link().put("url", "$url?x=1")), file(link().put("url", 5)),
            file(link().put("kind", "pef")), file(link().put("id", "pearson:x")),
            file(link().apply { remove("title") }), file(link().put("title", "flat")),
            file(link(), link()), // same id twice
            // one bad entry refuses the whole list, so a damaged file cannot ship half a list
            file(link(), link("second-id", "http://qualifications.pearson.com/content/dam/pdf/x.pdf")),
            "{\"version\":1,\"links\":[" + "[".repeat(5000),
        )
        for (json in bad) {
            assertFailsWith<IllegalArgumentException>(json.take(80)) { parsePearson(json) }
            assertEquals(emptyList(), pearsonOrEmpty(json), json.take(80))
        }
        assertEquals(emptyList(), pearsonOrEmpty(null))
    }

    @Test
    fun theShippedListPasses() {
        val json = File("src/main/assets/pearson.json").readText()
        val links = parsePearson(json)
        assertEquals(4, links.size)
        // Every mark scheme ships with its question paper, so a score can be typed for each sitting.
        val sittings = links.groupBy { it.id.substringBeforeLast('-') }
        for ((sitting, both) in sittings) assertEquals(setOf("que", "rms"), both.map { it.kind }.toSet(), sitting)
        for (l in links) {
            assertTrue(isPearsonPdfUrl(l.url), l.url)
            assertTrue('%' !in l.url, l.url)
            assertEquals(Track.IGCSE, l.track)
            assertEquals("mathematics", l.subject)
            // The title names the paper in the file name, and the kind matches it.
            val name = l.url.substringAfterLast('/')
            val paper = name.split('-')[1].uppercase()
            assertTrue(l.title.english.startsWith("Paper $paper "), "${l.title.english} vs $name")
            assertTrue(l.title.indonesian.startsWith("Paper $paper "), "${l.title.indonesian} vs $name")
            assertTrue("-${l.kind}-" in name, "${l.kind} vs $name")
        }
    }
}
