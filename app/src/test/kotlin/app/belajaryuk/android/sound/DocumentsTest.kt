package app.belajaryuk.android.sound

import kotlin.test.Test
import kotlin.test.assertEquals

class DocumentsTest {
    private val entries = listOf(
        DocEntry("u/b", "b.mp3", "audio/mpeg"),
        DocEntry("u/a", "A.ogg", "audio/ogg"),
        DocEntry("u/c", "c.jpg", "image/jpeg"),
        DocEntry("u/d", "d", null),
        DocEntry("u/sub", "sub", "vnd.android.document/directory"),
    )

    @Test
    fun folderTracksKeepsOnlyAudio() {
        assertEquals(listOf(Track("u/a", "A.ogg"), Track("u/b", "b.mp3")), folderTracks(entries, 500))
        assertEquals(listOf(Track("u/a", "A.ogg")), folderTracks(entries, 1))
    }

    @Test
    fun brokenFolderGivesNoTracks() = assertEquals(emptyList(), folderTracks(emptyList(), 500))
}
