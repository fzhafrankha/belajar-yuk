package app.belajaryuk.android.practice

import app.belajaryuk.core.Bilingual
import app.belajaryuk.core.CoreConfig
import app.belajaryuk.core.PracticeChapter
import app.belajaryuk.core.PracticeQuestion
import app.belajaryuk.core.Track
import org.json.JSONArray
import org.json.JSONObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PracticeDataTest {
    private val sha = "a".repeat(64)
    private val url = CoreConfig.PRACTICE_URL_PREFIX + "latihan-v1/bilangan.json"

    private fun chapter(id: String = "bilangan", grade: Any? = 10) = JSONObject()
        .put("id", id).put("track", "MERDEKA").put("subject", "matematika")
        .put("grade", grade ?: JSONObject.NULL)
        .put("title", JSONObject().put("id", "Bilangan").put("en", "Numbers"))
        .put("url", url).put("bytes", 1200).put("sha256", sha)

    private fun index(vararg chapters: Any, version: Int = 1) =
        JSONObject().put("version", version).put("chapters", JSONArray(chapters.toList())).toString()

    private fun question(id: String = "q5") = JSONObject()
        .put("id", id).put("kind", "mcq").put("text", "1 + 1 = ?")
        .put("options", JSONArray(listOf("1", "2", "3"))).put("key", 1)
        .put("explanation", "Dua.").put("ditinjau_guru", false)

    private val fourGood = (1..4).map { question("q$it") }

    private fun pack(questions: List<JSONObject> = fourGood + question(), version: Int = 1) =
        JSONObject().put("version", version).put("chapter", "bilangan").put("language", "id")
            .put("questions", JSONArray(questions)).toString()

    @Test
    fun goodIndexParses() {
        val parsed = parsePracticeIndex(index(chapter(), chapter("ujian", grade = null)))

        assertEquals(
            PracticeChapter("bilangan", Track.MERDEKA, "matematika", 10, Bilingual("Bilangan", "Numbers"), url, 1200, sha),
            parsed.chapters[0],
        )
        assertNull(parsed.chapters[1].grade)
        assertEquals(2, parsed.chapters.size)
    }

    @Test
    fun goodPackParses() {
        val parsed = parsePracticePack(pack())

        assertEquals("bilangan", parsed.chapter)
        assertEquals("id", parsed.language)
        assertEquals(PracticeQuestion("q1", "1 + 1 = ?", listOf("1", "2", "3"), 1, "Dua.", false), parsed.questions[0])
        assertEquals(5, parsed.questions.size)
    }

    @Test
    fun reviewedFlagIsRead() {
        val reviewed = (1..5).map { question("q$it").put("ditinjau_guru", true) }

        assertTrue(parsePracticePack(pack(reviewed)).questions.all { it.reviewed })
    }

    @Test
    fun brokenIndexIsRefused() {
        val noGrade = chapter().also { it.remove("grade") }
        val broken = listOf(
            index(chapter(), version = 2),
            index(chapter().put("bytes", 1200.5)),
            index(chapter().put("bytes", "1200")),
            index(chapter().put("track", "OTHER")),
            index(chapter().put("track", "merdeka")),
            index(chapter().put("grade", "10")),
            index(noGrade),
            index(chapter().put("title", "Bilangan")),
            index(chapter().put("sha256", "xyz")),
            index(chapter("abc"), chapter("abc")),
            index(chapter().put("url", "https://example.com/x.json")),
            "[]",
            "null",
            "",
            "{",
            "\u0000\u0001garbage",
        )

        for (text in broken) {
            assertFailsWith<IllegalArgumentException>(text) { parsePracticeIndex(text) }
            assertNull(practiceIndexOrNull(text.toByteArray()), text)
        }
    }

    @Test
    fun brokenPackIsRefused() {
        fun withLast(q: JSONObject) = pack(fourGood + q)
        val noKind = question().also { it.remove("kind") }
        val broken = listOf(
            pack(version = 2),
            withLast(question().put("key", "1")),
            withLast(question().put("key", 1.5)),
            withLast(question().put("kind", "essay")),
            withLast(noKind),
            withLast(question().put("ditinjau_guru", "false")),
            withLast(question().put("options", JSONArray(listOf("1", 2, "3")))),
            withLast(question().put("options", "1,2,3")),
            withLast(question().put("text", 42)),
            withLast(question().put("text", "see www.example.com")),
            pack(fourGood),
            "[]",
            "null",
            "",
            "{",
            "\u0000\u0001garbage",
        )

        for (text in broken) {
            assertFailsWith<IllegalArgumentException>(text) { parsePracticePack(text) }
            assertNull(practicePackOrNull(text.toByteArray()), text)
        }
    }

    @Test
    fun brokenElementIsNamedAndTheRestStillChecked() {
        val message = assertFailsWith<IllegalArgumentException> {
            parsePracticeIndex(index(chapter("one"), chapter("two").put("bytes", "x"), chapter("three").put("track", "OTHER")))
        }.message.orEmpty()
        assertTrue("chapters[1]" in message, message)
        assertTrue("chapters[2]" in message, message)

        val packMessage = assertFailsWith<IllegalArgumentException> {
            parsePracticePack(pack(listOf(question("a"), question("b"), question("c"), question("d").put("key", "1"), question("e"))))
        }.message.orEmpty()
        assertTrue("questions[3]" in packMessage, packMessage)
    }

    @Test
    fun elementThatIsNotAnObjectIsNamed() {
        val message = assertFailsWith<IllegalArgumentException> { parsePracticeIndex(index(chapter(), "oops")) }.message.orEmpty()

        assertTrue("chapters[1]" in message, message)
    }

    @Test
    fun invalidUtf8IsNullNotAThrow() {
        // 0xFF is never valid UTF-8; String(bytes) would turn it into U+FFFD and the text would still parse.
        val corrupted = index(chapter()).toByteArray().also { it[it.indexOf('B'.code.toByte())] = 0xFF.toByte() }
        val corruptedPack = pack().toByteArray().also { it[it.indexOf('D'.code.toByte())] = 0xFF.toByte() }

        assertNull(practiceIndexOrNull(corrupted))
        assertNull(practicePackOrNull(corruptedPack))
        assertNull(practicePackOrNull(byteArrayOf(0xC3.toByte(), 0x28)))
    }

    @Test
    fun goodBytesParse() {
        assertEquals(2, practiceIndexOrNull(index(chapter(), chapter("ujian")).toByteArray())?.chapters?.size)
        assertEquals(5, practicePackOrNull(pack().toByteArray())?.questions?.size)
    }

    @Test
    fun coreProblemsAreReported() {
        val message = assertFailsWith<IllegalArgumentException> { parsePracticeIndex(index(chapter().put("sha256", "bad"))) }.message.orEmpty()

        assertTrue("sha256" in message, message)
        assertTrue(parsePracticeIndex(index()).chapters.isEmpty())
    }

    @Test
    fun packLanguageIsChecked() {
        assertFailsWith<IllegalArgumentException> { parsePracticePack(JSONObject(pack()).put("language", "fr").toString()) }
    }
}
