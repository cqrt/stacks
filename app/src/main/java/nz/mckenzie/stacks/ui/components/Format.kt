package nz.mckenzie.stacks.ui.components

import java.text.NumberFormat
import nz.mckenzie.stacks.data.calibre.Book

private val integers = NumberFormat.getIntegerInstance()

fun formatCount(value: Int): String = integers.format(value)

fun formatBytes(bytes: Long): String = when {
    bytes <= 0 -> ""
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> String.format("%.0f KB", bytes / 1024.0)
    bytes < 1024L * 1024 * 1024 -> String.format("%.1f MB", bytes / (1024.0 * 1024))
    else -> String.format("%.1f GB", bytes / (1024.0 * 1024 * 1024))
}

fun formatPercent(fraction: Float): String = "${(fraction.coerceIn(0f, 1f) * 100).toInt()}%"

/** "4 Dec" from the server's ISO timestamp, or null when it can't be read. */
fun formatDate(iso: String?): String? = iso?.let {
    runCatching {
        java.time.OffsetDateTime.parse(it).format(java.time.format.DateTimeFormatter.ofPattern("d MMM"))
    }.getOrNull()
}

/** "CBZ · 8.4 MB · 66 pages" — what the file is, under an issue's title. */
fun bookFacts(book: Book): String? = listOfNotNull(
    book.primaryFormat?.uppercase(),
    book.sizeBytes?.let { formatBytes(it).takeIf { size -> size.isNotBlank() } },
    book.pageCount?.let { if (it == 1) "1 page" else "$it pages" },
).joinToString(" · ").takeIf { it.isNotBlank() }

/** "Added 4 Dec · Crossed, temp" — when it arrived, and what it's filed under. */
fun bookFooter(book: Book, tagLimit: Int = 3): String? = listOfNotNull(
    formatDate(book.addedAt)?.let { "Added $it" },
    book.tags.take(tagLimit).joinToString(", ").takeIf { it.isNotBlank() },
).joinToString(" · ").takeIf { it.isNotBlank() }
