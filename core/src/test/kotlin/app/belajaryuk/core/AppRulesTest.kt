package app.belajaryuk.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppRulesTest {
    private val ctx = AllowContext(
        ownPackage = "me",
        alwaysAllowed = alwaysAllowed("dial", "sms", "contacts", null, setOf("incall")),
        sessionAllowed = setOf("pdf", "settings"),
        hardBlocked = setOf("settings", "installer"),
    )
    @Test fun alwaysAndSessionAllowed() {
        listOf("me", "dial", "sms", "contacts", "incall", "pdf", "com.whatsapp", "com.whatsapp.w4b")
            .forEach { assertEquals(AppDecision.ALLOW, decideApp(it, ctx), it) }
    }
    @Test fun everythingElseBlocked() {
        listOf("game", "installer", "settings", "com.whatsapp.fake")
            .forEach { assertEquals(AppDecision.BLOCK, decideApp(it, ctx), it) }
    }
    @Test fun swappedMessengerReplacesWhatsApp() {
        val set = alwaysAllowed(null, null, null, "org.signal", emptySet())
        assertEquals(setOf("org.signal"), set)
    }

    @Test fun alwaysAllowedBeatsHardBlocked() {
        val both = ctx.copy(hardBlocked = ctx.hardBlocked + "dial")
        assertEquals(AppDecision.ALLOW, decideApp("dial", both))
    }
    @Test fun emptySessionListKeepsOnlyAlwaysAllowed() {
        val empty = ctx.copy(sessionAllowed = emptySet())
        assertEquals(AppDecision.BLOCK, decideApp("pdf", empty))
        assertEquals(AppDecision.ALLOW, decideApp("dial", empty))
    }

    private val built = allowContext("me", "dial", "sms", "contacts", "settings",
        system = setOf("emergency", "settings"), hardBlocked = setOf("settings", "installer"),
        sessionAllowed = setOf("pdf", "installer"))

    @Test fun settingsNeverBecomesAlwaysAllowed() {
        assertTrue(shouldBlock("settings", built))
        assertTrue(shouldBlock("installer", built))
        assertFalse(shouldBlock("emergency", built))
        assertFalse(shouldBlock("com.whatsapp", built)) // pengirim pesan yang ditolak → WhatsApp
    }
    @Test fun blocksEverythingElse() {
        assertTrue(shouldBlock("game", built))
        assertFalse(shouldBlock(null, built))
        assertFalse(shouldBlock("pdf", built))
    }
}
