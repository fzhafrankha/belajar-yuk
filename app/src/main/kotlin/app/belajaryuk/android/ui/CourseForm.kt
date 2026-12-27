package app.belajaryuk.android.ui

import app.belajaryuk.android.data.Course
import app.belajaryuk.android.data.PracticeResult
import app.belajaryuk.android.data.SCHOOL_GRADES
import app.belajaryuk.android.data.SchoolScore
import app.belajaryuk.core.CoreConfig
import app.belajaryuk.core.CustomScaleError
import app.belajaryuk.core.GradeScale
import app.belajaryuk.core.ScaleSpec
import app.belajaryuk.core.ScoreScale
import app.belajaryuk.core.Track
import java.time.LocalDate
import java.util.Locale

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
 * [targetInput] is in the subject's scale (a grade for IGCSE and A Level, or the [scale] of an Other subject); blank means no target.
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
    catalogId: String? = null,
    scale: ScaleSpec? = null,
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
    val stored = storedScale(track, scale)
    val target = targetInput.takeIf { it.isNotBlank() }?.let {
        GradeScale.of(track, stored).toPercent(it) ?: return Checked.Invalid(FormError.TargetOutOfScale)
    }
    // The school year only means something for Merdeka.
    val schoolGrade = grade?.takeIf { track == Track.MERDEKA && it in SCHOOL_GRADES }
    return Checked.Valid(Course(id, trimmed, track, schoolGrade, periodStart, periodEnd, examDate, target, catalogId, stored))
}

/** What is stored: a usable scale on Other only, and none for 0..100, the default, so such a subject is stored as before scales. */
internal fun storedScale(track: Track, scale: ScaleSpec?): ScaleSpec? =
    scale?.takeIf { track == Track.OTHER && it != ScaleSpec() && GradeScale.of(it) != null }

fun validateScore(track: Track, input: String, date: LocalDate, today: LocalDate, periodStart: LocalDate, periodEnd: LocalDate) =
    validateScore(GradeScale.of(track), input, date, today, periodStart, periodEnd)

/** The score as a percent; [input] is in the subject's [scale]. A date outside the period would be ignored by the dashboard, so it is refused. */
fun validateScore(
    scale: ScoreScale,
    input: String,
    date: LocalDate,
    today: LocalDate,
    periodStart: LocalDate,
    periodEnd: LocalDate,
): Checked<Double> {
    val percent = scale.toPercent(input) ?: return Checked.Invalid(FormError.ScoreOutOfScale)
    if (date.isAfter(today)) return Checked.Invalid(FormError.DateInFuture)
    if (date.isBefore(periodStart) || date.isAfter(periodEnd)) return Checked.Invalid(FormError.ScoreOutsidePeriod)
    return Checked.Valid(percent)
}

/** The semester [today] is in, as first and last day: July-December or January-June. */
fun defaultPeriod(today: LocalDate): Pair<LocalDate, LocalDate> {
    val startMonth = if (today.monthValue >= CoreConfig.FIRST_SEMESTER_START_MONTH) {
        CoreConfig.FIRST_SEMESTER_START_MONTH
    } else {
        CoreConfig.SECOND_SEMESTER_START_MONTH
    }
    val start = LocalDate.of(today.year, startMonth, CoreConfig.SEMESTER_START_DAY)
    return start to start.plusMonths(CoreConfig.SEMESTER_MONTHS.toLong()).minusDays(1)
}

/** False when the earliest day is after the latest (a period that has not started), so a picker would be empty or inverted. */
fun canPickDate(earliest: LocalDate?, latest: LocalDate?): Boolean =
    earliest == null || latest == null || !earliest.isAfter(latest)

/** A subject chosen in the add form: [catalogId] is null for a typed name. */
data class PickedSubject(val name: String, val catalogId: String?)

/**
 * One course per name, with the current semester as its period. Blank, overlong and repeated names are left out,
 * and so are names [existing] already has: history hours are matched by name, so two would count twice.
 */
fun pickedCourses(
    picks: List<PickedSubject>,
    track: Track,
    existing: List<Course>,
    today: LocalDate,
    scale: ScaleSpec? = null,
    newId: () -> String,
): List<Course> {
    val stored = storedScale(track, scale)
    val taken = existing.map { it.name.trim().lowercase() }.toMutableSet()
    val (periodStart, periodEnd) = defaultPeriod(today)
    return picks.map { it.copy(name = it.name.trim()) }
        .filter { it.name.isNotEmpty() && it.name.length <= CoreConfig.MAX_COURSE_NAME && taken.add(it.name.lowercase()) }
        .map { Course(newId(), it.name, track, null, periodStart, periodEnd, null, null, it.catalogId, stored) }
}

/**
 * [new] added at the end, replacing a score with the same id so saving twice adds one;
 * past [CoreConfig.SCORE_LIMIT] the oldest added are dropped, as with practice results.
 */
fun withScore(scores: List<SchoolScore>, new: SchoolScore): List<SchoolScore> =
    (scores.filterNot { it.id == new.id } + new).takeLast(CoreConfig.SCORE_LIMIT)

/** Everything stored per course, so a delete cannot leave scores or practice behind. */
data class Records(val courses: List<Course>, val scores: List<SchoolScore>, val practice: List<PracticeResult>) {
    fun without(courseId: String) = Records(
        courses.filterNot { it.id == courseId },
        scores.filterNot { it.courseId == courseId },
        practice.filterNot { it.courseId == courseId },
    )
}

/** [value] with the [locale]'s decimal separator, at most two decimals, no exponent and no trailing zeros. */
fun formatNumber(value: Double, locale: Locale): String = GradeScale.format(value, locale)

fun scaleText(track: Track, percent: Double, locale: Locale): String = scaleText(GradeScale.of(track), percent, locale)

/** [percent] as the user types it in [scale]: a grade, else a number without a trailing zero. */
fun scaleText(scale: ScoreScale, percent: Double, locale: Locale): String = scale.toExact(percent, locale)

/** The grading scale being picked in a form: a preset id or [CUSTOM], with the typed numbers of a custom scale. */
data class ScaleChoice(val key: String = PERCENT_KEY, val min: String = "", val max: String = "", val higherIsBetter: Boolean = true) {
    val error: CustomScaleError? get() = if (key == CUSTOM) GradeScale.customScaleError(min, max) else null

    /** Null while a custom scale has an error. */
    val spec: ScaleSpec? get() =
        if (key == CUSTOM) GradeScale.customScale(min, max, higherIsBetter) else GradeScale.PRESETS.firstOrNull { it.id == key }?.spec

    companion object {
        const val CUSTOM = "custom"
        private val PERCENT_KEY = GradeScale.PRESETS.first().id

        /** The choice that shows [spec]: its preset, else a custom number scale; null and bad scales are the default. */
        fun of(spec: ScaleSpec?, locale: Locale): ScaleChoice {
            val usable = spec?.takeIf { GradeScale.of(it) != null } ?: return ScaleChoice()
            GradeScale.PRESETS.firstOrNull { it.spec == usable }?.let { return ScaleChoice(it.id) }
            // Only a number scale can be custom; labels come from presets.
            if (usable.labels.isNotEmpty()) return ScaleChoice()
            return ScaleChoice(CUSTOM, formatNumber(usable.min, locale), formatNumber(usable.max, locale), usable.higherIsBetter)
        }
    }
}
