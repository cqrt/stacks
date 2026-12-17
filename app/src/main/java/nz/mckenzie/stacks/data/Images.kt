package nz.mckenzie.stacks.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import nz.mckenzie.stacks.R
import nz.mckenzie.stacks.Words
import nz.mckenzie.stacks.data.calibre.CalibreClient
import nz.mckenzie.stacks.data.comic.ComicArchive
import java.io.File
import java.security.MessageDigest
import kotlin.math.min

sealed interface PageLoad {
    data object Loading : PageLoad
    data class Ready(val bitmap: Bitmap) : PageLoad
    data class Failed(val message: String) : PageLoad
}

/**
 * One small bitmap cache for the shelf covers and the pages inside a book.
 * Pages are decoded at about the width they are drawn at, in 16-bit colour,
 * which keeps a comic page near 4 MB instead of 12.
 *
 * Covers also go to disk, keyed by their server path. A 3,900 book library
 * would otherwise fetch every cover again on each visit.
 */
class Images(
    cacheDir: File?,
    private val words: Words,
    private val clientProvider: () -> CalibreClient?,
) {
    private val budget: Int = run {
        val max = Runtime.getRuntime().maxMemory()
        min(96L * 1024 * 1024, max / 4).toInt()
    }

    private val cache = object : LruCache<String, Bitmap>(budget) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    private val coversDir: File? = cacheDir?.let { dir ->
        File(dir, "covers").apply { mkdirs() }
    }
    private var writesSinceTrim = 0

    fun clear() = cache.evictAll()

    fun cachedBytes(): Int = cache.size()

    suspend fun cover(path: String?, maxWidth: Int): Bitmap? {
        val caller = clientProvider() ?: return null
        val clean = path?.takeIf { it.isNotBlank() } ?: return null
        val key = "cover:$clean:$maxWidth"
        cache.get(key)?.let { return it }

        return withContext(Dispatchers.IO) {
            val file = diskFile(clean)
            val fresh = file != null && file.exists() &&
                System.currentTimeMillis() - file.lastModified() < THUMB_TTL_MS
            val bytes = if (fresh) {
                runCatching { file!!.readBytes() }.getOrNull()
            } else {
                null
            } ?: runCatching {
                caller.open(clean).use { response ->
                    response.body?.bytes() ?: ByteArray(0)
                }
            }.onFailure { Log.w("Stacks", "cover $clean failed", it) }
                .getOrNull()
                ?.takeIf { it.isNotEmpty() }
                ?.also { data ->
                    if (file != null) writeCover(file, data)
                }

            bytes?.let { decode(it, maxWidth, alpha = false) }?.also { cache.put(key, it) }
        }
    }

    suspend fun page(archive: ComicArchive, index: Int, targetWidth: Int): PageLoad {
        if (index !in archive.pages.indices) {
            return PageLoad.Failed(words(R.string.err_page_missing))
        }
        val name = archive.pages[index]
        val key = "page:${archive.file.absolutePath}:$index:$targetWidth"
        cache.get(key)?.let { return PageLoad.Ready(it) }
        return withContext(Dispatchers.IO) {
            try {
                val bytes = archive.open(name).use { it.readBytes() }
                val bitmap = decode(
                    bytes,
                    targetWidth,
                    alpha = name.endsWith(".png", true) || name.endsWith(".webp", true),
                ) ?: return@withContext PageLoad.Failed(words(R.string.err_page_format))
                cache.put(key, bitmap)
                PageLoad.Ready(bitmap)
            } catch (e: Exception) {
                Log.w("Stacks", "page $name failed", e)
                PageLoad.Failed(e.message ?: words(R.string.err_page_read))
            }
        }
    }

    /** Decode a bitmap no smaller than [targetWidth], and no more than twice it. */
    fun decode(bytes: ByteArray, targetWidth: Int, alpha: Boolean): Bitmap? {
        if (bytes.isEmpty()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= targetWidth) sample *= 2
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = if (alpha) Bitmap.Config.ARGB_8888 else Bitmap.Config.RGB_565
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    }

    private fun diskFile(path: String): File? {
        val dir = coversDir ?: return null
        val name = MessageDigest.getInstance("SHA-1")
            .digest(path.toByteArray())
            .joinToString("") { "%02x".format(it) }
        return File(dir, "$name.cover")
    }

    private fun writeCover(file: File, bytes: ByteArray) {
        runCatching {
            val temp = File(file.parentFile, "${file.name}.tmp")
            temp.writeBytes(bytes)
            if (!temp.renameTo(file)) {
                temp.copyTo(file, overwrite = true)
                temp.delete()
            }
            writesSinceTrim++
            if (writesSinceTrim >= 25) {
                writesSinceTrim = 0
                trimCovers()
            }
        }
    }

    /** Keep the cover folder under a fixed size, dropping the least recently used. */
    private fun trimCovers() {
        val dir = coversDir ?: return
        val files = dir.listFiles()?.filter { it.isFile } ?: return
        var total = files.sumOf { it.length() }
        if (total <= COVER_BUDGET_BYTES) return
        files.sortedBy { it.lastModified() }.forEach { file ->
            if (total <= COVER_BUDGET_BYTES) return
            val size = file.length()
            if (file.delete()) total -= size
        }
    }

    private companion object {
        const val COVER_BUDGET_BYTES = 120L * 1024 * 1024
        const val THUMB_TTL_MS = 21L * 24 * 60 * 60 * 1000
    }
}
