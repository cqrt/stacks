package nz.mckenzie.stacks.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import nz.mckenzie.stacks.R
import nz.mckenzie.stacks.ui.components.formatCount
import java.util.Locale

@Composable
fun ShelfMode.label(): String = stringResource(labelRes)

@Composable
fun ShelfSort.label(): String = stringResource(labelRes)

@Composable
fun ReadFilter.label(): String = stringResource(labelRes)

/** The month name in the app's language, for dates from the server. */
@Composable
fun currentLocale(): Locale {
    val config = LocalConfiguration.current
    return config.locales[0] ?: Locale.getDefault()
}

/** "4 issues" or "1 issue" in a series; "2 books" anywhere else. */
@Composable
fun groupCount(mode: ShelfMode, count: Int): String {
    val number = formatCount(count)
    val id = if (mode == ShelfMode.Series) R.plurals.count_issues else R.plurals.count_books
    return pluralStringResource(id, count, number)
}

/** "4 series", "3 authors" and so on, for the shelf subtitle. */
@Composable
fun modeCount(mode: ShelfMode, count: Int): String {
    val number = formatCount(count)
    val id = when (mode) {
        ShelfMode.Series -> R.plurals.count_series
        ShelfMode.Authors -> R.plurals.count_authors
        ShelfMode.Publishers -> R.plurals.count_publishers
        ShelfMode.Tags -> R.plurals.count_tags
        ShelfMode.Books -> R.plurals.count_comics
    }
    return pluralStringResource(id, count, number)
}

@Composable
fun bookPositionLabel(index: Double): String {
    val text = if (index % 1.0 == 0.0) index.toInt().toString() else index.toString()
    return stringResource(R.string.book_position, text)
}

@Composable
fun emptyGroupTitle(mode: ShelfMode): String = stringResource(
    when (mode) {
        ShelfMode.Series -> R.string.empty_no_series_title
        ShelfMode.Authors -> R.string.empty_no_authors_title
        ShelfMode.Publishers -> R.string.empty_no_publishers_title
        ShelfMode.Tags -> R.string.empty_no_tags_title
        ShelfMode.Books -> R.string.empty_shelf_title
    },
)

@Composable
fun emptyGroupBody(mode: ShelfMode): String = stringResource(
    when (mode) {
        ShelfMode.Series -> R.string.empty_no_series_body
        ShelfMode.Authors -> R.string.empty_no_authors_body
        ShelfMode.Publishers -> R.string.empty_no_publishers_body
        ShelfMode.Tags -> R.string.empty_no_tags_body
        ShelfMode.Books -> R.string.empty_shelf_body
    },
)
