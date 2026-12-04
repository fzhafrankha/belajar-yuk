package app.belajaryuk.android.session

import app.belajaryuk.android.data.Schedule
import app.belajaryuk.core.findConflict
import app.belajaryuk.core.intentionMatches
import app.belajaryuk.core.isFrozen
import app.belajaryuk.core.isValid
import java.time.Instant
import java.time.ZoneId

/** What saving, switching or deleting a schedule does. Only [Applied] changes anything. */
sealed interface ScheduleChange {
    /** [switchedOff]: saved, but switched off because required permissions are missing. */
    data class Applied(val schedules: List<Schedule>, val switchedOff: Boolean = false) : ScheduleChange
    data object Frozen : ScheduleChange
    data object Invalid : ScheduleChange
    data object NoIntention : ScheduleChange
    data class Conflict(val other: Schedule) : ScheduleChange
    data object NoPermissions : ScheduleChange
}

/**
 * The first schedule that may not be changed at [now]: running ([runningId]), or from its warning to
 * the end of a window that will lock.
 */
internal fun frozenSchedule(stored: List<Schedule>, runningId: String?, now: Instant, zone: ZoneId): Schedule? =
    stored.firstOrNull { s ->
        s.state.time.id == runningId || isFrozen(s.state.time, now, zone, s.state.notBefore, s.state.handled)
    }

/** Judged on the stored copy, never on edited values: the caller passes what is on disk right now. */
private fun frozen(old: Schedule?, runningId: String?, now: Instant, zone: ZoneId): Boolean =
    old != null && frozenSchedule(listOf(old), runningId, now, zone) != null

/**
 * Saves [draft] (a new id adds it). Of the draft's state only the time is used: the schedule counts
 * from [now], nothing is handled, and an existing one stays on or off as it was.
 */
internal fun saved(
    stored: List<Schedule>,
    draft: Schedule,
    runningId: String?,
    now: Instant,
    zone: ZoneId,
    permissionsOk: Boolean,
): ScheduleChange {
    val id = draft.state.time.id
    val old = stored.firstOrNull { it.state.time.id == id }
    // First, so that no other refusal or fallback can ever change a frozen schedule.
    if (frozen(old, runningId, now, zone)) return ScheduleChange.Frozen
    refusal(stored, draft)?.let { return it }
    val wanted = old?.state?.time?.enabled ?: true
    val time = draft.state.time.copy(enabled = wanted && permissionsOk)
    val next = draft.copy(state = draft.state.copy(time = time, notBefore = now, handled = null))
    val list = if (old == null) stored + next else stored.map { if (it.state.time.id == id) next else it }
    return ScheduleChange.Applied(list, switchedOff = wanted && !permissionsOk)
}

/** Switching on runs the same checks as saving and needs the permissions; off only needs "not frozen". */
internal fun toggled(
    stored: List<Schedule>,
    id: String,
    on: Boolean,
    runningId: String?,
    now: Instant,
    zone: ZoneId,
    permissionsOk: Boolean,
): ScheduleChange {
    val old = stored.firstOrNull { it.state.time.id == id } ?: return ScheduleChange.Applied(stored)
    if (frozen(old, runningId, now, zone)) return ScheduleChange.Frozen
    if (on) {
        refusal(stored, old)?.let { return it }
        if (!permissionsOk) return ScheduleChange.NoPermissions
    }
    val time = old.state.time.copy(enabled = on)
    val state = old.state.copy(time = time, notBefore = if (on) now else old.state.notBefore)
    return ScheduleChange.Applied(stored.map { if (it.state.time.id == id) old.copy(state = state) else it })
}

internal fun deleted(stored: List<Schedule>, id: String, runningId: String?, now: Instant, zone: ZoneId): ScheduleChange =
    if (frozen(stored.firstOrNull { it.state.time.id == id }, runningId, now, zone)) {
        ScheduleChange.Frozen
    } else {
        ScheduleChange.Applied(stored.filterNot { it.state.time.id == id })
    }

private fun refusal(stored: List<Schedule>, s: Schedule): ScheduleChange? {
    if (!isValid(s.state.time)) return ScheduleChange.Invalid
    if (!intentionMatches(s.intention, s.intention)) return ScheduleChange.NoIntention
    val other = findConflict(s.state.time, stored.map { it.state.time }) ?: return null
    return ScheduleChange.Conflict(stored.first { it.state.time.id == other.id })
}
