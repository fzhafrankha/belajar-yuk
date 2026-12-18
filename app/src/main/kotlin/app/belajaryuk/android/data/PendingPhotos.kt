package app.belajaryuk.android.data

import app.belajaryuk.core.pendingPhotoName
import java.io.File

/** Suffix of a photo still being written; renamed to its `.jpg` name when complete. */
const val UNFINISHED_SUFFIX = ".part"

/** Photos taken but not yet sent, kept as files in [dir] so they survive a restart. */
class PendingPhotos(private val dir: File) {
    fun newFile(nowMillis: Long): File {
        dir.mkdirs()
        val taken = dir.list()?.toSet().orEmpty()
        return File(dir, pendingPhotoName(nowMillis, taken))
    }

    /** Only finished photos: a [UNFINISHED_SUFFIX] file is a write that may have been cut off. */
    fun list(): List<File> = dir.listFiles { f -> f.name.endsWith(".jpg") }?.sortedBy { it.name }.orEmpty()

    fun delete(file: File): Boolean = file.delete()

    /** Removes writes cut off by a crash or process death; returns how many were removed. */
    fun clearUnfinished(): Int = dir.listFiles { f -> f.name.endsWith(UNFINISHED_SUFFIX) }?.count { it.delete() } ?: 0
}
