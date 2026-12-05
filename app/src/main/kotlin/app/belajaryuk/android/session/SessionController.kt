package app.belajaryuk.android.session

import android.content.Context
import app.belajaryuk.android.data.ActiveSession
import app.belajaryuk.android.data.HistoryEntry
import app.belajaryuk.android.data.Schedule
import app.belajaryuk.android.data.Store
import app.belajaryuk.android.lock.LockActivity
import app.belajaryuk.android.lock.LockService
import app.belajaryuk.android.system.Zen
import app.belajaryuk.android.system.permissionStatus
import app.belajaryuk.android.system.readClock
import app.belajaryuk.core.BreakPlan
import app.belajaryuk.core.ClockReading
import app.belajaryuk.core.CoreConfig
import app.belajaryuk.core.Outcome
import app.belajaryuk.core.SessionStep
import app.belajaryuk.core.WebAllow
import app.belajaryuk.core.endOutcome
import app.belajaryuk.core.intentionMatches
import app.belajaryuk.core.manualSession
import app.belajaryuk.core.nextStart
import app.belajaryuk.core.nextWake
import app.belajaryuk.core.reconcile
import app.belajaryuk.core.scheduleToWarn
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

/** A finished session: its history entry and the schedules with its window marked handled. */
internal data class Ended(val entry: HistoryEntry, val schedules: List<Schedule>)

/** [session] is what runs after this sync; [started] is true when it was not running before. */
internal data class SyncPlan(
    val ended: Ended?,
    val session: ActiveSession?,
    val started: Boolean,
    val wake: Instant?,
    val warn: Warning?,
)

/** The coming start of [schedule] to warn about; [key] names that one occurrence. */
internal data class Warning(val schedule: Schedule, val start: Instant) {
    val key: String get() = "${schedule.state.time.id}@${start.toEpochMilli()}"
}

/** An occurrence is posted once: posting again after a dismissal would alert again. */
internal fun shouldPost(warn: Warning?, lastKey: String?): Boolean = warn != null && warn.key != lastKey

/** Whole minutes left until [start], rounded up, so a late alarm or a late save is not misstated. */
internal fun minutesUntil(now: Instant, start: Instant): Int =
    ((Duration.between(now, start).toMillis() + 59_999) / 60_000).toInt()

/**
 * The decisions of one [SessionController.sync], without Android. [serviceAlive] means the lock
 * service ran in this process up to now: its heartbeat stops while the phone sleeps, so an old
 * lastSeenRemaining is then no sign that the app died.
 */
internal fun planSync(
    stored: ActiveSession?,
    schedules: List<Schedule>,
    now: ClockReading,
    zone: ZoneId,
    serviceAlive: Boolean,
): SyncPlan {
    var list = schedules
    var ended: Ended? = null
    var step = reconcile(stored?.running, list.map { it.state }, now, zone)
    if (step is SessionStep.End) {
        val s = checkNotNull(stored)
        ended = ending(s, endOutcome(if (serviceAlive) Duration.ZERO else s.lastSeenRemaining, s.permissionLost), list, now.wall)
        list = ended.schedules
        step = reconcile(null, list.map { it.state }, now, zone)
    }
    val session = when (step) {
        is SessionStep.Start -> list.first { it.state.time.id == step.session.scheduleId }.let {
            ActiveSession(
                step.session, it.subject, it.intention, it.allowedApps, step.session.timing.length,
                web = it.web, breakPlan = it.breakPlan,
            )
        }
        // Keep may carry a timing re-anchored after a reboot.
        is SessionStep.Keep -> checkNotNull(stored).copy(running = step.session)
        else -> null
    }
    val states = list.map { it.state }
    val warn = scheduleToWarn(states, now.wall, zone)?.let { w ->
        Warning(list.first { it.state.time.id == w.time.id }, checkNotNull(nextStart(w.time, now.wall, zone)))
    }
    // After End, so the finished window is already handled (nextWake assumes that).
    return SyncPlan(ended, session, step is SessionStep.Start, nextWake(session?.running, states, now, zone), warn)
}

/**
 * History starts when the session started counting; after a reboot that is the reboot. It ends now,
 * or at the window end when the end is seen late. Both stay inside the window, and the end is never
 * before the start: a clock that read 1970 after a reboot must not reach the history.
 */
internal fun ending(s: ActiveSession, outcome: Outcome, schedules: List<Schedule>, now: Instant): Ended {
    val r = s.running
    val start = r.timing.startedAt.wall.coerceIn(r.window.start, r.window.end)
    val end = minOf(now, r.window.end).coerceAtLeast(start)
    val entry = HistoryEntry(s.subject, start, end, outcome)
    val marked = if (r.scheduleId == null) {
        schedules
    } else {
        schedules.map { if (it.state.time.id == r.scheduleId) it.copy(state = it.state.copy(handled = r.window)) else it }
    }
    return Ended(entry, marked)
}

/** Only a completed session gets a done screen. */
internal fun doneEntry(e: HistoryEntry): HistoryEntry? = e.takeIf { it.outcome == Outcome.COMPLETED }

