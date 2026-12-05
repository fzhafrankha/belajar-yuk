package app.belajaryuk.android.ui

import app.belajaryuk.android.data.QuizAnswers
import app.belajaryuk.android.quiz.parseQuiz
import java.io.File
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class QuizFlowTest {
    private val quiz = parseQuiz(File("src/main/assets/quiz.json").readText())
    private val t = Instant.EPOCH

    @Test fun nothingAnsweredIsNotStored() = assertNull(finishedAnswers(quiz, emptyMap(), t))

    @Test fun finishedKeepsOnlyKnownAnswersAndTheVersion() {
        val a = assertNotNull(finishedAnswers(quiz, mapOf("goal" to "a", "goal2" to "a", "exam" to "z"), t))
        assertEquals(QuizAnswers(1, t, mapOf("goal" to "a")), a)
    }
}
