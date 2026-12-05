package nz.mckenzie.stacks.ui

import nz.mckenzie.stacks.data.Settings

enum class ShelfLayout { Grid, List }

enum class ReadFilter(val label: String) {
    All("All"),
    Unread("Unread"),
    Finished("Finished"),
}

/** What the shelf is narrowed to, apart from the typed search and the group mode. */
data class ShelfFilters(val read: ReadFilter = ReadFilter.All) {
    val activeCount: Int get() = if (read != ReadFilter.All) 1 else 0

    val isEmpty: Boolean get() = activeCount == 0
}

/** How big the covers are drawn, and whether the sharp version is fetched. */
data class CoverPreference(
    val minWidthDp: Int,
    val decodeWidth: Int,
    val thumbnail: Boolean,
) {
    companion object {
        fun from(settings: Settings): CoverPreference {
            val (width, decode) = when (settings.coverSize) {
                "small" -> 84 to 300
                "large" -> 132 to 560
                else -> 102 to 420
            }
            return CoverPreference(width, decode, settings.coverQuality == "thumb")
        }
    }
}

