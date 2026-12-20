package app.belajaryuk.core

import kotlin.test.Test
import kotlin.test.assertEquals

class PhotoRulesTest {
    @Test
    fun fitWithinKeepsSmallPhotosAsIs() {
        assertEquals(PhotoSize(800, 600), fitWithin(800, 600, 2048))
    }

    @Test
    fun fitWithinScalesLongEdgeAndKeepsRatio() {
        assertEquals(PhotoSize(2048, 1536), fitWithin(4000, 3000, 2048))
        assertEquals(PhotoSize(1536, 2048), fitWithin(3000, 4000, 2048))
    }

    @Test
    fun fitWithinNeverReturnsZeroForTinyRatio() {
        assertEquals(PhotoSize(2048, 1), fitWithin(10000, 1, 2048))
    }

    @Test
    fun fitWithinZeroOrNegativeSizeGivesZero() {
        assertEquals(PhotoSize(0, 0), fitWithin(0, 100, 2048))
        assertEquals(PhotoSize(0, 0), fitWithin(-5, -5, 2048))
    }

    @Test
    fun pendingPhotoNameIsMillisJpg() {
        assertEquals("1700000000000.jpg", pendingPhotoName(1700000000000L, emptySet()))
    }

    @Test
    fun pendingPhotoNameAvoidsCollision() {
        val taken = setOf("1700000000000.jpg", "1700000000000-1.jpg")
        assertEquals("1700000000000-2.jpg", pendingPhotoName(1700000000000L, taken))
    }

    @Test
    fun sampleSizeHalvesUntilTheLongestSideFits() {
        assertEquals(1, sampleSizeFor(2048, 1000, 2048))
        assertEquals(2, sampleSizeFor(2049, 1000, 2048))
        assertEquals(8, sampleSizeFor(1000, 16000, 2048))
        assertEquals(1, sampleSizeFor(0, -1, 2048))
    }
}
