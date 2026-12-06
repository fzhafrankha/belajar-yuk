package app.belajaryuk.android.ui

import app.belajaryuk.android.data.Course
import app.belajaryuk.android.data.PracticeResult
import app.belajaryuk.android.data.PracticeSource
import app.belajaryuk.android.data.SchoolScore
import app.belajaryuk.android.data.ScoreKind
import app.belajaryuk.core.CoreConfig
import app.belajaryuk.core.Track
import java.time.Instant
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class CourseFormTest {
    private val start = LocalDate.of(2026, 7, 1)
    private val end = LocalDate.of(2026, 12, 31)

    private fun check(
        name: String = "Math",
        track: Track = Track.MERDEKA,
        grade: Int? = null,
        periodStart: LocalDate = start,
        periodEnd: LocalDate = end,
        examDate: LocalDate? = null,
        target: String = "",
        otherNames: List<String> = emptyList(),
    ) = validateCourse("c", name, track, grade, periodStart, periodEnd, examDate, target, otherNames)

    private fun errorOf(result: Checked<*>) = (result as Checked.Invalid).error

    @Test
    fun blankOrTooLongNameIsRejected() {
        assertEquals(FormError.NameBlank, errorOf(check(name = "   ")))
        assertEquals(FormError.NameTooLong, errorOf(check(name = "x".repeat(CoreConfig.MAX_COURSE_NAME + 1))))
        val ok = check(name = "  Math  ") as Checked.Valid
        assertEquals("Math", ok.value.name)
        assertIs<Checked.Valid<Course>>(check(name = "x".repeat(CoreConfig.MAX_COURSE_NAME)))
    }

    @Test
    fun periodEndBeforeStartIsRejected() {
        assertEquals(FormError.PeriodEndsBeforeStart, errorOf(check(periodEnd = start.minusDays(1))))
        assertIs<Checked.Valid<Course>>(check(periodEnd = start))
    }

    @Test
    fun examDateOutsidePeriodIsRejected() {
        assertEquals(FormError.ExamOutsidePeriod, errorOf(check(examDate = start.minusDays(1))))
        assertEquals(FormError.ExamOutsidePeriod, errorOf(check(examDate = end.plusDays(1))))
        assertEquals(end, (check(examDate = end) as Checked.Valid).value.examDate)
    }

    @Test
    fun targetFollowsTheTrackScale() {
        assertEquals(75.0, (check(track = Track.IGCSE, target = "7") as Checked.Valid).value.target)
        assertEquals(FormError.TargetOutOfScale, errorOf(check(track = Track.IGCSE, target = "11")))
        assertEquals(null, (check(track = Track.IGCSE, target = "") as Checked.Valid).value.target)
        assertEquals(85.5, (check(target = "85,5") as Checked.Valid).value.target)
        assertEquals(FormError.TargetOutOfScale, errorOf(check(target = "101")))
        assertEquals(80.0, (check(track = Track.OTHER, target = "80") as Checked.Valid).value.target)
        assertEquals(FormError.TargetOutOfScale, errorOf(check(track = Track.ALEVEL, target = "F")))
    }

    @Test
    fun gradeIsKeptOnlyForMerdekaAndOnlyTenToTwelve() {
        assertEquals(11, (check(grade = 11) as Checked.Valid).value.grade)
        assertEquals(null, (check(grade = 9) as Checked.Valid).value.grade)
        assertEquals(null, (check(track = Track.IGCSE, grade = 11) as Checked.Valid).value.grade)
    }

    @Test
    fun scoreInputUsesTheTrackScale() {
        val today = LocalDate.of(2026, 9, 1)
        assertEquals(Checked.Valid(85.5), validateScore(Track.MERDEKA, "85,5", today, today, start, end))
        assertEquals(FormError.ScoreOutOfScale, errorOf(validateScore(Track.MERDEKA, "abc", today, today, start, end)))
        assertEquals(Checked.Valid(95.0), validateScore(Track.IGCSE, "9", today, today, start, end))
        assertEquals(FormError.ScoreOutOfScale, errorOf(validateScore(Track.IGCSE, "", today, today, start, end)))
        assertEquals(Checked.Valid(70.0), validateScore(Track.OTHER, "70", today, today, start, end))
    }

    @Test
    fun sloppyNumberTextIsRejected() {
        val today = LocalDate.of(2026, 9, 1)
        for (text in listOf("85d", "1e2", "+85", "-0", "0x1p3")) {
            assertEquals(FormError.ScoreOutOfScale, errorOf(validateScore(Track.MERDEKA, text, today, today, start, end)), text)
            assertEquals(FormError.ScoreOutOfScale, errorOf(validateScore(Track.OTHER, text, today, today, start, end)), text)
            assertEquals(FormError.TargetOutOfScale, errorOf(check(target = text)), text)
        }
    }

    @Test
    fun futureScoreDateIsRejected() {
        val today = LocalDate.of(2026, 9, 1)
        assertEquals(FormError.DateInFuture, errorOf(validateScore(Track.MERDEKA, "80", today.plusDays(1), today, start, end)))
        assertEquals(Checked.Valid(80.0), validateScore(Track.MERDEKA, "80", today, today, start, end))
    }

    @Test
    fun scaleTextShowsAGradeOrACleanNumber() {
        assertEquals("7", scaleText(Track.IGCSE, 75.0))
        assertEquals("85", scaleText(Track.MERDEKA, 85.0))
        assertEquals("85.5", scaleText(Track.OTHER, 85.5))
    }

    @Test
    fun aNameAnotherSubjectHasIsRejected() {
        val taken = listOf("Fisika", "Matematika")
        assertEquals(FormError.NameTaken, errorOf(check(name = "fisika", otherNames = taken)))
        assertEquals(FormError.NameTaken, errorOf(check(name = "  MATEMATIKA ", otherNames = taken)))
        // The subject's own name is not in the list, so keeping it on edit is fine.
        assertIs<Checked.Valid<Course>>(check(name = "Kimia", otherNames = taken))
        // Blank is reported as blank, even next to a blank stored name.
        assertEquals(FormError.NameBlank, errorOf(check(name = " ", otherNames = listOf(" ", ""))))
    }

    @Test
    fun scoreDateOutsideThePeriodIsRejected() {
        val today = LocalDate.of(2026, 12, 31)
        fun check(date: LocalDate, now: LocalDate = today) = validateScore(Track.MERDEKA, "80", date, now, start, LocalDate.of(2026, 9, 30))
        assertEquals(FormError.ScoreOutsidePeriod, errorOf(check(start.minusDays(1))))
        assertEquals(FormError.ScoreOutsidePeriod, errorOf(check(LocalDate.of(2026, 10, 1))))
        assertEquals(Checked.Valid(80.0), check(start))
        assertEquals(Checked.Valid(80.0), check(LocalDate.of(2026, 9, 30)))
        // After today stays the future error, inside or outside the period.
        assertEquals(FormError.DateInFuture, errorOf(check(LocalDate.of(2026, 9, 1), now = LocalDate.of(2026, 8, 1))))
        assertEquals(FormError.DateInFuture, errorOf(check(LocalDate.of(2027, 1, 1))))
    }

    @Test
    fun scoresPastTheLimitDropTheOldest() {
        fun score(i: Int) = SchoolScore("s$i", "c", ScoreKind.UH, 50.0, start)
        val full = (1..CoreConfig.SCORE_LIMIT).map(::score)
        val after = withScore(full, score(0))
        assertEquals(CoreConfig.SCORE_LIMIT, after.size)
        assertEquals("s2", after.first().id)
        assertEquals("s0", after.last().id)
        assertEquals(listOf("s1"), withScore(emptyList(), score(1)).map { it.id })
    }

    @Test
    fun defaultPeriodRunsSixMonths() {
        assertEquals(LocalDate.of(2027, 1, 15), defaultPeriodEnd(LocalDate.of(2026, 7, 15)))
        assertEquals(LocalDate.of(2027, 2, 28), defaultPeriodEnd(LocalDate.of(2026, 8, 31)))
    }

    @Test
    fun pickedSubjectsBecomeCoursesWithTheDefaultPeriod() {
        val today = LocalDate.of(2026, 7, 15)
        var next = 0
        val existing = listOf(Course("old", "Fisika", Track.MERDEKA, null, start, end, null, null))
        val made = pickedCourses(
            listOf(" Matematika ", "", "matematika", "Fisika", "Kimia"), Track.IGCSE, existing, today,
        ) { "id${next++}" }
        assertEquals(listOf("Matematika", "Kimia"), made.map { it.name })
        assertEquals(listOf("id0", "id1"), made.map { it.id })
        val first = made.first()
        assertEquals(Track.IGCSE, first.track)
        assertEquals(today, first.periodStart)
        assertEquals(LocalDate.of(2027, 1, 15), first.periodEnd)
        assertEquals(null, first.target)
    }

    @Test
    fun overlongPickedNamesAreLeftOut() {
        val long = "x".repeat(CoreConfig.MAX_COURSE_NAME + 1)
        assertEquals(emptyList(), pickedCourses(listOf(long), Track.OTHER, emptyList(), start) { "i" })
    }

    @Test
    fun deletingACourseTakesItsScoresAndPracticeAlong() {
        fun course(id: String) = Course(id, id, Track.MERDEKA, null, start, end, null, null)
        val records = Records(
            courses = listOf(course("a"), course("b")),
            scores = listOf(SchoolScore("1", "a", ScoreKind.UH, 80.0, start), SchoolScore("2", "b", ScoreKind.UH, 70.0, start)),
            practice = listOf(
                PracticeResult("a", "Bab 1", 50.0, Instant.EPOCH, PracticeSource.APP),
                PracticeResult("b", "Bab 1", 60.0, Instant.EPOCH, PracticeSource.APP),
            ),
        )
        val left = records.without("a")
        assertEquals(listOf("b"), left.courses.map { it.id })
        assertEquals(listOf("2"), left.scores.map { it.id })
        assertEquals(listOf("b"), left.practice.map { it.courseId })
    }
}
