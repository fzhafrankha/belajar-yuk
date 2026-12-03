package app.belajaryuk.core

val WHATSAPP_PACKAGES: Set<String> = setOf("com.whatsapp", "com.whatsapp.w4b")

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
