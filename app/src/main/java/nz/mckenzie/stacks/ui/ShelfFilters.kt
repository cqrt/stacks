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

/** How big the covers are drawn, and whether the sharp version is fetched. */
data class CoverPreference(
    val columns: Int,
    val decodeWidth: Int,
    val thumbnail: Boolean,
) {
    companion object {
        fun from(settings: Settings): CoverPreference {
            val (columns, decode) = when (settings.coverSize) {
                "small" -> 6 to 300
                "medium" -> 5 to 420
                else -> 4 to 560
            }
            return CoverPreference(columns, decode, settings.coverQuality == "thumb")
        }
    }
}



