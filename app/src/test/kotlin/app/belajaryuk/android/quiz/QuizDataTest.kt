package app.belajaryuk.android.quiz

import app.belajaryuk.android.data.QuizAnswers
import app.belajaryuk.core.BreakPlan
import app.belajaryuk.core.quizProblems
import app.belajaryuk.core.suggest
import org.json.JSONObject
import java.io.File
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class QuizDataTest {
    private val file = File("src/main/assets/quiz.json")
    private val quiz by lazy { parseQuiz(file.readText()) }

    private val questionIds = listOf(
        "goal", "material", "focus", "forgetting", "exam", "subjects",
        "checking", "distraction", "time", "starting", "explaining", "hard_questions",
    )

    // AR, SR, PO, FE, PQ, IL: the order of the draft.
    private val techniqueIds = listOf(
        "active_recall", "spaced_repetition", "pomodoro", "feynman", "practice_questions", "interleaving",
    )

    private fun answers(letters: String): Map<String, String> {
        assertEquals(questionIds.size, letters.length)
        return questionIds.zip(letters.map { it.toString() }).toMap()
    }

    @Test
    fun shippedQuizIsValid() {
        assertEquals(emptyList(), quizProblems(quiz))
        assertEquals(1, quiz.version)
        assertEquals(6, quiz.minAnswered)
        assertEquals(questionIds, quiz.questions.map { it.id })
        for (question in quiz.questions) assertEquals(listOf("a", "b", "c", "d"), question.options.map { it.id })
        assertEquals(techniqueIds, quiz.techniques.map { it.id })
        assertEquals(
            listOf("active_recall", "spaced_repetition", "practice_questions", "interleaving", "feynman", "pomodoro"),
            quiz.tieOrder,
        )
        assertEquals(listOf(30, 25, 60, 40, 45, 50), quiz.techniques.map { it.suggestedMinutes })
        assertEquals(mapOf("pomodoro" to BreakPlan(25, 5)), quiz.techniques.mapNotNull { t -> t.breakPlan?.let { t.id to it } }.toMap())

        val pomodoro = quiz.technique("pomodoro")!!
        assertEquals("Teknik Pomodoro", pomodoro.name.pick("id"))
        assertEquals("Pomodoro Technique", pomodoro.name.pick("en"))
        for (language in listOf("id", "en")) {
            val steps = pomodoro.steps.joinToString(" ") { it.pick(language) }
            assertTrue("{s}" in steps && "{b}" in steps, "$language: $steps")
        }
    }

    @Test
    fun shippedWeightsMatchTheDraftTotals() {
        val total = techniqueIds.map { id -> quiz.questions.sumOf { q -> q.options.sumOf { it.points[id] ?: 0 } } }
        val highest = techniqueIds.map { id -> quiz.questions.sumOf { q -> q.options.maxOf { it.points[id] ?: 0 } } }

        assertEquals(listOf(29, 30, 30, 29, 29, 30), total)
        assertEquals(listOf(19, 18, 16, 22, 24, 21), highest)
    }

    @Test
    fun shippedQuizMatchesTheDraftExamples() {
        val expected = mapOf(
            "aaaaaaacabba" to ("active_recall" to "spaced_repetition"),
            "aadacbbaacaa" to ("spaced_repetition" to "active_recall"),
            "daaadaaabaaa" to ("pomodoro" to "active_recall"), // AR and SR tie on 10: the tie order decides
            "bbccdaddcdab" to ("feynman" to "interleaving"),
            "ccccadcdbccc" to ("practice_questions" to "interleaving"),
            "acccbccbcdcd" to ("interleaving" to "practice_questions"),
        )

        val actual = expected.keys.associateWith { letters ->
            suggest(quiz, answers(letters))?.let { it.main.id to it.support.id }
        }

        assertEquals<Map<String, Pair<String, String>?>>(expected, actual)
    }

    @Test
    fun brokenFileIsRefused() {
        assertFailsWith<IllegalArgumentException> { parseQuiz("{}") }
        assertFailsWith<IllegalArgumentException> { parseQuiz("not json") }
        assertBroken { firstOption(it).getJSONObject("points").put("active_recall", "3") }
        assertBroken { firstOption(it).getJSONObject("points").put("active_recall", 2.5) }
        assertBroken { firstOption(it).getJSONObject("text").remove("en") }
        assertBroken { it.put("version", "1") }
        assertBroken { pomodoroJson(it).put("break_plan", "25/5") }
        assertBroken { pomodoroJson(it).getJSONObject("break_plan").put("study", 0) }
        // Well typed but wrong content: this one is caught by quizProblems.
        assertBroken { firstOption(it).getJSONObject("points").put("no_such_technique", 1) }
    }

    @Test
    fun everyProblemIsReported() {
        val o = JSONObject(file.readText())
        o.put("min_answered", "6")
        firstOption(o).getJSONObject("text").remove("en")
        pomodoroJson(o).put("minutes", "60")

        val message = assertFailsWith<IllegalArgumentException> { parseQuiz(o.toString()) }.message.orEmpty()

        for (part in listOf("min_answered", "questions[0]", "techniques[2]")) assertTrue(part in message, message)
    }

    @Test
    fun otherVersionGivesNoSuggestion() {
        val given = answers("aaaaaaacabba")

        assertEquals("active_recall", suggestionFor(quiz, QuizAnswers(1, Instant.EPOCH, given))?.main?.id)
        assertNull(suggestionFor(quiz, QuizAnswers(2, Instant.EPOCH, given)))
        assertNull(suggestionFor(quiz, null))
    }

    @Test
    fun noTextCallsTheSuggestionAi() {
        val strings = File("src/main/res").walk()
            .filter { it.parentFile?.name?.startsWith("values") == true && it.name.startsWith("strings") && it.extension == "xml" }
            .toList()
        assertTrue(strings.size >= 4, "string files found: $strings")

        for (text in strings + file) {
            val content = text.readText()
            assertTrue(!Regex("\\bAI\\b").containsMatchIn(content), "$text says AI")
            for (phrase in listOf("kecerdasan buatan", "artificial intelligence")) {
                assertTrue(!content.contains(phrase, ignoreCase = true), "$text says $phrase")
            }
        }
    }

    private fun assertBroken(damage: (JSONObject) -> Unit) {
        val o = JSONObject(file.readText())
        damage(o)
        assertFailsWith<IllegalArgumentException> { parseQuiz(o.toString()) }
    }

    private fun firstOption(o: JSONObject): JSONObject =
        o.getJSONArray("questions").getJSONObject(0).getJSONArray("options").getJSONObject(0)

    private fun pomodoroJson(o: JSONObject): JSONObject = o.getJSONArray("techniques").getJSONObject(2)
}
