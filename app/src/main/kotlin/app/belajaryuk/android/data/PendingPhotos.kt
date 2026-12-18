package app.belajaryuk.android.data

import app.belajaryuk.core.pendingPhotoName
import java.io.File

/** Photos taken but not yet sent, kept as files in [dir] so they survive a restart. */
class PendingPhotos(private val dir: File) {
    fun newFile(nowMillis: Long): File {
        dir.mkdirs()
        val taken = dir.list()?.toSet().orEmpty()
        return File(dir, pendingPhotoName(nowMillis, taken))
    }

    /** Only finished photos: a `.part` file is a write that may have been cut off. */
    fun list(): List<File> = dir.listFiles { f -> f.name.endsWith(".jpg") }?.sortedBy { it.name }.orEmpty()

    fun delete(file: File): Boolean = file.delete()
}
