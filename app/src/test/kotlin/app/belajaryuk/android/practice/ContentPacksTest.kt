package app.belajaryuk.android.practice

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

// Unit tests run with the app module as working directory; the content lives beside it. An empty folder passes.
class ContentPacksTest {
    private val root = File("../content/latihan")
    private val packFiles = (File(root, "packs").listFiles { f -> f.name.endsWith(".json") } ?: emptyArray()).sortedBy { it.name }
    private val chapters = File(root, "chapters.json").let { JSONArray(it.readText()) }

    private fun chapterIds() = (0 until chapters.length()).map { chapters.getJSONObject(it).getString("id") }

    @Test
    fun everyPackPassesTheAppParser() {
        for (file in packFiles) assertNotNull(practicePackOrNull(file.readBytes()), "${file.name} is not a valid pack")
    }

    @Test
    fun chaptersAndPacksMatchOneToOne() {
        assertEquals(chapterIds().sorted(), packFiles.map { it.name.removeSuffix(".json") }.sorted())
        assertEquals(chapterIds().size, chapterIds().toSet().size, "chapters.json repeats an id")
    }

    @Test
    fun packChapterAndLanguageFollowTheChapterList() {
        for (i in 0 until chapters.length()) {
            val c: JSONObject = chapters.getJSONObject(i)
            val id = c.getString("id")
            val pack = practicePackOrNull(File(root, "packs/$id.json").takeIf { it.isFile }?.readBytes() ?: continue) ?: continue
            assertEquals(id, pack.chapter)
            assertEquals(if (c.getString("track") == "MERDEKA") "id" else "en", pack.language, "language of $id")
        }
    }

    @Test
    fun everyChapterHasEnoughQuestionsAndNoneIsMarkedReviewed() {
        for (file in packFiles) {
            val pack = practicePackOrNull(file.readBytes()) ?: continue
            assertTrue(pack.questions.size >= MIN_QUESTIONS, "${file.name} has ${pack.questions.size} questions")
            assertTrue(pack.questions.none { it.reviewed }, "${file.name} has a question marked ditinjau_guru")
        }
    }

    private companion object {
        const val MIN_QUESTIONS = 10 // content rule, stricter than the app's own minimum
    }
}
