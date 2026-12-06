package app.belajaryuk.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PearsonLinksTest {
    private val good = CoreConfig.PEARSON_URL_PREFIX + "International-GCSE/Mathematics-A/2016/Exam-materials/4ma1-1h-que-20240517.pdf"

    private fun link(id: String = "igcse-4ma1-1h-2024-06-que", url: String = good, kind: String = "que", track: Track = Track.IGCSE) =
        PearsonLink(id, track, "mathematics", Bilingual("Paper 1H Juni 2024 – soal", "Paper 1H June 2024 – question paper"), url, kind)

    private fun assertRefused(url: String) {
        assertFalse(isPearsonPdfUrl(url), url)
        assertTrue(pearsonProblems(listOf(link(url = url))).isNotEmpty(), url)
    }

    @Test
    fun anOfficialPdfAddressPasses() {
        assertTrue(isPearsonPdfUrl(good))
        assertEquals(emptyList(), pearsonProblems(listOf(link())))
    }

    @Test
    fun anythingButHttpsOnThePearsonHostIsRefused() {
        assertRefused(good.replace("https://", "http://"))
        assertRefused(good.replace("qualifications.pearson.com", "qualifications.pearson.com.evil.example"))
        assertRefused(good.replace("qualifications.pearson.com", "evil.example"))
        assertRefused(good.replace("qualifications.pearson.com", "QUALIFICATIONS.pearson.com"))
        assertRefused(good.replace("qualifications.pearson.com", "www.pearson.com"))
    }

    @Test
    fun userinfoAndPortsAreRefused() {
        assertRefused(good.replace("https://", "https://user@"))
        assertRefused(good.replace("pearson.com/", "pearson.com:443/"))
        assertRefused(good.replace("pearson.com/", "pearson.com:8443/"))
        assertRefused(CoreConfig.PEARSON_URL_PREFIX + "a@evil.example/x.pdf")
    }

    @Test
    fun encodedOrClimbingPathsAreRefused() {
        assertRefused(good.replace("International-GCSE", "International%20GCSE"))
        assertRefused(good.replace("Exam-materials/", "Exam-materials/%2e%2e/"))
        assertRefused(good.replace("Exam-materials/", "Exam-materials/../"))
        assertRefused(good.replace("Exam-materials/", "Exam-materials//"))
        assertRefused(good.replace("Exam-materials/", "Exam materials/"))
    }

    @Test
    fun onlyPdfsUnderTheExamFolderPass() {
        assertRefused("https://qualifications.pearson.com/en/qualifications/edexcel-international-gcses.html")
        assertRefused("https://qualifications.pearson.com/content/dam/img/x.pdf")
        assertRefused(good.removeSuffix(".pdf") + ".html")
        assertRefused(good.removeSuffix(".pdf"))
        assertRefused(good + ".exe")
        assertRefused(CoreConfig.PEARSON_URL_PREFIX + ".pdf")
    }

    @Test
    fun queryAndFragmentAreRefused() {
        assertRefused("$good?x=1")
        assertRefused("$good#page=2")
        assertRefused("$good?")
    }

    @Test
    fun badIdsKindsTracksAndTitlesAreProblems() {
        assertTrue(pearsonProblems(listOf(link(id = "Bad Id"))).isNotEmpty())
        assertTrue(pearsonProblems(listOf(link(id = "ab"))).isNotEmpty())
        assertTrue(pearsonProblems(listOf(link(id = "a:b-c"))).isNotEmpty())
        assertTrue(pearsonProblems(listOf(link(kind = "pef"))).isNotEmpty())
        assertTrue(pearsonProblems(listOf(link(track = Track.MERDEKA))).isNotEmpty())
        assertTrue(pearsonProblems(listOf(link(track = Track.OTHER))).isNotEmpty())
        assertTrue(pearsonProblems(listOf(link().copy(title = Bilingual(" ", "x")))).isNotEmpty())
        assertTrue(pearsonProblems(listOf(link().copy(title = Bilingual("x", "y".repeat(CoreConfig.PEARSON_MAX_TITLE + 1))))).isNotEmpty())
        assertTrue(pearsonProblems(listOf(link().copy(subject = "Maths!"))).isNotEmpty())
        assertEquals(emptyList(), pearsonProblems(listOf(link(track = Track.ALEVEL), link("other-id", good.replace("1h-que", "2h-que")))))
    }

    @Test
    fun duplicateIdsAndAddressesAreProblems() {
        val other = good.replace("1h-que", "2h-que")
        assertTrue(pearsonProblems(listOf(link("same-id"), link("same-id", other))).isNotEmpty())
        assertTrue(pearsonProblems(listOf(link("one-id"), link("two-id"))).isNotEmpty())
    }

    @Test
    fun onlyAnExactEntryOfTheListIsAllowed() {
        val list = listOf(link())
        assertTrue(isAllowedPearsonUrl(good, list))
        assertFalse(isAllowedPearsonUrl(good.replace("1h-que", "2h-que"), list))
        assertFalse(isAllowedPearsonUrl("$good?x=1", list))
        assertFalse(isAllowedPearsonUrl("$good#x", list))
        assertFalse(isAllowedPearsonUrl(good.uppercase(), list))
        assertFalse(isAllowedPearsonUrl(" $good", list))
        assertFalse(isAllowedPearsonUrl(good.removeSuffix(".pdf"), list))
        assertFalse(isAllowedPearsonUrl(CoreConfig.PEARSON_URL_PREFIX, list))
        assertFalse(isAllowedPearsonUrl(good, emptyList()))
        // An entry that slipped into the list with a bad address is still refused.
        val bad = "http://qualifications.pearson.com/content/dam/pdf/x.pdf"
        assertFalse(isAllowedPearsonUrl(bad, listOf(link(url = bad))))
    }

    @Test
    fun linksForPicksTheTrackAndSubject() {
        val a = link("igcse-a")
        val b = link("alevel-b", good.replace("1h-que", "2h-que"), track = Track.ALEVEL)
        assertEquals(listOf(a), pearsonLinksFor(listOf(a, b), Track.IGCSE, "mathematics"))
        assertEquals(listOf(b), pearsonLinksFor(listOf(a, b), Track.ALEVEL, "mathematics"))
        assertEquals(emptyList(), pearsonLinksFor(listOf(a, b), Track.IGCSE, "physics"))
        assertEquals(emptyList(), pearsonLinksFor(listOf(a, b), Track.MERDEKA, "mathematics"))
    }

    @Test
    fun theChapterOfAScoreCannotCollideWithAPackId() {
        val chapter = pearsonChapter(link())
        assertEquals("pearson:igcse-4ma1-1h-2024-06-que", chapter)
        assertFalse(CHAPTER_ID.matches(chapter))
    }

    @Test
    fun onlyQuestionPapersTakeAScoreSoOneSittingCountsOnce() {
        val que1 = link("igcse-1h-que")
        val rms1 = link("igcse-1h-rms", good.replace("1h-que", "1h-rms"), kind = "rms")
        val que2 = link("igcse-2h-que", good.replace("1h-que", "2h-que"))
        assertEquals(listOf(que1, que2), scorablePearsonLinks(listOf(que1, rms1, que2)))
        assertEquals(emptyList(), scorablePearsonLinks(listOf(rms1)))
        assertEquals(emptyList(), scorablePearsonLinks(emptyList()))
    }

    @Test
    fun parsePercentTakesPlainNumbersFrom0To100() {
        assertEquals(85.5, GradeScale.parsePercent("85,5"))
        assertEquals(85.5, GradeScale.parsePercent("85.5"))
        assertEquals(100.0, GradeScale.parsePercent(" 100 "))
        assertEquals(0.0, GradeScale.parsePercent("0"))
        for (bad in listOf("abc", "101", "", " ", "-1", "1e2", "85,555", "0x10", "50%", "NaN")) {
            assertEquals(null, GradeScale.parsePercent(bad), bad)
        }
    }
}
