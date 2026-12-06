package app.belajaryuk.android.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class MemoTest {
    @Test fun theSameKeyTwiceComputesOnce() {
        var calls = 0
        val memo = memoizeLast<List<String?>, Int> { calls++; it.size }
        assertEquals(2, memo(listOf("a", null)))
        assertEquals(2, memo(listOf("a", null))) // equal by ==, not the same instance
        assertEquals(1, calls)
    }

    @Test fun aChangedKeyComputesAgain() {
        var calls = 0
        val memo = memoizeLast<String, Int> { calls++; it.length }
        memo("a")
        assertEquals(2, memo("bb"))
        assertEquals(2, calls)
    }

    @Test fun goingBackToTheOldKeyComputesAgainBecauseOnlyOneValueIsKept() {
        var calls = 0
        val memo = memoizeLast<String, Int> { calls++; it.length }
        memo("a")
        memo("bb")
        memo("a")
        assertEquals(3, calls)
    }
}
