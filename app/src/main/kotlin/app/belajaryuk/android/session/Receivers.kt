package app.belajaryuk.android.session

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import app.belajaryuk.android.lock.LockService

/** The app's own wake and guard alarms. */
class SessionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        SessionController(context).sync()
        // The guard alarm wakes the CPU, which the service's phase timer cannot.
        LockService.checkPhase()
    }
}

/** Boot, app update, clock and zone changes, and the exact-alarm permission coming back. */
class SystemReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Exported for the system, so another app could send anything; sync() is harmless, but only these.
        if (intent.action in ACTIONS) SessionController(context).sync()
    }

    private companion object {
        val ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED",
        )
    }
}
