package app.belajaryuk.android.lock

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import app.belajaryuk.android.data.Store
import app.belajaryuk.android.session.Notifications
import app.belajaryuk.android.session.SessionController
import app.belajaryuk.android.system.readClock
import app.belajaryuk.core.CoreConfig
import app.belajaryuk.core.remaining

/**
 * Runs while a session runs: keeps the process in the foreground and records lastSeenRemaining.
 * Everything here runs on the main thread, as does [SessionController].
 */
class LockService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private val beat = Runnable { heartbeat() }
    private var lastStartId = 0

    override fun onCreate() {
        super.onCreate()
        instance = this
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
        alive = true
        handler.removeCallbacks(beat)
        heartbeat()
        return START_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacks(beat)
        instance = null
        alive = false
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun heartbeat() {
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

    companion object {
        private var instance: LockService? = null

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
