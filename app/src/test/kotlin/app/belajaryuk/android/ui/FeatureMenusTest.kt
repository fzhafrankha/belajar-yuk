package app.belajaryuk.android.ui

import app.belajaryuk.android.Screen
import app.belajaryuk.android.screenFromSaved
import app.belajaryuk.android.toSaved
import app.belajaryuk.core.FeatureFlags
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FeatureMenusTest {
    @Test
    fun homeMenuWithCurrentFlagsHasNoSound() {
        assertEquals(
            listOf(HomeMenuItem.Quiz, HomeMenuItem.Notes, HomeMenuItem.PictureNote, HomeMenuItem.Settings),
            homeMenuItems(FeatureFlags.CURRENT),
        )
    }

    @Test
    fun homeMenuWithAllOnKeepsOrder() {
        assertEquals(
            listOf(HomeMenuItem.Quiz, HomeMenuItem.Sound, HomeMenuItem.Notes, HomeMenuItem.PictureNote, HomeMenuItem.Settings),
            homeMenuItems(FeatureFlags(true, true, true)),
        )
    }

    @Test
    fun homeMenuWithPictureNoteOffHidesIt() {
        assertEquals(listOf(HomeMenuItem.Quiz, HomeMenuItem.Settings), homeMenuItems(FeatureFlags(false, false, false)))
    }

    @Test
    fun accountComesLastBeforeSettingsOnlyWithAServer() {
        assertEquals(
            listOf(HomeMenuItem.Quiz, HomeMenuItem.Notes, HomeMenuItem.PictureNote, HomeMenuItem.Account, HomeMenuItem.Settings),
            homeMenuItems(FeatureFlags.CURRENT, account = true),
        )
        assertTrue(HomeMenuItem.Account !in homeMenuItems(FeatureFlags.CURRENT, account = false))
    }

    @Test
    fun lockShortcutsWithCurrentFlagsAreOnlyNotes() {
        assertEquals(listOf(LockShortcut.Notes), lockShortcuts(FeatureFlags.CURRENT, hasPracticeCourses = true))
    }

    @Test
    fun lockShortcutsPracticeNeedsCourses() {
        val flags = FeatureFlags(true, true, false)
        assertEquals(listOf(LockShortcut.Sound), lockShortcuts(flags, false))
        assertEquals(listOf(LockShortcut.Sound, LockShortcut.Practice), lockShortcuts(flags, true))
    }

    @Test
    fun lockNotesFollowThePictureNoteFlag() {
        assertEquals(listOf(LockShortcut.Notes, LockShortcut.Sound, LockShortcut.Practice), lockShortcuts(FeatureFlags(true, true, true), true))
        assertTrue(LockShortcut.Notes !in lockShortcuts(FeatureFlags(true, true, false), true))
    }

    @Test
    fun screenSaverRestoresCapturePhoto() {
        assertEquals(Screen.CapturePhoto, screenFromSaved(Screen.CapturePhoto.toSaved()))
        assertEquals(Screen.Account, screenFromSaved(Screen.Account.toSaved()))
    }

    @Test
    fun screenSaverRestoresNotes() {
        for (screen in listOf(Screen.Notes, Screen.Note("a-1"))) assertEquals(screen, screenFromSaved(screen.toSaved()))
    }
}
