package app.belajaryuk.android.ui

import app.belajaryuk.android.data.Course
import app.belajaryuk.android.data.HistoryEntry
import app.belajaryuk.android.data.PracticeResult
import app.belajaryuk.android.data.PracticeSource
import app.belajaryuk.android.data.SchoolScore
import app.belajaryuk.android.data.ScoreKind
import app.belajaryuk.core.CoreConfig
import app.belajaryuk.core.Mastery
import app.belajaryuk.core.Outcome
import app.belajaryuk.core.Track
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DashboardTest {
    private val start = LocalDate.of(2026, 1, 1)
    private val end = LocalDate.of(2026, 6, 30)
    private val today = LocalDate.of(2026, 3, 11) // a Wednesday
    private val zone = ZoneOffset.UTC

    private fun course(
        id: String = "c1",
        name: String = "Math",
        examDate: LocalDate? = null,
        target: Double? = null,
    ) = Course(id, name, Track.MERDEKA, null, start, end, examDate, target)

    private fun score(percent: Double, date: LocalDate, kind: ScoreKind = ScoreKind.UH, courseId: String = "c1") =
        SchoolScore("$courseId-$date-$kind", courseId, kind, percent, date)

    /** A perfect line of +1 percent a day, so the forecast is easy to read. */
    private fun line(courseId: String = "c1") = listOf(
        score(60.0, start.plusDays(10), courseId = courseId),
        score(70.0, start.plusDays(20), courseId = courseId),
        score(80.0, start.plusDays(30), courseId = courseId),
    )

    private fun build(
        courses: List<Course>,
        scores: List<SchoolScore> = emptyList(),
        practice: List<PracticeResult> = emptyList(),
        history: List<HistoryEntry> = emptyList(),
    ) = buildDashboard(courses, scores, practice, history, today, zone)

    /** [at] seconds after the start of the second day of the period, so the result is in-period. */
    private fun practice(chapter: String, percent: Double, at: Long) =
        practiceAt(chapter, percent, start.plusDays(1).atStartOfDay(zone).toInstant().plusSeconds(at))

    private fun practiceAt(chapter: String, percent: Double, at: Instant) =
        PracticeResult("c1", chapter, percent, at, PracticeSource.APP)

    private fun session(subject: String, day: LocalDate, minutes: Long) =
        day.atTime(10, 0).toInstant(zone).let { HistoryEntry(subject, it, it.plusSeconds(minutes * 60), Outcome.COMPLETED) }

    @Test fun scoresOutsideThePeriodAreKeptOutOfTheForecast() {
        val outside = score(0.0, start.minusDays(1)) // would drag the line down
        val row = build(listOf(course()), line() + outside).rows.single()
        assertEquals(3, assertIs<Outlook.Estimate>(row.outlook).scoreCount)
        assertEquals(listOf(60.0, 70.0, 80.0), row.scores.map { it.percent })
    }

    @Test fun threeScoresGiveAnEstimateAtTheExamDate() {
        val exam = start.plusDays(35)
        val estimate = assertIs<Outlook.Estimate>(build(listOf(course(examDate = exam)), line()).rows.single().outlook)
        assertEquals(85.0, estimate.forecast.point, 1e-9)
        val atPeriodEnd = assertIs<Outlook.Estimate>(build(listOf(course()), line()).rows.single().outlook)
        assertEquals(100.0, atPeriodEnd.forecast.point, 1e-9) // clamped: the line runs past 100 by June
    }

    @Test fun twoScoresGiveNotEnough() {
        val row = build(listOf(course(target = 90.0)), line().take(2)).rows.single()
        assertEquals(Outlook.NotEnough, row.outlook)
        assertNull(row.gap)
        assertNull(row.reaches)
    }

    @Test fun aSasScoreInThePeriodShowsTheActualResult() {
        val scores = line() + score(70.0, start.plusDays(40), ScoreKind.SAS) + score(88.0, start.plusDays(50), ScoreKind.SAS)
        val row = build(listOf(course(target = 85.0)), scores).rows.single()
        assertEquals(Outlook.Actual(88.0), row.outlook)
        assertEquals(true, row.reaches)
        assertEquals(-3.0, row.gap!!, 1e-9)
        val below = build(listOf(course(target = 90.0)), scores).rows.single()
        assertEquals(false, below.reaches)
    }

    @Test fun gapIsTargetMinusPointAndNullWithoutTarget() {
        val exam = start.plusDays(35)
        val withTarget = build(listOf(course(examDate = exam, target = 90.0)), line()).rows.single()
        assertEquals(5.0, withTarget.gap!!, 1e-9)
        assertEquals(false, withTarget.reaches) // low end 82 < 90
        val without = build(listOf(course(examDate = exam)), line()).rows.single()
        assertNull(without.gap)
        assertNull(without.reaches)
    }

    @Test fun rowsAreSortedByLargestGapFirstThenNoGapThenName() {
        val courses = listOf(
            course("b", "banana"),
            course("a", "Apple"),
            course("small", "Small", target = 90.0),
            course("big", "Big", target = 100.0),
        )
        val sas = listOf(
            score(70.0, start.plusDays(40), ScoreKind.SAS, "small"),
            score(50.0, start.plusDays(40), ScoreKind.SAS, "big"),
        )
        assertEquals(listOf("Big", "Small", "Apple", "banana"), build(courses, sas).rows.map { it.course.name })
    }

    @Test fun summaryCountsOnlyCoursesWithATarget() {
        val courses = listOf(course("a", "A", target = 80.0), course("b", "B", target = 95.0), course("c", "C"))
        val sas = listOf(
            score(85.0, start.plusDays(5), ScoreKind.SAS, "a"),
            score(70.0, start.plusDays(5), ScoreKind.SAS, "b"),
            score(99.0, start.plusDays(5), ScoreKind.SAS, "c"),
        )
        val dashboard = build(courses, sas)
        assertEquals(2, dashboard.withTarget)
        assertEquals(1, dashboard.reaching)
    }

    @Test fun noCoursesGivesAnEmptyDashboard() {
        val dashboard = build(emptyList())
        assertTrue(dashboard.rows.isEmpty())
        assertEquals(0, dashboard.withTarget)
        assertEquals(0, dashboard.reaching)
        assertNull(dashboard.averageGain)
    }

    @Test fun averageGainIsTheMeanOfCoursesThatHaveOne() {
        val courses = listOf(course("a", "A"), course("b", "B"), course("c", "C"))
        val scores = listOf(
            score(50.0, start.plusDays(1), courseId = "a"), score(60.0, start.plusDays(2), courseId = "a"),
            score(50.0, start.plusDays(1), courseId = "b"), score(80.0, start.plusDays(2), courseId = "b"),
            score(50.0, start.plusDays(1), courseId = "c"),
        )
        assertEquals(20.0, build(courses, scores).averageGain!!, 1e-9)
    }

    @Test fun weeklyMinutesMatchHistoryBySubjectName() {
        val monday = today.with(DayOfWeek.MONDAY) // 2026-03-09
        val history = listOf(
            session("matematika ", monday, 30), // this week, name differs by space and case
            session("Matematika", monday.plusDays(2), 15),
            session("Matematika", monday.minusDays(1), 20), // Sunday: last week
            session("Matematika", monday.minusWeeks(4), 10), // oldest week shown
            session("Matematika", monday.minusWeeks(5), 99), // too old
            session("Physics", monday, 60), // another subject
        )
        val row = build(listOf(course(name = "Matematika")), history = history).rows.single()
        assertEquals(listOf(10, 0, 0, 20, 45), row.weeklyMinutes)
    }

    @Test fun weeklyMinutesUseTheGivenZoneAndCountNegativeAsZero() {
        val jakarta = ZoneId.of("Asia/Jakarta")
        val monday = today.with(DayOfWeek.MONDAY)
        // 20:00 UTC on Sunday is already Monday 03:00 in Jakarta.
        val sundayEvening = monday.minusDays(1).atTime(20, 0).toInstant(ZoneOffset.UTC)
        val history = listOf(
            HistoryEntry("Math", sundayEvening, sundayEvening.plusSeconds(600), Outcome.COMPLETED),
            HistoryEntry("Math", sundayEvening, sundayEvening.minusSeconds(600), Outcome.INTERRUPTED),
        )
        val row = buildDashboard(listOf(course(name = "Math")), emptyList(), emptyList(), history, today, jakarta).rows.single()
        assertEquals(listOf(0, 0, 0, 0, 10), row.weeklyMinutes)
    }

    @Test fun masteryUsesTheLatestResultPerChapter() {
        val results = listOf(practice("ch1", 20.0, 1), practice("ch1", 80.0, 2), practice("ch2", 60.0, 1))
        val mastery = build(listOf(course()), practice = results).rows.single().mastery!!
        assertEquals(70.0, mastery.percent, 1e-9)
        assertEquals(2, mastery.chapters)
        assertNull(build(listOf(course())).rows.single().mastery)
    }

    @Test fun practiceOutsideThePeriodDoesNotCount() {
        val before = practiceAt("ch1", 10.0, start.minusDays(1).atTime(23, 59).toInstant(zone))
        val after = practiceAt("ch2", 10.0, end.plusDays(1).atStartOfDay(zone).toInstant())
        val inside = practiceAt("ch3", 90.0, end.atTime(23, 59).toInstant(zone))
        val mastery = build(listOf(course()), practice = listOf(before, after, inside)).rows.single().mastery!!
        assertEquals(Mastery(90.0, 1), mastery)
        assertNull(build(listOf(course()), practice = listOf(before, after)).rows.single().mastery)
    }

    @Test fun periodEdgesUseTheGivenZone() {
        val jakarta = ZoneId.of("Asia/Jakarta")
        // 17:30 UTC on 30 June is 00:30 on 1 July in Jakarta: past the period end there.
        val late = practiceAt("ch1", 50.0, end.atTime(17, 30).toInstant(ZoneOffset.UTC))
        assertNull(buildDashboard(listOf(course()), emptyList(), listOf(late), emptyList(), today, jakarta).rows.single().mastery)
    }

    @Test fun twoResultsForOneStableChapterIdUseTheNewestOnly() {
        val id = "merdeka-mathematics-10-eksponen"
        val results = listOf(practice(id, 90.0, 10), practice(id, 30.0, 20))
        assertEquals(Mastery(30.0, 1), build(listOf(course()), practice = results).rows.single().mastery)
    }

    @Test fun chaptersOfDifferentCatalogsCountSeparately() {
        val results = listOf(practice("pearson:ial-maths-p1", 80.0, 1), practice("merdeka-mathematics-10-eksponen", 60.0, 1))
        assertEquals(Mastery(70.0, 2), build(listOf(course()), practice = results).rows.single().mastery)
    }

    @Test fun practiceMovesTheForecastByThe15PercentBlend() {
        val exam = start.plusDays(35) // trend point 85
        val plain = assertIs<Outlook.Estimate>(build(listOf(course(examDate = exam)), line()).rows.single().outlook)
        val blended = assertIs<Outlook.Estimate>(
            build(listOf(course(examDate = exam)), line(), listOf(practice("ch1", 40.0, 1), practice("ch2", 40.0, 1))).rows.single().outlook,
        )
        assertEquals(0.85 * 85.0 + 0.15 * 40.0, blended.forecast.point, 1e-9)
        assertTrue(blended.forecast.point < plain.forecast.point)
    }

    @Test fun anEstimateReachesTheTargetOnlyThroughItsLowerBound() {
        val exam = start.plusDays(35)
        val forecast = assertIs<Outlook.Estimate>(build(listOf(course(examDate = exam)), line()).rows.single().outlook).forecast
        assertEquals(85.0, forecast.point, 1e-9)
        assertEquals(82.0, forecast.low, 1e-9)

        // The point clears this target but the low end does not: never over-optimistic.
        val pointOnly = build(listOf(course(examDate = exam, target = forecast.point - 1.0)), line()).rows.single()
        assertEquals(false, pointOnly.reaches)

        // Exactly on the lower bound counts as reaching it.
        val onLow = build(listOf(course(examDate = exam, target = forecast.low)), line()).rows.single()
        assertEquals(true, onLow.reaches)
    }

    @Test fun rowsMixTiesNegativeGapsAndNoGapInOneOrder() {
        val courses = listOf(
            course("n", "None"),
            course("o", "Over", target = 60.0),
            course("b", "Beta", target = 80.0),
            course("a", "alpha", target = 80.0),
            course("z", "Zed", target = 90.0),
        )
        val sas = courses.map { score(70.0, start.plusDays(40), ScoreKind.SAS, it.id) }
        // Gaps: Zed 20, alpha and Beta 10 (tie, by name ignoring case: a case-sensitive sort would put Beta first), Over -10, None has no target.
        assertEquals(listOf("Zed", "alpha", "Beta", "Over", "None"), build(courses, sas).rows.map { it.course.name })
    }

    @Test fun anEdexcelCourseSteadyOnItsTargetGradeReaches() {
        val igcse = Course("c1", "Math", Track.IGCSE, null, start, end, null, 75.0)
        val steady = listOf(10L, 20L, 30L).map { score(75.0, start.plusDays(it)) }
        val dashboard = build(listOf(igcse), steady)
        val row = dashboard.rows.single()
        assertEquals(true, row.reaches)
        assertEquals(1, dashboard.reaching)
        // The range is at least half a grade band each way, so the shown grades differ.
        val forecast = assertIs<Outlook.Estimate>(row.outlook).forecast
        assertEquals(CoreConfig.GRADE_HALF_BAND, (forecast.high - forecast.low) / 2, 1e-9)
        // A grade below the target still does not reach it.
        val under = build(listOf(igcse.copy(target = 85.0)), steady).rows.single()
        assertEquals(false, under.reaches)
        // The 0-100 tracks keep the narrower minimum.
        val merdeka = assertIs<Outlook.Estimate>(build(listOf(course()), steady).rows.single().outlook).forecast
        assertEquals(CoreConfig.FORECAST_MIN_HALF_WIDTH, (merdeka.high - merdeka.low) / 2, 1e-9)
    }

    @Test fun blankSubjectsNeverMatch() {
        assertTrue(sameSubject(" Math", "math "))
        assertFalse(sameSubject("", ""))
        assertFalse(sameSubject("  ", ""))
        assertFalse(sameSubject("Math", " "))
        val monday = today.with(DayOfWeek.MONDAY)
        val history = listOf(session(" ", monday, 30), session("", monday, 30))
        assertEquals(List(5) { 0 }, build(listOf(course(name = "Math")), history = history).rows.single().weeklyMinutes)
        assertEquals(List(5) { 0 }, build(listOf(course(name = "")), history = history).rows.single().weeklyMinutes)
    }

    @Test fun aSasScoreOutsideThePeriodIsIgnored() {
        val outside = score(95.0, end.plusDays(1), ScoreKind.SAS)
        assertIs<Outlook.Estimate>(build(listOf(course()), line() + outside).rows.single().outlook)
        assertEquals(Outlook.NotEnough, build(listOf(course()), line().take(2) + outside).rows.single().outlook)
    }

    @Test fun aTargetCourseWithoutAJudgmentIsLeftOutOfTheSummary() {
        val dashboard = build(listOf(course(target = 80.0)), line().take(2))
        assertEquals(0, dashboard.withTarget)
        assertEquals(0, dashboard.reaching)
    }

    @Test fun historyInAFutureWeekIsLeftOut() {
        val nextMonday = today.with(DayOfWeek.MONDAY).plusWeeks(1)
        val row = build(listOf(course(name = "Math")), history = listOf(session("Math", nextMonday, 30))).rows.single()
        assertEquals(List(5) { 0 }, row.weeklyMinutes)
    }
}
