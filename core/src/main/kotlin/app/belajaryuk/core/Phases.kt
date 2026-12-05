package app.belajaryuk.core

import java.time.Duration

data class BreakPlan(val studyMinutes: Int, val breakMinutes: Int) {
    init {
        val bounds = CoreConfig.MIN_PHASE_MINUTES..CoreConfig.MAX_PHASE_MINUTES
        require(studyMinutes in bounds) { "studyMinutes must be in $bounds, was $studyMinutes" }
        require(breakMinutes in bounds) { "breakMinutes must be in $bounds, was $breakMinutes" }
    }
}

enum class PhaseKind { STUDY, BREAK }

data class Phase(val kind: PhaseKind, val remaining: Duration)

/** Phase at [elapsed] into a session of length [total], or null once the session is over. */
fun phaseAt(total: Duration, plan: BreakPlan?, elapsed: Duration): Phase? {
    val used = maxOf(elapsed, Duration.ZERO)
    if (used >= total) return null
    val left = total - used
    if (plan == null) return Phase(PhaseKind.STUDY, left)

    val study = Duration.ofMinutes(plan.studyMinutes.toLong())
    val cycle = study + Duration.ofMinutes(plan.breakMinutes.toLong())
    val position = Duration.ofMillis(used.toMillis() % cycle.toMillis())
    return if (position < study) {
        Phase(PhaseKind.STUDY, minOf(study - position, left))
    } else {
        Phase(PhaseKind.BREAK, minOf(cycle - position, left))
    }
}

/** Elapsed counts from the window start, so a late start joins the schedule's rhythm and a reboot keeps it. */
fun sessionPhase(s: RunningSession, plan: BreakPlan?, now: ClockReading): Phase? {
    val length = Duration.between(s.window.start, s.window.end)
    return phaseAt(length, plan, length - remaining(s.timing, now))
}
