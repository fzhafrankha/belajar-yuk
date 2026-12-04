package app.belajaryuk.android.system

import android.app.AlarmManager
import android.app.AppOpsManager
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import androidx.annotation.StringRes
import app.belajaryuk.android.R
import java.util.Locale

data class PermissionStatus(
    val usage: Boolean,
    val overlay: Boolean,
    val dnd: Boolean,
    val exactAlarm: Boolean,
    val notifications: Boolean,
    val batteryUnrestricted: Boolean,
) {
    val requiredGranted: Boolean get() = usage && overlay && dnd && exactAlarm && notifications
}

fun permissionStatus(context: Context): PermissionStatus {
    val notifications = context.getSystemService(NotificationManager::class.java)
    // checkOpNoThrow is deprecated from API 29 but is the only form on API 26.
    @Suppress("DEPRECATION")
    val usage = context.getSystemService(AppOpsManager::class.java).checkOpNoThrow(
        AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName,
    ) == AppOpsManager.MODE_ALLOWED
    return PermissionStatus(
        usage = usage,
        overlay = Settings.canDrawOverlays(context),
        dnd = notifications.isNotificationPolicyAccessGranted,
        // Below Android 12 exact alarms need no permission.
        exactAlarm = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms(),
        notifications = notifications.areNotificationsEnabled(),
        batteryUnrestricted = context.getSystemService(PowerManager::class.java)
            .isIgnoringBatteryOptimizations(context.packageName),
    )
}

/** Xiaomi, Redmi and POCO: the battery list has no "No restrictions" choice there, App info has it. */
fun isXiaomi(manufacturer: String): Boolean = autostartHint(manufacturer) == R.string.autostart_xiaomi

/** Where this maker usually hides autostart, as text: only the Xiaomi text comes from a real phone. */
@StringRes
fun autostartHint(manufacturer: String): Int = when (manufacturer.lowercase(Locale.ROOT)) {
    "xiaomi", "redmi", "poco" -> R.string.autostart_xiaomi
    "oppo", "realme", "oneplus" -> R.string.autostart_oppo
    "vivo", "iqoo" -> R.string.autostart_vivo
    "huawei", "honor" -> R.string.autostart_huawei
    "samsung" -> R.string.autostart_samsung
    else -> R.string.autostart_other
}
