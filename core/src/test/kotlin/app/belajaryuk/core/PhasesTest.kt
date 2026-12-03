package app.belajaryuk.core

import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class PhasesTest {
    private val pomodoro = BreakPlan(25, 5)
    private fun m(n: Long) = Duration.ofMinutes(n)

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
}
