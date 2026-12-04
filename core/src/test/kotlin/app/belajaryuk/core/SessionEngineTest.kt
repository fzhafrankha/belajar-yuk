package app.belajaryuk.core

import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SessionEngineTest {
    private val jkt = ZoneId.of("Asia/Jakarta")
    private fun at(s: String) = LocalDateTime.parse(s).atZone(jkt).toInstant()
    private fun clock(s: String, elapsed: Long = 0, boot: Int = 1) = ClockReading(at(s), elapsed, boot)
    private fun state(id: String = "a", time: String = "19:30", handled: Window? = null) = ScheduleState(
        ScheduleTime(id, setOf(DayOfWeek.MONDAY), LocalTime.parse(time), 60), Instant.EPOCH, handled)
    private fun running() = assertIs<SessionStep.Start>(
        reconcile(null, listOf(state()), clock("2026-12-07T19:30"), jkt)).session
    private val evening = Window(at("2026-12-07T19:30"), at("2026-12-07T20:30"))

    @Test fun lateStartLastsUntilTheOriginalEnd() {
        val s = assertIs<SessionStep.Start>(reconcile(null, listOf(state()), clock("2026-12-07T20:00"), jkt)).session
        assertEquals(Duration.ofMinutes(30), s.timing.length)
        assertEquals(evening, s.window)
    }
    @Test fun runningSessionIsKeptNotRestarted() {
        val s = running()
        assertEquals(SessionStep.Keep(s), reconcile(s, listOf(state()), clock("2026-12-07T19:40", 600_000), jkt))
    }
    @Test fun wallClockChangeDoesNotEndTheSession() {
        assertIs<SessionStep.Keep>(reconcile(running(), emptyList(), clock("2026-12-07T23:00", 600_000), jkt))
    }
    @Test fun rebootReanchorsToTheNewElapsedClock() {
        val now = clock("2026-12-07T19:50", 5_000, 2)
        val s = assertIs<SessionStep.Keep>(reconcile(running(), emptyList(), now, jkt)).session
        assertEquals(SessionTiming(now, Duration.ofMinutes(40)), s.timing)
    }
    @Test fun usedUpSessionEnds() {
        assertIs<SessionStep.End>(reconcile(running(), emptyList(), clock("2026-12-07T20:30", 3_600_000), jkt))
    }
    @Test fun stoppedWindowStaysStopped() {
        assertEquals(SessionStep.Idle,
            reconcile(null, listOf(state(handled = evening)), clock("2026-12-07T19:40"), jkt))
    }
    @Test fun earliestThenIdWins() {
        fun first(vararg s: ScheduleState) = assertIs<SessionStep.Start>(
            reconcile(null, s.toList(), clock("2026-12-07T19:40"), jkt)).session.scheduleId
        assertEquals("a", first(state("b"), state("a")))
        assertEquals("z", first(state("a"), state("z", "19:00")))
    }
    @Test fun nextWakeIsWarningThenStartThenEnd() {
        val s = listOf(state())
        assertEquals(at("2026-12-07T19:25"), nextWake(null, s, clock("2026-12-07T10:00"), jkt))
        assertEquals(at("2026-12-07T19:30"), nextWake(null, s, clock("2026-12-07T19:25"), jkt))
        assertEquals(at("2026-12-07T20:30"), nextWake(running(), s, clock("2026-12-07T19:30"), jkt))
        assertNull(nextWake(null, emptyList(), clock("2026-12-07T10:00"), jkt))
    }
    @Test fun nextWakeSeesAWarningDuringASession() {
        val s = listOf(state(), state("b", "20:30"))
        assertEquals(at("2026-12-07T20:25"), nextWake(running(), s, clock("2026-12-07T19:30"), jkt))
    }
    @Test fun nextWakeMovesPastAHandledOccurrence() {
        assertEquals(at("2026-12-14T19:25"),
            nextWake(null, listOf(state(handled = evening)), clock("2026-12-07T10:00"), jkt))
    }
    @Test fun warnsOnlyInTheLastFiveMinutes() {
        val s = listOf(state())
        assertNull(scheduleToWarn(s, at("2026-12-07T19:24"), jkt))
        assertEquals("a", scheduleToWarn(s, at("2026-12-07T19:25"), jkt)?.time?.id)
        assertNull(scheduleToWarn(s, at("2026-12-07T19:30"), jkt))
    }
    @Test fun doesNotWarnForAHandledOccurrence() {
        assertNull(scheduleToWarn(listOf(state(handled = evening)), at("2026-12-07T19:25"), jkt))
    }
    @Test fun doesNotWarnForAStartBeforeNotBefore() {
        fun warned(notBefore: String) = scheduleToWarn(
            listOf(state().copy(notBefore = at(notBefore))), at("2026-12-07T19:25"), jkt)
        assertNull(warned("2026-12-07T19:31"))
        assertEquals("a", warned("2026-12-07T19:30")?.time?.id)
    }
    @Test fun manualAndStorable() {
        val m = manualSession(25, clock("2026-12-07T10:00"))
        assertNull(m.scheduleId)
        assertTrue(isStorable(m))
        assertFalse(isStorable(m.copy(timing = m.timing.copy(length = Duration.ofMinutes(-1)))))
        assertFailsWith<IllegalArgumentException> { manualSession(0, clock("2026-12-07T10:00")) }
        assertFailsWith<IllegalArgumentException> { manualSession(721, clock("2026-12-07T10:00")) }
    }
    @Test fun outcome() {
        assertEquals(Outcome.COMPLETED, endOutcome(Duration.ofSeconds(20), permissionLost = false))
        assertEquals(Outcome.INTERRUPTED, endOutcome(Duration.ofMinutes(10), permissionLost = false))
        assertEquals(Outcome.INTERRUPTED, endOutcome(Duration.ZERO, permissionLost = true))
    }
}
