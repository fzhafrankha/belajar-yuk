package app.belajaryuk.spike

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log

enum class AlarmKind { SESSION, EXACT, CLOCK }

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val kind = AlarmKind.entries.firstOrNull { it.name == intent.getStringExtra(EXTRA_KIND) } ?: return
        val lateMs = System.currentTimeMillis() - intent.getLongExtra(EXTRA_AT, 0)
        Log.i(SpikeConfig.TAG, "SPIKE alarm kind=${kind.name.lowercase()} lateMs=$lateMs")
        if (kind == AlarmKind.SESSION) {
            prefs(context).edit().putBoolean("locking", true).apply()
        } else {
            schedule(context, kind, SpikeConfig.GUARD_MS)
        }
        if (isLocking(context)) LockService.start(context)
    }

    companion object {
        private const val EXTRA_KIND = "kind"
        private const val EXTRA_AT = "at"

        /** One request code per kind, so cancel can rebuild the same PendingIntent. */
        private fun pendingIntent(context: Context, kind: AlarmKind, at: Long) = PendingIntent.getBroadcast(
            context,
            kind.ordinal,
            Intent(context, AlarmReceiver::class.java).putExtra(EXTRA_KIND, kind.name).putExtra(EXTRA_AT, at),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        fun schedule(context: Context, kind: AlarmKind, delayMs: Long) {
            val alarms = context.getSystemService(AlarmManager::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarms.canScheduleExactAlarms()) {
                Log.w(SpikeConfig.TAG, "SPIKE alarm not scheduled kind=${kind.name.lowercase()}: no exact alarm permission")
                return
            }
            val at = System.currentTimeMillis() + delayMs
            val fire = pendingIntent(context, kind, at)
            if (kind == AlarmKind.CLOCK) {
                val show = PendingIntent.getActivity(
                    context, 0, Intent(context, SpikeActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
                )
                alarms.setAlarmClock(AlarmManager.AlarmClockInfo(at, show), fire)
            } else {
                alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, fire)
            }
            Log.i(SpikeConfig.TAG, "SPIKE alarm scheduled kind=${kind.name.lowercase()} inMs=$delayMs")
        }

        fun cancelAll(context: Context) {
            val alarms = context.getSystemService(AlarmManager::class.java)
            AlarmKind.entries.forEach { alarms.cancel(pendingIntent(context, it, 0)) }
        }
    }
}
