package app.belajaryuk.android.ui

import app.belajaryuk.android.data.Course
import app.belajaryuk.android.data.HistoryEntry
import app.belajaryuk.android.data.PracticeResult
import app.belajaryuk.android.data.SchoolScore
import app.belajaryuk.android.data.ScoreKind
import app.belajaryuk.core.CoreConfig
import app.belajaryuk.core.Forecast
import app.belajaryuk.core.GradeScale
import app.belajaryuk.core.Mastery
import app.belajaryuk.core.ScorePoint
import app.belajaryuk.core.forecastAt
import app.belajaryuk.core.gainSinceStart
import app.belajaryuk.core.Track
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId

private const val WEEKS_SHOWN = 5

/** What a course shows as its result: the real SAS, a forecast, or too little to say. */
sealed interface Outlook {
    data class Actual(val percent: Double) : Outlook
    data class Estimate(val forecast: Forecast, val scoreCount: Int) : Outlook
    data object NotEnough : Outlook
}

/** [weeklyMinutes] runs oldest week first; [scores] are the in-period ones, by date. */
data class CourseRow(
    val course: Course,
    val outlook: Outlook,
    val gain: Double?,
    val gap: Double?,
    val reaches: Boolean?,
    val weeklyMinutes: List<Int>,
    val mastery: Mastery?,
    val scores: List<SchoolScore>,
)

/** [withTarget] counts only courses with a target and a judgment (an actual result or a forecast); [reaching] those that reach it. */
data class Dashboard(val rows: List<CourseRow>, val reaching: Int, val withTarget: Int, val averageGain: Double?)

/** Trimmed, case-insensitive match; a blank name never matches, not even another blank one. */
fun sameSubject(a: String, b: String): Boolean =
    a.isNotBlank() && b.isNotBlank() && a.trim().equals(b.trim(), ignoreCase = true)

fun buildDashboard(
    courses: List<Course>,
    scores: List<SchoolScore>,
    practice: List<PracticeResult>,
    history: List<HistoryEntry>,
    today: LocalDate,
    zone: ZoneId,
): Dashboard {
    val rows = courses.map { buildRow(it, scores, practice, history, today, zone) }
        .sortedWith(compareBy<CourseRow>({ it.gap == null }, { -(it.gap ?: 0.0) }, { it.course.name.lowercase() }))
    val judged = rows.mapNotNull { it.reaches }
    return Dashboard(rows, judged.count { it }, judged.size, rows.mapNotNull { it.gain }.average().takeIf { !it.isNaN() })
}

private fun buildRow(
    course: Course,
    allScores: List<SchoolScore>,
    allPractice: List<PracticeResult>,
    history: List<HistoryEntry>,
    today: LocalDate,
    zone: ZoneId,
): CourseRow {
    // Scores outside the period stay in the store but never count.
    val scores = allScores
        .filter { it.courseId == course.id && it.date in course.periodStart..course.periodEnd }
        .sortedBy { it.date }
    val points = scores.map { ScorePoint(it.date.toEpochDay(), it.percent) }

    // Chapters are keyed by their stable id; results outside the period never count, like scores.
    val mastery = allPractice
        .filter { it.courseId == course.id && it.at.atZone(zone).toLocalDate() in course.periodStart..course.periodEnd }
        .groupBy { it.chapter }
        .map { (_, results) -> results.maxBy { it.at }.percent }
        .takeIf { it.isNotEmpty() }
        ?.let { Mastery(it.average(), it.size) }

    val sas = scores.lastOrNull { it.kind == ScoreKind.SAS }
    // The grade tracks map to coarse bands, so their range is never narrower than half a band.
    val minHalfWidth = if (GradeScale.labels(course.track).isEmpty()) CoreConfig.FORECAST_MIN_HALF_WIDTH else CoreConfig.GRADE_HALF_BAND
    val forecast = forecastAt(points, (course.examDate ?: course.periodEnd).toEpochDay(), mastery, minHalfWidth)
    val outlook = when {
        sas != null -> Outlook.Actual(sas.percent)
        forecast != null -> Outlook.Estimate(forecast, scores.size)
        else -> Outlook.NotEnough
    }

    val target = course.target
    val value = when (outlook) {
        is Outlook.Actual -> outlook.percent
        is Outlook.Estimate -> outlook.forecast.point
        Outlook.NotEnough -> null
    }
    val reaches = when {
        target == null -> null
        outlook is Outlook.Estimate -> meetsTarget(course.track, outlook.forecast.low, target)
        outlook is Outlook.Actual -> meetsTarget(course.track, outlook.percent, target)
        else -> null
    }
    return CourseRow(
        course, outlook, gainSinceStart(points),
        gap = if (target != null && value != null) target - value else null,
        reaches, weeklyMinutes(course, history, today, zone), mastery, scores,
    )
}

/** The 0-100 tracks compare the numbers; IGCSE and A Level compare the grades shown, so a score inside the target's band reaches it. */
internal fun meetsTarget(track: Track, value: Double, target: Double): Boolean {
    val labels = GradeScale.labels(track)
    if (labels.isEmpty()) return value >= target
    return labels.indexOf(GradeScale.toLabel(track, value)) <= labels.indexOf(GradeScale.toLabel(track, target))
}

private fun weeklyMinutes(course: Course, history: List<HistoryEntry>, today: LocalDate, zone: ZoneId): List<Int> {
    val thisMonday = today.with(DayOfWeek.MONDAY)
    val mondays = (WEEKS_SHOWN - 1 downTo 0).map { thisMonday.minusWeeks(it.toLong()) }
    val byWeek = history.filter { sameSubject(it.subject, course.name) }
        .groupBy { it.start.atZone(zone).toLocalDate().with(DayOfWeek.MONDAY) }
    return mondays.map { monday -> byWeek[monday].orEmpty().sumOf { studiedMinutes(it) } }
}
