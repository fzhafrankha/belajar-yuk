package app.belajaryuk.android.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import app.belajaryuk.core.CoreConfig
import app.belajaryuk.core.fitWithin
import java.io.File
import java.io.IOException

/**
 * Writes [source] to [target] upright and no larger than [CoreConfig.PHOTO_MAX_EDGE_PX], then deletes [source].
 * The pixels are rotated and the new JPEG carries no EXIF, so no orientation tag is left to misrender.
 * It is written to a `.part` file first and renamed when complete, so a cut-off write never waits among the pending photos.
 */
fun downscaleJpeg(source: File, target: File) {
    val part = File(target.path + UNFINISHED_SUFFIX)
    try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(source.path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw IOException("Not an image: ${source.name}")
        val orientation = ExifInterface(source.path).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        // A photo over the limit always decodes at half size or less, so the full photo is never in memory;
        // halve again only while the result stays at or above the limit.
        val longest = maxOf(bounds.outWidth, bounds.outHeight)
        var sample = 1
        while (longest / sample > CoreConfig.PHOTO_MAX_EDGE_PX &&
            (sample == 1 || longest / (sample * 2) >= CoreConfig.PHOTO_MAX_EDGE_PX)
        ) sample *= 2
        val decoded = BitmapFactory.decodeFile(source.path, BitmapFactory.Options().apply { inSampleSize = sample })
            ?: throw IOException("Could not decode ${source.name}")
        val size = fitWithin(decoded.width, decoded.height, CoreConfig.PHOTO_MAX_EDGE_PX)
        val matrix = Matrix().apply {
            setScale(size.width / decoded.width.toFloat(), size.height / decoded.height.toFloat())
            when (orientation) {
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> postScale(-1f, 1f)
                ExifInterface.ORIENTATION_ROTATE_180 -> postRotate(180f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> postScale(1f, -1f)
                ExifInterface.ORIENTATION_TRANSPOSE -> { postRotate(90f); postScale(-1f, 1f) }
                ExifInterface.ORIENTATION_ROTATE_90 -> postRotate(90f)
                ExifInterface.ORIENTATION_TRANSVERSE -> { postRotate(-90f); postScale(-1f, 1f) }
                ExifInterface.ORIENTATION_ROTATE_270 -> postRotate(-90f)
            }
        }
        val upright = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        try {
            part.outputStream().use { out ->
                if (!upright.compress(Bitmap.CompressFormat.JPEG, CoreConfig.PHOTO_JPEG_QUALITY, out)) throw IOException("Could not write ${target.name}")
            }
            if (!part.renameTo(target)) throw IOException("Could not rename ${part.name}")
        } finally {
            if (upright !== decoded) upright.recycle()
            decoded.recycle()
        }
    } catch (e: Throwable) {
        // Also OutOfMemoryError: the caller reports it as a failed photo.
        part.delete()
        target.delete()
        throw e
    } finally {
        source.delete()
    }
}
