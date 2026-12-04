package nz.mckenzie.stacks.ui

import nz.mckenzie.stacks.data.Settings

enum class ReadFilter(val label: String) {
    All("All"),
    Unread("Unread"),
    Finished("Finished"),
}

/** What the shelf is narrowed to, apart from the typed search. */
data class ShelfFilters(
    val read: ReadFilter = ReadFilter.All,
    val author: String? = null,
    val tag: String? = null,
    val publisher: String? = null,
) {
    val activeCount: Int
        get() = listOfNotNull(author, tag, publisher).size + if (read != ReadFilter.All) 1 else 0

    val isEmpty: Boolean get() = activeCount == 0
}

/** The Calibre search expression for a typed query plus the chosen filters. */
internal fun shelfQuery(search: String, filters: ShelfFilters): String {
    val parts = buildList {
        if (search.isNotBlank()) add(search.trim())
        filters.author?.let { add("author:\"${it.clean()}\"") }
        filters.tag?.let { add("tags:\"${it.clean()}\"") }
        filters.publisher?.let { add("publisher:\"${it.clean()}\"") }
    }
    return parts.joinToString(" and ")
}

private fun String.clean(): String = replace("\"", "")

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
