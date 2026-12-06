package app.belajaryuk.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PracticeTest {
    private fun question(id: String, key: Int = 0, options: List<String> = listOf("a", "b", "c", "d")) =
        PracticeQuestion(id, "Soal $id", options, key, "Karena $id", reviewed = true)

    private fun pack(
        questions: List<PracticeQuestion> = (1..5).map { question("q$it") },
        chapter: String = "bab-1",
        language: String = "id",
    ) = PracticePack(chapter, language, questions)

    // Four valid questions plus [q], so only [q] can make the pack invalid.
    private fun withExtra(q: PracticeQuestion) = pack((1..4).map { question("q$it") } + q)

    private fun assertInvalid(p: PracticePack) = assertTrue(packProblems(p).isNotEmpty(), "expected a problem for $p")

    @Test
    fun validPackHasNoProblems() = assertEquals(emptyList(), packProblems(pack()))

    @Test
    fun keyOutOfRangeIsAProblem() {
        assertInvalid(withExtra(question("x", key = -1)))
        assertInvalid(withExtra(question("x", key = 4)))
    }

    @Test
    fun optionCountMustBeInRange() {
        assertInvalid(withExtra(question("x", options = listOf("a"))))
        assertInvalid(withExtra(question("x", options = (1..7).map { "o$it" })))
        assertEquals(emptyList(), packProblems(withExtra(question("x", options = listOf("a", "b")))))
        assertEquals(emptyList(), packProblems(withExtra(question("x", options = (1..6).map { "o$it" }))))
    }

    @Test
    fun duplicateOptionsAreAProblem() = assertInvalid(withExtra(question("x", options = listOf("a", "b", "a"))))

    @Test
    fun duplicateQuestionIdsAreAProblem() =
        assertInvalid(pack((1..4).map { question("q$it") } + question("q1")))

    @Test
    fun questionCountMustBeInRange() {
        assertInvalid(pack((1..4).map { question("q$it") }))
        assertInvalid(pack((1..61).map { question("q$it") }))
        assertEquals(emptyList(), packProblems(pack((1..60).map { question("q$it") })))
    }

    @Test
    fun emptyTextIsAProblem() {
        assertInvalid(withExtra(question("x").copy(text = " ")))
        assertInvalid(withExtra(question("x", options = listOf("a", ""))))
    }

    @Test
    fun textLengthIsLimited() {
        assertEquals(emptyList(), packProblems(withExtra(question("x").copy(text = "a".repeat(1500)))))
        assertInvalid(withExtra(question("x").copy(text = "a".repeat(1501))))
        assertInvalid(withExtra(question("x").copy(explanation = "a".repeat(1501))))
        assertInvalid(withExtra(question("x", options = listOf("a", "b".repeat(1501)))))
    }

    @Test
    fun markupAndLinksAreRejectedEverywhere() {
        for (bad in listOf("<b>tebal</b>", "buka http://x", "buka HTTPS://x", "WWW.x.com", "ftp://x")) {
            assertInvalid(withExtra(question("x").copy(text = bad)))
            assertInvalid(withExtra(question("x", options = listOf("a", bad))))
            assertInvalid(withExtra(question("x").copy(explanation = bad)))
        }
    }

    @Test
    fun mathComparisonIsNotMarkup() =
        assertEquals(emptyList(), packProblems(withExtra(question("x").copy(text = "Jika x < 5 dan y > 2 maka 3 < x"))))

    @Test
    fun languageAndChapterAreChecked() {
        assertInvalid(pack(language = "fr"))
        assertEquals(emptyList(), packProblems(pack(language = "en")))
        for (bad in listOf("ab", "Bab-1", "bab_1", "bab 1", "a".repeat(61), "")) assertInvalid(pack(chapter = bad))
        assertEquals(emptyList(), packProblems(pack(chapter = "a".repeat(60))))
    }

    private val goodUrl = "https://github.com/fzhafrankha/belajar-yuk/releases/download/latihan-v1/a.1b2c3d4.json"

    private fun chapter(
        id: String = "bab-1",
        track: Track = Track.MERDEKA,
        subject: String = "mat",
        grade: Int? = 10,
        bytes: Int = 1000,
        sha256: String = "a".repeat(64),
        url: String = goodUrl,
    ) = PracticeChapter(id, track, subject, grade, Bilingual("Bab", "Chapter"), url, bytes, sha256)

    @Test
    fun validIndexHasNoProblems() =
        assertEquals(emptyList(), indexProblems(PracticeIndex(listOf(chapter("a-1"), chapter("a-2")))))

    @Test
    fun indexProblemsAreFound() {
        val bad = listOf(
            listOf(chapter("a-1"), chapter("a-1")),
            listOf(chapter(sha256 = "A".repeat(64))),
            listOf(chapter(sha256 = "a".repeat(63))),
            listOf(chapter(sha256 = "g".repeat(64))),
            listOf(chapter(bytes = 0)),
            listOf(chapter(bytes = -1)),
            listOf(chapter(bytes = CoreConfig.PRACTICE_PACK_MAX_BYTES + 1)),
            listOf(chapter(url = "https://evil.com/x.json")),
        )
        for (chapters in bad) assertTrue(indexProblems(PracticeIndex(chapters)).isNotEmpty(), "expected a problem for $chapters")
        assertEquals(emptyList(), indexProblems(PracticeIndex(listOf(chapter(bytes = CoreConfig.PRACTICE_PACK_MAX_BYTES)))))
    }

    @Test
    fun packUrlAllowList() {
        assertTrue(isAllowedPackUrl(goodUrl))
        for (bad in listOf(
            goodUrl.replace("https", "http"),
            "https://evil.github.com/fzhafrankha/belajar-yuk/releases/download/x/a.json",
            "https://github.com.evil.com/fzhafrankha/belajar-yuk/releases/download/x/a.json",
            "https://github.com/lain/repo/releases/download/x/a.json",
            "https://github.com@evil.com/fzhafrankha/belajar-yuk/releases/download/x/a.json",
            "https://user@github.com/fzhafrankha/belajar-yuk/releases/download/x/a.json",
            "https://github.com/fzhafrankha/belajar-yuk/releases/download/../../../a.json",
            "https://github.com/fzhafrankha/belajar-yuk/releases/download/%2e%2e/%2e%2e/lain/a.json",
            "https://github.com/fzhafrankha/belajar-yuk/releases/download/%2E%2E/%2E%2E/lain/a.json",
            "https://github.com/fzhafrankha/belajar-yuk/releases/download/.%2e/lain/a.json",
            "https://github.com:8443/fzhafrankha/belajar-yuk/releases/download/x/a",
            "",
        )) assertFalse(isAllowedPackUrl(bad), bad)
        assertTrue(isAllowedPackUrl("https://github.com/fzhafrankha/belajar-yuk/releases/download/latihan-v1/bab-1.1b2c3d4.json"))
    }

    @Test
    fun redirectAllowList() {
        assertTrue(isAllowedRedirect(goodUrl))
        assertTrue(isAllowedRedirect("https://release-assets.githubusercontent.com/apa-saja?x=1"))
        for (bad in listOf(
            "http://release-assets.githubusercontent.com/apa-saja",
            "https://githubusercontent.com/apa-saja",
            "https://release-assets.githubusercontent.com.evil.com/apa-saja",
            "https://user@release-assets.githubusercontent.com/apa-saja",
            "https://release-assets.githubusercontent.com:8443/x",
            "https://github.com:8443/fzhafrankha/belajar-yuk/releases/download/x/a",
            "https://github.com/lain/repo/releases/download/x/a.json",
            "",
        )) assertFalse(isAllowedRedirect(bad), bad)
    }

    @Test
    fun chaptersForFiltersByTrackSubjectAndGrade() {
        val m10 = chapter("m-10", grade = 10)
        val m11 = chapter("m-11", grade = 11)
        val ig = chapter("ig-1", track = Track.IGCSE, grade = null)
        val otherSubject = chapter("fis-10", subject = "fis", grade = 10)
        val index = PracticeIndex(listOf(m10, m11, ig, otherSubject))
        assertEquals(listOf(m10), chaptersFor(index, Track.MERDEKA, "mat", 10))
        assertEquals(listOf(m10, m11), chaptersFor(index, Track.MERDEKA, "mat", null))
        assertEquals(listOf(ig), chaptersFor(index, Track.IGCSE, "mat", 10))
        assertEquals(listOf(ig), chaptersFor(index, Track.IGCSE, "mat", null))
        assertEquals(emptyList(), chaptersFor(index, Track.ALEVEL, "mat", 10))
    }

    @Test
    fun percentCountsCorrectAnswers() {
        val four = pack((1..4).map { question("q$it", key = 1) })
        assertEquals(75.0, practicePercent(four, mapOf("q1" to 1, "q2" to 1, "q3" to 1, "q4" to 0)))
        assertEquals(50.0, practicePercent(four, mapOf("q1" to 1, "q2" to 1)))
        val three = pack((1..3).map { question("q$it", key = 1) })
        assertEquals(33.33, practicePercent(three, mapOf("q1" to 1, "q2" to 0)))
        assertEquals(75.0, practicePercent(four, mapOf("q1" to 1, "q2" to 1, "q3" to 1, "zz" to 1)))
        assertEquals(0.0, practicePercent(pack(emptyList()), mapOf("q1" to 1)))
    }
}
