package app.belajaryuk.android.session

import app.belajaryuk.android.data.ActiveSession
import app.belajaryuk.android.data.HistoryEntry
import app.belajaryuk.android.data.Schedule
import app.belajaryuk.core.BreakPlan
import app.belajaryuk.core.ClockReading
import app.belajaryuk.core.CoreConfig
import app.belajaryuk.core.Outcome
import app.belajaryuk.core.ScheduleState
import app.belajaryuk.core.ScheduleTime
import app.belajaryuk.core.SessionTiming
import app.belajaryuk.core.WebAllow
import app.belajaryuk.core.Window
import app.belajaryuk.core.manualSession
import java.time.DayOfWeek
import java.time.Duration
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

class SessionPlanTest {
    private val jkt = ZoneId.of("Asia/Jakarta")
    private fun at(s: String) = LocalDateTime.parse(s).atZone(jkt).toInstant()
    private fun clock(s: String, elapsed: Long, boot: Int = 1) = ClockReading(at(s), elapsed, boot)
    private fun schedule(id: String, time: String, handled: Window? = null) = Schedule(
        ScheduleState(ScheduleTime(id, setOf(DayOfWeek.MONDAY), LocalTime.parse(time), 60), Instant.EPOCH, handled),
        subject = "Subject $id", intention = "niat $id", allowedApps = setOf("app.$id"),
    )
    private val evening = Window(at("2026-12-07T19:30"), at("2026-12-07T20:30"))

    /** The session schedule "a" starts at 19:30, with elapsed 0 at that moment. */
    private fun started(lastSeen: Duration = Duration.ofMinutes(60), permissionLost: Boolean = false): ActiveSession {
        val plan = planSync(null, listOf(schedule("a", "19:30")), clock("2026-12-07T19:30", 0), jkt, false)
        return assertNotNull(plan.session).copy(lastSeenRemaining = lastSeen, permissionLost = permissionLost)
    }

    private fun endAt2030(s: ActiveSession, alive: Boolean, schedules: List<Schedule> = listOf(schedule("a", "19:30"))) =
        planSync(s, schedules, clock("2026-12-07T20:30", 3_600_000), jkt, alive)

    @Test fun startCopiesTheScheduleAndCountsTheWholeLengthAsLastSeen() {
        val plan = planSync(null, listOf(schedule("a", "19:30")), clock("2026-12-07T20:00", 0), jkt, false)
        val s = assertNotNull(plan.session)
        assertTrue(plan.started)
        assertNull(plan.ended)
        assertEquals("Subject a", s.subject)
        assertEquals("niat a", s.intention)
        assertEquals(setOf("app.a"), s.allowedApps)
        assertEquals(Duration.ofMinutes(30), s.lastSeenRemaining)
        assertEquals(at("2026-12-07T20:30"), plan.wake)
        // So its warning is cancelled.
        assertNull(plan.warn)
    }

    @Test fun scheduledSessionCarriesItsWebList() {
        val web = WebAllow(sites = setOf("example.org"))
        val plan = planSync(null, listOf(schedule("a", "19:30").copy(web = web)), clock("2026-12-07T19:30", 0), jkt, false)
        assertEquals(web, assertNotNull(plan.session).web)
    }

    @Test fun scheduledSessionCarriesItsBreakPlan() {
        val due = schedule("a", "19:30").copy(breakPlan = BreakPlan(25, 5))
        val plan = planSync(null, listOf(due), clock("2026-12-07T19:30", 0), jkt, false)
        assertEquals(BreakPlan(25, 5), assertNotNull(plan.session).breakPlan)
    }

    @Test fun keepStoresTheReanchoredTimingAndKeepsTheRest() {
        val s = started(Duration.ofMinutes(41), permissionLost = true)
        val now = clock("2026-12-07T19:50", 5_000, boot = 2)
        val plan = planSync(s, listOf(schedule("a", "19:30")), now, jkt, true)
        assertFalse(plan.started)
        assertEquals(s.copy(running = s.running.copy(timing = SessionTiming(now, Duration.ofMinutes(40)))), plan.session)
    }

