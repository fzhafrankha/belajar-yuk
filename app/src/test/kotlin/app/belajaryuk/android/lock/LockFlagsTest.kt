package app.belajaryuk.android.lock

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** A saved `sounding` or `practicing` state must not open its screen while the feature is switched off. */
class LockFlagsTest {
    private val lines = File("src/main/kotlin/app/belajaryuk/android/lock/LockActivity.kt").also { check(it.isFile) { "missing $it" } }.readLines()

    /** The nearest `if (` line above the one-and-only call of [call] must hold [guard]. */
    private fun assertGuarded(call: String, guard: String) {
        val at = lines.indices.filter { lines[it].trimStart().startsWith(call) }
        assertEquals(1, at.size, "$call must appear exactly once")
        val ifLine = (at.single() - 1 downTo 0).firstOrNull { lines[it].trimStart().startsWith("if (") }
        assertTrue(ifLine != null && guard in lines[ifLine], "$call must sit behind $guard")
    }

    @Test fun soundPanelIsOnlyComposedBehindTheSoundFlag() = assertGuarded("SoundPanel(", "FeatureFlags.CURRENT.sound &&")

    @Test fun practiceScreenIsOnlyComposedBehindThePracticeFlag() = assertGuarded("PracticeScreen(", "FeatureFlags.CURRENT.practiceQuestions &&")

    @Test fun shortcutsComeFromLockShortcuts() {
        val text = lines.joinToString("\n")
        assertTrue("lockShortcuts(" in text)
        assertFalse("if (practiceList.isNotEmpty())" in text)
    }
}
