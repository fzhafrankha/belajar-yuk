package app.belajaryuk.core

import kotlin.test.Test
import kotlin.test.assertEquals

class FeatureFlagsTest {
    @Test
    fun currentTurnsSoundAndPracticeOff() {
        assertEquals(false, FeatureFlags.CURRENT.sound)
        assertEquals(false, FeatureFlags.CURRENT.practiceQuestions)
        assertEquals(true, FeatureFlags.CURRENT.pictureNote)
    }
}
