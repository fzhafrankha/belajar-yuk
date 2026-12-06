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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.belajaryuk.android.MainActivity
import app.belajaryuk.android.R
import app.belajaryuk.android.data.ActiveSession
import app.belajaryuk.android.data.Store
import app.belajaryuk.android.data.loadSubjects
import app.belajaryuk.android.practice.loadPearson
import app.belajaryuk.android.practice.pearsonPdfSource
import app.belajaryuk.android.practice.practiceRepository
import app.belajaryuk.android.session.SessionController
import app.belajaryuk.android.system.AppEntry
import app.belajaryuk.android.system.lockScreenApps
import app.belajaryuk.android.system.readClock
import app.belajaryuk.android.ui.BelajarTheme
import app.belajaryuk.android.ui.DarkAmber
import app.belajaryuk.android.ui.formatTime
import app.belajaryuk.android.ui.localized
import app.belajaryuk.android.ui.webViewVersion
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
    // Only course fields are read for practice; results are only ever added, through the practice screen.
    val practiceList = remember { practiceCourses(store.courses, loadSubjects(context)) }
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
    if (sounding == s.running.window) {
        SoundPanel(onClose = { sounding = null })
        return
    }
    if (practicing == s.running.window.start.toEpochMilli()) {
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
    val subject = s.subject.ifBlank { stringResource(R.string.session_untitled) }
    val endsAt = stringResource(R.string.session_until, context.formatTime(Instant.now() + left))
    val time = formatRemaining(left)
    val timeLeft = stringResource(R.string.lock_time_left)
    // Off the main thread: it makes many PackageManager calls.
    val apps by produceState(emptyList<AppEntry>() to emptyList<AppEntry>(), s.allowedApps) {
        value = withContext(Dispatchers.IO) { lockScreenApps(context, s.allowedApps, store.settings.messenger) }
    }
    val (always, sessionApps) = apps
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(subject, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        Text(
            time,
            Modifier.semantics { contentDescription = "$timeLeft $time" },
            color = DarkAmber,
            fontSize = 64.sp,
            style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum"),
        )
        Text(endsAt, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (s.breakPlan != null) phase?.let { PhaseStatus(it) }
        AppRow(stringResource(R.string.lock_always_open), always, open)
        AppRow(stringResource(R.string.lock_session_apps), sessionApps, open)
        WebRow(s.web) { browsing = s.running.window to it }
        YouTubeRow(s.web.youtube, startVideo)
        FilledTonalButton(onClick = { sounding = s.running.window }) {
            Text(stringResource(R.string.sound_panel_open))
        }
        if (practiceList.isNotEmpty()) {
            FilledTonalButton(onClick = { practicing = s.running.window.start.toEpochMilli() }) {
                Text(stringResource(R.string.practice_open))
            }
        }
        Button(onClick = onEmergency) {
            Text(stringResource(R.string.lock_emergency_call))
        }
        TextButton(onClick = { onExiting(s.running.window) }) {
            Text(stringResource(R.string.lock_stop_early), style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** Only the label is a live region: the countdown would be read out every second. */
@Composable
private fun PhaseStatus(phase: Phase) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            stringResource(if (phase.kind == PhaseKind.STUDY) R.string.lock_phase_study else R.string.lock_phase_break),
            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            stringResource(R.string.lock_phase_left, formatRemaining(phase.remaining)),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun AppRow(title: String, apps: List<AppEntry>, open: (Intent) -> Unit) {
    if (apps.isEmpty()) return
    val pm = LocalContext.current.packageManager
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
            for (app in apps) {
                FilledTonalButton(onClick = { pm.getLaunchIntentForPackage(app.packageName)?.let(open) }) {
                    Text(app.label)
                }
            }
        }
    }
}

/** A button per site with a home page, Google if chosen, and a typed address whenever sites are allowed. */
@Composable
private fun WebRow(web: WebAllow, open: (String) -> Unit) {
    if (web.sites.isEmpty() && !web.google) return
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.lock_websites),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
            // A broad entry such as co.id has no page of its own: its sites are typed.
            for (site in web.sites.filterNot(::isBroadDomain).sorted()) {
                FilledTonalButton(onClick = { open("https://$site/") }) { Text(site) }
            }
            if (web.google) FilledTonalButton(onClick = { open(GOOGLE_HOME_URL) }) { Text("Google") }
            if (web.sites.isNotEmpty()) {
                FilledTonalButton(onClick = { open("") }) { Text(stringResource(R.string.lock_type_address)) }
            }
        }
    }
}

/** The session's videos and playlists, or how to make them playable when the WebView is too old. */
@Composable
private fun YouTubeRow(items: List<YouTubeItem>, play: (YouTubeDecision) -> Unit) {
    if (items.isEmpty()) return
    val supported = remember { webViewSupportsPlayer(webViewVersion()) }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.web_youtube),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (!supported) {
            Text(stringResource(R.string.web_youtube_update_webview), textAlign = TextAlign.Center)
            return@Column
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
            for (item in items) {
                FilledTonalButton(
                    onClick = {
                        play(
                            if (item.isPlaylist) YouTubeDecision.PlayPlaylist(item.id)
                            else YouTubeDecision.PlayVideo(item.id),
                        )
                    },
                ) { Text(item.label.ifBlank { item.id }) }
            }
        }
    }
}
