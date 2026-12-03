package app.belajaryuk.core

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ScheduleRulesTest {
    private val jkt = ZoneId.of("Asia/Jakarta")
    private fun at(s: String, z: ZoneId = jkt): Instant = LocalDateTime.parse(s).atZone(z).toInstant()
    private fun sched(day: DayOfWeek, time: String, min: Int, id: String = "a", on: Boolean = true) =
        ScheduleTime(id, setOf(day), LocalTime.parse(time), min, on)
    private val mon = sched(DayOfWeek.MONDAY, "19:30", 60)   // 2026-12-07 Senin
    private val epoch = Instant.EPOCH

    @Test fun invalidWithoutDaysOrDuration() {
        assertFalse(isValid(mon.copy(days = emptySet())))
        assertFalse(isValid(mon.copy(durationMinutes = 0)))
        assertFalse(isValid(mon.copy(durationMinutes = 721)))
        assertTrue(isValid(mon))
    }
    @Test fun overlapAndAdjacent() {
        assertNotNull(findConflict(sched(DayOfWeek.MONDAY, "20:00", 30, "b"), listOf(mon)))
        assertNull(findConflict(sched(DayOfWeek.MONDAY, "20:30", 30, "b"), listOf(mon)))
        assertNull(findConflict(sched(DayOfWeek.TUESDAY, "19:30", 60, "b"), listOf(mon)))
        assertNull(findConflict(mon, listOf(mon)))
        assertNull(findConflict(sched(DayOfWeek.MONDAY, "20:00", 30, "b"), listOf(mon.copy(enabled = false))))
    }
    @Test fun overlapAcrossWeekWrap() {
        val sun = sched(DayOfWeek.SUNDAY, "23:30", 60)
        val monMidnight = sched(DayOfWeek.MONDAY, "00:00", 30, "b")
        assertNotNull(findConflict(monMidnight, listOf(sun)))
        assertNotNull(findConflict(sun, listOf(monMidnight)))
    }
    @Test fun nextStartIsStrictlyAfter() {
        assertEquals(at("2026-12-07T19:30"), nextStart(mon, at("2026-12-03T10:00"), jkt))
        assertEquals(at("2026-12-14T19:30"), nextStart(mon, at("2026-12-07T19:30"), jkt))
        assertNull(nextStart(mon.copy(enabled = false), at("2026-12-03T10:00"), jkt))
    }
    @Test fun nextStartInDstGapMovesForward() {
        val berlin = ZoneId.of("Europe/Berlin")
        val s = sched(DayOfWeek.SUNDAY, "02:30", 30)
        assertEquals(Instant.parse("2027-03-28T01:30:00Z"), nextStart(s, at("2027-03-27T12:00", berlin), berlin))
    }
    @Test fun lateStartKeepsOriginalEnd() {
        val w = dueWindow(mon, at("2026-12-07T20:00"), jkt, epoch, null)
        assertEquals(Window(at("2026-12-07T19:30"), at("2026-12-07T20:30")), w)
        assertNull(dueWindow(mon, at("2026-12-07T20:30"), jkt, epoch, null))
        assertNull(dueWindow(mon, at("2026-12-07T19:29"), jkt, epoch, null))
    }
    @Test fun dueWindowSurvivesMidnight() {
        val sun = sched(DayOfWeek.SUNDAY, "23:30", 60)
        assertEquals(at("2026-12-06T23:30"), dueWindow(sun, at("2026-12-07T00:10"), jkt, epoch, null)?.start)
    }
    @Test fun handledOrNewlyEnabledDoesNotLock() {
        val now = at("2026-12-07T20:00")
        assertNull(dueWindow(mon, now, jkt, epoch, at("2026-12-07T19:30")))
        assertNull(dueWindow(mon, now, jkt, at("2026-12-07T19:45"), null))
    }
    @Test fun frozenFromWarningUntilEnd() {
        assertFalse(isFrozen(mon, at("2026-12-07T19:24"), jkt))
        assertTrue(isFrozen(mon, at("2026-12-07T19:25"), jkt))
        assertTrue(isFrozen(mon, at("2026-12-07T20:29"), jkt))
        assertFalse(isFrozen(mon, at("2026-12-07T20:30"), jkt))
    }
}
