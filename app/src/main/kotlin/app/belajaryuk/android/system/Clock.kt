package app.belajaryuk.android.system

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import app.belajaryuk.core.ClockReading
import java.time.Instant

fun readClock(context: Context): ClockReading = ClockReading(
    Instant.now(),
    SystemClock.elapsedRealtime(),
    Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0),
)
