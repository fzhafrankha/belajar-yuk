package app.belajaryuk.android.system

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.net.Uri
import android.provider.AlarmClock
import android.provider.Settings
import android.provider.Telephony
import android.telecom.TelecomManager
import app.belajaryuk.core.AllowContext
import app.belajaryuk.core.SECURITY_MANAGER_PACKAGES
import app.belajaryuk.core.WHATSAPP_PACKAGES
import app.belajaryuk.core.allowContext
import app.belajaryuk.core.shouldBlock
import java.text.Collator

// Every intent queried here needs a matching <queries> entry in the manifest.
private const val EMERGENCY_DIAL = "com.android.phone.EmergencyDialer.DIAL"
private const val IN_CALL_SERVICE = "android.telecom.InCallService"
// Listed in the SDK's activity_actions.txt, but TelephonyManager does not expose the constant publicly.
private const val EMERGENCY_ASSISTANCE = "android.telephony.action.EMERGENCY_ASSISTANCE"
private const val YOUTUBE_PACKAGE = "com.google.android.youtube"

data class AppEntry(val packageName: String, val label: String, val isBrowser: Boolean, val isYouTube: Boolean)

/** What the lock lets through. A package wrongly listed as always allowed is a hole in the lock. */
fun lockContext(context: Context, sessionAllowed: Set<String>, messenger: String?): AllowContext {
    val pm = context.packageManager
    val hardBlocked = hardBlocked(context)

    val contactsIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CONTACTS)
    val systemContacts = systemOnly(pm.activities(contactsIntent).map { it.activityInfo.applicationInfo })
    // Without a system default (none chosen, or a third-party one) every system contacts app counts.
    val defaultContacts = pm.resolveActivity(contactsIntent, 0)?.activityInfo?.packageName
        ?.takeIf { it in systemContacts }

    // System apps only, so an installed app cannot register itself into the always-allowed set.
    val system = systemOnly(
        listOf(
            Intent(EMERGENCY_DIAL),
            Intent(EMERGENCY_ASSISTANCE),
            Intent(Intent.ACTION_DIAL),
            Intent(AlarmClock.ACTION_SHOW_ALARMS),
        )
            .flatMap { pm.activities(it) }
            .map { it.activityInfo.applicationInfo } +
            pm.services(Intent(IN_CALL_SERVICE)).map { it.serviceInfo.applicationInfo },
    )

    return allowContext(
        ownPackage = context.packageName,
        // allowContext does not check these three against hardBlocked, and always-allowed beats it.
        dialer = context.getSystemService(TelecomManager::class.java)?.defaultDialerPackage
            ?.takeUnless { it in hardBlocked },
        sms = Telephony.Sms.getDefaultSmsPackage(context)?.takeUnless { it in hardBlocked },
        contacts = defaultContacts?.takeUnless { it in hardBlocked },
        // A stored messenger that is gone or no longer qualifies falls back to WhatsApp.
        messenger = messenger?.takeIf { it in messengerPackages(pm, context.packageName, hardBlocked) },
        system = if (defaultContacts == null) system + systemContacts else system,
        hardBlocked = hardBlocked,
        sessionAllowed = sessionAllowed,
    )
}

/** What the lock screen offers to open: phone, SMS, contacts and messenger first, then the session's own apps. */
fun lockScreenApps(context: Context, sessionAllowed: Set<String>, messenger: String?): Pair<List<AppEntry>, List<AppEntry>> {
    val pm = context.packageManager
    val lock = lockContext(context, sessionAllowed, messenger)
    val contacts = pm.activities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CONTACTS))
        .map { it.activityInfo.packageName }
    val always = listOfNotNull(
        context.getSystemService(TelecomManager::class.java)?.defaultDialerPackage,
        Telephony.Sms.getDefaultSmsPackage(context),
    ) + contacts + listOfNotNull(messenger) + WHATSAPP_PACKAGES
    // Only what the lock really lets through.
    val session = (lock.sessionAllowed - lock.alwaysAllowed).filterNot { shouldBlock(it, lock) }
    return openable(pm, always.distinct().filter { it in lock.alwaysAllowed }) to openable(pm, session).sortedByLabel()
}

/**
 * Every app that can be opened and is never blocked, for Settings. More than the lock screen's own row:
 * system clock and emergency apps are in it too.
 */
fun alwaysAllowedApps(context: Context, messenger: String?): List<AppEntry> {
    val lock = lockContext(context, emptySet(), messenger)
    return openable(context.packageManager, lock.alwaysAllowed - lock.ownPackage).sortedByLabel()
}

