package app.belajaryuk.core

import app.belajaryuk.core.FocusChange.BECOMING_NOISY
import app.belajaryuk.core.FocusChange.GAIN
import app.belajaryuk.core.FocusChange.LOSS
import app.belajaryuk.core.FocusChange.LOSS_TRANSIENT
import app.belajaryuk.core.SoundSource.AMBIENCE
import app.belajaryuk.core.SoundSource.FILES
import app.belajaryuk.core.SoundSource.NOISE
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SoundRulesTest {
    @Test fun freshBoardPlaysNothing() = assertEquals(emptySet(), SoundBoard().playing) // no autoplay
    @Test fun transientLossResumes() {
        val b = SoundBoard().play(FILES).play(NOISE).on(LOSS_TRANSIENT)
        assertEquals(emptySet(), b.playing)
        assertTrue(b.holdsFocus)
        assertEquals(setOf(FILES, NOISE), b.on(GAIN).playing)
    }
    @Test fun permanentLossNeverResumes() {
        val b = SoundBoard().play(FILES).on(LOSS)
        assertEquals(emptySet(), b.on(GAIN).playing)
        assertFalse(b.holdsFocus)
    }
    @Test fun noisyPausesWithoutResume() {
        assertEquals(emptySet(), SoundBoard().play(AMBIENCE).on(BECOMING_NOISY).on(GAIN).playing)
    }
    @Test fun pauseDuringTransientLossIsKept() {
        val b = SoundBoard().play(FILES).play(NOISE).on(LOSS_TRANSIENT).pause(NOISE).on(GAIN)
        assertEquals(setOf(FILES), b.playing)
    }
    @Test fun volumeCurve() {
        assertEquals(0f, volumeGain(0))
        assertEquals(0.25f, volumeGain(50))
        assertEquals(1f, volumeGain(100))
        assertEquals(1f, volumeGain(150))
        assertEquals(0f, volumeGain(-5))
    }
    @Test fun repeatCycles() {
        assertEquals(RepeatMode.ALL, RepeatMode.OFF.next())
        assertEquals(RepeatMode.ONE, RepeatMode.ALL.next())
        assertEquals(RepeatMode.OFF, RepeatMode.ONE.next())
    }
    @Test fun skipAfterErrorStopsOnceAllFailed() {
        assertTrue(skipAfterError(1, 3))
        assertTrue(skipAfterError(2, 3))
        assertFalse(skipAfterError(3, 3))
        assertFalse(skipAfterError(1, 1))
        assertFalse(skipAfterError(1, 0))
    }
}
