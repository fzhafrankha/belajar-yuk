package app.belajaryuk.android.data

import app.belajaryuk.core.CoreConfig
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals

// Store itself needs an Android Context, so its pure helper is tested here instead.
class StoreTest {
    private fun result(chapter: String) = PracticeResult("c", chapter, 50.0, Instant.EPOCH, PracticeSource.APP)

    @Test
    fun practiceIsAppendedAtTheEnd() {
        assertEquals(listOf("1"), withPractice(emptyList(), result("1")).map { it.chapter })
        assertEquals(listOf("1", "2"), withPractice(listOf(result("1")), result("2")).map { it.chapter })
    }

    @Test
    fun practicePastTheLimitKeepsTheNewest() {
        val full = (1..CoreConfig.PRACTICE_LIMIT).map { result("$it") }
        val after = withPractice(full, result("new"))

        assertEquals(CoreConfig.PRACTICE_LIMIT, after.size)
        assertEquals("2", after.first().chapter)
        assertEquals("new", after.last().chapter)
    }
}