/** A lost permission stays on record however the session ends. */
internal fun stopOutcome(s: ActiveSession): Outcome = if (s.permissionLost) Outcome.INTERRUPTED else Outcome.STOPPED

internal fun isStartable(intention: String, minutes: Int): Boolean =
    intentionMatches(intention, intention) &&
        minutes in CoreConfig.MIN_DURATION_MINUTES..CoreConfig.MAX_DURATION_MINUTES

/**
 * The one door to the session. Every method runs on the main thread, like every caller (activities,
 * receivers, the service), so two syncs never interleave.
 */
class SessionController(private val context: Context) {
    private val store = Store(context)
    private val alarms = Alarms(context)

    /** Idempotent: call it whenever anything may have changed. */
    fun sync() {
        val plan = planSync(store.session, store.schedules, readClock(context), ZoneId.systemDefault(), LockService.alive)
        val next = plan.session
        plan.ended?.let {
            // A session that follows straight on keeps the snapshot: on Android 8 a restore lands late,
            // so a new snapshot taken now would save this app's own Do Not Disturb as the user's.
            if (next == null) Zen.end(context, store)
            record(it)
        }
        if (next != null) {
            run(next, fresh = plan.started)
        } else {
            // Also ends a Do Not Disturb left on by a session that broken data or a crash lost.
            Zen.end(context, store)
            LockService.stop()
            LockActivity.close(context)
            alarms.cancelGuard()
        }
        alarms.scheduleWake(plan.wake)
        // A schedule that just started is not warned about any more, so this also cancels its warning.
        val warn = plan.warn
        if (warn == null) {
            Notifications.cancelWarning(context)
        } else if (shouldPost(warn, store.warned)) {
            Notifications.showWarning(context, warn.schedule.subject, minutesUntil(Instant.now(), warn.start))
            store.warned = warn.key
        }
    }

    /**
     * The ids of every schedule that may not be changed right now: warned about, due or running. Screens
     * only draw from this. While there is one, [startNow] refuses: schedules are not looked at during a
     * session, so a manual one would replace the lock.
     */
    fun frozenSchedules(): List<String> {
        val running = runningId()
        val now = Instant.now()
        val zone = ZoneId.systemDefault()
        return store.schedules.filter { frozenSchedule(listOf(it), running, now, zone) != null }.map { it.state.time.id }
    }

    /** True from a warning to the end of a session: what the lock lets through must not change then. */
    fun lockSettled(): Boolean = store.session != null || frozenSchedules().isNotEmpty()

    // Each change reads the stored list and the clock now, not when the screen was drawn.
    fun saveSchedule(draft: Schedule): ScheduleChange =
        applied(saved(store.schedules, draft, runningId(), Instant.now(), ZoneId.systemDefault(), permitted()))

    fun setScheduleEnabled(id: String, on: Boolean): ScheduleChange =
        applied(toggled(store.schedules, id, on, runningId(), Instant.now(), ZoneId.systemDefault(), permitted()))

    fun deleteSchedule(id: String): ScheduleChange =
        applied(deleted(store.schedules, id, runningId(), Instant.now(), ZoneId.systemDefault()))

    private fun runningId() = store.session?.running?.scheduleId

    private fun permitted() = permissionStatus(context).requiredGranted

    private fun applied(change: ScheduleChange): ScheduleChange {
        if (change is ScheduleChange.Applied) {
            store.schedules = change.schedules
            sync()
        }
        return change
    }

    /**
     * False without the required permissions, during a session, while [frozenSchedules] is not empty, or
     * for an empty intention or bad length.
     */
    fun startNow(
        subject: String,
        intention: String,
        minutes: Int,
        allowedApps: Set<String>,
        web: WebAllow,
        breakPlan: BreakPlan?,
    ): Boolean {
        if (!permitted() || store.session != null || frozenSchedules().isNotEmpty() || !isStartable(intention, minutes)) {
            return false
        }
        val running = manualSession(minutes, readClock(context))
        val session = ActiveSession(
            running, subject.trim(), intention.trim(), allowedApps, running.timing.length,
            web = web, breakPlan = breakPlan,
        )
        run(session, fresh = true)
        sync()
        return true
    }

    fun stopEarly() {
        val s = store.session ?: return
        // No Zen.end here: sync() ends it when nothing follows and keeps the snapshot when a due
        // schedule starts next, and the snapshot outlives a crash before record().
        record(ending(s, stopOutcome(s), store.schedules, readClock(context).wall))
        sync()
    }

    /** History and handled are written before the session is cleared, so a crash between never loses them. */
    private fun record(e: Ended) {
        store.addHistory(e.entry)
        if (e.schedules != store.schedules) store.schedules = e.schedules
        // Also clears an unseen one: the latest session to end decides.
        store.pendingDone = doneEntry(e.entry)
        store.session = null
    }

    private fun run(session: ActiveSession, fresh: Boolean) {
        store.session = session
        // Armed first, so a recovery alarm exists even if something below fails.
        alarms.scheduleGuard()
        Zen.start(context, store)
        LockService.start(context, fresh)
    }
}
