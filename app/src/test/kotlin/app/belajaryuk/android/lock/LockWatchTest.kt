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
        w.read(usage = true, overlay = false, dnd = true)
        assertTrue(w.canLock)
        assertFalse(w.anyLost)
    }

    @Test fun offReadingsInARowLoseThePermission() {
        val w = PermissionWatch(3)
        repeat(2) { w.read(usage = true, overlay = false, dnd = true) }
        assertTrue(w.canLock)
        w.read(usage = true, overlay = false, dnd = true)
        assertFalse(w.canLock)
        assertTrue(w.anyLost)
    }

    @Test fun anOnReadingStartsTheCountAgain() {
        val w = PermissionWatch(3)
        repeat(2) { w.read(usage = false, overlay = true, dnd = true) }
        w.read(usage = true, overlay = true, dnd = true)
        repeat(2) { w.read(usage = false, overlay = true, dnd = true) }
        assertTrue(w.canLock)
        assertFalse(w.anyLost)
    }

    @Test fun lostDoNotDisturbStillLocks() {
        val w = PermissionWatch(2)
        repeat(2) { w.read(usage = true, overlay = true, dnd = false) }
        assertTrue(w.canLock)
        assertTrue(w.anyLost)
    }

    @Test fun lockingResumesWhenThePermissionComesBack() {
        val w = PermissionWatch(2)
        repeat(2) { w.read(usage = false, overlay = true, dnd = true) }
        assertFalse(w.canLock)
        w.read(usage = true, overlay = true, dnd = true)
        assertTrue(w.canLock)
    }

    @Test fun lostReadingsTakeAFewSeconds() {
        assertTrue(CoreConfig.PERMISSION_OFF_READINGS * CoreConfig.LOCK_POLL_MS >= 3_000)
    }
}
