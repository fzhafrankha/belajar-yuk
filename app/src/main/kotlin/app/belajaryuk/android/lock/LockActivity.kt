package app.belajaryuk.android.lock

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.telecom.TelecomManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.clickable
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.belajaryuk.android.MainActivity
import app.belajaryuk.android.R
import app.belajaryuk.android.data.ActiveSession
import app.belajaryuk.android.data.AuthStore
import app.belajaryuk.android.data.Store
import app.belajaryuk.android.data.Sync
import app.belajaryuk.android.data.loadSubjects
import app.belajaryuk.android.practice.loadPearson
import app.belajaryuk.android.practice.pearsonPdfSource
import app.belajaryuk.android.practice.practiceRepository
import app.belajaryuk.android.session.SessionController
import app.belajaryuk.android.system.AppEntry
import app.belajaryuk.android.system.lockScreenApps
import app.belajaryuk.android.system.readClock
import app.belajaryuk.android.ui.BelajarTheme
import app.belajaryuk.android.ui.CappedFontScale
import app.belajaryuk.android.ui.DarkAmber
import app.belajaryuk.android.ui.HairlineRow
import app.belajaryuk.android.ui.LockShortcut
import app.belajaryuk.android.ui.NoteCanvasScreen
import app.belajaryuk.android.ui.NotesScreen
import app.belajaryuk.android.ui.PhotoCaptureScreen
import app.belajaryuk.android.ui.lockShortcuts
import app.belajaryuk.android.ui.PrimaryLabel
import app.belajaryuk.android.ui.ScreenWithBottomBar
import app.belajaryuk.android.ui.tabular
import app.belajaryuk.android.ui.formatTime
import app.belajaryuk.android.ui.localized
import app.belajaryuk.android.ui.webViewVersion
import app.belajaryuk.core.FeatureFlags
import app.belajaryuk.core.GOOGLE_HOME_URL
import app.belajaryuk.core.Phase
import app.belajaryuk.core.PhaseKind
import app.belajaryuk.core.WebAllow
import app.belajaryuk.core.Window
import app.belajaryuk.core.YouTubeDecision
import app.belajaryuk.core.YouTubeItem
import app.belajaryuk.core.isBroadDomain
import app.belajaryuk.core.remaining
import app.belajaryuk.core.sessionPhase
import app.belajaryuk.core.webViewSupportsPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Duration
import java.time.Instant
import java.util.Locale

/** "42:17", or "1:02:03" from an hour; part seconds round up, so 0:00 shows only at the end. */
internal fun formatRemaining(left: Duration): String {
    val total = (left.toMillis() + 999) / 1000
    val (h, m, s) = Triple(total / 3600, total % 3600 / 60, total % 60)
    return if (h > 0) String.format(Locale.ROOT, "%d:%02d:%02d", h, m, s) else String.format(Locale.ROOT, "%d:%02d", m, s)
}

/** The running session, always dark. Once no session is stored it closes; if in front, the app takes over. */
class LockActivity : ComponentActivity() {
    // The window the exit screen is open for: a session that follows has its own intention.
    private var exitingFor by mutableStateOf<Window?>(null)

