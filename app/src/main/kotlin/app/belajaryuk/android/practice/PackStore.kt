package app.belajaryuk.android.practice

import app.belajaryuk.core.CoreConfig
import app.belajaryuk.core.PracticeChapter
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest

private const val INDEX_FILE = "index.json"
private const val TEMP_PREFIX = "pack"
private const val TEMP_SUFFIX = ".tmp"
private const val SHA_PREFIX_LENGTH = 8
private val CHAPTER_ID = Regex("[a-z0-9-]{3,60}")
private val SHA256 = Regex("[0-9a-f]{64}")
private val SHA_PART = Regex("[0-9a-f]{$SHA_PREFIX_LENGTH}")

private fun writeSynced(file: File, bytes: ByteArray) {
    FileOutputStream(file).use {
        it.write(bytes)
        it.fd.sync()
    }
}

internal fun sha256Hex(bytes: ByteArray): String =
    MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

/**
 * Downloaded packs in [dir]. File names come only from `<chapter id>.<first 8 hex of sha256>.json`, and only after the
 * id and hash have been checked against their patterns, so hostile index text can never choose a path. Every read
 * checks size and SHA-256 again, so a damaged or swapped file reads as missing.
 * The internal constructor's [writeTemp] is a test seam for a write that fails halfway.
 */
class PackStore internal constructor(private val dir: File, private val writeTemp: (File, ByteArray) -> Unit) {
    constructor(dir: File) : this(dir, ::writeSynced)

    fun readIndex(): ByteArray? {
        val file = File(dir, INDEX_FILE)
        if (!file.isFile || file.length() > CoreConfig.PRACTICE_INDEX_MAX_BYTES) return null
        return try { file.readBytes() } catch (_: IOException) { null }
    }

    @Throws(IOException::class)
    fun writeIndex(bytes: ByteArray) {
        replaceAtomically(File(dir, INDEX_FILE), bytes)
    }

    /** Null when the file is missing, its size is not [PracticeChapter.bytes], or its SHA-256 differs. */
    fun readPack(chapter: PracticeChapter): ByteArray? {
        val name = fileName(chapter) ?: return null
        if (chapter.bytes !in 1..CoreConfig.PRACTICE_PACK_MAX_BYTES) return null
        val file = File(dir, name)
        if (!file.isFile || file.length() != chapter.bytes.toLong()) return null
        val bytes = try { file.readBytes() } catch (_: IOException) { return null }
        return bytes.takeIf { it.size == chapter.bytes && sha256Hex(it) == chapter.sha256 }
    }

    /**
     * Stores [bytes] under the chapter's verified name and removes older versions of the same chapter. Returns false,
     * writing nothing, for a bad id or hash or for bytes that do not match the chapter. A failed write throws and
     * leaves the previous version in place.
     */
    @Throws(IOException::class)
    fun writePack(chapter: PracticeChapter, bytes: ByteArray): Boolean {
        val name = fileName(chapter) ?: return false
        if (chapter.bytes !in 1..CoreConfig.PRACTICE_PACK_MAX_BYTES) return false
        if (bytes.size != chapter.bytes || sha256Hex(bytes) != chapter.sha256) return false
        replaceAtomically(File(dir, name), bytes)
        val old = Regex("${Regex.escape(chapter.id)}\\.${SHA_PART.pattern}\\.json")
        dir.listFiles()?.filter { it.name != name && old.matches(it.name) }?.forEach { it.delete() }
        return true
    }

    fun clearTemp() {
        dir.listFiles()?.filter { it.name.startsWith(TEMP_PREFIX) && it.name.endsWith(TEMP_SUFFIX) }?.forEach { it.delete() }
    }

    private fun fileName(chapter: PracticeChapter): String? =
        if (CHAPTER_ID.matches(chapter.id) && SHA256.matches(chapter.sha256)) {
            "${chapter.id}.${chapter.sha256.take(SHA_PREFIX_LENGTH)}.json"
        } else {
            null
        }

    private fun replaceAtomically(target: File, bytes: ByteArray) {
        if (!dir.isDirectory && !dir.mkdirs()) throw IOException("cannot create the pack folder")
        val temp = File.createTempFile(TEMP_PREFIX, TEMP_SUFFIX, dir)
        try {
            writeTemp(temp, bytes)
            if (!temp.renameTo(target)) throw IOException("cannot move the finished file into place")
        } finally {
            temp.delete()
        }
    }
}
