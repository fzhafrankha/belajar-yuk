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
        assertNull(dueWindow(mon, now, jkt, epoch, Window(at("2026-12-07T19:30"), at("2026-12-07T20:30"))))
        assertNull(dueWindow(mon, now, jkt, at("2026-12-07T19:45"), null))
    }
    @Test fun frozenFromWarningUntilEnd() {
        assertFalse(isFrozen(mon, at("2026-12-07T19:24"), jkt, epoch, null))
        assertTrue(isFrozen(mon, at("2026-12-07T19:25"), jkt, epoch, null))
        assertTrue(isFrozen(mon, at("2026-12-07T20:29"), jkt, epoch, null))
        assertFalse(isFrozen(mon, at("2026-12-07T20:30"), jkt, epoch, null))
    }

    // Nuuk springs forward from Saturday 23:00 to Sunday 00:00, so Saturday 23:30 runs on Sunday.
    // Lazy: tzdata before 2020 (Android 8.0) lacks this ID; only the two tests that use it should fail there.
    private val nuuk by lazy { ZoneId.of("America/Nuuk") }
    private val nuukSat = sched(DayOfWeek.SATURDAY, "23:30", 30)

    @Test fun nextStartLooksAtPreviousDayWhenGapCrossesMidnight() {
        assertEquals(Instant.parse("2027-03-28T01:30:00Z"),
                     nextStart(nuukSat, Instant.parse("2027-03-28T01:10:00Z"), nuuk))
    }
    @Test fun dueWindowLooksAtPreviousDayWhenGapCrossesMidnight() {
        val w = dueWindow(nuukSat, Instant.parse("2027-03-28T01:40:00Z"), nuuk, epoch, null)
        assertEquals(Instant.parse("2027-03-28T01:30:00Z"), w?.start)
    }
    @Test fun nextStartPicksEarliestOfSeveralDays() {
        val s = mon.copy(days = setOf(DayOfWeek.FRIDAY, DayOfWeek.TUESDAY))
        assertEquals(at("2026-12-04T19:30"), nextStart(s, at("2026-12-03T10:00"), jkt))
    }
    @Test fun conflictOnSecondDayOfSet() {
        val two = mon.copy(id = "b", days = setOf(DayOfWeek.TUESDAY, DayOfWeek.FRIDAY))
        val fri = sched(DayOfWeek.FRIDAY, "19:30", 60)
        assertEquals(fri, findConflict(two, listOf(fri)))
        assertEquals(two, findConflict(fri, listOf(two)))
    }
    @Test fun disabledIsNeitherFrozenNorDue() {
        val off = mon.copy(enabled = false)
        val during = at("2026-12-07T20:00")
        assertFalse(isFrozen(off, during, jkt, epoch, null))
        assertNull(dueWindow(off, during, jkt, epoch, null))
    }
    @Test fun enabledExactlyAtStartIsDue() {
        val start = at("2026-12-07T19:30")
        assertEquals(start, dueWindow(mon, at("2026-12-07T20:00"), jkt, start, null)?.start)
    }
    private val ran = Window(at("2026-12-07T19:30"), at("2026-12-07T20:30"))
    @Test fun handledWindowSurvivesZoneChange() {
        // Yangon = UTC+6:30, jadi 19:30 di sana jatuh 30 menit sesudah 19:30 Jakarta.
        val yangon = ZoneId.of("Asia/Yangon")
        val now = Instant.parse("2026-12-07T13:10:00Z")
        assertNotNull(dueWindow(mon, now, yangon, epoch, null))
        assertNull(dueWindow(mon, now, yangon, epoch, ran))
    }
    @Test fun notFrozenWhenItWillNotLock() {
        assertFalse(isFrozen(mon, at("2026-12-07T20:00"), jkt, at("2026-12-07T19:45"), null))
        assertFalse(isFrozen(mon, at("2026-12-07T20:00"), jkt, epoch, ran))
    }
}
