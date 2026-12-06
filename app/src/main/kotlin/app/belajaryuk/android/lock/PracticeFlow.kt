package app.belajaryuk.android.lock

import app.belajaryuk.android.data.Course
import app.belajaryuk.android.data.Curriculum
import org.json.JSONObject

/** Courses linked to a catalogue subject with practice packs, looked up in the course's own track. */
fun practiceCourses(courses: List<Course>, curricula: List<Curriculum>): List<Course> = courses.filter { course ->
    val subjects = curricula.firstOrNull { it.track == course.track }?.subjects.orEmpty()
    course.catalogId != null && subjects.any { it.id == course.catalogId && it.hasPractice }
}

/** A result is stored only while the session practice was opened in still runs: both are session windows (start, in millis). */
fun canSavePractice(sessionWindow: Long?, practicingWindow: Long?): Boolean = sessionWindow != null && sessionWindow == practicingWindow

/**
 * One chapter's practice: [choices] maps question id to the chosen option. Answers are frozen once [finished], and
 * [saved] turns true only after a finished practice was stored, so the result is stored once.
 */
data class PracticeProgress(val chapterId: String?, val choices: Map<String, Int>, val finished: Boolean, val saved: Boolean) {
    fun answer(questionId: String, option: Int): PracticeProgress = if (finished) this else copy(choices = choices + (questionId to option))

    /** False when nothing was answered: a 0% from no attempt must not be stored. Skipped questions after an answer still count as wrong. */
    val hasAnswers: Boolean get() = choices.isNotEmpty()

    fun finish(): PracticeProgress = copy(finished = true)

    fun markSaved(): PracticeProgress = if (finished) copy(saved = true) else this
}

val NO_PRACTICE = PracticeProgress(null, emptyMap(), finished = false, saved = false)

fun PracticeProgress.toSaved(): String = JSONObject()
    .put("chapter", chapterId ?: JSONObject.NULL)
    .put("choices", JSONObject(choices))
    .put("finished", finished)
    .put("saved", saved)
    .toString()

/** Never throws: damaged text is [NO_PRACTICE]. */
fun practiceProgressFromSaved(text: String): PracticeProgress = runCatching {
    val o = JSONObject(text)
    val chapter = o.get("chapter")
    val choices = o.getJSONObject("choices")
    PracticeProgress(
        chapterId = if (chapter == JSONObject.NULL) null else chapter as String,
        choices = choices.keys().asSequence().associateWith { choices.get(it) as Int },
        finished = o.get("finished") as Boolean,
        saved = o.get("saved") as Boolean,
    )
}.getOrDefault(NO_PRACTICE)
