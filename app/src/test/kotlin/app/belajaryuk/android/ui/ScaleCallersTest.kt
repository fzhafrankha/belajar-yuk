package app.belajaryuk.android.ui

import app.belajaryuk.android.data.Course
import app.belajaryuk.android.data.SchoolScore
import app.belajaryuk.android.data.ScoreKind
import app.belajaryuk.android.data.gradeScale
import app.belajaryuk.core.CustomScaleError
import app.belajaryuk.core.Forecast
import app.belajaryuk.core.GradeScale
import app.belajaryuk.core.ScaleSpec
import app.belajaryuk.core.Track
import java.time.LocalDate
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ScaleCallersTest {
    private val start = LocalDate.of(2026, 7, 1)
    private val end = LocalDate.of(2026, 12, 31)
    private val indonesian = Locale.forLanguageTag("id-ID")
    private val gpa = ScaleSpec(0.0, 4.0, true)
    private val german = ScaleSpec(1.0, 6.0, false)
    private val letters = ScaleSpec(labels = listOf("A", "B", "C", "D", "F"))
    private val reversedHundred = ScaleSpec(0.0, 100.0, false)

    private fun other(scale: ScaleSpec?, target: Double?) = Course("c", "Calculus", Track.OTHER, null, start, end, null, target, null, scale)

    private fun row(course: Course, outlook: Outlook): CourseRow {
        val value = when (outlook) {
            is Outlook.Actual -> outlook.percent
            is Outlook.Estimate -> outlook.forecast.point
            Outlook.NotEnough -> null
        }
        val target = course.target
        val reaches = if (target != null && value != null) meetsTarget(course.gradeScale, value, target) else null
        return CourseRow(course, outlook, null, if (target != null && value != null) target - value else null, reaches, emptyList(), null, emptyList())
    }

    @Test
    fun theTargetIsTypedAndStoredOnTheChosenScale() {
        val course = (validateCourse("c", "Calculus", Track.OTHER, null, start, end, null, "3,5", emptyList(), null, gpa) as Checked.Valid).value
        assertEquals(87.5, course.target)
        assertEquals(gpa, course.scale)
        assertEquals("3,5", scaleText(course.gradeScale, course.target!!, indonesian))
        assertEquals(
            FormError.TargetOutOfScale,
            (validateCourse("c", "Calculus", Track.OTHER, null, start, end, null, "80", emptyList(), null, gpa) as Checked.Invalid).error,
        )
        // Another track, 0-100 and a bad scale store none.
        assertNull((validateCourse("c", "M", Track.MERDEKA, null, start, end, null, "80", emptyList(), null, gpa) as Checked.Valid).value.scale)
        assertNull(storedScale(Track.OTHER, ScaleSpec()))
        assertNull(storedScale(Track.OTHER, ScaleSpec(4.0, 0.0, true)))
        assertEquals(letters, storedScale(Track.OTHER, letters))
    }

    @Test
    fun scoresAreTypedOnTheScale() {
        val scale = other(german, null).gradeScale
        assertEquals(Checked.Valid(100.0), validateScore(scale, "1", start, start, start, end))
        assertEquals(FormError.ScoreOutOfScale, (validateScore(scale, "7", start, start, start, end) as Checked.Invalid).error)
        assertEquals(Checked.Valid(90.0), validateScore(other(letters, null).gradeScale, "A", start, start, start, end))
    }

    @Test
    fun pickedCoursesKeepTheScale() {
        val made = pickedCourses(listOf(PickedSubject("Calculus", null)), Track.OTHER, emptyList(), start, gpa) { "id" }
        assertEquals(gpa, made.single().scale)
        assertNull(pickedCourses(listOf(PickedSubject("Fisika", null)), Track.MERDEKA, emptyList(), start, gpa) { "id" }.single().scale)
    }

    @Test
    fun aChoiceShowsItsPresetOrItsCustomNumbers() {
        assertEquals(ScaleChoice(), ScaleChoice.of(null, Locale.US))
        assertEquals("gpa4", ScaleChoice.of(gpa, Locale.US).key)
        assertEquals("letters", ScaleChoice.of(letters, Locale.US).key)
        val custom = ScaleChoice.of(ScaleSpec(0.5, 12.0, false), indonesian)
        assertEquals(ScaleChoice(ScaleChoice.CUSTOM, "0,5", "12", false), custom)
        assertEquals(ScaleSpec(0.5, 12.0, false), custom.spec)
        assertEquals(CustomScaleError.MIN_NOT_A_NUMBER, ScaleChoice(ScaleChoice.CUSTOM).error)
        assertNull(ScaleChoice(ScaleChoice.CUSTOM, "5", "1").spec)
        assertNull(ScaleChoice("gpa4", "x", "y").error)
        assertEquals(ScaleChoice(), ScaleChoice.of(ScaleSpec(9.0, 1.0, true), Locale.US))
    }

    @Test
    fun homeShowsTheScaleWithTheLocaleDecimal() {
        val scale = other(gpa, null).gradeScale
        assertEquals("3,5", scoreText(scale, 87.5, indonesian))
        assertEquals("3.47", scoreText(scale, 86.7, Locale.US))
        assertEquals("3,5 (3,3–3,7)", rangeText(scale, Forecast(87.5, 82.5, 92.5), indonesian))
        assertEquals("B (C–A)", rangeText(other(letters, null).gradeScale, Forecast(75.0, 55.0, 85.0)))
        assertEquals("2 (1.5–2.5)", rangeText(other(german, null).gradeScale, Forecast(80.0, 70.0, 90.0)))
    }

    @Test
    fun aDecimalScaleNeverSaysShortByAndShowsItsOwnNumbers() {
        // Short by a fraction of a GPA point would need a whole number; it is "below target" or "may fall short".
        val below = row(other(gpa, 87.5), Outlook.Actual(80.0))
        assertEquals(TargetStatus.Below, targetStatus(below))
        assertEquals("3.2", actualText(below.course.gradeScale, 80.0, TargetStatus.Below, Locale.US))
        assertEquals("3,5", targetValueText(below.course.gradeScale, 87.5, TargetStatus.Below, indonesian))
        assertEquals(TargetStatus.MayFall, targetStatus(row(other(gpa, 87.5), Outlook.Estimate(Forecast(80.0, 75.0, 85.0), 3))))
        assertEquals(TargetStatus.Reached, targetStatus(row(other(gpa, 87.5), Outlook.Actual(90.0))))
        assertEquals(TargetStatus.Below, targetStatus(row(other(german, 90.0), Outlook.Actual(50.0))))
    }

    @Test
    fun wholeAndGradeScalesSayShortByInTheirOwnSteps() {
        assertEquals(TargetStatus.Short(2), targetStatus(row(other(letters, 90.0), Outlook.Actual(50.0))))
        // Lower is better: target 20 and result 28 are 8 points apart, not -8.
        assertEquals(TargetStatus.Short(8), targetStatus(row(other(reversedHundred, 80.0), Outlook.Actual(72.0))))
        assertEquals("28", scoreText(other(reversedHundred, null).gradeScale, 72.0))
    }

    @Test
    fun gradeScalesReachTheTargetInsideItsBand() {
        val scale = other(letters, null).gradeScale
        assertTrue(meetsTarget(scale, 62.0, 50.0))
        assertTrue(meetsTarget(scale, 41.0, 50.0))
        assertFalse(meetsTarget(scale, 39.0, 50.0))
        assertEquals(10.0, scale.minHalfWidth)
    }

    @Test
    fun aGpaSubjectBuildsADashboardRowOnItsScale() {
        val course = other(gpa, 87.5)
        val scores = listOf(3.0, 3.2, 3.4).mapIndexed { i, v ->
            SchoolScore("s$i", "c", ScoreKind.UH, v / 4 * 100, start.plusDays(i * 10L))
        }
        val dashboard = buildDashboard(listOf(course), scores, emptyList(), emptyList(), start.plusDays(30), java.time.ZoneOffset.UTC)
        val row = dashboard.rows.single()
        assertTrue(row.outlook is Outlook.Estimate)
        assertEquals(GradeScale.of(Track.OTHER, gpa), row.course.gradeScale)
    }
}