    @Test fun aliveServiceAtTheEndMeansCompletedEvenWithAnOldLastSeen() {
        val plan = endAt2030(started(Duration.ofMinutes(50)), alive = true)
        assertEquals(Outcome.COMPLETED, assertNotNull(plan.ended).entry.outcome)
        assertNull(plan.session)
    }

    @Test fun deadServiceWithALongLastSeenMeansInterrupted() {
        val over = Duration.ofSeconds(CoreConfig.INTERRUPTED_AFTER_SECONDS + 1L)
        assertEquals(Outcome.INTERRUPTED, assertNotNull(endAt2030(started(over), alive = false).ended).entry.outcome)
        val within = Duration.ofSeconds(CoreConfig.INTERRUPTED_AFTER_SECONDS.toLong())
        assertEquals(Outcome.COMPLETED, assertNotNull(endAt2030(started(within), alive = false).ended).entry.outcome)
    }

    @Test fun lostPermissionMeansInterruptedEvenWhenAlive() {
        val plan = endAt2030(started(Duration.ZERO, permissionLost = true), alive = true)
        assertEquals(Outcome.INTERRUPTED, assertNotNull(plan.ended).entry.outcome)
    }

    @Test fun endMarksOnlyItsOwnScheduleHandled() {
        val plan = endAt2030(started(), true, listOf(schedule("a", "19:30"), schedule("b", "06:00")))
        val handled = assertNotNull(plan.ended).schedules.associate { it.state.time.id to it.state.handled }
        assertEquals(mapOf("a" to evening, "b" to null), handled)
        assertEquals(
            HistoryEntry("Subject a", at("2026-12-07T19:30"), at("2026-12-07T20:30"), Outcome.COMPLETED),
            plan.ended.entry,
        )
    }

    @Test fun manualSessionMarksNothing() {
        val s = ActiveSession(manualSession(30, clock("2026-12-07T10:00", 0)), "Nahwu", "niat", emptySet(), Duration.ZERO)
        val schedules = listOf(schedule("a", "19:30"))
        val plan = planSync(s, schedules, clock("2026-12-07T10:30", 1_800_000), jkt, true)
        val ended = assertNotNull(plan.ended)
        assertEquals(schedules, ended.schedules)
        assertEquals(HistoryEntry("Nahwu", at("2026-12-07T10:00"), at("2026-12-07T10:30"), Outcome.COMPLETED), ended.entry)
    }

    @Test fun historyEndsAtTheWindowEndWhenSeenLate() {
        val plan = planSync(started(), listOf(schedule("a", "19:30")), clock("2026-12-07T23:00", 12_600_000), jkt, false)
        assertEquals(at("2026-12-07T20:30"), assertNotNull(plan.ended).entry.end)
    }

    @Test fun wakeAfterTheEndSkipsTheHandledWindow() {
        val plan = endAt2030(started(), alive = true)
        // Next Monday, five minutes before the start.
        assertEquals(at("2026-12-14T19:25"), plan.wake)
    }

    @Test fun endThenStartInOneSync() {
        val plan = endAt2030(started(), true, listOf(schedule("a", "19:30"), schedule("b", "20:30")))
        assertEquals("a", assertNotNull(plan.ended).entry.subject.removePrefix("Subject "))
        assertTrue(plan.started)
        assertEquals("b", assertNotNull(plan.session).running.scheduleId)
        assertEquals(at("2026-12-07T21:30"), plan.wake)
    }

    @Test fun warnsAboutTheScheduleInTheWarningTime() {
        val plan = planSync(null, listOf(schedule("a", "19:30")), clock("2026-12-07T19:26", 0), jkt, false)
        assertEquals("Subject a", plan.warn?.schedule?.subject)
        assertNull(planSync(null, listOf(schedule("a", "19:30")), clock("2026-12-07T19:20", 0), jkt, false).warn)
    }