    override fun attachBaseContext(newBase: Context) =
        super.attachBaseContext(newBase.localized(Store(newBase).settings.language))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.dark(Color.TRANSPARENT), SystemBarStyle.dark(Color.TRANSPARENT))
        // Back stays here: the lock is left only when the session ends or is stopped early.
        onBackPressedDispatcher.addCallback(this) {}
        setContent {
            BelajarTheme(dark = true) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    LockScreen(
                        exitingFor,
                        onExiting = { exitingFor = it },
                        onGone = ::finish,
                        open = { open(it) },
                        onEmergency = ::dial,
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        front = this
        LockService.lockInFront()
    }

    override fun onPause() {
        front = null
        super.onPause()
    }

    // Leaving starts the early-exit wait again. After Home the lock is back before it ever stops, so the
    // hint is what sees Home. Not on every pause: the lock service bringing the lock back pauses it too.
    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        exitingFor = null
    }

    override fun onStop() {
        exitingFor = null
        super.onStop()
    }

    /** In a task of its own, so the app picks up where it was and not on this screen. */
    private fun open(intent: Intent): Boolean = try {
        startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (_: ActivityNotFoundException) {
        // Uninstalled since the list was built.
        false
    }

    /**
     * The default dialer, which the lock always lets through, or any dialer if that fails.
     * ACTION_DIAL needs no CALL_PHONE permission; the dialer places emergency calls itself.
     */
    private fun dial() {
        val dialer = getSystemService(TelecomManager::class.java)?.defaultDialerPackage
        if (dialer == null || !open(Intent(Intent.ACTION_DIAL).setPackage(dialer))) open(Intent(Intent.ACTION_DIAL))
    }

    companion object {
        // Set only between onResume and onPause.
        @SuppressLint("StaticFieldLeak")
        private var front: LockActivity? = null

        /**
         * Removes the lock screen's task once no session runs, also when another app is in front
         * or the process died since, so it neither stays behind nor flashes when the app is opened.
         * With the lock in front, the app takes its place.
         */
        fun close(context: Context) {
            // Started from the lock while it still shows, so Android does not count it as a background start.
            front?.run {
                startActivity(
                    Intent(this, MainActivity::class.java).addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP,
                    ),
                )
            }
            for (task in context.getSystemService(ActivityManager::class.java).appTasks) {
                try {
                    if (task.taskInfo?.baseActivity?.className == LockActivity::class.java.name) task.finishAndRemoveTask()
                } catch (_: IllegalArgumentException) {
                    // The task went away meanwhile.
                }
            }
        }
    }
}

