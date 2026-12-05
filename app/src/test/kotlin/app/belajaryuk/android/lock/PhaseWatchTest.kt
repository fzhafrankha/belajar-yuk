package app.belajaryuk.android.lock

import app.belajaryuk.core.PhaseKind.BREAK
import app.belajaryuk.core.PhaseKind.STUDY
import app.belajaryuk.core.Window
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PhaseWatchTest {
    private val w1 = Window(Instant.ofEpochSecond(0), Instant.ofEpochSecond(3_600))
    private val w2 = Window(Instant.ofEpochSecond(3_600), Instant.ofEpochSecond(7_200))
    private val watch = PhaseWatch()

    @Test fun firstReadingIsSilent() {
        assertFalse(watch.changed(w1, STUDY))
    }

    @Test fun studyToBreakAndBackSound() {
        assertFalse(watch.changed(w1, STUDY))
        assertFalse(watch.changed(w1, STUDY))
        assertTrue(watch.changed(w1, BREAK))
        assertFalse(watch.changed(w1, BREAK))
        assertTrue(watch.changed(w1, STUDY))
    }

    @Test fun sessionEndIsSilent() {
        assertFalse(watch.changed(w1, STUDY))
        assertFalse(watch.changed(w1, null))
    }

    @Test fun newSessionStartsSilent() {
        assertFalse(watch.changed(w1, BREAK))
        assertFalse(watch.changed(w2, STUDY))
    }
}
