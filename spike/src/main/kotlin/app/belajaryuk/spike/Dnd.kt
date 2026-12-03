package app.belajaryuk.spike

import android.annotation.TargetApi
import android.app.AutomaticZenRule
import android.app.NotificationManager
import android.app.NotificationManager.Policy
import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Build
import android.service.notification.Condition
import android.service.notification.ZenPolicy
import android.util.Log

/**
 * Priority mode: calls from anyone, alarms, media, repeat callers.
 * Android 15+ uses an AutomaticZenRule owned by this app; older versions change the global state
 * and restore the saved one.
 */
object Dnd {
    private val CONDITION_ID: Uri = Uri.parse("condition://app.belajaryuk.spike/session")

    fun start(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        if (!manager.isNotificationPolicyAccessGranted) {
            log("start refused: no Do Not Disturb access")
            return
        }
        val prefs = prefs(context)
        // A second start must not overwrite the state saved by the first one.
        if (!prefs.contains("dndFilter")) {
            val policy = manager.notificationPolicy
            prefs.edit()
                .putInt("dndFilter", manager.currentInterruptionFilter)
                .putInt("dndCategories", policy.priorityCategories)
                .putInt("dndCalls", policy.priorityCallSenders)
                .putInt("dndMessages", policy.priorityMessageSenders)
                .putInt("dndEffects", policy.suppressedVisualEffects)
                .putInt("dndConversations", conversationsOf(policy))
                .apply()
        }
        log("start saved ${describe(manager)}")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) startRule(context, manager) else startGlobal(manager)
        log("start method=${method()} api=${Build.VERSION.SDK_INT} now ${describe(manager)}")
    }

    fun end(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        val prefs = prefs(context)
        if (!prefs.contains("dndFilter")) {
            log("end: nothing saved")
            return
        }
        if (!manager.isNotificationPolicyAccessGranted) {
            log("end refused: no Do Not Disturb access")
            return
        }
        val filter = prefs.getInt("dndFilter", 0)
        val saved = policy(
            prefs.getInt("dndCategories", 0),
            prefs.getInt("dndCalls", 0),
            prefs.getInt("dndMessages", 0),
            prefs.getInt("dndEffects", 0),
            prefs.getInt("dndConversations", 0),
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            prefs.getString("dndRule", null)?.let { id ->
                manager.setAutomaticZenRuleState(id, Condition(CONDITION_ID, "off", Condition.STATE_FALSE))
                manager.removeAutomaticZenRule(id)
            }
        } else {
            manager.notificationPolicy = saved
            manager.setInterruptionFilter(filter)
        }
        // On some versions the change is applied asynchronously: confirm with a later "status".
        // Not Policy.equals: it also compares a system-owned state field that a new Policy cannot carry.
        val match = manager.currentInterruptionFilter == filter && fields(manager.notificationPolicy) == fields(saved)
        log("restored method=${method()} saved filter=$filter $saved now ${describe(manager)} match=$match")
        prefs.edit()
            .remove("dndFilter").remove("dndCategories").remove("dndCalls").remove("dndMessages")
            .remove("dndEffects").remove("dndConversations").remove("dndRule")
            .apply()
    }

    fun describe(manager: NotificationManager): String =
        if (manager.isNotificationPolicyAccessGranted) {
            "filter=${manager.currentInterruptionFilter} ${manager.notificationPolicy}"
        } else {
            "filter=${manager.currentInterruptionFilter}"
        }

    private fun startGlobal(manager: NotificationManager) {
        val prior = manager.notificationPolicy
        var categories = Policy.PRIORITY_CATEGORY_CALLS or Policy.PRIORITY_CATEGORY_REPEAT_CALLERS
        // Below API 28 alarms and media are never silenced by priority mode.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            categories = categories or Policy.PRIORITY_CATEGORY_ALARMS or Policy.PRIORITY_CATEGORY_MEDIA
        }
        val noConversations =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Policy.CONVERSATION_SENDERS_NONE else 0
        manager.notificationPolicy = policy(
            categories,
            Policy.PRIORITY_SENDERS_ANY,
            prior.priorityMessageSenders,
            prior.suppressedVisualEffects,
            noConversations,
        )
        manager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
    }

    @TargetApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    private fun startRule(context: Context, manager: NotificationManager) {
        val prefs = prefs(context)
        var id = prefs.getString("dndRule", null)
        if (id == null || manager.getAutomaticZenRule(id) == null) {
            // Messages and conversations are set explicitly, so nothing is inherited from manual DND.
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
            val rule = AutomaticZenRule.Builder("Belajar Spike", CONDITION_ID)
                .setConfigurationActivity(ComponentName(context, SpikeActivity::class.java))
                .setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
                .setZenPolicy(zen)
                .build()
            id = manager.addAutomaticZenRule(rule)
            prefs.edit().putString("dndRule", id).apply()
        }
        manager.setAutomaticZenRuleState(id, Condition(CONDITION_ID, "on", Condition.STATE_TRUE))
        log("rule id=$id ${manager.getAutomaticZenRule(id)}")
    }

    private fun fields(policy: Policy) = listOf(
        policy.priorityCategories, policy.priorityCallSenders, policy.priorityMessageSenders,
        policy.suppressedVisualEffects, conversationsOf(policy),
    )

    private fun conversationsOf(policy: Policy): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) policy.priorityConversationSenders else 0

    private fun policy(categories: Int, calls: Int, messages: Int, effects: Int, conversations: Int): Policy =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Policy(categories, calls, messages, effects, conversations)
        } else {
            Policy(categories, calls, messages, effects)
        }

    private fun method() =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) "zenRule" else "global"

    private fun log(message: String) {
        Log.i(SpikeConfig.TAG, "SPIKE dnd $message")
    }
}
