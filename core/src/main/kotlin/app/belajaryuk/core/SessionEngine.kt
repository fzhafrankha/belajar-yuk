package app.belajaryuk.core

import java.time.Duration
import java.time.Instant
import java.time.ZoneId

/** [notBefore] and [handled] are as in [dueWindow]. */
data class ScheduleState(val time: ScheduleTime, val notBefore: Instant, val handled: Window?)

/** [scheduleId] is null for a manual session. */
data class RunningSession(val scheduleId: String?, val window: Window, val timing: SessionTiming)

sealed interface SessionStep {
    data object Idle : SessionStep
    data class Start(val session: RunningSession) : SessionStep
    data class Keep(val session: RunningSession) : SessionStep
    data class End(val session: RunningSession) : SessionStep
}

enum class Outcome { COMPLETED, STOPPED, INTERRUPTED }

/**
 * Decides what happens to the session at [now]. After [SessionStep.End] the caller marks the window
 * handled and calls this again.
 */
fun reconcile(
    running: RunningSession?,
    schedules: List<ScheduleState>,
    now: ClockReading,
    zone: ZoneId,
): SessionStep {
    if (running != null) {
        val left = remaining(running.timing, now)
        return when {
            left.isZero -> SessionStep.End(running)
            // The elapsed clock restarted, so count from this reading.
            running.timing.startedAt.bootCount != now.bootCount ->
                SessionStep.Keep(running.copy(timing = SessionTiming(now, left)))
            else -> SessionStep.Keep(running)
        }
    }
    val (id, window) = schedules
        .mapNotNull { s -> dueWindow(s.time, now.wall, zone, s.notBefore, s.handled)?.let { s.time.id to it } }
        .minWithOrNull(compareBy({ it.second.start }, { it.first }))
        ?: return SessionStep.Idle
    val timing = SessionTiming(now, Duration.between(now.wall, window.end))
    return SessionStep.Start(RunningSession(id, window, timing))
}

fun manualSession(minutes: Int, now: ClockReading): RunningSession {
    require(minutes in CoreConfig.MIN_DURATION_MINUTES..CoreConfig.MAX_DURATION_MINUTES) {
        "Duration out of bounds: $minutes minutes"
    }
    val length = Duration.ofMinutes(minutes.toLong())
    return RunningSession(null, Window(now.wall, now.wall + length), SessionTiming(now, length))
}

/** Rejects a session read from storage that could not have been created here. */
fun isStorable(s: RunningSession): Boolean =
    s.timing.length > Duration.ZERO &&
        s.timing.length <= Duration.ofMinutes(CoreConfig.MAX_DURATION_MINUTES.toLong()) &&
        s.window.end > s.window.start

/** Never returns [Outcome.STOPPED]; the caller sets that one. */
fun endOutcome(lastSeenRemaining: Duration, permissionLost: Boolean): Outcome =
    if (permissionLost || lastSeenRemaining > Duration.ofSeconds(CoreConfig.INTERRUPTED_AFTER_SECONDS.toLong())) {
        Outcome.INTERRUPTED
    } else {
        Outcome.COMPLETED
    }

/** The nearest instant after [now] at which an alarm is needed, or null if none. */
fun nextWake(
    running: RunningSession?,
    schedules: List<ScheduleState>,
    now: ClockReading,
    zone: ZoneId,
): Instant? {
    val sessionEnd = running?.let { now.wall + remaining(it.timing, now) }
    val scheduled = schedules.mapNotNull { s ->
        nextUnhandledStart(s, now.wall, zone)?.let { start ->
            (start - warningLead()).takeIf { it > now.wall } ?: start
        }
    }
    return (scheduled + listOfNotNull(sessionEnd)).filter { it > now.wall }.minOrNull()
}

/** The schedule that will lock within the warning time after [now]; the earliest, then smallest id. */
fun scheduleToWarn(schedules: List<ScheduleState>, now: Instant, zone: ZoneId): ScheduleState? =
    schedules
        .mapNotNull { s -> nextUnhandledStart(s, now, zone)?.let { s to it } }
        .filter { (s, start) -> start >= s.notBefore && start <= now + warningLead() }
        .minWithOrNull(compareBy({ it.second }, { it.first.time.id }))
        ?.first

private fun warningLead(): Duration = Duration.ofMinutes(CoreConfig.WARNING_MINUTES.toLong())

/** The first start after [after] whose window was not handled, or null if disabled or without days. */
private fun nextUnhandledStart(s: ScheduleState, after: Instant, zone: ZoneId): Instant? {
    val duration = Duration.ofMinutes(s.time.durationMinutes.toLong())
    return generateSequence(nextStart(s.time, after, zone)) { nextStart(s.time, it, zone) }
        .firstOrNull { !isHandled(Window(it, it + duration), s.handled) }
}
