package app.belajaryuk.android.system

import app.belajaryuk.core.WHATSAPP_PACKAGES
import kotlin.test.Test
import kotlin.test.assertEquals

class MessengerChoiceTest {
    @Test fun onlyAPlainTextTakingAppCanReplaceWhatsApp() {
        val takesText = setOf("signal", "browser", "com.google.android.youtube", "store", "me", "hidden") +
            WHATSAPP_PACKAGES
        val eligible = eligibleMessengers(
            launchable = takesText - "hidden" + "calculator",
            takesText = takesText,
            browsers = setOf("browser"),
            hardBlocked = setOf("store"),
            ownPackage = "me",
        )
        assertEquals(setOf("signal"), eligible)
    }
}
