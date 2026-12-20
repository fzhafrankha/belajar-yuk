package app.belajaryuk.android

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.drawable.toDrawable
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import app.belajaryuk.android.data.AuthStore
import app.belajaryuk.android.data.HistoryEntry
import app.belajaryuk.android.data.Store
import app.belajaryuk.android.data.Sync
import app.belajaryuk.android.data.ThemeChoice
import app.belajaryuk.android.lock.LockActivity
import app.belajaryuk.android.session.SessionController
import app.belajaryuk.android.ui.AccountScreen
import app.belajaryuk.android.ui.AddCourseScreen
import app.belajaryuk.android.ui.BelajarTheme
import app.belajaryuk.android.ui.CourseEditScreen
import app.belajaryuk.android.ui.CourseScreen
import app.belajaryuk.android.ui.DarkColors
import app.belajaryuk.android.ui.DoneScreen
import app.belajaryuk.android.ui.HomeScreen
import app.belajaryuk.android.ui.LightColors
import app.belajaryuk.android.ui.NoteCanvasScreen
import app.belajaryuk.android.ui.NotesScreen
import app.belajaryuk.android.ui.PhotoCaptureScreen
import app.belajaryuk.android.ui.QuizScreen
import app.belajaryuk.android.ui.ScoreEntryScreen
import app.belajaryuk.android.ui.ScheduleScreen
import app.belajaryuk.android.ui.SettingsScreen
import app.belajaryuk.android.ui.SetupScreen
import app.belajaryuk.android.ui.SoundScreen
import app.belajaryuk.android.ui.StartNowScreen
import app.belajaryuk.android.ui.WelcomeScreen
import app.belajaryuk.android.ui.localized
import app.belajaryuk.core.CoreConfig

sealed interface Screen {
    data object Welcome : Screen
    data object Setup : Screen
    data object Home : Screen
    data object StartNow : Screen
    data class Edit(val scheduleId: String?) : Screen
    data object AddCourse : Screen
    data class CourseEdit(val courseId: String?) : Screen
    data class Course(val courseId: String) : Screen
    data class ScoreEntry(val courseId: String) : Screen
    data object Settings : Screen
    data object Quiz : Screen
    data object Sound : Screen
    data object CapturePhoto : Screen
    data object Notes : Screen
    data class Note(val noteId: String) : Screen
    data object Account : Screen
    data class Done(val entry: HistoryEntry) : Screen
}

/** What survives recreation. Done carries a whole history entry, so it comes back as Home. */
fun Screen.toSaved(): String = when (this) {
    is Screen.Edit -> if (scheduleId == null) "Edit" else "Edit:$scheduleId"
    is Screen.CourseEdit -> if (courseId == null) "CourseEdit" else "CourseEdit:$courseId"
    is Screen.Course -> "Course:$courseId"
    is Screen.ScoreEntry -> "ScoreEntry:$courseId"
    is Screen.Note -> "Note:$noteId"
    is Screen.Done -> "Home"
    else -> toString()
}

fun screenFromSaved(saved: String): Screen = when {
    saved == "Edit" -> Screen.Edit(null)
    saved.startsWith("Edit:") -> Screen.Edit(saved.removePrefix("Edit:"))
    saved == "CourseEdit" -> Screen.CourseEdit(null)
    saved.startsWith("CourseEdit:") -> Screen.CourseEdit(saved.removePrefix("CourseEdit:"))
    saved.startsWith("Course:") -> Screen.Course(saved.removePrefix("Course:"))
    saved.startsWith("ScoreEntry:") -> Screen.ScoreEntry(saved.removePrefix("ScoreEntry:"))
    saved.startsWith("Note:") -> Screen.Note(saved.removePrefix("Note:"))
    else -> listOf(Screen.Welcome, Screen.Setup, Screen.StartNow, Screen.Settings, Screen.Quiz, Screen.Sound, Screen.CapturePhoto, Screen.AddCourse, Screen.Notes, Screen.Account)
        .firstOrNull { it.toString() == saved } ?: Screen.Home
}

private val ScreenSaver = Saver<Screen, String>(save = { it.toSaved() }, restore = ::screenFromSaved)

