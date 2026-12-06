package app.belajaryuk.android.lock

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PearsonFlowTest {
    @Test
    fun theVisiblePagesAndTheNextOneAreKept() {
        assertEquals(0..1, pagesToKeep(first = 0, last = 0, pageCount = 10, maxCached = 4))
        assertEquals(3..5, pagesToKeep(first = 3, last = 4, pageCount = 10, maxCached = 4))
        assertEquals(9..9, pagesToKeep(first = 9, last = 9, pageCount = 10, maxCached = 4))
        assertEquals(0..0, pagesToKeep(first = 0, last = 0, pageCount = 1, maxCached = 4))
    }

    @Test
    fun neverMoreThanTheCap() {
        assertEquals(0..3, pagesToKeep(first = 0, last = 9, pageCount = 10, maxCached = 4))
        assertEquals(2..5, pagesToKeep(first = 2, last = 5, pageCount = 10, maxCached = 4))
    }

    @Test
    fun oddInputsKeepNothingOrStayInRange() {
        assertTrue(pagesToKeep(first = 0, last = 0, pageCount = 0, maxCached = 4).isEmpty())
        assertTrue(pagesToKeep(first = 0, last = 0, pageCount = 10, maxCached = 0).isEmpty())
        assertEquals(9..9, pagesToKeep(first = 12, last = 15, pageCount = 10, maxCached = 4))
        assertEquals(0..1, pagesToKeep(first = -3, last = -1, pageCount = 10, maxCached = 4))
        assertEquals(4..5, pagesToKeep(first = 4, last = 2, pageCount = 10, maxCached = 4))
    }
}
