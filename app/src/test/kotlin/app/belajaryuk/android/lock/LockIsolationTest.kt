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
    private val lockDir = File("src/main/kotlin/app/belajaryuk/android/lock")

    // Recursive, and loud: a moved folder or an empty scan must not pass as "nothing found".
    private val sources = lockDir.also { check(it.isDirectory) { "missing folder $it" } }
        .walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()
        .also { check(it.isNotEmpty()) { "no .kt file scanned under $lockDir" } }

    // Package and import lines name packages (app.belajaryuk.android.practice), not reads.
    private fun code(file: File) = file.readLines().filterNot { it.startsWith("package ") || it.startsWith("import ") }.joinToString("\n")

    private val forbiddenReads = listOf(
        Regex("""\.scores\b"""),
        Regex("""\.target\b"""),
        Regex("forecast", RegexOption.IGNORE_CASE),
        Regex("buildDashboard"),
        Regex("""\.practice\b"""),
        Regex("SchoolScore"),
        Regex("rawKey"),
        Regex("decodeScores"),
        Regex("decodePractice"),
        Regex("""::scores\b"""),
        Regex("""::practice\b"""),
        Regex("""::target\b"""),
    )

    // Plain text only, and no way out of the lock from the practice screens.
    private val forbiddenInPractice = listOf(
        "AndroidView", "WebView", "ClickableText", "AnnotatedString", "LinkAnnotation", "LocalUriHandler",
        "Intent", "startActivity", "autoLink", "Linkify",
        "SelectionContainer", "TextField", "openUri", "Uri.parse",
    )

    private fun hits(text: String) = forbiddenReads.filter { it.containsMatchIn(text) }.map { it.pattern }

    private fun practiceHits(text: String) = forbiddenInPractice.filter { it in text }

    @Test fun theDetectorCatchesReadsAndAllowsTheWrite() {
        val bad = listOf(
            "store.scores", "course.target", "forecastSas(x)", "buildDashboard(a)", "store.practice.last()", "SchoolScore(1)",
            "store.rawKey(x)", "decodeScores(t)", "decodePractice(t)", "val f = store::scores", "val f = store::practice", "val f = course::target",
        )
        for (snippet in bad) assertTrue(hits(snippet).isNotEmpty(), snippet)
        assertEquals(emptyList(), hits("store.addPractice(PracticeResult(course.id, chapter.id, practicePercent(pack, c), now, s))"))
        assertEquals(emptyList(), hits("onSave = store::addPractice"))
    }

    @Test fun thePracticeDetectorCatchesWaysOutAndAllowsPlainText() {
        for (snippet in listOf("SelectionContainer {", "TextField(value", "uriHandler.openUri(u)", "Uri.parse(u)", "LocalUriHandler.current", "WebView(ctx)")) {
            assertTrue(practiceHits(snippet).isNotEmpty(), snippet)
        }
        assertEquals(emptyList(), practiceHits("Text(q.text, style = MaterialTheme.typography.titleLarge)"))
    }

    @Test fun lockFilesReadNoScoresTargetsForecastOrEarlierPractice() {
        val names = sources.map { it.name }
        for (name in practiceFiles + "LockActivity.kt") assertTrue(name in names, "$name missing from $names")
        for (file in sources) assertEquals(emptyList(), hits(code(file)), file.name)
    }

    // Notes and the camera open inside the lock too: they read no scores, targets or forecast either.
    @Test fun notesAndCameraShownInTheLockReadNoScoresTargetsOrForecast() {
        val uiDir = File("src/main/kotlin/app/belajaryuk/android/ui")
        for (name in listOf("NotesScreen.kt", "NoteCanvasScreen.kt", "PhotoCaptureScreen.kt")) {
            val file = File(uiDir, name).also { check(it.isFile) { "missing $it" } }
            assertEquals(emptyList(), hits(code(file)), name)
        }
    }

    // The past-paper viewer shows pages as pictures: nothing in it can be tapped to go anywhere.
    private val practiceFiles = listOf("PracticeScreen.kt", "PracticeFlow.kt", "PearsonScreen.kt", "PearsonFlow.kt")

    @Test fun practiceScreensShowPlainTextAndOpenNothing() {
        for (name in practiceFiles) {
            // Imports included: importing a WebView is already a way out.
            val text = File(lockDir, name).readText()
            assertEquals(emptyList(), practiceHits(text), name)
        }
    }

    // B3-08: a selection menu on a page offers Web search and Share, which start other apps.
    @Test fun everyWebViewTheLockCreatesIsOneThatStartsNoSelectionMenu() {
        // Only LockWebView itself extends WebView; the screens build LockWebView.
        val creators = sources.filter { Regex("""\bWebView\(""").containsMatchIn(code(it)) }.map { it.name }
        assertEquals(listOf("WebGate.kt"), creators)
        val gate = code(File(lockDir, "WebGate.kt"))
        assertEquals(2, Regex("""override fun startActionMode\([^)]*\): ActionMode\? = null""").findAll(gate).count())
        for (name in listOf("BrowserScreen.kt", "PlayerScreen.kt")) assertTrue("LockWebView(" in code(File(lockDir, name)), name)
    }
}
