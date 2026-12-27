package app.belajaryuk.core

import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ScoreScaleTest {
    private val indonesian = Locale.forLanguageTag("id-ID")

    private fun preset(id: String): ScoreScale = assertNotNull(GradeScale.of(GradeScale.PRESETS.single { it.id == id }.spec))

    @Test
    fun theTracksKeepTheirOwnScale() {
        assertEquals(GradeScale.PERCENT, GradeScale.of(Track.MERDEKA))
        assertEquals(GradeScale.PERCENT, GradeScale.of(Track.OTHER))
        assertEquals(listOf("9", "8", "7", "6", "5", "4", "3", "2", "1"), GradeScale.of(Track.IGCSE).labels)
        assertEquals(95.0, GradeScale.of(Track.IGCSE).toPercent("9"))
        assertEquals(CoreConfig.GRADE_HALF_BAND, GradeScale.of(Track.ALEVEL).minHalfWidth)
        assertEquals(CoreConfig.FORECAST_MIN_HALF_WIDTH, GradeScale.PERCENT.minHalfWidth)
        // A scale on a track with its own scale is ignored.
        assertEquals(GradeScale.PERCENT, GradeScale.of(Track.MERDEKA, ScaleSpec(0.0, 4.0, true)))
        assertEquals(GradeScale.of(Track.IGCSE), GradeScale.of(Track.IGCSE, ScaleSpec(labels = listOf("A", "B"))))
    }

    @Test
    fun otherUsesItsScaleAndFallsBackToPercent() {
        assertEquals(100.0, GradeScale.of(Track.OTHER, ScaleSpec(0.0, 4.0, true)).toPercent("4"))
        assertEquals(GradeScale.PERCENT, GradeScale.of(Track.OTHER, null))
        assertEquals(GradeScale.PERCENT, GradeScale.of(Track.OTHER, ScaleSpec(4.0, 0.0, true)))
        assertEquals(GradeScale.PERCENT, GradeScale.of(Track.OTHER, ScaleSpec(0.0, Double.NaN, true)))
        assertEquals(GradeScale.PERCENT, GradeScale.of(Track.OTHER, ScaleSpec(labels = listOf("A", "A"))))
    }

    @Test
    fun percentPresetIsTheOldOtherScale() {
        val percent = preset("percent")
        assertEquals(GradeScale.PERCENT, percent)
        for (text in listOf("0", "85,5", "85.12", " 70 ", "100", "101", "-1", "abc", "", "1e2", "85.123", "NaN")) {
            assertEquals(GradeScale.toPercent(Track.OTHER, text), percent.toPercent(text), text)
        }
        for (p in listOf(84.6, 84.5, 0.0, 100.4, -5.0, Double.NaN, Double.POSITIVE_INFINITY, 33.335)) {
            assertEquals(GradeScale.toLabel(Track.OTHER, p), percent.toLabel(p), p.toString())
        }
        assertEquals(emptyList(), percent.labels)
        assertEquals("85,12", percent.toExact(85.12, indonesian))
    }

    @Test
    fun gpaMapsLinearlyAndRoundTrips() {
        val gpa = preset("gpa4")
        assertEquals(0.0, gpa.toPercent("0"))
        assertEquals(100.0, gpa.toPercent("4"))
        assertEquals(87.5, gpa.toPercent("3,5"))
        assertNull(gpa.toPercent("4.01"))
        assertNull(gpa.toPercent("5"))
        assertNull(gpa.toPercent("3.555"))
        assertNull(gpa.toPercent("-1"))
        for (text in listOf("0", "1", "2.5", "3.33", "3.67", "4")) {
            assertEquals(text, gpa.toLabel(assertNotNull(gpa.toPercent(text))), text)
        }
        assertEquals("3,5", gpa.toLabel(87.5, indonesian))
        assertEquals("3.47", gpa.toLabel(86.7))
        assertEquals("0", gpa.toLabel(Double.NaN))
        assertEquals("4", gpa.toLabel(250.0))
        assertEquals("0", gpa.toLabel(-3.0))
    }

    @Test
    fun aLowerIsBetterScaleIsInverted() {
        val german = preset("germany")
        assertEquals(100.0, german.toPercent("1"))
        assertEquals(0.0, german.toPercent("6"))
        assertEquals(50.0, german.toPercent("3.5"))
        assertNull(german.toPercent("0"))
        assertNull(german.toPercent("6.5"))
        assertEquals("1", german.toLabel(100.0))
        assertEquals("6", german.toLabel(0.0))
        // NaN counts as the worst, as on the other scales.
        assertEquals("6", german.toLabel(Double.NaN))
        for (text in listOf("1", "1.3", "2.7", "4", "5.5", "6")) assertEquals(text, german.toLabel(assertNotNull(german.toPercent(text))), text)
    }

    @Test
    fun theNumberPresetsCoverTheirRange() {
        for ((id, low, high) in listOf(Triple("france", "0", "20"), Triple("points10", "0", "10"))) {
            val scale = preset(id)
            assertEquals(0.0, scale.toPercent(low), id)
            assertEquals(100.0, scale.toPercent(high), id)
            assertEquals(emptyList(), scale.labels, id)
        }
        assertEquals(72.5, preset("france").toPercent("14,5"))
        assertEquals("14.5", preset("france").toLabel(72.5))
    }

    @Test
    fun labelledPresetsUseBandMidpoints() {
        val letters = preset("letters")
        assertEquals(listOf("A", "B", "C", "D", "F"), letters.labels)
        assertEquals(listOf(90.0, 70.0, 50.0, 30.0, 10.0), letters.labels.map { letters.toPercent(it) })
        assertEquals("A", letters.toLabel(100.0))
        assertEquals("A", letters.toLabel(80.0)) // a tie goes to the better grade
        assertEquals("F", letters.toLabel(Double.NaN))
        assertEquals("F", letters.toLabel(-10.0))
        assertNull(letters.toPercent("E"))
        assertNull(letters.toPercent("a"))
        assertNull(letters.toPercent(""))
        assertEquals(10.0, letters.minHalfWidth)
        assertEquals(" B ".trim(), letters.toExact(letters.toPercent(" B ")!!))

        val plus = preset("letters_plus")
        assertEquals(listOf("A+", "A", "A-", "B+", "B", "B-", "C+", "C", "C-", "D", "F"), plus.labels)
        for (label in plus.labels) assertEquals(label, plus.toLabel(assertNotNull(plus.toPercent(label))), label)
        assertEquals(listOf("7", "6", "5", "4", "3", "2", "1"), preset("ib").labels)
        assertEquals(listOf("5", "4", "3", "2", "1"), preset("ap").labels)
        val ib = preset("ib")
        assertTrue(ib.toPercent("7")!! > ib.toPercent("6")!!)
    }

    @Test
    fun everyPresetIsValidAndNamedInBothLanguages() {
        assertEquals(GradeScale.PRESETS.size, GradeScale.PRESETS.map { it.id }.toSet().size)
        for (p in GradeScale.PRESETS) {
            assertNotNull(GradeScale.of(p.spec), p.id)
            assertTrue(p.name.indonesian.isNotBlank() && p.name.english.isNotBlank(), p.id)
        }
        assertEquals(ScaleSpec(), GradeScale.PRESETS.first().spec)
    }

    @Test
    fun aCustomScaleIsTwoNumbersAndADirection() {
        assertEquals(ScaleSpec(1.0, 6.0, false), GradeScale.customScale("1", "6", false))
        assertEquals(ScaleSpec(0.0, 9999.0, true), GradeScale.customScale(" 0 ", "9999", true))
        assertEquals(ScaleSpec(0.5, 4.5, true), GradeScale.customScale("0,5", "4.5", true))
        assertNull(GradeScale.customScaleError("0", "4.5"))
        assertEquals(CustomScaleError.MIN_NOT_A_NUMBER, GradeScale.customScaleError("", "4"))
        assertEquals(CustomScaleError.MIN_NOT_A_NUMBER, GradeScale.customScaleError("-1", "4"))
        assertEquals(CustomScaleError.MAX_NOT_A_NUMBER, GradeScale.customScaleError("0", "10000"))
        assertEquals(CustomScaleError.MAX_NOT_A_NUMBER, GradeScale.customScaleError("0", "NaN"))
        assertEquals(CustomScaleError.MAX_NOT_A_NUMBER, GradeScale.customScaleError("0", "4.555"))
        assertEquals(CustomScaleError.MAX_NOT_A_NUMBER, GradeScale.customScaleError("0", "1e3"))
        assertEquals(CustomScaleError.MIN_NOT_BELOW_MAX, GradeScale.customScaleError("4", "4"))
        assertEquals(CustomScaleError.MIN_NOT_BELOW_MAX, GradeScale.customScaleError("5", "4"))
        assertNull(GradeScale.customScale("5", "4", true))

        val custom = assertNotNull(GradeScale.of(ScaleSpec(0.0, 1000.0, true)))
        assertEquals("850", custom.toLabel(85.0))
        assertEquals(85.0, custom.toPercent("850"))
        assertNull(custom.toPercent("1000.5"))
    }

    @Test
    fun badSpecsAreRefused() {
        val bad = listOf(
            ScaleSpec(0.0, 0.0, true), ScaleSpec(5.0, 1.0, true), ScaleSpec(Double.NEGATIVE_INFINITY, 1.0, true),
            ScaleSpec(0.0, 10000.0, true), ScaleSpec(-1.0, 4.0, true),
            ScaleSpec(labels = listOf("A")), ScaleSpec(labels = listOf("A", " ")), ScaleSpec(labels = listOf("A", "B", "A")),
            ScaleSpec(labels = listOf("A", "TOO-LONG-LABEL")), ScaleSpec(labels = List(CoreConfig.MAX_SCALE_LABELS + 1) { "L$it" }),
        )
        for (spec in bad) assertNull(GradeScale.of(spec), spec.toString())
    }
}
