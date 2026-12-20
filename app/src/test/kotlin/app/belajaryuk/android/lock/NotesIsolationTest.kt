package app.belajaryuk.android.lock

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Notes and the camera open inside the lock, so they must not become a way out of it: nothing in them opens a link,
 * another app or a text menu, and no account screen is reachable from the lock.
 */
class NotesIsolationTest {
    private val uiDir = File("src/main/kotlin/app/belajaryuk/android/ui")
    private val lockDir = File("src/main/kotlin/app/belajaryuk/android/lock")
    private fun read(dir: File, name: String) = File(dir, name).also { check(it.isFile) { "missing $it" } }.readText()

    private val noteFiles = listOf("NotesScreen.kt", "NoteCanvasScreen.kt")

    private val waysOut = listOf(
        "Intent", "startActivity", "openUri", "LocalUriHandler", "Uri.parse", "LinkAnnotation", "ClickableText",
        "SelectionContainer", "autoLink", "Linkify", "AndroidView", "WebView", "share", "export",
    )

    // The lock and what it shows may not reach signing in, signing out or deleting the account.
    private val accountWords = listOf("AccountScreen", "Screen.Account", "deleteAccount", "signOut", "login", "startGoogle", "forgotPassword")

    private fun found(text: String, words: List<String>) = words.filter { text.contains(it, ignoreCase = true) }

    @Test fun theDetectorsCatchWhatTheyLookFor() {
        assertEquals(listOf("Intent", "startActivity"), found("startActivity(Intent(ACTION_VIEW))", waysOut))
        assertEquals(listOf("SelectionContainer"), found("SelectionContainer { Text(t) }", waysOut))
        assertEquals(listOf("AccountScreen"), found("AccountScreen(onBack = {})", accountWords))
        assertEquals(emptyList(), found("BasicTextField(note.title, onChange)", waysOut))
    }

    @Test fun noteScreensOpenNothing() {
        for (name in noteFiles) assertEquals(emptyList(), found(read(uiDir, name), waysOut), name)
    }

    @Test fun noAccountScreenIsReachableFromTheLock() {
        val lockSources = lockDir.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()
        assertTrue(lockSources.any { it.name == "LockActivity.kt" })
        for (file in lockSources) assertEquals(emptyList(), found(file.readText(), accountWords), file.name)
        for (name in noteFiles + "PhotoCaptureScreen.kt") assertEquals(emptyList(), found(read(uiDir, name), accountWords), name)
    }

    // Compose's newer text menu ignores LocalTextToolbar and offers other apps' actions, so all three are replaced.
    @Test fun theCanvasInTheLockShowsNoTextMenu() {
        val canvas = read(uiDir, "NoteCanvasScreen.kt")
        for (local in listOf("LocalTextToolbar provides NoTextToolbar", "LocalTextContextMenuToolbarProvider provides NoTextMenu", "LocalTextContextMenuDropdownProvider provides NoTextMenu")) {
            assertTrue(local in canvas, local)
        }
    }

    @Test fun theLockOpensNotesAndTheCameraOnlyInLockMode() {
        val lock = read(lockDir, "LockActivity.kt")
        for (call in listOf("NotesScreen(", "NoteCanvasScreen(", "PhotoCaptureScreen(")) {
            val calls = Regex(Regex.escape(call)).findAll(lock).map { it.range.first }.toList()
            assertEquals(1, calls.size, call)
            // Each call is short; its arguments end within a few lines.
            assertTrue("inLock = true" in lock.substring(calls[0], minOf(lock.length, calls[0] + 300)), call)
        }
    }
}
