package nz.mckenzie.stacks.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import nz.mckenzie.stacks.data.calibre.CalibreClient
import nz.mckenzie.stacks.data.comic.ComicArchive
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
 */
class Images(
    private val clientProvider: () -> CalibreClient?,
) {
    private val budget: Int = run {
        val max = Runtime.getRuntime().maxMemory()
        min(96L * 1024 * 1024, max / 4).toInt()
    }

    private val cache = object : LruCache<String, Bitmap>(budget) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    fun clear() = cache.evictAll()

    fun cachedBytes(): Int = cache.size()

    suspend fun cover(path: String?, maxWidth: Int): Bitmap? {
        val caller = clientProvider() ?: return null
        val clean = path?.takeIf { it.isNotBlank() } ?: return null
        val key = "cover:$clean:$maxWidth"
        cache.get(key)?.let { return it }
        return withContext(Dispatchers.IO) {
            runCatching {
                caller.open(clean).use { response ->
                    val bytes = response.body?.bytes() ?: ByteArray(0)
                    decode(bytes, maxWidth, alpha = true)
                }
            }.onFailure { Log.w("Stacks", "cover $clean failed", it) }
                .getOrNull()
                ?.also { cache.put(key, it) }
        }
    }

    suspend fun page(archive: ComicArchive, index: Int, targetWidth: Int): PageLoad {
        if (index !in archive.pages.indices) {
            return PageLoad.Failed("That page isn't in this file.")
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
                ) ?: return@withContext PageLoad.Failed("This page is in a format Stacks can't show.")
                cache.put(key, bitmap)
                PageLoad.Ready(bitmap)
            } catch (e: Exception) {
                Log.w("Stacks", "page $name failed", e)
                PageLoad.Failed(e.message ?: "This page couldn't be read.")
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
}