    @Test fun oneOccurrenceIsWarnedOnce() {
        fun warn(now: String) = planSync(null, listOf(schedule("a", "19:30")), clock(now, 0), jkt, false).warn
        val first = assertNotNull(warn("2026-12-07T19:25"))
        assertEquals(at("2026-12-07T19:30"), first.start)
        assertTrue(shouldPost(first, null))
        // Dismissed or not, a later sync for the same start posts nothing.
        assertFalse(shouldPost(warn("2026-12-07T19:28"), first.key))
        assertTrue(shouldPost(warn("2026-12-14T19:26"), first.key))
        assertFalse(shouldPost(null, first.key))
    }

    @Test fun warningMinutesRoundUp() {
        val start = at("2026-12-07T19:30")
        assertEquals(5, minutesUntil(at("2026-12-07T19:25"), start))
        assertEquals(5, minutesUntil(at("2026-12-07T19:25").plusSeconds(2), start))
        assertEquals(2, minutesUntil(at("2026-12-07T19:28"), start))
        assertEquals(1, minutesUntil(at("2026-12-07T19:29").plusSeconds(59), start))
    }

    @Test fun stoppedSessionIsRecordedAsStoppedAtNow() {
        val e = ending(started(), Outcome.STOPPED, listOf(schedule("a", "19:30")), at("2026-12-07T19:45"))
        assertEquals(HistoryEntry("Subject a", at("2026-12-07T19:30"), at("2026-12-07T19:45"), Outcome.STOPPED), e.entry)
        assertEquals(evening, e.schedules.single().state.handled)
    }

    /** After a reboot the clock may read 1970 for a while: history stays inside the session's window. */
    private fun startedIn1970(): ActiveSession = started().let {
        val timing = it.running.timing.copy(startedAt = ClockReading(Instant.ofEpochMilli(6097), 0, 2))
        it.copy(running = it.running.copy(timing = timing))
    }

    @Test fun historyStartIsKeptInsideTheWindowAfterAWrongClock() {
        val e = ending(startedIn1970(), Outcome.STOPPED, listOf(schedule("a", "19:30")), at("2026-12-07T19:45"))
        assertEquals(HistoryEntry("Subject a", at("2026-12-07T19:30"), at("2026-12-07T19:45"), Outcome.STOPPED), e.entry)
    }

    @Test fun historyNeverEndsBeforeItStartsWhileTheClockIsStillWrong() {
        val e = ending(startedIn1970(), Outcome.STOPPED, listOf(schedule("a", "19:30")), Instant.ofEpochMilli(9000))
        assertEquals(HistoryEntry("Subject a", at("2026-12-07T19:30"), at("2026-12-07T19:30"), Outcome.STOPPED), e.entry)
    }

    @Test fun stoppingAfterALostPermissionIsInterrupted() {
        assertEquals(Outcome.STOPPED, stopOutcome(started()))
        assertEquals(Outcome.INTERRUPTED, stopOutcome(started(permissionLost = true)))
    }

    @Test fun startableNeedsAnIntentionAndMinutesInBounds() {
        assertTrue(isStartable("paham bab ini", CoreConfig.MIN_DURATION_MINUTES))
        assertTrue(isStartable("paham bab ini", CoreConfig.MAX_DURATION_MINUTES))
        assertFalse(isStartable("paham bab ini", CoreConfig.MIN_DURATION_MINUTES - 1))
        assertFalse(isStartable("paham bab ini", CoreConfig.MAX_DURATION_MINUTES + 1))
        assertFalse(isStartable("  ", 25))
        assertFalse(isStartable(".", 25))
    }

    @Test fun onlyACompletedSessionLeavesADoneScreen() {
        val entry = HistoryEntry("Nahwu", at("2026-12-07T19:30"), at("2026-12-07T20:30"), Outcome.COMPLETED)
        assertEquals(entry, doneEntry(entry))
        assertNull(doneEntry(entry.copy(outcome = Outcome.STOPPED)))
        assertNull(doneEntry(entry.copy(outcome = Outcome.INTERRUPTED)))
    }
}
