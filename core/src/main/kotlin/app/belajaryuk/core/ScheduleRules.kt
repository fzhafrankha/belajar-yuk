package app.belajaryuk.core

import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

private const val MINUTES_PER_DAY = 24 * 60
private const val MINUTES_PER_WEEK = 7 * MINUTES_PER_DAY

data class ScheduleTime(
    val id: String,
    val days: Set<DayOfWeek>,
    val start: LocalTime,
    val durationMinutes: Int,
    val enabled: Boolean = true,
)

data class Window(val start: Instant, val end: Instant)

fun isValid(s: ScheduleTime): Boolean =
    s.days.isNotEmpty() &&
        s.durationMinutes in CoreConfig.MIN_DURATION_MINUTES..CoreConfig.MAX_DURATION_MINUTES

/** Returns the first enabled schedule with another id whose weekly interval overlaps the candidate. */
fun findConflict(candidate: ScheduleTime, others: List<ScheduleTime>): ScheduleTime? =
    others.firstOrNull { it.enabled && it.id != candidate.id && overlaps(candidate, it) }

/** Returns the first occurrence strictly after [after], or null if disabled or without days. */
fun nextStart(s: ScheduleTime, after: Instant, zone: ZoneId): Instant? {
    if (!s.enabled) return null
    val date = after.atZone(zone).toLocalDate()
    // From -1: a DST gap at midnight can push yesterday's start into today.
    return (-1L..7L)
        .map { date.plusDays(it) }
        .filter { it.dayOfWeek in s.days }
        .map { ZonedDateTime.of(it, s.start, zone).toInstant() }
        .firstOrNull { it > after }
}

/**
 * Returns the window that should be locking at [now]. [notBefore] is when the schedule was saved or
 * enabled; [handled] is the window of a session already finished or stopped, and any window
 * overlapping it counts as handled too.
 */
fun dueWindow(
    s: ScheduleTime,
    now: Instant,
    zone: ZoneId,
    notBefore: Instant,
    handled: Window?,
): Window? = lockableWindow(s, now, zone, notBefore, handled)?.takeIf { it.start <= now }

/**
 * True from [CoreConfig.WARNING_MINUTES] before a start until that window ends, only for a window
 * that will lock or is locking. Parameters as in [dueWindow].
 */
fun isFrozen(
    s: ScheduleTime,
    now: Instant,
    zone: ZoneId,
    notBefore: Instant,
    handled: Window?,
): Boolean {
    val window = lockableWindow(s, now, zone, notBefore, handled) ?: return false
    return window.start <= now + Duration.ofMinutes(CoreConfig.WARNING_MINUTES.toLong())
}

/** The unended window, unless it started before [notBefore] or was already handled. */
private fun lockableWindow(
    s: ScheduleTime,
    now: Instant,
    zone: ZoneId,
    notBefore: Instant,
    handled: Window?,
): Window? = unendedWindow(s, now, zone)?.takeIf { w ->
    w.start >= notBefore && !isHandled(w, handled)
}

// shortcut: pindah zona lebih jauh dari durasi sesi bisa memicu ulang
/** True if [w] overlaps [handled]. */
internal fun isHandled(w: Window, handled: Window?): Boolean =
    handled != null && w.start < handled.end && handled.start < w.end

/** The earliest window, running or upcoming, whose end is after [now]. Duration is real time. */
private fun unendedWindow(s: ScheduleTime, now: Instant, zone: ZoneId): Window? {
    val duration = Duration.ofMinutes(s.durationMinutes.toLong())
    val start = nextStart(s, now - duration, zone) ?: return null
    return Window(start, start + duration)
}

/** Half-open intervals on a circular week, measured in minutes. */
private fun overlaps(a: ScheduleTime, b: ScheduleTime): Boolean =
    a.days.any { dayA ->
        b.days.any { dayB ->
            val bAfterA = Math.floorMod(minuteOfWeek(dayB, b.start) - minuteOfWeek(dayA, a.start), MINUTES_PER_WEEK)
            bAfterA < a.durationMinutes || MINUTES_PER_WEEK - bAfterA < b.durationMinutes
        }
    }

private fun minuteOfWeek(day: DayOfWeek, time: LocalTime): Int =
    (day.value - 1) * MINUTES_PER_DAY + time.hour * 60 + time.minute
