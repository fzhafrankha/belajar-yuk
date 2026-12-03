package app.belajaryuk.spike

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.provider.Telephony
import android.telecom.TelecomManager
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.TextView

/** Single tuning surface of the spike. */
object SpikeConfig {
    const val TAG = "SPIKE"
    const val POLL_MS = 500L
    /** Overlapping query window, so late-written events are not missed. */
    const val QUERY_WINDOW_MS = 10_000L
    /** First poll looks further back to learn which app is already in front. */
    const val FIRST_WINDOW_MS = 3_600_000L
    const val GUARD_MS = 60_000L
    const val DEFAULT_SESSION_MINUTES = 10
    val WHATSAPP = setOf("com.whatsapp", "com.whatsapp.w4b")
}

/** State that must survive the process being killed. */
fun prefs(context: Context) = context.getSharedPreferences("spike", Context.MODE_PRIVATE)

fun isLocking(context: Context) = prefs(context).getBoolean("locking", false)

/** Never add Settings or the package installer here. */
fun allowedPackages(context: Context): Set<String> {
    val contacts = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CONTACTS)
    return setOfNotNull(
        context.packageName,
        context.getSystemService(TelecomManager::class.java)?.defaultDialerPackage,
        Telephony.Sms.getDefaultSmsPackage(context),
    ) + context.packageManager.queryIntentActivities(contacts, 0).map { it.activityInfo.packageName } +
        SpikeConfig.WHATSAPP
}

class LockService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private var allowed = emptySet<String>()
    private var overlay: View? = null
    private var startedAt = 0L
    private var lastEventAt = 0L

    private val poll = object : Runnable {
        override fun run() {
            checkForeground()
            handler.postDelayed(this, SpikeConfig.POLL_MS)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        startedAt = System.currentTimeMillis()
        allowed = allowedPackages(this)
        running = true
        Log.i(SpikeConfig.TAG, "SPIKE service started")
        Log.i(SpikeConfig.TAG, "SPIKE allowed=$allowed")
        handler.post(poll)
    }

    // Not sticky on purpose: only the guard alarm may bring the lock back, so its delay is measurable.
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, "Lock", NotificationManager.IMPORTANCE_LOW),
        )
        val notification = Notification.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentTitle("Belajar Spike lock is on")
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(1, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(1, notification)
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacks(poll)
        hideOverlay()
        running = false
        Log.i(SpikeConfig.TAG, "SPIKE service destroyed")
        super.onDestroy()
    }

    private fun checkForeground() {
        val now = System.currentTimeMillis()
        val window = if (lastEventAt == 0L) SpikeConfig.FIRST_WINDOW_MS else SpikeConfig.QUERY_WINDOW_MS
        val events = getSystemService(UsageStatsManager::class.java).queryEvents(now - window, now) ?: return
        val event = UsageEvents.Event()
        var pkg: String? = null
        var at = lastEventAt
        while (events.getNextEvent(event)) {
            // MOVE_TO_FOREGROUND has the same value as ACTIVITY_RESUMED and exists on API 26.
            @Suppress("DEPRECATION")
            val resumed = event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
            if (resumed && event.timeStamp > at) {
                at = event.timeStamp
                pkg = event.packageName
            }
        }
        val front = pkg ?: return
        lastEventAt = at
        if (front in allowed) {
            hideOverlay()
            return
        }
        // Apps already open before the service started get another label, to keep delayMs clean.
        // These lines prove detection only; "SPIKE lock screen front" proves the user was thrown back.
        val overlayAllowed = Settings.canDrawOverlays(this)
        if (at < startedAt) {
            Log.i(SpikeConfig.TAG, "SPIKE blocked-existing pkg=$front overlay=$overlayAllowed")
        } else {
            val delayMs = System.currentTimeMillis() - at
            Log.i(SpikeConfig.TAG, "SPIKE blocked pkg=$front delayMs=$delayMs overlay=$overlayAllowed")
        }
        showOverlay()
        startActivity(Intent(this, SpikeActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private fun showOverlay() {
        if (overlay != null || !Settings.canDrawOverlays(this)) return
        val view = TextView(this).apply {
            text = "Locked. Time to study."
            textSize = 24f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.BLACK)
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.OPAQUE,
        )
        getSystemService(WindowManager::class.java).addView(view, params)
        overlay = view
    }

    private fun hideOverlay() {
        overlay?.let { getSystemService(WindowManager::class.java).removeView(it) }
        overlay = null
    }

    companion object {
        private const val CHANNEL = "lock"

        var running = false
            private set

        fun start(context: Context) {
            try {
                context.startForegroundService(Intent(context, LockService::class.java))
            } catch (e: IllegalStateException) {
                // Android 12+ may refuse a background start; that is a result worth recording.
                Log.e(SpikeConfig.TAG, "SPIKE service start refused: $e")
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, LockService::class.java))
        }
    }
}
