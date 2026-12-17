package nz.mckenzie.stacks.ui

import androidx.annotation.StringRes
import nz.mckenzie.stacks.R
import nz.mckenzie.stacks.data.Settings

enum class ShelfLayout { Grid, List }

enum class ReadFilter(@StringRes val labelRes: Int) {
    All(R.string.read_all),
    Unread(R.string.read_unread),
    Finished(R.string.read_finished),
}

/** What the shelf is narrowed to, apart from the typed search and the group mode. */
data class ShelfFilters(val read: ReadFilter = ReadFilter.All) {
    val activeCount: Int get() = if (read != ReadFilter.All) 1 else 0

    val isEmpty: Boolean get() = activeCount == 0
}

/** The thumbnail beside each row in the list layout. */
data class ListThumb(val widthDp: Int, val decodeWidth: Int) {
    companion object {
        fun from(settings: Settings): ListThumb = when (settings.listCoverSize) {
            "small" -> ListThumb(46, 160)
            "large" -> ListThumb(88, 300)
            else -> ListThumb(64, 220)
        }
    }
}

/** How many books stand on one shelf, from 2 to 5. */
fun coversPerShelf(settings: Settings): Int =
    settings.coversPerShelf.toIntOrNull()?.coerceIn(2, 5) ?: 3

/** How sharp a cover is fetched, and whether the small thumbnail is used instead. */
data class CoverPreference(
    val decodeWidth: Int,
    val thumbnail: Boolean,
) {
    companion object {
        fun from(settings: Settings): CoverPreference {
            val decode = when (coversPerShelf(settings)) {
                2 -> 720
                4 -> 460
                5 -> 400
                else -> 560
            }
            return CoverPreference(decode, settings.coverQuality == "thumb")
        }
    }
}



