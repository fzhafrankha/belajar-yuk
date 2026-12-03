package app.belajaryuk.core

import java.time.Duration

data class BreakPlan(val studyMinutes: Int, val breakMinutes: Int) {
    init {
        require(studyMinutes >= 1) { "studyMinutes must be >= 1, was $studyMinutes" }
        require(breakMinutes >= 1) { "breakMinutes must be >= 1, was $breakMinutes" }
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
