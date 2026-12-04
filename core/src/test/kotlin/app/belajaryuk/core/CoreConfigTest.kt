package app.belajaryuk.core

import kotlin.test.Test
import kotlin.test.assertEquals

class CoreConfigTest {
    @Test
    fun specDefaults() {
        assertEquals(5, CoreConfig.WARNING_MINUTES)
        assertEquals(120, CoreConfig.DEFAULT_EXIT_WAIT_SECONDS)
    }

    @Test
    fun exitWaitChoicesAreEvenStepsThatIncludeTheDefault() {
        val min = CoreConfig.MIN_EXIT_WAIT_SECONDS
        val step = CoreConfig.EXIT_WAIT_STEP_SECONDS
        assertEquals(0, (CoreConfig.MAX_EXIT_WAIT_SECONDS - min) % step)
        assertEquals(0, (CoreConfig.DEFAULT_EXIT_WAIT_SECONDS - min) % step)
    }
}
