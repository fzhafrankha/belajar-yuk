package app.belajaryuk.android.lock

import android.annotation.SuppressLint
import android.app.KeyguardManager
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.view.View
import android.view.WindowManager
import app.belajaryuk.android.R
import app.belajaryuk.android.data.ActiveSession
import app.belajaryuk.android.data.Store
import app.belajaryuk.android.session.Notifications
import app.belajaryuk.android.session.SessionController
import app.belajaryuk.android.sound.Sound
import app.belajaryuk.android.sound.SoundView
import app.belajaryuk.android.sound.keepSound
import app.belajaryuk.android.sound.silentView
import app.belajaryuk.android.system.lockContext
import app.belajaryuk.android.system.permissionStatus
import app.belajaryuk.android.system.readClock
import app.belajaryuk.core.AllowContext
import app.belajaryuk.core.CoreConfig
import app.belajaryuk.core.remaining
import app.belajaryuk.core.sessionPhase
import app.belajaryuk.core.shouldBlock

/**
 * Runs while a session runs: keeps the process in the foreground, records lastSeenRemaining, and
 * throws the user back to the lock screen from apps that are not allowed. Everything here runs on
 * the main thread, as does [SessionController].
 */
class LockService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private val beat = Runnable { heartbeat() }
    private val poll = Runnable { poll() }
    private val phaseTick = Runnable { phaseTick() }
    private val phaseWatch = PhaseWatch()
    private var lastStartId = 0

    private val tracker = ForegroundTracker()
    private val permissions = PermissionWatch(CoreConfig.PERMISSION_OFF_READINGS)
    private val watchdog = CoverWatchdog(CoreConfig.LOCK_START_LIMIT_POLLS)
    private var overlay: View? = null

    // Made only by a tap on a sound control, never by a start: no autoplay after a restart.
    private var sound: Sound? = null

    // Built once per session and again when apps change: it makes many PackageManager calls.
    private var lockFor: Pair<Any, AllowContext>? = null
    private val packages = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            lockFor = null
        }
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        // System broadcasts still reach a receiver that is not exported.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(packages, filter, RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(packages, filter)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        lastStartId = startId
        // First on every path, even when the session has just ended: stopping a service started with
        // startForegroundService before this call crashes the app.
        try {
            val notification = Notifications.session(this, Store(this).session)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(Notifications.SESSION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            } else {
                startForeground(Notifications.SESSION_ID, notification)
            }
        } catch (_: IllegalStateException) {
            // Not allowed from the background (a sticky restart on Android 12+); the guard alarm retries.
            stopSelf(startId)
            return START_NOT_STICKY
        }
        // Not alive before this sync, so a sticky restart after the process died is judged by the
        // stored lastSeenRemaining, not counted as completed.
        SessionController(this).sync()
        // Here too: stop() does nothing while another start is pending, so onDestroy may never come.
        checkSound()
        alive = true
        handler.removeCallbacks(beat)
        heartbeat()
        handler.removeCallbacks(poll)
        poll()
        // Last, so nothing about phases comes before the lock.
        phaseTick()
        return START_STICKY
    }

    override fun onDestroy() {
        sound?.release()
        sound = null
        handler.removeCallbacks(beat)
        handler.removeCallbacks(poll)
        handler.removeCallbacks(phaseTick)
        uncover()
        unregisterReceiver(packages)
        instance = null
        alive = false
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun heartbeat() {
        checkSound()
        val store = Store(this)
        var session = store.session ?: return
        var left = remaining(session.running.timing, readClock(this))
        if (left.isZero) {
            SessionController(this).sync()
            session = store.session ?: return
            left = remaining(session.running.timing, readClock(this))
        }
        store.session = session.copy(lastSeenRemaining = left)
        // Wakes exactly at the end; while the phone sleeps the beat pauses, and the wake alarm ends it.
        handler.postDelayed(beat, minOf(CoreConfig.HEARTBEAT_SECONDS * 1000L, left.toMillis()))
    }

    /**
     * Sounds a change of phase and runs again just after the current one ends. On its own timer, not [poll]'s.
     * The timer stops while the CPU sleeps, so the guard alarm also runs this through [checkPhase].
     */
    private fun phaseTick() {
        // Also run outside the timer: only one next run may be pending.
        handler.removeCallbacks(phaseTick)
        val session = Store(this).session ?: return
        val phase = sessionPhase(session.running, session.breakPlan, readClock(this))
        if (phaseWatch.changed(session.running.window, phase?.kind)) playTone()
        // toMillis() rounds down; one more ms lands the next run past the boundary.
        if (session.breakPlan != null && phase != null) handler.postDelayed(phaseTick, phase.remaining.toMillis() + 1)
    }

    /** Releases the sound when the session it belongs to is no longer the running one. */
    private fun checkSound() {
        if (!keepSound(sound?.window, Store(this).session?.running?.window)) {
            sound?.release()
            sound = null
        }
    }

    /** On the media volume, which the session's Do Not Disturb lets through. */
    private fun playTone() {
        try {
            val tone = ToneGenerator(AudioManager.STREAM_MUSIC, CoreConfig.PHASE_TONE_VOLUME)
            // Posted before the start, so a start that throws still releases.
            handler.postDelayed({ tone.release() }, (CoreConfig.PHASE_TONE_MS + CoreConfig.PHASE_TONE_RELEASE_MARGIN_MS).toLong())
            tone.startTone(ToneGenerator.TONE_PROP_BEEP2, CoreConfig.PHASE_TONE_MS)
        } catch (_: RuntimeException) {
            // No audio resource right now: the change goes unheard, the lock is not touched.
        }
    }

    /** Every LOCK_POLL_MS, so a start of the lock screen that Android refused is tried again. */
    private fun poll() {
        handler.postDelayed(poll, CoreConfig.LOCK_POLL_MS)
        val store = Store(this)
        val session = store.session ?: return uncover()
        watchdog.session(session.running.window)
        val p = permissionStatus(this)
        permissions.read(p.usage, p.overlay, p.dnd, p.exactAlarm)
        if (permissions.anyLost && !session.permissionLost) markLost(store)
        if (!permissions.canLock) {
            // Without usage access the last known app goes stale; without the overlay nothing can be covered.
            tracker.forget()
            return uncover()
        }
        tracker.read(resumedApps(tracker.since(System.currentTimeMillis())), System.currentTimeMillis())
        val front = tracker.front
        // An app still unknown after reading counts as blocked: the lock's own event then makes it known.
        if (front == null || shouldBlock(front, lockFor(session))) {
            if (watchdog.blocked(countable = canSeeScreen())) cover() else uncover()
            try {
                startActivity(Intent(this, LockActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (_: RuntimeException) {
                // Tried again on the next poll.
            }
        } else {
            watchdog.allowed()
            uncover()
        }
        if (watchdog.tripped && !session.permissionLost) markLost(store)
    }

    /** The lock cannot work: warn, and record it so the session ends as interrupted. */
    private fun markLost(store: Store) {
        // A fresh read, so the heartbeat's lastSeenRemaining is kept; written only on the change.
        val s = store.session ?: return
        if (s.permissionLost) return
        store.session = s.copy(permissionLost = true)
        Notifications.showPermissionWarning(this)
    }

    /** Screen on and not locked: only then is a lock screen that never comes a real failure. */
    private fun canSeeScreen(): Boolean =
        getSystemService(PowerManager::class.java).isInteractive &&
            !getSystemService(KeyguardManager::class.java).isKeyguardLocked

    private fun lockFor(session: ActiveSession): AllowContext {
        val key = session.running.window to session.allowedApps
        lockFor?.let { (k, ctx) -> if (k == key) return ctx }
        return lockContext(this, session.allowedApps, Store(this).settings.messenger).also { lockFor = key to it }
    }

    /** MOVE_TO_FOREGROUND packages from [since] on, oldest first; empty when usage access is missing. */
    private fun resumedApps(since: Long): List<Pair<String, Long>> {
        val events = try {
            getSystemService(UsageStatsManager::class.java)
                .queryEvents(since, System.currentTimeMillis() + CoreConfig.USAGE_SKEW_MS)
        } catch (_: RuntimeException) {
            null
        } ?: return emptyList()
        val e = UsageEvents.Event()
        val list = mutableListOf<Pair<String, Long>>()
        while (events.getNextEvent(e)) {
            // Same value as ACTIVITY_RESUMED, and the only name on API 26.
            @Suppress("DEPRECATION")
            if (e.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND) list += e.packageName to e.timeStamp
        }
        return list
    }

    private fun cover() {
        if (overlay != null) return
        val view = View(this).apply { setBackgroundColor(getColor(R.color.lock_background)) }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.OPAQUE,
        )
        try {
            getSystemService(WindowManager::class.java).addView(view, params)
            overlay = view
        } catch (_: RuntimeException) {
            // No overlay permission right now (BadTokenException or SecurityException); polled again.
        }
    }

    private fun uncover() {
        val view = overlay ?: return
        overlay = null
        try {
            getSystemService(WindowManager::class.java).removeView(view)
        } catch (_: RuntimeException) {
            // Already gone, for example with a revoked overlay permission.
        }
    }

    companion object {
        // Cleared in onDestroy, which also removes the overlay view.
        @SuppressLint("StaticFieldLeak")
        private var instance: LockService? = null

        /** Called by the lock screen when it is really in front: the overlay is no longer needed. */
        fun lockInFront() {
            instance?.let {
                it.tracker.inFront(it.packageName)
                it.watchdog.lockInFront()
                it.uncover()
            }
        }

        /** Looks at the phase now; nothing without the service. */
        fun checkPhase() {
            instance?.phaseTick()
        }

        /** For commands, on the main thread: made for the running session on first use; null without service or session. */
        fun sound(): Sound? {
            val service = instance ?: return null
            service.checkSound()
            val session = Store(service).session ?: return null
            service.sound?.let { return it }
            return try {
                Sound(service, session.running.window).also { service.sound = it }
            } catch (_: RuntimeException) {
                // Sound trouble never reaches the lock: the panel says sound is not ready.
                null
            }
        }

        /** For the panel, on the main thread: what plays now, or the stored choices; never makes a [Sound]. */
        fun soundView(): SoundView? {
            val service = instance ?: return null
            service.checkSound()
            if (Store(service).session == null) return null
            return service.sound?.view() ?: silentView(service)
        }

        /** Pauses everything, not resumed later; never makes a [Sound]. */
        fun pauseSound() {
            instance?.sound?.pauseAll()
        }

        /** True once the service has run its first sync in this process. */
        var alive = false
            private set

        /** [fresh] restarts it for a new session, so its notification shows that session. */
        fun start(context: Context, fresh: Boolean) {
            if (instance != null && !fresh) return
            try {
                context.startForegroundService(Intent(context, LockService::class.java))
            } catch (_: IllegalStateException) {
                // Not allowed from the background right now; the guard alarm tries again.
            }
        }

        /**
         * Stops only through the latest start id: if another start is still on its way, this does
         * nothing and that start ends in a sync that stops the service after startForeground.
         */
        fun stop() {
            instance?.let { it.stopSelf(it.lastStartId) }
        }
    }
}
