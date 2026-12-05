package app.belajaryuk.android.lock

import app.belajaryuk.core.CoreConfig
import app.belajaryuk.core.PhaseKind
import app.belajaryuk.core.Window

/**
 * The app in front, from MOVE_TO_FOREGROUND events (package, timeStamp), oldest first. Time stamps
 * are only compared with each other, never taken as the wall clock, and an event is used once, so
 * the overlapping query window cannot bring back an app the lock has already replaced.
 */
internal class ForegroundTracker {
    /** Null until an event is seen: unknown, not "allowed". */
    var front: String? = null
        private set
    private var lastAt: Long? = null

    /** Where the next query starts: further back the first time, to learn who is already in front. */
    fun since(now: Long): Long =
        now - if (lastAt == null) CoreConfig.FIRST_USAGE_WINDOW_MS else CoreConfig.USAGE_WINDOW_MS

    fun read(events: List<Pair<String, Long>>, now: Long) {
        // A marker beyond the query's end means the clock moved back; without this no event would be new again.
        var last = lastAt?.takeIf { it <= now + CoreConfig.USAGE_SKEW_MS } ?: Long.MIN_VALUE
        for ((pkg, at) in events) {
            if (at > last) {
                front = pkg
                last = at
            }
        }
        lastAt = last
    }

    /** The lock screen is showing, which its own event may report late. */
    fun inFront(pkg: String) {
        front = pkg
    }

    fun forget() {
        front = null
        lastAt = null
    }
}

/**
 * A permission counts as lost only after [needed] off readings in a row, and comes back with one on
 * reading. Locking needs usage access (to see the app) and the overlay (to cover it and open the lock).
 * Do Not Disturb and exact alarms are not needed to lock, but losing them is recorded.
 */
internal class PermissionWatch(private val needed: Int) {
    private var usageOff = 0
    private var overlayOff = 0
    private var dndOff = 0
    private var exactAlarmOff = 0

    fun read(usage: Boolean, overlay: Boolean, dnd: Boolean, exactAlarm: Boolean) {
        usageOff = if (usage) 0 else usageOff + 1
        overlayOff = if (overlay) 0 else overlayOff + 1
        dndOff = if (dnd) 0 else dndOff + 1
        exactAlarmOff = if (exactAlarm) 0 else exactAlarmOff + 1
    }

    val canLock: Boolean get() = usageOff < needed && overlayOff < needed
    val anyLost: Boolean get() = !canLock || dndOff >= needed || exactAlarmOff >= needed
}

/**
 * Gives up the overlay when the lock screen never comes in front: some phones refuse the start in
 * silence, and the overlay alone would leave a dark screen with no emergency call until the end.
 * Polls count only while the user can see and use the screen.
 */
internal class CoverWatchdog(private val limit: Int) {
    private var count = 0
    private var session: Any? = null

    /** Stays true, with no overlay, until the lock screen is really in front. */
    var tripped = false
        private set

    /** A trip belongs to one session: the next one gets its own chance to open the lock. */
    fun session(key: Any) {
        if (key == session) return
        session = key
        count = 0
        tripped = false
    }

    /** A poll that wants the lock in front; true while the overlay may cover. */
    fun blocked(countable: Boolean): Boolean {
        if (tripped) return false
        if (countable && ++count >= limit) tripped = true
        return !tripped
    }

    fun allowed() {
        count = 0
    }

    fun lockInFront() {
        count = 0
        tripped = false
    }
}

/**
 * True only for a change from one phase to the other between two readings of the same session, so the
 * start, the end, the next session and the first reading of a new process stay silent.
 */
internal class PhaseWatch {
    private var last: Pair<Window, PhaseKind?>? = null

    fun changed(window: Window, kind: PhaseKind?): Boolean {
        val before = last?.takeIf { it.first == window }?.second
        last = window to kind
        return before != null && kind != null && before != kind
    }
}
