package app.belajaryuk.android.system

import android.app.AutomaticZenRule
import android.app.NotificationManager
import android.app.NotificationManager.Policy
import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Build
import android.service.notification.Condition
import android.service.notification.ZenPolicy
import androidx.annotation.RequiresApi
import app.belajaryuk.android.MainActivity
import app.belajaryuk.android.R
import app.belajaryuk.android.data.Store
import app.belajaryuk.android.ui.localized
import org.json.JSONObject

private val KEYS = listOf("filter", "categories", "calls", "messages", "effects", "conversations")

/**
 * The snapshot's values in [KEYS] order, or null if unreadable. A filter outside the four that
 * setInterruptionFilter accepts (0 is "unknown") becomes INTERRUPTION_FILTER_ALL.
 */
internal fun decodeZenSnapshot(saved: String): List<Int>? =
    runCatching { JSONObject(saved).let { o -> KEYS.map { o.get(it) as Int } } }.getOrNull()?.let { v ->
        val valid = NotificationManager.INTERRUPTION_FILTER_ALL..NotificationManager.INTERRUPTION_FILTER_ALARMS
        if (v[0] in valid) v else listOf(NotificationManager.INTERRUPTION_FILTER_ALL) + v.drop(1)
    }

/**
 * Whether ending has anything to do. From Android 15 the app's own rule goes even without a snapshot,
 * which may not have survived when the rule did; below, no snapshot means the global state is the user's.
 */
internal fun zenEndDue(hasSnapshot: Boolean, hasAccess: Boolean, sdk: Int): Boolean =
    hasAccess && (hasSnapshot || sdk >= Build.VERSION_CODES.VANILLA_ICE_CREAM)

/**
 * Do Not Disturb for a session: calls from anyone, repeat callers, alarms and media get through.
 * Android 15+ uses a rule owned by this app; older versions change the global state and restore it.
 * The snapshot is written on every version before anything changes: below Android 15 it is the sign that
 * [end] is due.
 * Nothing throws out of here (a revoked permission, a rejected value), and a failed restore keeps the
 * snapshot for a retry.
 * Results are not read back: on Android 8 the change lands a moment later.
 */
object Zen {
    private val CONDITION: Uri = Uri.parse("condition://app.belajaryuk.android/session")

    fun start(context: Context, store: Store) {
        val manager = context.getSystemService(NotificationManager::class.java)
        try {
            if (!manager.isNotificationPolicyAccessGranted) return
            if (store.zenSnapshot == null) store.zenSnapshot = snapshot(manager)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) startRule(context, manager) else startGlobal(manager)
        } catch (_: RuntimeException) {
        }
    }

    /** Only for when no session runs. */
    fun end(context: Context, store: Store) {
        val saved = store.zenSnapshot
        val manager = context.getSystemService(NotificationManager::class.java)
        try {
            if (!zenEndDue(saved != null, manager.isNotificationPolicyAccessGranted, Build.VERSION.SDK_INT)) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                endRule(manager)
            } else {
                restoreGlobal(manager, checkNotNull(saved))
            }
            store.zenSnapshot = null
        } catch (_: RuntimeException) {
        }
    }

    private fun snapshot(manager: NotificationManager): String {
        val p = manager.notificationPolicy
        val values = listOf(
            manager.currentInterruptionFilter, p.priorityCategories, p.priorityCallSenders,
            p.priorityMessageSenders, p.suppressedVisualEffects, conversationsOf(p),
        )
        return JSONObject().also { o -> KEYS.zip(values).forEach { (k, v) -> o.put(k, v) } }.toString()
    }

    private fun restoreGlobal(manager: NotificationManager, saved: String) {
        val v = decodeZenSnapshot(saved)
        if (v == null) {
            // Unreadable snapshot: turning Do Not Disturb off beats leaving the phone silent with no end.
            manager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
            return
        }
        manager.notificationPolicy = policy(v[1], v[2], v[3], v[4], v[5])
        manager.setInterruptionFilter(v[0])
    }

    private fun startGlobal(manager: NotificationManager) {
        val prior = manager.notificationPolicy
        var categories = Policy.PRIORITY_CATEGORY_CALLS or Policy.PRIORITY_CATEGORY_REPEAT_CALLERS
        // Below API 28 priority mode has no alarm and media categories; it never silences them there.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            categories = categories or Policy.PRIORITY_CATEGORY_ALARMS or Policy.PRIORITY_CATEGORY_MEDIA
        }
        val noConversations = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Policy.CONVERSATION_SENDERS_NONE else 0
        manager.notificationPolicy = policy(
            categories, Policy.PRIORITY_SENDERS_ANY, prior.priorityMessageSenders, prior.suppressedVisualEffects, noConversations,
        )
        manager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
    }

    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    private fun startRule(context: Context, manager: NotificationManager) {
        val id = ownRules(manager).firstOrNull() ?: run {
            // Messages and conversations are set, so nothing is inherited from the user's own settings.
            val zen = ZenPolicy.Builder()
                .allowCalls(ZenPolicy.PEOPLE_TYPE_ANYONE)
                .allowRepeatCallers(true)
                .allowAlarms(true)
                .allowMedia(true)
                .allowMessages(ZenPolicy.PEOPLE_TYPE_NONE)
                .allowConversations(ZenPolicy.CONVERSATION_SENDERS_NONE)
                .allowReminders(false)
                .allowEvents(false)
                .allowSystem(false)
                .build()
            val name = context.localized(Store(context).settings.language).getString(R.string.app_name)
            manager.addAutomaticZenRule(
                AutomaticZenRule.Builder(name, CONDITION)
                    .setConfigurationActivity(ComponentName(context, MainActivity::class.java))
                    .setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
                    .setZenPolicy(zen)
                    .build(),
            )
        }
        manager.setAutomaticZenRuleState(id, Condition(CONDITION, "on", Condition.STATE_TRUE))
    }

    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    private fun endRule(manager: NotificationManager) {
        for (id in ownRules(manager)) {
            manager.setAutomaticZenRuleState(id, Condition(CONDITION, "off", Condition.STATE_FALSE))
            manager.removeAutomaticZenRule(id)
        }
    }

    /** Found by condition, so a rule left on after a force-stop is found without a stored id. */
    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    private fun ownRules(manager: NotificationManager): List<String> =
        manager.automaticZenRules.filterValues { it.conditionId == CONDITION }.keys.sorted()

    private fun conversationsOf(p: Policy): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) p.priorityConversationSenders else 0

    private fun policy(categories: Int, calls: Int, messages: Int, effects: Int, conversations: Int): Policy =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Policy(categories, calls, messages, effects, conversations)
        } else {
            Policy(categories, calls, messages, effects)
        }
}