/** Only apps that can be opened. */
private fun openable(pm: PackageManager, packages: Collection<String>): List<AppEntry> = packages
    .filter { pm.getLaunchIntentForPackage(it) != null }
    .mapNotNull { pkg ->
        try {
            AppEntry(pkg, pm.getApplicationInfo(pkg, 0).loadLabel(pm).toString(), isBrowser = false, isYouTube = false)
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
    }

private fun List<AppEntry>.sortedByLabel() = sortedWith(compareBy(Collator.getInstance()) { it.label })

/** Apps that can take WhatsApp's place. WhatsApp itself is the null choice, which keeps both its apps. */
fun messengerCandidates(context: Context): List<AppEntry> {
    val packages = messengerPackages(context.packageManager, context.packageName, hardBlocked(context))
    return launcherApps(context.packageManager) { it in packages }
}

/** Apps the user may put on a session's allow list. */
fun pickableApps(context: Context, messenger: String?): List<AppEntry> {
    val lock = lockContext(context, emptySet(), messenger)
    return launcherApps(context.packageManager) {
        it != lock.ownPackage && it !in lock.hardBlocked && it !in lock.alwaysAllowed
    }
}

/** Settings, the installer/uninstaller and app stores of this phone, and the known security managers. */
private fun hardBlocked(context: Context): Set<String> {
    val pm = context.packageManager
    val owners = listOf(
        Intent(Settings.ACTION_SETTINGS),
        Intent(Intent.ACTION_DELETE, Uri.fromParts("package", context.packageName, null)),
    ).flatMap { pm.activities(it) }.map { it.activityInfo.packageName }
    val store = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${context.packageName}"))
    // System stores only: an installed app that opens market links stays an ordinary, pickable app.
    return owners.toSet() + systemOnly(pm.activities(store).map { it.activityInfo.applicationInfo }) +
        SECURITY_MANAGER_PACKAGES
}

private fun messengerPackages(pm: PackageManager, ownPackage: String, hardBlocked: Set<String>): Set<String> =
    eligibleMessengers(
        launchable = pm.activities(launcherIntent()).map { it.activityInfo.packageName }.toSet(),
        takesText = pm.activities(Intent(Intent.ACTION_SEND).setType("text/plain"))
            .map { it.activityInfo.packageName }.toSet(),
        // The Google app answers web searches, so as the messenger it would keep the web open too.
        browsers = browsers(pm) + pm.activities(Intent(Intent.ACTION_WEB_SEARCH)).map { it.activityInfo.packageName },
        hardBlocked = hardBlocked,
        ownPackage = ownPackage,
    )

/** A browser or YouTube as the messenger would keep the web or video open in every session. */
internal fun eligibleMessengers(
    launchable: Set<String>,
    takesText: Set<String>,
    browsers: Set<String>,
    hardBlocked: Set<String>,
    ownPackage: String,
): Set<String> =
    (launchable intersect takesText) - browsers - hardBlocked - WHATSAPP_PACKAGES - YOUTUBE_PACKAGE - ownPackage

/** Apps that open any web address. MATCH_ALL, or Android may answer with the default browser only. */
private fun browsers(pm: PackageManager): Set<String> = listOf("https://example.com", "http://example.com")
    .flatMap {
        val view = Intent(Intent.ACTION_VIEW, Uri.parse(it)).addCategory(Intent.CATEGORY_BROWSABLE)
        pm.activities(view, PackageManager.MATCH_ALL)
    }
    .map { it.activityInfo.packageName }
    .toSet()

private fun launcherIntent() = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)

private fun launcherApps(pm: PackageManager, keep: (String) -> Boolean): List<AppEntry> {
    val browsers = browsers(pm)
    return pm.activities(launcherIntent())
        .map { it.activityInfo.applicationInfo }
        .distinctBy { it.packageName }
        .filter { keep(it.packageName) }
        .map {
            AppEntry(
                packageName = it.packageName,
                label = it.loadLabel(pm).toString(),
                isBrowser = it.packageName in browsers,
                isYouTube = it.packageName == YOUTUBE_PACKAGE,
            )
        }
        .sortedByLabel()
}

private fun systemOnly(apps: List<ApplicationInfo>): Set<String> =
    apps.filter { it.flags and ApplicationInfo.FLAG_SYSTEM != 0 }.map { it.packageName }.toSet()

// The Int-flag forms are deprecated from API 33 but are the only ones on API 26.
@Suppress("DEPRECATION")
private fun PackageManager.activities(intent: Intent, flags: Int = 0): List<ResolveInfo> =
    queryIntentActivities(intent, flags)

@Suppress("DEPRECATION")
private fun PackageManager.services(intent: Intent): List<ResolveInfo> = queryIntentServices(intent, 0)
