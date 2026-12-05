package app.belajaryuk.android.sound

import android.media.AudioManager
import app.belajaryuk.core.FocusChange.GAIN
import app.belajaryuk.core.FocusChange.LOSS
import app.belajaryuk.core.FocusChange.LOSS_TRANSIENT
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SoundFocusTest {
    @Test
    fun focusCodesMap() {
        assertEquals(GAIN, focusChangeOf(AudioManager.AUDIOFOCUS_GAIN))
        assertEquals(LOSS, focusChangeOf(AudioManager.AUDIOFOCUS_LOSS))
        assertEquals(LOSS_TRANSIENT, focusChangeOf(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT))
        assertNull(focusChangeOf(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK))
        assertNull(focusChangeOf(99))
    }
}
