package app.belajaryuk.android.session

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import app.belajaryuk.android.MainActivity
import app.belajaryuk.android.R
import app.belajaryuk.android.data.ActiveSession
import app.belajaryuk.android.data.Store
import app.belajaryuk.android.system.readClock
import app.belajaryuk.android.ui.formatTime
import app.belajaryuk.android.ui.localized
import app.belajaryuk.core.CoreConfig
import app.belajaryuk.core.remaining
import java.time.Instant

/** Texts follow the app's language, also when built from the service or a receiver. */
object Notifications {
    const val SESSION_ID = 1
    private const val WARNING_ID = 2
    // Its own id: sync() cancels WARNING_ID whenever no schedule is near.
    private const val PERMISSION_ID = 3
    private const val SESSION_CHANNEL = "session"
    private const val WARNING_CHANNEL = "warning"

    /** The lock service's notification; [session] is null while it is about to stop. */
    fun session(context: Context, session: ActiveSession?): Notification {
        val c = setUp(context)
        val builder = Notification.Builder(c, SESSION_CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setOngoing(true)
            .setContentIntent(openApp(c))
            .setContentTitle(session?.let { subjectOf(c, it.subject) } ?: c.getString(R.string.app_name))
        if (session != null) {
            val end = Instant.now() + remaining(session.running.timing, readClock(c))
            builder.setContentText(c.getString(R.string.session_until, c.formatTime(end)))
        }
        return builder.build()
    }

    /** Same id and only-alert-once, so repeated syncs do not ring it again while it is shown. */
    fun showWarning(context: Context, subject: String) {
        val c = setUp(context)
        val minutes = CoreConfig.WARNING_MINUTES
        val notification = Notification.Builder(c, WARNING_CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(c.resources.getQuantityString(R.plurals.warning_title, minutes, subjectOf(c, subject), minutes))
            .setContentText(c.getString(R.string.warning_text))
            .setContentIntent(openApp(c))
            .setOnlyAlertOnce(true)
            .setAutoCancel(true)
            .setCategory(Notification.CATEGORY_REMINDER)
            .build()
        c.getSystemService(NotificationManager::class.java).notify(WARNING_ID, notification)
    }

    /** A required permission went off during a session; the text also covers Do Not Disturb staying on. */
    fun showPermissionWarning(context: Context) {
        val c = setUp(context)
        val text = c.getString(R.string.permission_lost_text)
        val notification = Notification.Builder(c, WARNING_CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(c.getString(R.string.permission_lost_title))
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setContentIntent(openApp(c))
            .setOnlyAlertOnce(true)
            .setCategory(Notification.CATEGORY_ERROR)
            .build()
        c.getSystemService(NotificationManager::class.java).notify(PERMISSION_ID, notification)
    }

    fun cancelWarning(context: Context) =
        context.getSystemService(NotificationManager::class.java).cancel(WARNING_ID)

    private fun subjectOf(c: Context, subject: String) = subject.ifBlank { c.getString(R.string.session_untitled) }

    /** Recreating a channel only renames it, so this also follows a language change. */
    private fun setUp(context: Context): Context {
        val c = context.localized(Store(context).settings.language)
        c.getSystemService(NotificationManager::class.java).createNotificationChannels(
            listOf(
                NotificationChannel(SESSION_CHANNEL, c.getString(R.string.channel_session), NotificationManager.IMPORTANCE_LOW),
                NotificationChannel(WARNING_CHANNEL, c.getString(R.string.channel_warning), NotificationManager.IMPORTANCE_HIGH),
            ),
        )
        return c
    }

    private fun openApp(c: Context): PendingIntent =
        PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
}
