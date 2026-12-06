package app.belajaryuk.android.lock

import app.belajaryuk.android.data.Course
import app.belajaryuk.android.data.Curriculum
import app.belajaryuk.android.data.Subject
import app.belajaryuk.core.Bilingual
import app.belajaryuk.core.Track
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PracticeFlowTest {
    private val name = Bilingual("Matematika", "Mathematics")
    private val curricula = listOf(
        Curriculum(Track.MERDEKA, listOf(Subject("matematika", name, true), Subject("sejarah", name, false))),
        Curriculum(Track.IGCSE, listOf(Subject("mathematics", name, true))),
    )
    private val day = LocalDate.of(2026, 7, 1)
    private fun course(id: String, track: Track, catalogId: String?) =
        Course(id, id, track, 10, day, day.plusMonths(5), null, null, catalogId)

    private val empty = PracticeProgress(null, emptyMap(), finished = false, saved = false)

    @Test fun onlyLinkedCoursesWithPracticeInTheirOwnTrackRemain() {
        val kept = course("a", Track.MERDEKA, "matematika")
        val courses = listOf(
            kept,
            course("typed", Track.MERDEKA, null),
            course("noPractice", Track.MERDEKA, "sejarah"),
            course("unknown", Track.MERDEKA, "fisika"),
            // The id exists, but only in the other track's catalogue.
            course("otherTrack", Track.IGCSE, "matematika"),
        )
        assertEquals(listOf(kept), practiceCourses(courses, curricula))
    }

    @Test fun noCatalogueMeansNoPractice() =
        assertEquals(emptyList(), practiceCourses(listOf(course("a", Track.MERDEKA, "matematika")), emptyList()))

    @Test fun answeringTheSameQuestionAgainReplacesTheChoice() {
        val p = empty.copy(chapterId = "bab").answer("q1", 0).answer("q2", 1).answer("q1", 2)
        assertEquals(mapOf("q1" to 2, "q2" to 1), p.choices)
    }

    @Test fun finishingWithoutAnswersIsStillFinished() {
        val p = empty.copy(chapterId = "bab").finish()
        assertTrue(p.finished)
        assertEquals(emptyMap(), p.choices)
    }

    @Test fun answersAreFrozenOnceFinished() {
        val p = empty.copy(chapterId = "bab").answer("q1", 0).finish()
        assertEquals(p, p.answer("q1", 3))
    }

    @Test fun markSavedTakesEffectOnlyOnceAndOnlyWhenFinished() {
        assertFalse(empty.copy(chapterId = "bab").markSaved().saved)
        val saved = empty.copy(chapterId = "bab").finish().markSaved()
        assertTrue(saved.saved)
        assertEquals(saved, saved.markSaved())
    }

    @Test fun savedTextRoundTrips() {
        val odd = "q=1;\"x\",y"
        for (p in listOf(
            empty,
            empty.copy(chapterId = "merdeka-mathematics-10-eksponen", choices = mapOf("q1" to 0, odd to 3)),
            empty.copy(chapterId = "bab", choices = mapOf("q1" to 1)).finish().markSaved(),
        )) {
            assertEquals(p, practiceProgressFromSaved(p.toSaved()))
        }
    }

    @Test fun damagedTextGivesEmptyProgress() {
        for (text in listOf("", "{", "null", "[]", "{\"chapter\":5}", "{\"choices\":{\"q\":\"a\"}}", "{\"finished\":\"yes\"}")) {
            assertEquals(empty, practiceProgressFromSaved(text), text)
        }
    }

    @Test fun practiceIsSavedOnlyWhileItsOwnSessionStillRuns() {
        assertTrue(canSavePractice(sessionWindow = 100L, practicingWindow = 100L))
        assertFalse(canSavePractice(sessionWindow = null, practicingWindow = 100L))
        assertFalse(canSavePractice(sessionWindow = 200L, practicingWindow = 100L))
        assertFalse(canSavePractice(sessionWindow = 100L, practicingWindow = null))
        assertFalse(canSavePractice(sessionWindow = null, practicingWindow = null))
    }

    @Test fun aPracticeWithoutAnyAnswerHasNothingToSave() {
        val opened = empty.copy(chapterId = "bab")

        assertFalse(opened.hasAnswers)
        assertFalse(opened.finish().markSaved().hasAnswers)
        assertTrue(opened.answer("q1", 0).hasAnswers)
    }
}
