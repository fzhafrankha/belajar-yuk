package app.belajaryuk.android.system

import app.belajaryuk.core.KNOWN_MESSENGER_PACKAGES
import app.belajaryuk.core.WHATSAPP_PACKAGES
import kotlin.test.Test
import kotlin.test.assertEquals

class MessengerChoiceTest {
    private val telegram = "org.telegram.messenger"
    private val signal = "org.thoughtcrime.securesms"

    @Test fun onlyAKnownAndLaunchableAppCanReplaceWhatsApp() {
        val others = setOf("videoeditor", "socialfeed", "com.google.android.youtube") + WHATSAPP_PACKAGES
        val eligible = eligibleMessengers(
            launchable = others + signal,
            browsers = emptySet(),
            hardBlocked = emptySet(),
        )
        assertEquals(setOf(signal), eligible) // telegram is known but not installed
    }

    @Test fun aBrowserOrHardBlockedAppCannotReplaceWhatsApp() {
        val eligible = eligibleMessengers(
            launchable = KNOWN_MESSENGER_PACKAGES,
            browsers = setOf(telegram),
            hardBlocked = setOf(signal),
        )
        assertEquals(KNOWN_MESSENGER_PACKAGES - telegram - signal, eligible)
    }
}
