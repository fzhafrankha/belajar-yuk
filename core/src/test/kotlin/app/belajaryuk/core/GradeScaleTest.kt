package app.belajaryuk.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GradeScaleTest {
    @Test
    fun igcseGradeIsBandMidpoint() {
        assertEquals(95.0, GradeScale.toPercent(Track.IGCSE, "9"))
        assertEquals(15.0, GradeScale.toPercent(Track.IGCSE, "1"))
    }

    @Test
    fun aLevelGradeIsBandMidpoint() {
        assertEquals(95.0, GradeScale.toPercent(Track.ALEVEL, "A*"))
        assertEquals(45.0, GradeScale.toPercent(Track.ALEVEL, "E"))
    }

    @Test
    fun merdekaAcceptsDecimalComma() {
        assertEquals(85.5, GradeScale.toPercent(Track.MERDEKA, "85,5"))
        assertEquals(85.5, GradeScale.toPercent(Track.MERDEKA, "85.5"))
        assertEquals(70.0, GradeScale.toPercent(Track.MERDEKA, " 70 "))
    }

    @Test
    fun merdekaAcceptsPlainNumbersOnly() {
        val accepted = mapOf("85" to 85.0, "85,5" to 85.5, "85.5" to 85.5, " 85 " to 85.0, "0" to 0.0, "100" to 100.0, "100,0" to 100.0)
        for ((text, percent) in accepted) {
            assertEquals(percent, GradeScale.toPercent(Track.MERDEKA, text), text)
            assertEquals(percent, GradeScale.toPercent(Track.OTHER, text), text)
        }
        for (text in listOf("85d", "1e2", "+85", "-0", "0x1p3", "85f", "1_0", ".5", "85.", "85,5,5", "٨٥", "1 0")) {
            assertNull(GradeScale.toPercent(Track.MERDEKA, text), text)
            assertNull(GradeScale.toPercent(Track.OTHER, text), text)
        }
    }

    @Test
    fun typedNumbersAreCappedAtTwoDecimals() {
        assertEquals(85.12, GradeScale.toPercent(Track.MERDEKA, "85,12"))
        assertEquals(85.1, GradeScale.toPercent(Track.OTHER, "85.1"))
        for (text in listOf("85,125", "79,996", "85.125", "0,001")) {
            assertNull(GradeScale.toPercent(Track.MERDEKA, text), text)
            assertNull(GradeScale.toPercent(Track.OTHER, text), text)
        }
    }

    @Test
    fun rejectsOutOfRangeAndJunk() {
        for (input in listOf("101", "-1", "", "abc", "NaN")) {
            assertNull(GradeScale.toPercent(Track.MERDEKA, input), input)
        }
        assertNull(GradeScale.toPercent(Track.IGCSE, "10"))
        assertNull(GradeScale.toPercent(Track.IGCSE, "0"))
        assertNull(GradeScale.toPercent(Track.ALEVEL, "F"))
    }

    @Test
    fun labelPicksNearestBand() {
        assertEquals("7", GradeScale.toLabel(Track.IGCSE, 71.0))
        assertEquals("E", GradeScale.toLabel(Track.ALEVEL, 10.0))
        assertEquals("85", GradeScale.toLabel(Track.MERDEKA, 84.6))
    }

    @Test
    fun tieGoesToTheHigherGrade() {
        assertEquals("7", GradeScale.toLabel(Track.IGCSE, 70.0))
        assertEquals("A*", GradeScale.toLabel(Track.ALEVEL, 90.0))
        assertEquals("A", GradeScale.toLabel(Track.ALEVEL, 80.0))
    }

    @Test
    fun labelOfNaNOrOutOfRangePercentIsDefined() {
        assertEquals("1", GradeScale.toLabel(Track.IGCSE, Double.NaN))
        assertEquals("E", GradeScale.toLabel(Track.ALEVEL, Double.NaN))
        assertEquals("0", GradeScale.toLabel(Track.MERDEKA, Double.NaN))
        assertEquals("9", GradeScale.toLabel(Track.IGCSE, 250.0))
        assertEquals("1", GradeScale.toLabel(Track.IGCSE, -40.0))
        assertEquals("100", GradeScale.toLabel(Track.MERDEKA, Double.POSITIVE_INFINITY))
        assertEquals("100", GradeScale.toLabel(Track.OTHER, 100.4))
        assertEquals("0", GradeScale.toLabel(Track.MERDEKA, -5.0))
    }

    @Test
    fun labelsAreBestFirst() {
        assertEquals(listOf("9", "8", "7", "6", "5", "4", "3", "2", "1"), GradeScale.labels(Track.IGCSE))
        assertEquals(listOf("A*", "A", "B", "C", "D", "E"), GradeScale.labels(Track.ALEVEL))
        assertEquals(emptyList(), GradeScale.labels(Track.MERDEKA))
    }

    @Test
    fun otherTrackIsZeroToHundredLikeMerdeka() {
        assertEquals(85.5, GradeScale.toPercent(Track.OTHER, "85,5"))
        assertNull(GradeScale.toPercent(Track.OTHER, "101"))
        assertNull(GradeScale.toPercent(Track.OTHER, "A"))
        assertEquals("85", GradeScale.toLabel(Track.OTHER, 84.6))
        assertEquals(emptyList(), GradeScale.labels(Track.OTHER))
    }
}
