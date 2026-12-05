package app.belajaryuk.core

import java.time.Duration
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull

class PhasesTest {
    private val pomodoro = BreakPlan(25, 5)
    private fun m(n: Long) = Duration.ofMinutes(n)
    private fun at(time: String) =
        LocalDateTime.parse("2026-12-07T$time").atZone(ZoneId.of("Asia/Jakarta")).toInstant()
    private val evening = Window(at("19:30"), at("20:30"))
    private fun session(startedAt: ClockReading, length: Duration) =
        RunningSession("a", evening, SessionTiming(startedAt, length))

    @Test fun alternatesInsideTotal() {
        assertEquals(Phase(PhaseKind.STUDY, m(25)), phaseAt(m(60), pomodoro, m(0)))
        assertEquals(Phase(PhaseKind.BREAK, m(5)), phaseAt(m(60), pomodoro, m(25)))
        assertEquals(Phase(PhaseKind.STUDY, m(25)), phaseAt(m(60), pomodoro, m(30)))
        assertEquals(Phase(PhaseKind.BREAK, m(3)), phaseAt(m(60), pomodoro, m(57)))
        assertNull(phaseAt(m(60), pomodoro, m(60)))
    }
    @Test fun truncatedAndNoPlan() {
        assertEquals(Phase(PhaseKind.STUDY, m(10)), phaseAt(m(40), pomodoro, m(30)))
        assertEquals(Phase(PhaseKind.STUDY, m(50)), phaseAt(m(60), null, m(10)))
        assertEquals(Phase(PhaseKind.STUDY, m(25)), phaseAt(m(60), pomodoro, m(-3)))
    }
    @Test fun rejectsZeroLength() {
        assertFailsWith<IllegalArgumentException> { BreakPlan(0, 5) }
        assertFailsWith<IllegalArgumentException> { BreakPlan(25, 0) }
    }
    @Test fun onTimeSessionFollowsThePlan() {
        val running = session(ClockReading(at("19:30"), 0, 1), m(60))
        assertEquals(Phase(PhaseKind.STUDY, m(25)), sessionPhase(running, pomodoro, ClockReading(at("19:30"), 0, 1)))
        assertEquals(
            Phase(PhaseKind.BREAK, m(4)),
            sessionPhase(running, pomodoro, ClockReading(at("19:56"), m(26).toMillis(), 1)),
        )
    }
    @Test fun lateStartJoinsTheScheduleRhythm() {
        val now = ClockReading(at("19:40"), 0, 1)
        assertEquals(Phase(PhaseKind.STUDY, m(15)), sessionPhase(session(now, m(50)), pomodoro, now))
    }
    @Test fun rebootKeepsThePhase() {
        val started = session(ClockReading(at("19:30"), 0, 1), m(60))
        val afterBoot = ClockReading(at("19:50"), 5_000, 2)
        val step = reconcile(started, emptyList(), afterBoot, ZoneId.of("Asia/Jakarta"))
        val running = assertIs<SessionStep.Keep>(step).session
        assertEquals(Phase(PhaseKind.STUDY, m(5)), sessionPhase(running, pomodoro, afterBoot))
        val later = ClockReading(at("19:56"), 5_000 + m(6).toMillis(), 2)
        assertEquals(Phase(PhaseKind.BREAK, m(4)), sessionPhase(running, pomodoro, later))
    }
    @Test fun noPlanIsOneStudyPhaseAndEndIsNull() {
        val running = session(ClockReading(at("19:30"), 0, 1), m(60))
        assertEquals(
            Phase(PhaseKind.STUDY, m(50)),
            sessionPhase(running, null, ClockReading(at("19:40"), m(10).toMillis(), 1)),
        )
        assertNull(sessionPhase(running, null, ClockReading(at("20:31"), m(61).toMillis(), 1)))
    }
    @Test fun phaseLengthBounds() {
        assertFailsWith<IllegalArgumentException> { BreakPlan(121, 5) }
        assertFailsWith<IllegalArgumentException> { BreakPlan(25, 121) }
        BreakPlan(120, 120)
    }
}
