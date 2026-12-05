package app.belajaryuk.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class QuizTest {
    private fun text(indonesian: String, english: String = indonesian) = Bilingual(indonesian, english)

    private fun technique(id: String, breakPlan: BreakPlan? = null, firstStep: String = "satu") =
        Technique(
            id = id,
            name = text("Teknik $id"),
            why = text("Mengapa"),
            steps = listOf(text(firstStep), text("dua"), text("tiga")),
            suggestedMinutes = 60,
            breakPlan = breakPlan,
        )

    private fun question(id: String, a: Map<String, Int>, b: Map<String, Int>) =
        QuizQuestion(id, text("Tanya $id"), listOf(QuizOption("a", text("A"), a), QuizOption("b", text("B"), b)))

    // Technique list order differs from tieOrder, so a tie can only be settled by tieOrder.
    private val quiz = Quiz(
        version = 1,
        minAnswered = 2,
        tieOrder = listOf("y", "x", "z"),
        questions = listOf(
            question("q1", mapOf("x" to 3), mapOf("y" to 1)),
            question("q2", mapOf("y" to 2), mapOf("y" to 3)),
            question("q3", mapOf("z" to 1), emptyMap()),
        ),
        techniques = listOf(
            technique("x"),
            technique("y"),
            technique("z", BreakPlan(25, 5), "Belajar {s}, istirahat {b}"),
        ),
    )

    private fun ids(suggestion: Suggestion?) = suggestion?.let { it.main.id to it.support.id }

    private fun withFirstOption(change: (QuizOption) -> QuizOption): Quiz {
        val first = quiz.questions[0]
        val options = listOf(change(first.options[0])) + first.options.drop(1)
        return quiz.copy(questions = listOf(first.copy(options = options)) + quiz.questions.drop(1))
    }

    private fun withTechnique(id: String, change: (Technique) -> Technique) =
        quiz.copy(techniques = quiz.techniques.map { if (it.id == id) change(it) else it })

    @Test fun highestScoreIsMainSecondIsSupport() {
        assertEquals("x" to "y", ids(suggest(quiz, mapOf("q1" to "a", "q2" to "a"))))
    }

    @Test fun tieUsesDataOrder() {
        assertEquals("y" to "x", ids(suggest(quiz, mapOf("q1" to "a", "q2" to "b"))))
    }

    @Test fun tooFewAnswersGiveNoSuggestion() {
        assertNull(suggest(quiz, mapOf("q1" to "a")))
        assertNull(suggest(quiz, mapOf("q1" to "a", "q9" to "a", "q2" to "zz")))
        assertEquals(1, answeredCount(quiz, mapOf("q1" to "a", "q9" to "a")))
    }

    @Test fun oneTechniqueGivesNoSuggestion() {
        val single = quiz.copy(techniques = quiz.techniques.take(1), tieOrder = listOf("x"))
        assertNull(suggest(single, mapOf("q1" to "a", "q2" to "a")))
    }

    @Test fun findsTechniqueById() {
        assertEquals("y", quiz.technique("y")?.id)
        assertNull(quiz.technique("w"))
        assertNull(quiz.technique(null))
    }

    @Test fun goodDataHasNoProblems() = assertEquals(emptyList(), quizProblems(quiz))

    @Test fun badDataIsReported() {
        val first = quiz.questions[0]
        for (bad in listOf(
            quiz.copy(version = 0),
            quiz.copy(minAnswered = 0),
            quiz.copy(minAnswered = 4),
            quiz.copy(tieOrder = listOf("y", "x")),
            quiz.copy(tieOrder = listOf("y", "x", "z", "z")),
            quiz.copy(questions = quiz.questions + first),
            quiz.copy(questions = listOf(first.copy(options = first.options + first.options[0])) + quiz.questions.drop(1)),
            quiz.copy(questions = listOf(first.copy(options = first.options.take(1))) + quiz.questions.drop(1)),
            quiz.copy(techniques = quiz.techniques + quiz.techniques[0]),
            withFirstOption { it.copy(points = mapOf("w" to 1)) },
            withFirstOption { it.copy(points = mapOf("x" to -1)) },
            withFirstOption { it.copy(text = text("A", " ")) },
            withTechnique("x") { it.copy(why = text("", "Why")) },
            withTechnique("x") { it.copy(steps = it.steps.take(2)) },
            withTechnique("x") { it.copy(suggestedMinutes = 0) },
            withTechnique("x") { it.copy(suggestedMinutes = CoreConfig.MAX_DURATION_MINUTES + 1) },
            withTechnique("z") { it.copy(breakPlan = null) },
            withTechnique("z") { it.copy(why = text("Belajar {s}", "Study")) },
            withTechnique("z") { it.copy(why = text("Istirahat", "Break {b}")) },
        )) assertEquals(1, quizProblems(bad).size, "$bad -> ${quizProblems(bad)}")
    }

    @Test fun breakPlanFillsSteps() {
        assertEquals("Belajar 25 menit, istirahat 5", fillBreakPlan("Belajar {s} menit, istirahat {b}", BreakPlan(25, 5)))
        assertEquals("Belajar {s}", fillBreakPlan("Belajar {s}", null))
        assertEquals("Belajar", Bilingual("Belajar", "Study").pick("id"))
        assertEquals("Study", Bilingual("Belajar", "Study").pick("en"))
    }
}
