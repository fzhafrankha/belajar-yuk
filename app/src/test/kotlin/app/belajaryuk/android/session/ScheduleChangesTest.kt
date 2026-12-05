package app.belajaryuk.android.session

import app.belajaryuk.android.data.Schedule
import app.belajaryuk.core.BreakPlan
import app.belajaryuk.core.ScheduleState
import app.belajaryuk.core.ScheduleTime
import app.belajaryuk.core.Window
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class ScheduleChangesTest {
    private val jkt = ZoneId.of("Asia/Jakarta")
    private fun at(s: String) = LocalDateTime.parse(s).atZone(jkt).toInstant()

    // 2026-12-07 is a Monday.
    private fun schedule(
        id: String = "a",
        start: String = "19:30",
        minutes: Int = 60,
        enabled: Boolean = true,
        intention: String = "paham bab ini",
        notBefore: Instant = Instant.EPOCH,
        handled: Window? = null,
        days: Set<DayOfWeek> = setOf(DayOfWeek.MONDAY),
    ) = Schedule(
        ScheduleState(ScheduleTime(id, days, LocalTime.parse(start), minutes, enabled), notBefore, handled),
        subject = "Subject $id", intention = intention, allowedApps = emptySet(),
    )

    private val before = at("2026-12-07T19:24")
    private val warned = at("2026-12-07T19:26")
    private val evening = Window(at("2026-12-07T19:30"), at("2026-12-07T20:30"))

    private fun save(
        stored: List<Schedule>,
        draft: Schedule,
        now: Instant = before,
        running: String? = null,
        permissions: Boolean = true,
    ) = saved(stored, draft, running, now, jkt, permissions)

    private fun applied(change: ScheduleChange) = assertIs<ScheduleChange.Applied>(change)

    @Test fun savingStampsNotBeforeClearsHandledAndKeepsTheOnState() {
        for (enabled in listOf(true, false)) {
            val old = schedule(enabled = enabled, handled = evening)
            // The draft's own state is ignored: only its time, texts and apps count.
            val s = applied(save(listOf(old), schedule(start = "21:00"), at("2026-12-07T20:40"))).schedules.single()
            assertEquals(enabled, s.state.time.enabled)
            assertEquals(at("2026-12-07T20:40"), s.state.notBefore)
            assertNull(s.state.handled)
            assertEquals(LocalTime.parse("21:00"), s.state.time.start)
        }
    }

    @Test fun aNewScheduleIsAddedSwitchedOn() {
        val change = applied(save(listOf(schedule("a")), schedule("b", "06:00", enabled = false)))
        assertEquals(listOf("a" to true, "b" to true), change.schedules.map { it.state.time.id to it.state.time.enabled })
    }

    @Test fun frozenFromTheWarningOnForSaveToggleAndDelete() {
        val list = listOf(schedule())
        val edit = schedule(start = "22:00")
        applied(save(list, edit, before))
        applied(toggled(list, "a", false, null, before, jkt, true))
        applied(deleted(list, "a", null, before, jkt))
        for (now in listOf(warned, at("2026-12-07T20:00"))) {
            assertEquals(ScheduleChange.Frozen, save(list, edit, now))
            assertEquals(ScheduleChange.Frozen, toggled(list, "a", false, null, now, jkt, true))
            assertEquals(ScheduleChange.Frozen, toggled(list, "a", true, null, now, jkt, true))
            assertEquals(ScheduleChange.Frozen, deleted(list, "a", null, now, jkt))
        }
    }

    @Test fun missingPermissionsOrBadInputDoNotThawAFrozenSchedule() {
        val list = listOf(schedule())
        assertEquals(ScheduleChange.Frozen, save(list, schedule(), warned, permissions = false))
        assertEquals(ScheduleChange.Frozen, save(list, schedule(intention = " "), warned))
        assertEquals(ScheduleChange.Frozen, toggled(list, "a", false, null, warned, jkt, false))
    }

    @Test fun techniqueAndBreakPlanAreFrozenToo() {
        val list = listOf(schedule())
        val draft = schedule().copy(technique = "pomodoro", breakPlan = BreakPlan(25, 5))
        assertEquals(ScheduleChange.Frozen, save(list, draft, warned))
        val s = applied(save(list, draft, before)).schedules.single()
        assertEquals("pomodoro", s.technique)
        assertEquals(BreakPlan(25, 5), s.breakPlan)
    }

    @Test fun theRunningScheduleIsFrozenEvenOutsideItsWindow() {
        val list = listOf(schedule())
        val later = at("2026-12-07T21:00")
        assertEquals(ScheduleChange.Frozen, save(list, schedule(), later, running = "a"))
        assertEquals(ScheduleChange.Frozen, toggled(list, "a", false, "a", later, jkt, true))
        assertEquals(ScheduleChange.Frozen, deleted(list, "a", "a", later, jkt))
    }

    @Test fun aStoppedOrMidWindowSavedScheduleCanBeChanged() {
        val now = at("2026-12-07T19:50")
        applied(deleted(listOf(schedule(handled = evening)), "a", null, now, jkt))
        val midWindow = applied(save(emptyList(), schedule(), at("2026-12-07T19:40"))).schedules
        applied(deleted(midWindow, "a", null, now, jkt))
    }

    @Test fun badInputIsRefused() {
        assertEquals(ScheduleChange.Invalid, save(emptyList(), schedule(days = emptySet())))
        assertEquals(ScheduleChange.Invalid, save(emptyList(), schedule(minutes = 0)))
        assertEquals(ScheduleChange.Invalid, save(emptyList(), schedule(minutes = 721)))
        assertEquals(ScheduleChange.NoIntention, save(emptyList(), schedule(intention = " . ")))
    }

    @Test fun overlapIsRefusedAndNamesTheOtherButBackToBackIsNot() {
        val a = schedule("a")
        assertEquals(ScheduleChange.Conflict(a), save(listOf(a), schedule("b", "20:29")))
        applied(save(listOf(a), schedule("b", "20:30")))
        // A schedule that is saved switched off is checked too.
        assertEquals(ScheduleChange.Conflict(a), save(listOf(a), schedule("b", "19:45"), permissions = false))
    }

    @Test fun withoutPermissionsItIsSavedSwitchedOffAndCannotBeSwitchedOn() {
        val change = applied(save(emptyList(), schedule(), permissions = false))
        assertEquals(true, change.switchedOff)
        assertEquals(false, change.schedules.single().state.time.enabled)
        assertEquals(ScheduleChange.NoPermissions, toggled(change.schedules, "a", true, null, before, jkt, false))
        // Switching off needs no permission.
        applied(toggled(listOf(schedule()), "a", false, null, before, jkt, false))
    }

    @Test fun switchingOnRunsTheSameChecksAsSaving() {
        val off = schedule("b", "19:45", enabled = false)
        val a = schedule("a")
        assertEquals(ScheduleChange.Conflict(a), toggled(listOf(a, off), "b", true, null, before, jkt, true))
        val noIntention = listOf(schedule(enabled = false, intention = ""))
        assertEquals(ScheduleChange.NoIntention, toggled(noIntention, "a", true, null, before, jkt, true))
        // Switched on in the middle of its window: it counts from now, so it does not lock.
        val now = at("2026-12-07T19:40")
        val on = applied(toggled(listOf(schedule(enabled = false)), "a", true, null, now, jkt, true)).schedules.single()
        assertEquals(true, on.state.time.enabled)
        assertEquals(now, on.state.notBefore)
    }

    @Test fun switchingOffKeepsHandledAndWorksOnBadData() {
        val list = listOf(schedule(intention = "", handled = evening), schedule("b", "19:45"))
        val off = applied(toggled(list, "a", false, null, at("2026-12-07T19:10"), jkt, true)).schedules.first()
        assertEquals(false, off.state.time.enabled)
        assertEquals(evening, off.state.handled)
    }

    @Test fun aGoneScheduleIsLeftAlone() {
        val list = listOf(schedule())
        assertEquals(list, applied(toggled(list, "x", true, null, before, jkt, true)).schedules)
        assertEquals(list, applied(deleted(list, "x", null, before, jkt)).schedules)
    }

    @Test fun startNowIsBlockedWhileAScheduleIsFrozen() {
        val list = listOf(schedule())
        assertNull(frozenSchedule(list, null, before, jkt))
        assertEquals("a", frozenSchedule(list, null, warned, jkt)?.state?.time?.id)
        assertNull(frozenSchedule(listOf(schedule(handled = evening)), null, at("2026-12-07T19:50"), jkt))
        assertNull(frozenSchedule(listOf(schedule(enabled = false)), null, warned, jkt))
    }
}
