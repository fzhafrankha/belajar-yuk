package app.belajaryuk.android.sound

import kotlin.test.Test
import kotlin.test.assertEquals

class NoiseBufferTest {
    @Test
    fun noiseBufferNeverBelowMinimum() {
        assertEquals(70_560, noiseBufferBytes(1_000, 44_100, 400))
        assertEquals(100_000, noiseBufferBytes(100_000, 44_100, 400))
    }
}
