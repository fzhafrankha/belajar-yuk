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
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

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

    private val indonesian = Locale.forLanguageTag("id-ID")

    @Test
    fun scaleTextShowsAGradeOrACleanNumber() {
        assertEquals("7", scaleText(Track.IGCSE, 75.0, Locale.US))
        assertEquals("85", scaleText(Track.MERDEKA, 85.0, Locale.US))
        assertEquals("85.5", scaleText(Track.OTHER, 85.5, Locale.US))
    }

    @Test
    fun numbersUseTheLocaleSeparatorWithAtMostTwoDecimals() {
        assertEquals("78,5", scaleText(Track.MERDEKA, 78.5, indonesian))
        assertEquals("78.5", scaleText(Track.MERDEKA, 78.5, Locale.US))
        assertEquals("85,26", formatNumber(85.256, indonesian))
        assertEquals("0", formatNumber(0.0001, indonesian))
        assertEquals("0", formatNumber(0.0001, Locale.US)) // never "1.0E-4"
        assertEquals("100", formatNumber(100.0, Locale.US))
        assertEquals("1234567.5", formatNumber(1_234_567.5, Locale.US))
    }

    @Test
    fun aTypedScoreWithEitherSeparatorStillParses() {
        // What the field shows in Indonesian is accepted back as typed.
        val shown = scaleText(Track.MERDEKA, 78.5, indonesian)
        assertEquals(Checked.Valid(78.5), validateScore(Track.MERDEKA, shown, start, start, start, end))
        assertEquals(Checked.Valid(78.5), validateScore(Track.MERDEKA, "78.5", start, start, start, end))
    }

    @Test
    fun savingTheSameScoreTwiceKeepsOne() {
        val score = SchoolScore("s", "c", ScoreKind.UH, 80.0, start)
        val other = SchoolScore("t", "c", ScoreKind.UH, 70.0, start)
        assertEquals(listOf("t", "s"), withScore(withScore(listOf(other), score), score).map { it.id })
        assertEquals(listOf("s"), withScore(withScore(emptyList(), score), score.copy(percent = 81.0)).map { it.id })
        assertEquals(81.0, withScore(withScore(emptyList(), score), score.copy(percent = 81.0)).single().percent)
    }

    @Test
    fun defaultPeriodIsTheCurrentSemester() {
        val first = LocalDate.of(2026, 7, 1) to LocalDate.of(2026, 12, 31)
        val second = LocalDate.of(2026, 1, 1) to LocalDate.of(2026, 6, 30)
        assertEquals(first, defaultPeriod(LocalDate.of(2026, 7, 1)))
        assertEquals(first, defaultPeriod(LocalDate.of(2026, 12, 6)))
        assertEquals(first, defaultPeriod(LocalDate.of(2026, 12, 31)))
        assertEquals(second, defaultPeriod(LocalDate.of(2026, 1, 1)))
        assertEquals(second, defaultPeriod(LocalDate.of(2026, 3, 15)))
        assertEquals(second, defaultPeriod(LocalDate.of(2026, 6, 30)))
        assertEquals(LocalDate.of(2027, 1, 1) to LocalDate.of(2027, 6, 30), defaultPeriod(LocalDate.of(2027, 1, 1)))
    }

    @Test
    fun theScoreDateCanBePickedOnlyOnceThePeriodHasStarted() {
        val today = LocalDate.of(2026, 12, 6)
        fun can(periodStart: LocalDate, periodEnd: LocalDate) = canPickDate(periodStart, minOf(today, periodEnd))
        assertTrue(can(today, end))
        assertTrue(can(today.minusDays(1), end))
        assertTrue(can(LocalDate.of(2026, 7, 1), LocalDate.of(2026, 9, 30)))
        assertFalse(can(today.plusDays(1), LocalDate.of(2027, 6, 30)))
        assertTrue(canPickDate(null, null))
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
    fun pickedCoursesKeepTheCatalogIdAndTypedOnesHaveNone() {
        val made = pickedCourses(
            listOf(PickedSubject("Matematika", "mathematics"), PickedSubject("Seni Rupa", null)),
            Track.MERDEKA, emptyList(), LocalDate.of(2026, 7, 15),
        ) { "id" }
        assertEquals(listOf("mathematics", null), made.map { it.catalogId })
    }

    @Test
    fun pickedSubjectsBecomeCoursesInTheCurrentSemester() {
        val today = LocalDate.of(2026, 7, 15)
        var next = 0
        val existing = listOf(Course("old", "Fisika", Track.MERDEKA, null, start, end, null, null))
        val made = pickedCourses(
            listOf(" Matematika ", "", "matematika", "Fisika", "Kimia").map { PickedSubject(it, null) }, Track.IGCSE, existing, today,
        ) { "id${next++}" }
        assertEquals(listOf("Matematika", "Kimia"), made.map { it.name })
        assertEquals(listOf("id0", "id1"), made.map { it.id })
        val first = made.first()
        assertEquals(Track.IGCSE, first.track)
        assertEquals(LocalDate.of(2026, 7, 1), first.periodStart)
        assertEquals(LocalDate.of(2026, 12, 31), first.periodEnd)
        assertEquals(null, first.target)
    }

    @Test
    fun overlongPickedNamesAreLeftOut() {
        val long = "x".repeat(CoreConfig.MAX_COURSE_NAME + 1)
        assertEquals(emptyList(), pickedCourses(listOf(PickedSubject(long, null)), Track.OTHER, emptyList(), start) { "i" })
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
