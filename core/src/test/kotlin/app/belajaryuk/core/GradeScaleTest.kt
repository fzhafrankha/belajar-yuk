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