@Composable
private fun LockScreen(
    exitingFor: Window?,
    onExiting: (Window?) -> Unit,
    onGone: () -> Unit,
    open: (Intent) -> Unit,
    onEmergency: () -> Unit,
) {
    val context = LocalContext.current
    val store = remember { Store(context) }
    var session by remember { mutableStateOf<ActiveSession?>(null) }
    var left by remember { mutableStateOf(Duration.ZERO) }
    var phase by remember { mutableStateOf<Phase?>(null) }
    val scope = rememberCoroutineScope()
    // The open browser and its start address, kept when leaving so Home and back finds the page again.
    var browsing by remember { mutableStateOf<Pair<Window, String>?>(null) }
    var playing by remember { mutableStateOf<Pair<Window, YouTubeDecision>?>(null) }
    var sounding by remember { mutableStateOf<Window?>(null) }
    // The session practice was opened in, by its start. Saveable, so answers survive the process being killed.
    var practicing by rememberSaveable { mutableStateOf<Long?>(null) }
    // Notes opened in the session with this start: the list, then an open note or the camera. Saveable, like practice.
    var noting by rememberSaveable { mutableStateOf<Long?>(null) }
    var openNote by rememberSaveable { mutableStateOf<String?>(null) }
    var capturing by rememberSaveable { mutableStateOf(false) }
    // Only course fields are read for practice; results are only ever added, through the practice screen.
    val practiceList = remember {
        if (FeatureFlags.CURRENT.practiceQuestions) practiceCourses(store.courses, loadSubjects(context)) else emptyList()
    }
    // Reread every second while shown: the service, an alarm or the clock may have changed the session.
    LifecycleResumeEffect(Unit) {
        val ticker = scope.launch {
            while (true) {
                val s = store.session ?: return@launch onGone()
                val now = readClock(context)
                left = remaining(s.running.timing, now)
                phase = sessionPhase(s.running, s.breakPlan, now)
                session = s
                // The service ends it too; this covers a service that could not start.
                if (left.isZero) SessionController(context).sync()
                delay(1000)
            }
        }
        onPauseOrDispose { ticker.cancel() }
    }
    val s = session ?: return
    // The video wins: a WebView cannot be relied on to ask for audio focus, and sound is not resumed after.
    val startVideo = { item: YouTubeDecision ->
        LockService.pauseSound()
        playing = s.running.window to item
    }
    if (exitingFor == s.running.window) {
        ExitScreen(
            intention = s.intention,
            waitSeconds = remember { store.settings.exitWaitSeconds },
            remaining = left,
            onStay = { onExiting(null) },
            onStop = {
                // The next session may have started since this screen was drawn.
                if (store.session?.running?.window == s.running.window) SessionController(context).stopEarly()
            },
            onEmergency = onEmergency,
        )
        return
    }
    playing?.takeIf { it.first == s.running.window }?.let { (_, play) ->
        PlayerScreen(play, left, onClose = { playing = null })
        return
    }
    browsing?.takeIf { it.first == s.running.window }?.let { (_, url) ->
        BrowserScreen(
            s.web,
            url,
            left,
            // The player takes the browser's place, and its button leads back to the lock.
            onPlay = {
                browsing = null
                startVideo(it)
            },
            onClose = { browsing = null },
        )
        return
    }
    if (FeatureFlags.CURRENT.sound && sounding == s.running.window) {
        SoundPanel(onClose = { sounding = null })
        return
    }
    if (FeatureFlags.CURRENT.practiceQuestions && practicing == s.running.window.start.toEpochMilli()) {
        PracticeScreen(
            practiceList,
            remember { practiceRepository(context) },
            remember { loadPearson(context) },
            remember { pearsonPdfSource(context) },
            left,
            // The session may have ended since the screen was drawn: then nothing is saved.
            onSave = { result ->
                if (canSavePractice(store.session?.running?.window?.start?.toEpochMilli(), practicing)) store.addPractice(result)
            },
            onClose = { practicing = null },
        )
        return
    }
    if (FeatureFlags.CURRENT.pictureNote && noting == s.running.window.start.toEpochMilli()) {
        // Signed in, the list and the camera sync; signed out, everything stays on the phone. No account screen is reachable.
        val owner = AuthStore(context).userId
        Box(Modifier.fillMaxSize().safeDrawingPadding()) {
            val note = openNote
            when {
                capturing -> PhotoCaptureScreen(
                    onSaved = {
                        capturing = false
                        Sync.start(context)
                    },
                    onBack = { capturing = false },
                    inLock = true,
                )
                note != null -> NoteCanvasScreen(note, owner, onBack = { openNote = null }, inLock = true)
                else -> NotesScreen(owner, onOpen = { openNote = it }, onBack = { noting = null }, inLock = true, onCapture = { capturing = true })
            }
        }
        return
    }
    val subject = s.subject.ifBlank { stringResource(R.string.session_untitled) }
    val endsAt = stringResource(R.string.session_until, context.formatTime(Instant.now() + left))
    val time = formatRemaining(left)
    val timeLeft = stringResource(R.string.lock_time_left)
    // Off the main thread: it makes many PackageManager calls.
    val apps by produceState(emptyList<AppEntry>() to emptyList<AppEntry>(), s.allowedApps) {
        value = withContext(Dispatchers.IO) { lockScreenApps(context, s.allowedApps, store.settings.messenger) }
    }
    val (always, sessionApps) = apps
    // Emergency call and leaving stay pinned, so the way to a phone call is reachable at any font size.
    ScreenWithBottomBar(
        modifier = Modifier.safeDrawingPadding(),
        bottomBar = {
            // The way to an emergency call stays the one prominent control, as before the redesign.
            Button(onClick = onEmergency, Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(R.string.lock_emergency_call), style = PrimaryLabel)
            }
            TextButton(onClick = { onExiting(s.running.window) }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(
                    stringResource(R.string.lock_stop_early),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        },
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            subject,
            Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        CappedFontScale(1.5f) {
            Text(
                time,
                Modifier.fillMaxWidth().semantics { contentDescription = "$timeLeft $time" },
                color = DarkAmber,
                style = tabular(MaterialTheme.typography.displayLarge),
                textAlign = TextAlign.Center,
            )
        }
        Text(
            endsAt,
            Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (s.breakPlan != null) phase?.let { PhaseStatus(it) }
        // Always-allowed apps (phone, SMS, contacts, messenger) come first and stay on this screen.
        AppRow(stringResource(R.string.lock_always_open), always, open)
        AppRow(stringResource(R.string.lock_session_apps), sessionApps, open)
        WebRow(s.web) { browsing = s.running.window to it }
        YouTubeRow(s.web.youtube, startVideo)
        for (shortcut in lockShortcuts(FeatureFlags.CURRENT, practiceList.isNotEmpty())) {
            when (shortcut) {
                LockShortcut.Notes -> HairlineRow(
                    Modifier.clickable(role = Role.Button) {
                        openNote = null
                        capturing = false
                        noting = s.running.window.start.toEpochMilli()
                    },
                ) {
                    Text(stringResource(R.string.notes_title), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                }
                LockShortcut.Sound -> HairlineRow(Modifier.clickable(role = Role.Button) { sounding = s.running.window }) {
                    Text(stringResource(R.string.sound_panel_open), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                }
                LockShortcut.Practice -> HairlineRow(Modifier.clickable(role = Role.Button) { practicing = s.running.window.start.toEpochMilli() }) {
                    Text(stringResource(R.string.practice_open), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

/** Only the label is a live region: the countdown would be read out every second. */
@Composable
private fun PhaseStatus(phase: Phase) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            stringResource(if (phase.kind == PhaseKind.STUDY) R.string.lock_phase_study else R.string.lock_phase_break),
            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            stringResource(R.string.lock_phase_left, formatRemaining(phase.remaining)),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = tabular(MaterialTheme.typography.bodyMedium),
            textAlign = TextAlign.Center,
        )
    }
}

/** A small muted heading over a list of hairline rows. */
@Composable
private fun RowGroup(title: String, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Text(
            title,
            Modifier.padding(bottom = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        content()
    }
}

@Composable
private fun LockRow(label: String, onClick: () -> Unit) {
    HairlineRow(Modifier.clickable(role = Role.Button, onClick = onClick)) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun AppRow(title: String, apps: List<AppEntry>, open: (Intent) -> Unit) {
    if (apps.isEmpty()) return
    val pm = LocalContext.current.packageManager
    RowGroup(title) {
        for (app in apps) LockRow(app.label) { pm.getLaunchIntentForPackage(app.packageName)?.let(open) }
    }
}

/** A row per site with a home page, Google if chosen, and a typed address whenever sites are allowed. */
@Composable
private fun WebRow(web: WebAllow, open: (String) -> Unit) {
    if (web.sites.isEmpty() && !web.google) return
    RowGroup(stringResource(R.string.lock_websites)) {
        // A broad entry such as co.id has no page of its own: its sites are typed.
        for (site in web.sites.filterNot(::isBroadDomain).sorted()) LockRow(site) { open("https://$site/") }
        if (web.google) LockRow("Google") { open(GOOGLE_HOME_URL) }
        if (web.sites.isNotEmpty()) LockRow(stringResource(R.string.lock_type_address)) { open("") }
    }
}

/** The session's videos and playlists, or how to make them playable when the WebView is too old. */
@Composable
private fun YouTubeRow(items: List<YouTubeItem>, play: (YouTubeDecision) -> Unit) {
    if (items.isEmpty()) return
    val supported = remember { webViewSupportsPlayer(webViewVersion()) }
    RowGroup(stringResource(R.string.web_youtube)) {
        if (!supported) {
            Text(stringResource(R.string.web_youtube_update_webview), Modifier.padding(vertical = 12.dp))
            return@RowGroup
        }
        for (item in items) {
            LockRow(item.label.ifBlank { item.id }) {
                play(
                    if (item.isPlaylist) YouTubeDecision.PlayPlaylist(item.id)
                    else YouTubeDecision.PlayVideo(item.id),
                )
            }
        }
    }
}
