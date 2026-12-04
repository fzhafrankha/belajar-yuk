package app.belajaryuk.android.system

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ZenSnapshotTest {
    private fun snapshot(filter: Int) =
        """{"filter":$filter,"categories":380,"calls":2,"messages":2,"effects":157,"conversations":2}"""

    @Test fun validFilterIsKept() {
        for (filter in 1..4) assertEquals(listOf(filter, 380, 2, 2, 157, 2), decodeZenSnapshot(snapshot(filter)))
    }

    // setInterruptionFilter throws outside 1..4; 0 is INTERRUPTION_FILTER_UNKNOWN.
    @Test fun invalidFilterBecomesAll() {
        for (filter in listOf(0, 5, -1)) assertEquals(listOf(1, 380, 2, 2, 157, 2), decodeZenSnapshot(snapshot(filter)))
    }

    @Test fun unreadableSnapshotIsNull() {
        assertNull(decodeZenSnapshot("not json"))
        assertNull(decodeZenSnapshot("""{"filter":1}"""))
        assertNull(decodeZenSnapshot(snapshot(1).replace("380", "\"380\"")))
    }

    // A rule can outlive its snapshot, and it is the app's own, so removing it is always safe.
    @Test fun fromAndroid15TheOwnRuleIsEndedWithOrWithoutASnapshot() {
        for (sdk in listOf(35, 36)) {
            assertTrue(zenEndDue(hasSnapshot = true, hasAccess = true, sdk = sdk))
            assertTrue(zenEndDue(hasSnapshot = false, hasAccess = true, sdk = sdk))
        }
    }

    // Without a snapshot, global Do Not Disturb may be the user's own.
    @Test fun belowAndroid15OnlyASnapshotIsRestored() {
        for (sdk in listOf(26, 34)) {
            assertTrue(zenEndDue(hasSnapshot = true, hasAccess = true, sdk = sdk))
            assertFalse(zenEndDue(hasSnapshot = false, hasAccess = true, sdk = sdk))
        }
    }

    @Test fun nothingWithoutPolicyAccess() {
        for (sdk in listOf(26, 34, 35)) {
            for (hasSnapshot in listOf(true, false)) assertFalse(zenEndDue(hasSnapshot, hasAccess = false, sdk = sdk))
        }
    }
}
