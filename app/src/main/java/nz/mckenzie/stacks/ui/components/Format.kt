package nz.mckenzie.stacks.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import nz.mckenzie.stacks.R
import nz.mckenzie.stacks.data.calibre.Book
import nz.mckenzie.stacks.ui.currentLocale
import java.text.NumberFormat
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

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

/** "4 Dec" in [locale], or null when the server's timestamp can't be read. */
fun formatDate(iso: String?, locale: Locale = Locale.getDefault()): String? = iso?.let {
    runCatching {
        OffsetDateTime.parse(it).format(DateTimeFormatter.ofPattern("d MMM", locale))
    }.getOrNull()
}

/** "CBZ · 8.4 MB" — the parts that read the same in every language. */
fun bookFileFacts(book: Book): String? = listOfNotNull(
    book.primaryFormat?.uppercase(),
    book.sizeBytes?.let { formatBytes(it).takeIf { size -> size.isNotBlank() } },
).joinToString(" · ").takeIf { it.isNotBlank() }

/** "CBZ · 8.4 MB · 66 pages" — what the file is, under an issue's title. */
@Composable
fun bookFacts(book: Book): String? {
    val pages = book.pageCount?.let {
        pluralStringResource(R.plurals.count_pages, it, formatCount(it))
    }
    return listOfNotNull(bookFileFacts(book), pages).joinToString(" · ").takeIf { it.isNotBlank() }
}

/** "Added 4 Dec · Crossed, temp" — when it arrived, and what it's filed under. */
@Composable
fun bookFooter(book: Book, tagLimit: Int = 3): String? {
    val locale = currentLocale()
    val added = formatDate(book.addedAt, locale)?.let { stringResource(R.string.added_on, it) }
    val tags = book.tags.take(tagLimit).joinToString(", ").takeIf { it.isNotBlank() }
    return listOfNotNull(added, tags).joinToString(" · ").takeIf { it.isNotBlank() }
}
