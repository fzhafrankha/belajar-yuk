package app.belajaryuk.android.sound

import app.belajaryuk.core.Window
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SoundLifeTest {
    private val w1 = Window(Instant.parse("2026-12-05T08:00:00Z"), Instant.parse("2026-12-05T09:00:00Z"))
    private val w2 = Window(Instant.parse("2026-12-05T09:00:00Z"), Instant.parse("2026-12-05T10:00:00Z"))

    @Test fun sameSessionKeepsSound() = assertTrue(keepSound(w1, w1))

    @Test fun nextSessionDropsSound() = assertFalse(keepSound(w1, w2))

    @Test fun sessionEndDropsSound() = assertFalse(keepSound(w1, null))

    @Test fun noSoundNothingToKeep() = assertFalse(keepSound(null, w1))
}
