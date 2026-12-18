package app.belajaryuk.android.data

import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class PendingPhotosTest {
    private fun tempDir(): File = createTempDirectory("pending").toFile()

    @Test fun newFileCreatesFolderAndUsesMillisName() {
        val dir = File(tempDir(), "sub/photos")
        val file = PendingPhotos(dir).newFile(1234L)
        assertTrue(dir.isDirectory)
        assertEquals("1234.jpg", file.name)
        assertEquals(dir, file.parentFile)
    }

    @Test fun twoShotsInTheSameMillisecondGetDifferentNames() {
        val photos = PendingPhotos(tempDir())
        val first = photos.newFile(1234L)
        first.createNewFile()
        assertNotEquals(first.name, photos.newFile(1234L).name)
    }

    @Test fun listIsSortedAndSurvivesANewInstance() {
        val dir = tempDir()
        val a = PendingPhotos(dir)
        a.newFile(2000L).createNewFile()
        a.newFile(1000L).createNewFile()
        assertEquals(listOf("1000.jpg", "2000.jpg"), PendingPhotos(dir).list().map { it.name })
    }

    @Test fun unfinishedPartFileIsNotListed() {
        val dir = tempDir()
        val photos = PendingPhotos(dir)
        photos.newFile(1000L).createNewFile()
        File(dir, "2000.jpg.part").createNewFile()
        assertEquals(listOf("1000.jpg"), photos.list().map { it.name })
    }

    @Test fun clearUnfinishedRemovesOnlyPartFiles() {
        val dir = tempDir()
        val photos = PendingPhotos(dir)
        photos.newFile(1000L).createNewFile()
        File(dir, "2000.jpg.part").createNewFile()
        File(dir, "3000.jpg.part").createNewFile()
        assertEquals(2, photos.clearUnfinished())
        assertEquals(listOf("1000.jpg"), dir.list()!!.toList())
    }

    @Test fun deleteRemovesTheFile() {
        val photos = PendingPhotos(tempDir())
        val file = photos.newFile(1L).also { it.createNewFile() }
        assertTrue(photos.delete(file))
        assertFalse(file.exists())
        assertTrue(photos.list().isEmpty())
    }
}
