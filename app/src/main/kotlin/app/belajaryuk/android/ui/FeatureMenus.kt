package app.belajaryuk.android.ui

import app.belajaryuk.core.FeatureFlags

enum class HomeMenuItem { Quiz, Sound, Notes, PictureNote, Account, Settings }

/** Items of the Home overflow menu, in fixed order; features switched off are left out. [account]: a server is configured. */
fun homeMenuItems(flags: FeatureFlags, account: Boolean = false): List<HomeMenuItem> = listOfNotNull(
    HomeMenuItem.Quiz,
    HomeMenuItem.Sound.takeIf { flags.sound },
    HomeMenuItem.Notes.takeIf { flags.pictureNote },
    HomeMenuItem.PictureNote.takeIf { flags.pictureNote },
    HomeMenuItem.Account.takeIf { account },
    HomeMenuItem.Settings,
)

enum class LockShortcut { Notes, Sound, Practice }

/** Shortcuts on the lock screen; practice also needs a subject that has questions. Never an account screen. */
fun lockShortcuts(flags: FeatureFlags, hasPracticeCourses: Boolean): List<LockShortcut> = listOfNotNull(
    LockShortcut.Notes.takeIf { flags.pictureNote },
    LockShortcut.Sound.takeIf { flags.sound },
    LockShortcut.Practice.takeIf { flags.practiceQuestions && hasPracticeCourses },
)
