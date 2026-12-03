package app.belajaryuk.core

import kotlin.test.Test
import kotlin.test.assertEquals

class CoreConfigTest {
    @Test
    fun specDefaults() {
        assertEquals(5, CoreConfig.WARNING_MINUTES)
        assertEquals(120, CoreConfig.DEFAULT_EXIT_WAIT_SECONDS)
    }
}
