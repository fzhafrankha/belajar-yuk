package app.belajaryuk.android.system

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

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
}
