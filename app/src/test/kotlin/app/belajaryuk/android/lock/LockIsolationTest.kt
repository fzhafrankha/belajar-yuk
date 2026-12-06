package app.belajaryuk.android.lock

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The lock may read a course's name, track, grade and catalogue id, and may only write a practice result. School
 * scores, targets, the forecast, the dashboard and earlier practice results stay outside the session.
 */
class LockIsolationTest {
    private val sources = File("src/main/kotlin/app/belajaryuk/android/lock").listFiles { f -> f.extension == "kt" }.orEmpty()

    // Package and import lines name packages (app.belajaryuk.android.practice), not reads.
    private fun code(file: File) = file.readLines().filterNot { it.startsWith("package ") || it.startsWith("import ") }.joinToString("\n")

    private val forbiddenReads = listOf(
        Regex("""\.scores\b"""),
        Regex("""\.target\b"""),
        Regex("forecast", RegexOption.IGNORE_CASE),
        Regex("buildDashboard"),
        Regex("""\.practice\b"""),
        Regex("SchoolScore"),
    )

    // Plain text only, and no way out of the lock from the practice screens.
    private val forbiddenInPractice = listOf(
        "AndroidView", "WebView", "ClickableText", "AnnotatedString", "LinkAnnotation", "LocalUriHandler",
        "Intent", "startActivity", "autoLink", "Linkify",
    )

    private fun hits(text: String) = forbiddenReads.filter { it.containsMatchIn(text) }.map { it.pattern }

    @Test fun theDetectorCatchesReadsAndAllowsTheWrite() {
        assertEquals(5, listOf("store.scores", "course.target", "forecastSas(x)", "buildDashboard(a)", "store.practice.last()").count { hits(it).isNotEmpty() })
        assertEquals(emptyList(), hits("store.addPractice(PracticeResult(course.id, chapter.id, practicePercent(pack, c), now, s))"))
    }

    @Test fun lockFilesReadNoScoresTargetsForecastOrEarlierPractice() {
        val names = sources.map { it.name }
        assertTrue("PracticeScreen.kt" in names && "PracticeFlow.kt" in names && "LockActivity.kt" in names, names.toString())
        for (file in sources) assertEquals(emptyList(), hits(code(file)), file.name)
    }

    @Test fun practiceScreensShowPlainTextAndOpenNothing() {
        for (name in listOf("PracticeScreen.kt", "PracticeFlow.kt")) {
            // Imports included: importing a WebView is already a way out.
            val text = File("src/main/kotlin/app/belajaryuk/android/lock/$name").readText()
            assertEquals(emptyList(), forbiddenInPractice.filter { it in text }, name)
        }
    }
}
