package app.belajaryuk.android.sound

import app.belajaryuk.core.AudioPick
import kotlin.test.Test
import kotlin.test.assertEquals

class PicksTest {
    private val a = AudioPick("a", folder = false)
    private val b = AudioPick("b", folder = true)
    private val c = AudioPick("c", folder = false)

    @Test
    fun addPicksKeepsOrderAndSkipsDuplicates() =
        assertEquals(PickChange(listOf(a, b, c), emptyList()), addPicks(listOf(a), listOf(b, a, c, b), 20))

    @Test
    fun addPicksRefusesPastTheLimit() =
        assertEquals(PickChange(listOf(a, b), listOf(c)), addPicks(listOf(a), listOf(b, c), 2))

    @Test
    fun grantsToReleaseDropsOldOnes() =
        assertEquals(listOf("x"), grantsToRelease(listOf("a", "x", "b"), listOf(a, b)))
}
