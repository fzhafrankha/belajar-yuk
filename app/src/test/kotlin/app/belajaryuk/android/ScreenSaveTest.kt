package app.belajaryuk.android

import app.belajaryuk.android.data.HistoryEntry
import app.belajaryuk.core.Outcome
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals

class ScreenSaveTest {
    private fun restored(screen: Screen) = screenFromSaved(screen.toSaved())

    @Test fun everyScreenButDoneComesBack() {
        val screens = listOf(
            Screen.Welcome, Screen.Setup, Screen.Home, Screen.StartNow, Screen.Settings, Screen.Quiz, Screen.Sound,
            Screen.Edit(null), Screen.Edit(""), Screen.Edit("a:b"), Screen.Notes, Screen.Note("x"),
        )
        for (screen in screens) assertEquals(screen, restored(screen))
    }

    @Test fun courseScreensSurviveRecreation() {
        val screens = listOf(
            Screen.Course("x"), Screen.CourseEdit(null), Screen.CourseEdit("x"), Screen.ScoreEntry("x"), Screen.AddCourse,
            Screen.Course("a:b"), Screen.CourseEdit("a:b"), Screen.ScoreEntry("a:b"),
        )
        for (screen in screens) assertEquals(screen, restored(screen))
    }

    @Test fun doneComesBackAsHome() {
        val entry = HistoryEntry("Nahwu", Instant.EPOCH, Instant.EPOCH.plusSeconds(60), Outcome.COMPLETED)
        assertEquals(Screen.Home, restored(Screen.Done(entry)))
    }

    @Test fun unknownTextComesBackAsHome() {
        assertEquals(Screen.Home, screenFromSaved("Nope"))
        assertEquals(Screen.Home, screenFromSaved(""))
    }
}