class MainActivity : ComponentActivity() {
    /** A completed session waiting to be shown. */
    private var finished by mutableStateOf<HistoryEntry?>(null)

    // Only reads the store: sync() here would restart the session's service every tick.
    private val handler = Handler(Looper.getMainLooper())
    private val watchSession = object : Runnable {
        override fun run() {
            if (Store(this@MainActivity).session != null) openLock() else handler.postDelayed(this, CoreConfig.SCREEN_REFRESH_MS)
        }
    }

    override fun attachBaseContext(newBase: Context) =
        super.attachBaseContext(newBase.localized(Store(newBase).settings.language))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = Store(this)
        val dark = when (store.settings.theme) {
            ThemeChoice.LIGHT -> false
            ThemeChoice.DARK -> true
            ThemeChoice.SYSTEM ->
                resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        }
        // System bar icons follow the app's theme, which may differ from the phone's.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
            navigationBarStyle = SystemBarStyle.auto(
                LightColors.background.toArgb(),
                DarkColors.background.toArgb(),
            ) { dark },
        )
        // The window's own colour follows the phone's theme, and after recreate() it shows behind the system bars.
        window.setBackgroundDrawable((if (dark) DarkColors else LightColors).background.toArgb().toDrawable())
        setContent {
            BelajarTheme(dark) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    // Insets are applied once here, for every screen.
                    Box(Modifier.safeDrawingPadding()) {
                        var screen by rememberSaveable(stateSaver = ScreenSaver) {
                            mutableStateOf(if (store.settings.welcomed) Screen.Home else Screen.Welcome)
                        }
                        // Setup opened from Settings leads back there.
                        var setupFromSettings by rememberSaveable { mutableStateOf(false) }
                        // Setup can also be left without its buttons, when a done screen takes over.
                        LaunchedEffect(screen) { if (screen != Screen.Setup) setupFromSettings = false }
                        fun leaveSetup(otherwise: Screen) {
                            screen = if (setupFromSettings) Screen.Settings else otherwise
                        }
                        LaunchedEffect(finished) {
                            finished?.let {
                                screen = Screen.Done(it)
                                finished = null
                            }
                        }
                        // The done screen is shown once: leaving it counts as seen.
                        LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
                            if (screen is Screen.Done) screen = Screen.Home
                        }
                        when (val current = screen) {
                            Screen.Welcome -> WelcomeScreen(
                                onLanguage = {
                                    store.settings = store.settings.copy(language = it)
                                    recreate()
                                },
                                onStart = { screen = Screen.Setup },
                            )
                            Screen.Setup -> SetupScreen(
                                messenger = store.settings.messenger,
                                messengerLocked = SessionController(this@MainActivity).lockSettled(),
                                // Checked again at the tap: a warning may have begun since the screen was drawn.
                                onMessenger = {
                                    if (!SessionController(this@MainActivity).lockSettled()) {
                                        store.settings = store.settings.copy(messenger = it)
                                    }
                                    store.settings.messenger
                                },
                                onBack = { leaveSetup(if (store.settings.welcomed) Screen.Home else Screen.Welcome) },
                                // Set here, not on Welcome, so leaving halfway shows the setup again.
                                // The first finished setup goes on to the quiz.
                                onDone = {
                                    val first = !store.settings.welcomed
                                    store.settings = store.settings.copy(welcomed = true)
                                    leaveSetup(if (first) Screen.Quiz else Screen.Home)
                                },
                            )
                            Screen.StartNow -> StartNowScreen(
                                onStart = { subject, intention, minutes, allowedApps, web, breakPlan ->
                                    val controller = SessionController(this@MainActivity)
                                    if (controller.startNow(subject, intention, minutes, allowedApps, web, breakPlan)) {
                                        screen = Screen.Home
                                        openLock()
                                        null
                                    } else if (controller.frozenSchedules().isNotEmpty()) {
                                        R.string.start_now_schedule_soon
                                    } else {
                                        R.string.start_now_failed
                                    }
                                },
                                onSetup = { screen = Screen.Setup },
                                onBack = { screen = Screen.Home },
                            )
                            is Screen.Done -> DoneScreen(current.entry, onHome = { screen = Screen.Home })
                            is Screen.Edit -> ScheduleScreen(
                                current.scheduleId,
                                onDone = { screen = Screen.Home },
                                onSetup = { screen = Screen.Setup },
                            )
                            Screen.AddCourse -> AddCourseScreen(
                                onBack = { screen = Screen.Home },
                                // One new subject goes straight on to its form; several are set up from Home.
                                onCreated = { ids -> screen = ids.singleOrNull()?.let(Screen::CourseEdit) ?: Screen.Home },
                            )
                            // Back to the subject's detail, unless it was deleted.
                            is Screen.CourseEdit -> CourseEditScreen(
                                current.courseId,
                                onDone = {
                                    screen = current.courseId?.takeIf { id -> store.courses.any { it.id == id } }
                                        ?.let(Screen::Course) ?: Screen.Home
                                },
                            )
                            is Screen.ScoreEntry -> ScoreEntryScreen(
                                current.courseId,
                                onDone = { screen = Screen.Course(current.courseId) },
                                onEditCourse = { screen = Screen.CourseEdit(current.courseId) },
                            )
                            is Screen.Course -> CourseScreen(
                                current.courseId,
                                onBack = { screen = Screen.Home },
                                onEditCourse = { screen = Screen.CourseEdit(current.courseId) },
                                onAddScore = { screen = Screen.ScoreEntry(current.courseId) },
                            )
                            Screen.Settings -> SettingsScreen(
                                onRecreate = { recreate() },
                                onSetup = {
                                    setupFromSettings = true
                                    screen = Screen.Setup
                                },
                                onBack = { screen = Screen.Home },
                            )
                            Screen.Quiz -> QuizScreen(onDone = { screen = Screen.Home })
                            Screen.Sound -> SoundScreen(onBack = { screen = Screen.Home })
                            Screen.Notes -> NotesScreen(ownerId = AuthStore(this@MainActivity).userId, onOpen = { screen = Screen.Note(it) }, onBack = { screen = Screen.Home })
                            is Screen.Note -> NoteCanvasScreen(current.noteId, ownerId = AuthStore(this@MainActivity).userId, onBack = { screen = Screen.Notes })
                            Screen.CapturePhoto -> PhotoCaptureScreen(
                                onSaved = {
                                    screen = Screen.Home
                                    Sync.start(this@MainActivity) // the photo is analysed now if signed in and online
                                },
                                onBack = { screen = Screen.Home },
                            )
                            Screen.Account -> AccountScreen(onBack = { screen = Screen.Home })
                            Screen.Home -> HomeScreen(
                                onNew = { screen = Screen.Edit(null) },
                                onEdit = { screen = Screen.Edit(it) },
                                onStartNow = { screen = Screen.StartNow },
                                onSetup = { screen = Screen.Setup },
                                onSettings = { screen = Screen.Settings },
                                onQuiz = { screen = Screen.Quiz },
                                onSound = { screen = Screen.Sound },
                                onPictureNote = { screen = Screen.CapturePhoto },
                                onNotes = { screen = Screen.Notes },
                                onAccount = { screen = Screen.Account },
                                onCourse = { screen = Screen.Course(it) },
                                onNewCourse = { screen = Screen.AddCourse },
                            )
                        }
                    }
                }
            }
        }
    }

    /**
     * Opening the app during a session shows the lock; sync() first restores one after a force-stop.
     * Without a session, a completed one not shown yet gets its done screen, and a scheduled session
     * that starts while this screen is in front opens the lock.
     */
    override fun onResume() {
        super.onResume()
        SessionController(this).sync()
        val store = Store(this)
        if (store.session != null) {
            openLock()
        } else {
            store.pendingDone?.let {
                store.pendingDone = null
                finished = it
            }
            handler.postDelayed(watchSession, CoreConfig.SCREEN_REFRESH_MS)
        }
    }

    override fun onPause() {
        handler.removeCallbacks(watchSession)
        super.onPause()
    }

    /** Stops the watch too, so a start from this screen does not open the lock a second time. */
    private fun openLock() {
        handler.removeCallbacks(watchSession)
        startActivity(Intent(this, LockActivity::class.java))
    }
}
