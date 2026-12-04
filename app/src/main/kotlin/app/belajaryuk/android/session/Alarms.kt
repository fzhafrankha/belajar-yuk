package app.belajaryuk.android.session

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import app.belajaryuk.core.CoreConfig
import java.time.Instant

/** Both alarms only call [SessionController.sync]; each has its own action so cancel finds it. */
class Alarms(private val context: Context) {
    private val manager = context.getSystemService(AlarmManager::class.java)

    /** A null [at] cancels the wake alarm. */
    fun scheduleWake(at: Instant?) {
        val fire = intent(WAKE)
        if (at == null) manager.cancel(fire) else set(AlarmManager.RTC_WAKEUP, at.toEpochMilli(), fire)
    }

    /** Brings the session back within [CoreConfig.GUARD_SECONDS] if the process was killed. */
    fun scheduleGuard() = set(
        AlarmManager.ELAPSED_REALTIME_WAKEUP,
        SystemClock.elapsedRealtime() + CoreConfig.GUARD_SECONDS * 1000L,
        intent(GUARD),
    )

    fun cancelGuard() = manager.cancel(intent(GUARD))

    private fun set(type: Int, at: Long, fire: PendingIntent) {
        val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms()
        try {
            if (exact) manager.setExactAndAllowWhileIdle(type, at, fire) else manager.setAndAllowWhileIdle(type, at, fire)
        } catch (_: SecurityException) {
            // The exact-alarm permission went away between the check and the call.
            manager.setAndAllowWhileIdle(type, at, fire)
        }
    }

    private fun intent(action: String): PendingIntent = PendingIntent.getBroadcast(
        context,
        if (action == WAKE) 0 else 1,
        Intent(context, SessionReceiver::class.java).setAction(action),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private companion object {
        const val WAKE = "app.belajaryuk.android.WAKE"
        const val GUARD = "app.belajaryuk.android.GUARD"
    }
}
