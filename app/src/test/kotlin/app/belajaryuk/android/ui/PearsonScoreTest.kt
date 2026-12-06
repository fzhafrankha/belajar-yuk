package app.belajaryuk.android.ui

import app.belajaryuk.android.data.PracticeResult
import app.belajaryuk.android.data.PracticeSource
import app.belajaryuk.core.Bilingual
import app.belajaryuk.core.CoreConfig
import app.belajaryuk.core.PearsonLink
import app.belajaryuk.core.Track
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PearsonScoreTest {
    private val link = PearsonLink(
        "igcse-4ma1-1h-2024-06-que", Track.IGCSE, "mathematics",
        Bilingual("Paper 1H Juni 2024 – soal", "Paper 1H June 2024 – question paper"),
        CoreConfig.PEARSON_URL_PREFIX + "International-GCSE/Mathematics-A/2016/Exam-materials/4ma1-1h-que-20240517.pdf", "que",
    )
    private val at = Instant.parse("2026-12-06T10:00:00Z")

    @Test
    fun aTypedPercentIsSavedAsAManualResultOfThePaper() {
        assertEquals(
            PracticeResult("course-1", "pearson:igcse-4ma1-1h-2024-06-que", 85.5, at, PracticeSource.MANUAL),
            pearsonScore("course-1", link, "85,5", at),
        )
        assertEquals(85.5, pearsonScore("course-1", link, "85.5", at)?.percent)
        assertEquals(100.0, pearsonScore("course-1", link, "100", at)?.percent)
        assertEquals(0.0, pearsonScore("course-1", link, " 0 ", at)?.percent)
    }

    @Test
    fun anythingButAPercentIsRefused() {
        // IGCSE courses take grades 9-1 for school scores; a past-paper score is still a percent.
        for (bad in listOf("abc", "101", "", " ", "-5", "9a", "1e2", "85,555")) assertNull(pearsonScore("course-1", link, bad, at), bad)
    }

    @Test
    fun aMarkSchemeLinkIsNotScorable() {
        assertNull(pearsonScore("course-1", link.copy(kind = "rms"), "85", at))
    }
}
