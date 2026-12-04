package nz.mckenzie.stacks.data.comic

import com.github.junrar.Archive
import com.github.junrar.rarfile.FileHeader
import java.io.Closeable
import java.io.File
import java.io.InputStream
import java.util.zip.ZipFile

/**
 * A comic file, whichever of the two common containers it is. Pages are read
 * one at a time, so a 300 MB book costs one page in memory.
 */
class ComicArchive private constructor(
    private val zip: ZipFile?,
    private val rar: Archive?,
    private val rarHeaders: Map<String, FileHeader>,
    val pages: List<String>,
    val file: File,
) : Closeable {

    fun open(name: String): InputStream {
        zip?.let { return it.getInputStream(it.getEntry(name)) }
        val archive = rar ?: error("The archive is closed")
        val header = rarHeaders[name] ?: error("No page named $name")
        return archive.getInputStream(header)
    }

    override fun close() {
        runCatching { zip?.close() }
        runCatching { rar?.close() }
    }

    companion object {
        private val IMAGE_TYPES = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "avif", "jfif")

        fun open(file: File): ComicArchive {
            val isRar = file.extension.equals("cbr", ignoreCase = true)
            return if (isRar) openRar(file) else runCatching { openZip(file) }.getOrElse { openRar(file) }
        }

        private fun openZip(file: File): ComicArchive {
            val zip = ZipFile(file)
            val names = zip.entries().asSequence()
                .filter { !it.isDirectory }
                .map { it.name }
                .filter(::isPage)
                .toList()
                .sortedWith(NaturalOrder)
            if (names.isEmpty()) {
                zip.close()
                throw ComicException("This file has no images in it.")
            }
            return ComicArchive(zip, null, emptyMap(), names, file)
        }

        private fun openRar(file: File): ComicArchive {
            val archive = Archive(file)
            val headers = archive.fileHeaders
                .filter { !it.isDirectory && isPage(it.fileNameString) }
                .associateBy { it.fileNameString }
            val names = headers.keys.sortedWith(NaturalOrder)
            if (names.isEmpty()) {
                archive.close()
                throw ComicException("This file has no images in it.")
            }
            return ComicArchive(null, archive, headers, names, file)
        }

        private fun isPage(name: String): Boolean {
            val clean = name.substringAfterLast('/')
            if (clean.startsWith(".")) return false
            if (name.startsWith("__MACOSX")) return false
            val ext = clean.substringAfterLast('.', "").lowercase()
            return ext in IMAGE_TYPES
        }
    }
}

class ComicException(message: String, cause: Throwable? = null) : Exception(message, cause)

/**
 * Page order as a person reads it: page2 before page10, and folders in the
 * order their names imply.
 */
object NaturalOrder : Comparator<String> {
    override fun compare(a: String, b: String): Int {
        var i = 0
        var j = 0
        while (i < a.length && j < b.length) {
            val ca = a[i]
            val cb = b[j]
            if (ca.isDigit() && cb.isDigit()) {
                val startA = i
                while (i < a.length && a[i].isDigit()) i++
                val startB = j
                while (j < b.length && b[j].isDigit()) j++
                val numA = a.substring(startA, i).trimStart('0')
                val numB = b.substring(startB, j).trimStart('0')
                if (numA.length != numB.length) return numA.length - numB.length
                val byValue = numA.compareTo(numB)
                if (byValue != 0) return byValue
            } else {
                val la = ca.lowercaseChar()
                val lb = cb.lowercaseChar()
                if (la != lb) return la.compareTo(lb)
                i++
                j++
            }
        }
        return (a.length - i) - (b.length - j)
    }
}
