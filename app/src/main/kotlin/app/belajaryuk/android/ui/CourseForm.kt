package app.belajaryuk.android.ui

import app.belajaryuk.android.data.Course
import app.belajaryuk.android.data.PracticeResult
import app.belajaryuk.android.data.SCHOOL_GRADES
import app.belajaryuk.android.data.SchoolScore
import app.belajaryuk.core.CoreConfig
import app.belajaryuk.core.GradeScale
import app.belajaryuk.core.Track
import java.time.LocalDate

/** What is wrong with a form; one at a time, the first found. */
sealed interface FormError {
    data object NameBlank : FormError
    data object NameTooLong : FormError
    data object NameTaken : FormError
    data object PeriodEndsBeforeStart : FormError
    data object ExamOutsidePeriod : FormError
    data object TargetOutOfScale : FormError
    data object ScoreOutOfScale : FormError
    data object DateInFuture : FormError
    data object ScoreOutsidePeriod : FormError
}

sealed interface Checked<out T> {
    data class Valid<T>(val value: T) : Checked<T>
    data class Invalid(val error: FormError) : Checked<Nothing>
}

/**
 * [targetInput] is in the track's scale (a grade for IGCSE and A Level); blank means no target.
 * [otherNames] are the other subjects' names: history hours are matched by name, so a repeat would count twice.
 */
fun validateCourse(
    id: String,
    name: String,
    track: Track,
    grade: Int?,
    periodStart: LocalDate,
    periodEnd: LocalDate,
    examDate: LocalDate?,
    targetInput: String,
    otherNames: List<String>,
): Checked<Course> {
    val trimmed = name.trim()
    val error = when {
        trimmed.isEmpty() -> FormError.NameBlank
        trimmed.length > CoreConfig.MAX_COURSE_NAME -> FormError.NameTooLong
        otherNames.any { sameSubject(it, trimmed) } -> FormError.NameTaken
        periodEnd.isBefore(periodStart) -> FormError.PeriodEndsBeforeStart
        examDate != null && (examDate.isBefore(periodStart) || examDate.isAfter(periodEnd)) -> FormError.ExamOutsidePeriod
        else -> null
    }
    if (error != null) return Checked.Invalid(error)
    val target = targetInput.takeIf { it.isNotBlank() }?.let {
        GradeScale.toPercent(track, it) ?: return Checked.Invalid(FormError.TargetOutOfScale)
    }
    // The school year only means something for Merdeka.
    val schoolGrade = grade?.takeIf { track == Track.MERDEKA && it in SCHOOL_GRADES }
    return Checked.Valid(Course(id, trimmed, track, schoolGrade, periodStart, periodEnd, examDate, target))
}

/** The score as a percent; [input] is in the track's scale. A date outside the period would be ignored by the dashboard, so it is refused. */
fun validateScore(
    track: Track,
    input: String,
    date: LocalDate,
    today: LocalDate,
    periodStart: LocalDate,
    periodEnd: LocalDate,
): Checked<Double> {
    val percent = GradeScale.toPercent(track, input) ?: return Checked.Invalid(FormError.ScoreOutOfScale)
    if (date.isAfter(today)) return Checked.Invalid(FormError.DateInFuture)
    if (date.isBefore(periodStart) || date.isAfter(periodEnd)) return Checked.Invalid(FormError.ScoreOutsidePeriod)
    return Checked.Valid(percent)
}

fun defaultPeriodEnd(start: LocalDate): LocalDate = start.plusMonths(CoreConfig.DEFAULT_PERIOD_MONTHS.toLong())

/**
 * One course per name, with the default period. Blank, overlong and repeated names are left out,
 * and so are names [existing] already has: history hours are matched by name, so two would count twice.
 */
fun pickedCourses(names: List<String>, track: Track, existing: List<Course>, today: LocalDate, newId: () -> String): List<Course> {
    val taken = existing.map { it.name.trim().lowercase() }.toMutableSet()
    return names.map(String::trim)
        .filter { it.isNotEmpty() && it.length <= CoreConfig.MAX_COURSE_NAME && taken.add(it.lowercase()) }
        .map { Course(newId(), it, track, null, today, defaultPeriodEnd(today), null, null) }
}

/** [new] added at the end; past [CoreConfig.SCORE_LIMIT] the oldest added are dropped, as with practice results. */
fun withScore(scores: List<SchoolScore>, new: SchoolScore): List<SchoolScore> = (scores + new).takeLast(CoreConfig.SCORE_LIMIT)

/** Everything stored per course, so a delete cannot leave scores or practice behind. */
data class Records(val courses: List<Course>, val scores: List<SchoolScore>, val practice: List<PracticeResult>) {
    fun without(courseId: String) = Records(
        courses.filterNot { it.id == courseId },
        scores.filterNot { it.courseId == courseId },
        practice.filterNot { it.courseId == courseId },
    )
}

/** [percent] as the user types it in the track's scale: a grade for IGCSE and A Level, else a number without a trailing ".0". */
fun scaleText(track: Track, percent: Double): String =
    if (GradeScale.labels(track).isEmpty()) percent.toString().removeSuffix(".0") else GradeScale.toLabel(track, percent)
