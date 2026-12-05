package app.belajaryuk.android.ui

import app.belajaryuk.android.quiz.parseQuiz
import app.belajaryuk.core.BreakPlan
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TechniqueChoiceTest {
    private val quiz = parseQuiz(File("src/main/assets/quiz.json").readText())
    private val pomodoro = quiz.technique("pomodoro")!!
    private val activeRecall = quiz.technique("active_recall")!!

    @Test fun breakPlanOnlyForTechniquesWithBreaks() {
        assertEquals(BreakPlan(30, 10), breakPlanFrom(pomodoro, "30", "10"))
        assertNull(breakPlanFrom(activeRecall, "25", "5"))
        assertNull(breakPlanFrom(null, "25", "5"))
    }

    @Test fun breakPlanOnlyFromValidNumbers() {
        for ((s, b) in listOf("" to "5", "0" to "5", "25" to "121", "abc" to "5", "999" to "5"))
            assertNull(breakPlanFrom(pomodoro, s, b), "$s/$b")
    }
}
