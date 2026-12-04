package app.belajaryuk.android.lock

import app.belajaryuk.core.CoreConfig
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LockWatchTest {
    private val now = 1_000_000L

    @Test fun firstReadLooksFurtherBack() {
        val t = ForegroundTracker()
        assertEquals(now - CoreConfig.FIRST_USAGE_WINDOW_MS, t.since(now))
        t.read(emptyList(), now)
        assertEquals(now - CoreConfig.USAGE_WINDOW_MS, t.since(now))
    }

    @Test fun latestEventIsInFront() {
        val t = ForegroundTracker()
        t.read(listOf("a" to now - 3, "b" to now - 2), now)
        assertEquals("b", t.front)
    }

    @Test fun noNewEventKeepsTheLastKnownApp() {
        val t = ForegroundTracker()
        t.read(listOf("a" to now - 3), now)
        t.read(emptyList(), now + 20_000)
        assertEquals("a", t.front)
    }

    @Test fun unknownUntilAnEventIsSeen() {
        val t = ForegroundTracker()
        t.read(emptyList(), now)
        assertNull(t.front)
    }

    @Test fun anEventAlreadyReadDoesNotComeBackAfterTheLockIsInFront() {
        val t = ForegroundTracker()
        t.read(listOf("chrome" to now - 100), now)
        t.inFront("own")
        // The overlapping window returns chrome's old event again.
        t.read(listOf("chrome" to now - 100), now + 500)
        assertEquals("own", t.front)
        t.read(listOf("chrome" to now - 100, "launcher" to now + 600), now + 1000)
        assertEquals("launcher", t.front)
    }

    @Test fun clockMovedBackStillSeesNewEvents() {
        val t = ForegroundTracker()
        t.read(listOf("a" to now), now)
        val back = now - 3_600_000
        t.read(listOf("b" to back + 10), back + 20)
        assertEquals("b", t.front)
    }

    @Test fun forgetMakesTheFrontUnknownAndLooksFurtherBackAgain() {
        val t = ForegroundTracker()
        t.read(listOf("a" to now - 1), now)
        t.forget()
        assertNull(t.front)
        assertEquals(now - CoreConfig.FIRST_USAGE_WINDOW_MS, t.since(now))
        t.read(listOf("a" to now - 1), now)
        assertEquals("a", t.front)
    }

    @Test fun oneOffReadingIsNotALostPermission() {
        val w = PermissionWatch(3)
        w.read(usage = true, overlay = false, dnd = true, exactAlarm = true)
        assertTrue(w.canLock)
        assertFalse(w.anyLost)
    }

    @Test fun offReadingsInARowLoseThePermission() {
        val w = PermissionWatch(3)
        repeat(2) { w.read(usage = true, overlay = false, dnd = true, exactAlarm = true) }
        assertTrue(w.canLock)
        w.read(usage = true, overlay = false, dnd = true, exactAlarm = true)
        assertFalse(w.canLock)
        assertTrue(w.anyLost)
    }

    @Test fun anOnReadingStartsTheCountAgain() {
        val w = PermissionWatch(3)
        repeat(2) { w.read(usage = false, overlay = true, dnd = true, exactAlarm = true) }
        w.read(usage = true, overlay = true, dnd = true, exactAlarm = true)
        repeat(2) { w.read(usage = false, overlay = true, dnd = true, exactAlarm = true) }
        assertTrue(w.canLock)
        assertFalse(w.anyLost)
    }

    @Test fun lostDoNotDisturbStillLocks() {
        val w = PermissionWatch(2)
        repeat(2) { w.read(usage = true, overlay = true, dnd = false, exactAlarm = true) }
        assertTrue(w.canLock)
        assertTrue(w.anyLost)
    }

    @Test fun lostExactAlarmsStillLockButAreRecorded() {
        val w = PermissionWatch(2)
        w.read(usage = true, overlay = true, dnd = true, exactAlarm = false)
        assertFalse(w.anyLost)
        w.read(usage = true, overlay = true, dnd = true, exactAlarm = false)
        assertTrue(w.canLock)
        assertTrue(w.anyLost)
    }

    @Test fun lockingResumesWhenThePermissionComesBack() {
        val w = PermissionWatch(2)
        repeat(2) { w.read(usage = false, overlay = true, dnd = true, exactAlarm = true) }
        assertFalse(w.canLock)
        w.read(usage = true, overlay = true, dnd = true, exactAlarm = true)
        assertTrue(w.canLock)
    }

    @Test fun watchdogTripsAfterTheLimitOfCountedPolls() {
        val w = CoverWatchdog(3)
        repeat(2) { assertTrue(w.blocked(countable = true)) }
        assertFalse(w.blocked(countable = true))
        assertTrue(w.tripped)
    }

    @Test fun watchdogDoesNotCountWhileTheScreenIsOffOrLocked() {
        val w = CoverWatchdog(2)
        repeat(10) { assertTrue(w.blocked(countable = false)) }
        assertFalse(w.tripped)
        assertTrue(w.blocked(countable = true))
        assertFalse(w.tripped)
    }

    @Test fun lockInFrontResetsTheCount() {
        val w = CoverWatchdog(3)
        repeat(2) { w.blocked(countable = true) }
        w.lockInFront()
        repeat(2) { assertTrue(w.blocked(countable = true)) }
        assertFalse(w.tripped)
    }

    @Test fun anAllowedAppResetsTheCount() {
        val w = CoverWatchdog(3)
        repeat(2) { w.blocked(countable = true) }
        w.allowed()
        repeat(2) { assertTrue(w.blocked(countable = true)) }
        assertFalse(w.tripped)
    }

    @Test fun noCoverAfterTrippingUntilTheLockIsInFront() {
        val w = CoverWatchdog(1)
        assertFalse(w.blocked(countable = true))
        w.allowed()
        assertFalse(w.blocked(countable = false))
        assertTrue(w.tripped)
        w.lockInFront()
        assertFalse(w.tripped)
        assertTrue(w.blocked(countable = false))
    }

    @Test fun aNewSessionStartsTheWatchdogAgain() {
        val w = CoverWatchdog(2)
        w.session("a")
        repeat(2) { w.blocked(countable = true) }
        assertTrue(w.tripped)
        w.session("b")
        assertFalse(w.tripped)
        assertTrue(w.blocked(countable = true))
        assertFalse(w.tripped)
    }

    @Test fun theSameSessionKeepsTheWatchdog() {
        val w = CoverWatchdog(2)
        w.session("a")
        w.blocked(countable = true)
        w.session("a")
        assertFalse(w.blocked(countable = true))
        w.session("a")
        assertTrue(w.tripped)
    }

    @Test fun watchdogWaitsLongerThanAndroid8sStartDelay() {
        assertTrue(CoreConfig.LOCK_START_LIMIT_POLLS * CoreConfig.LOCK_POLL_MS >= 8_000)
    }

    @Test fun lostReadingsTakeAFewSeconds() {
        assertTrue(CoreConfig.PERMISSION_OFF_READINGS * CoreConfig.LOCK_POLL_MS >= 3_000)
    }
}
