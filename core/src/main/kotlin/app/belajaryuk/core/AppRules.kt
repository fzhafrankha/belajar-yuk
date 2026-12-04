package app.belajaryuk.core

val WHATSAPP_PACKAGES: Set<String> = setOf("com.whatsapp", "com.whatsapp.w4b")

/** The Google app opens web pages itself, though it does not answer as a browser. */
const val GOOGLE_APP_PACKAGE = "com.google.android.googlequicksearchbox"

/**
 * The only apps that may take WhatsApp's place: anything that merely takes text also lets in video
 * editors and social feeds. Each id was checked on its Google Play page; the ".web" build is the one
 * from telegram.org, checked in Telegram's own source.
 */
val KNOWN_MESSENGER_PACKAGES: Set<String> = setOf(
    "org.telegram.messenger",
    "org.telegram.messenger.web",
    "org.thoughtcrime.securesms",
    "jp.naver.line.android",
    "com.facebook.orca",
    "com.viber.voip",
    "com.tencent.mm",
    "com.kakao.talk",
    "com.zing.zalo",
    "com.imo.android.imoim",
)

/**
 * Xiaomi's Security app holds App info with Force stop, Uninstall and Clear data, so it is blocked like
 * Settings. No standard intent names it.
 * shortcut: only Xiaomi's manager was observed, add another vendor's only once it is seen on a device.
 */
val SECURITY_MANAGER_PACKAGES: Set<String> = setOf("com.miui.securitycenter")

/** A null [messenger] keeps WhatsApp; [system] is filled in by the Android layer. */
fun alwaysAllowed(
    dialer: String?,
    sms: String?,
    contacts: String?,
    messenger: String?,
    system: Set<String>,
): Set<String> =
    listOfNotNull(dialer, sms, contacts).toSet() +
        (messenger?.let(::setOf) ?: WHATSAPP_PACKAGES) +
        system

data class AllowContext(
    val ownPackage: String,
    val alwaysAllowed: Set<String>,
    val sessionAllowed: Set<String>,
    val hardBlocked: Set<String>,
)

enum class AppDecision { ALLOW, BLOCK }

// Branch order matters: hardBlocked overrides the session list, never the always-allowed set.
fun decideApp(pkg: String, ctx: AllowContext): AppDecision = when (pkg) {
    ctx.ownPackage, in ctx.alwaysAllowed -> AppDecision.ALLOW
    in ctx.hardBlocked -> AppDecision.BLOCK
    in ctx.sessionAllowed -> AppDecision.ALLOW
    else -> AppDecision.BLOCK
}

/** Keeps Settings and installers out of the always-allowed set when they arrive as [system] or [messenger]. */
fun allowContext(
    ownPackage: String,
    dialer: String?,
    sms: String?,
    contacts: String?,
    messenger: String?,
    system: Set<String>,
    hardBlocked: Set<String>,
    sessionAllowed: Set<String>,
): AllowContext = AllowContext(
    ownPackage = ownPackage,
    alwaysAllowed = alwaysAllowed(
        dialer, sms, contacts,
        messenger = messenger?.takeUnless { it in hardBlocked },
        system = system - hardBlocked,
    ),
    sessionAllowed = sessionAllowed,
    hardBlocked = hardBlocked,
)

/** A null [front] means the foreground app is unknown, so nothing is blocked. */
fun shouldBlock(front: String?, ctx: AllowContext): Boolean =
    front != null && decideApp(front, ctx) == AppDecision.BLOCK
