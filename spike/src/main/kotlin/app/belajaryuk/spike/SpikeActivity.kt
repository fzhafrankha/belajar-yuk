package app.belajaryuk.spike

import android.app.Activity
import android.app.AlarmManager
import android.app.AppOpsManager
import android.app.NotificationManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import android.util.Log
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class SpikeActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val column = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        column.addView(TextView(this).apply { text = "Spike (logcat tag SPIKE). Grant permissions before lock_start." })
        COMMANDS.forEach { cmd -> column.addButton(cmd) { run(cmd, SpikeConfig.DEFAULT_SESSION_MINUTES) } }
        column.addButton("Open player") { startActivity(Intent(this, PlayerActivity::class.java)) }
        settingsPages().forEach { (label, page) -> column.addButton(label) { open(page) } }
        setContentView(ScrollView(this).apply {
            fitsSystemWindows = true
            addView(column)
        })
        // A recreated activity must not repeat the command that first started it.
        if (savedInstanceState == null) handle(intent)
    }

    override fun onResume() {
        super.onResume()
        Log.i(SpikeConfig.TAG, "SPIKE lock screen front")
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    private fun handle(intent: Intent) {
        val cmd = intent.getStringExtra("cmd") ?: return
        intent.removeExtra("cmd")
        run(cmd, intent.getIntExtra("minutes", SpikeConfig.DEFAULT_SESSION_MINUTES))
    }

    private fun run(cmd: String, minutes: Int) {
        Log.i(SpikeConfig.TAG, "SPIKE cmd=$cmd${if (cmd == "alarm_session") " minutes=$minutes" else ""}")
        when (cmd) {
            "lock_start" -> {
                prefs(this).edit().putBoolean("locking", true).apply()
                LockService.start(this)
            }
            "lock_stop" -> stopLock()
            "dnd_start" -> Dnd.start(this)
            "dnd_end" -> Dnd.end(this)
            "alarm_session" -> AlarmReceiver.schedule(this, AlarmKind.SESSION, minutes.coerceAtLeast(0) * 60_000L)
            "guard_exact" -> AlarmReceiver.schedule(this, AlarmKind.EXACT, SpikeConfig.GUARD_MS)
            "guard_clock" -> AlarmReceiver.schedule(this, AlarmKind.CLOCK, SpikeConfig.GUARD_MS)
            "stop_all" -> {
                AlarmReceiver.cancelAll(this)
                stopLock()
                Dnd.end(this)
            }
            "status" -> logStatus()
            else -> Log.w(SpikeConfig.TAG, "SPIKE cmd=$cmd unknown")
        }
    }

    private fun stopLock() {
        prefs(this).edit().putBoolean("locking", false).apply()
        LockService.stop(this)
    }

    private fun logStatus() {
        val notifications = getSystemService(NotificationManager::class.java)
        val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
        // checkOpNoThrow is deprecated from API 29 but is the only form on API 26.
        @Suppress("DEPRECATION")
        val usage = getSystemService(AppOpsManager::class.java).checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), packageName,
        ) == AppOpsManager.MODE_ALLOWED
        Log.i(
            SpikeConfig.TAG,
            "SPIKE status device=${Build.MANUFACTURER}/${Build.MODEL} android=${Build.VERSION.RELEASE} " +
                "locking=${isLocking(this)} service=${LockService.running} usage=$usage " +
                "overlay=${Settings.canDrawOverlays(this)} dndAccess=${notifications.isNotificationPolicyAccessGranted} " +
                "exactAlarm=$exact notifications=${notifications.areNotificationsEnabled()} " +
                "batteryExempt=${getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(packageName)}",
        )
        Log.i(SpikeConfig.TAG, "SPIKE status allowed=${allowedPackages(this)}")
        Log.i(SpikeConfig.TAG, "SPIKE dnd status ${Dnd.describe(notifications)}")
    }

    private fun settingsPages(): List<Pair<String, Intent>> {
        val own = Uri.parse("package:$packageName")
        return buildList {
            add("Usage access" to Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            add("Display over other apps" to Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, own))
            add("Do Not Disturb access" to Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add("Exact alarms" to Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, own))
            }
            add(
                "Notifications" to Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, packageName),
            )
            add("Battery optimisation" to Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            add("App info" to Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, own))
        }
    }

    private fun open(page: Intent) {
        try {
            startActivity(page)
        } catch (e: ActivityNotFoundException) {
            Log.w(SpikeConfig.TAG, "SPIKE settings page missing: $e")
        }
    }

    private fun LinearLayout.addButton(label: String, onClick: () -> Unit) {
        addView(Button(context).apply {
            text = label
            isAllCaps = false
            setOnClickListener { onClick() }
        })
    }

    private companion object {
        val COMMANDS = listOf(
            "lock_start", "lock_stop", "dnd_start", "dnd_end", "alarm_session",
            "guard_exact", "guard_clock", "stop_all", "status",
        )
    }
}
