package app.belajaryuk.android.ui

import app.belajaryuk.android.data.AppSettings
import app.belajaryuk.android.data.ThemeChoice
import kotlin.test.Test
import kotlin.test.assertEquals

class SettingsChangeTest {
    private val old = AppSettings(welcomed = true)
    private val new = old.copy(language = "en", theme = ThemeChoice.DARK, exitWaitSeconds = 30, messenger = "chat")

    @Test fun everythingMayChangeWhileNothingIsComing() {
        assertEquals(new, permittedChange(old, new, running = false, settled = false))
    }

    @Test fun onlyLanguageAndThemeMayChangeFromAWarningOn() {
        assertEquals(
            old.copy(language = "en", theme = ThemeChoice.DARK),
            permittedChange(old, new, running = false, settled = true),
        )
    }

    @Test fun nothingMayChangeDuringASession() {
        assertEquals(old, permittedChange(old, new, running = true, settled = true))
    }
}
