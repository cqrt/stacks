package nz.mckenzie.stacks.data.calibre

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull

/**
 * One book as the shelf needs it. Everything else the server knows is left on
 * the server: this is a reader, not a librarian.
 */
data class Book(
    val id: Int,
    val title: String,
    val authors: List<String>,
    val series: String?,
    val seriesIndex: Double?,
    val formats: List<String>,
    val thumbnailPath: String?,
    val coverPath: String?,
    val addedAt: String?,
    val tags: List<String>,
    val summary: String?,
    val pageCount: Int?,
    val sizeBytes: Long?,
) {
    val primaryFormat: String? =
        FORMAT_ORDER.firstOrNull { it in formats } ?: formats.firstOrNull()

    val isComic: Boolean get() = primaryFormat == "cbz" || primaryFormat == "cbr"

    val authorLine: String get() = authors.joinToString(", ")

    val seriesLine: String?
        get() = series?.let { s ->
            val index = seriesIndex?.takeIf { it > 0 }?.let { formatIndex(it) }
            if (index != null) "$s · Book $index" else s
        }

    companion object {
        // What Stacks can actually open, best first.
        val FORMAT_ORDER = listOf("cbz", "cbr", "epub", "pdf")

        fun from(id: Int, json: JsonObject): Book {
            val formats = json["formats"]?.jsonArrayOrEmpty()
                ?.mapNotNull { it.stringOrNull() }
                ?.map { it.lowercase() }
                .orEmpty()
            val chosen = FORMAT_ORDER.firstOrNull { it in formats } ?: formats.firstOrNull()
            val size = chosen?.let { fmt ->
                json["format_metadata"]?.asObject()?.get(fmt)?.asObject()?.get("size")?.primitive()?.doubleOrNull?.toLong()
            }
            return Book(
                id = id,
                title = json["title"]?.stringOrNull()?.takeIf { it.isNotBlank() } ?: "Untitled",
                authors = json["authors"]?.jsonArrayOrEmpty()
                    ?.mapNotNull { it.stringOrNull() }
                    .orEmpty(),
                series = json["series"]?.stringOrNull()?.takeIf { it.isNotBlank() },
                seriesIndex = json["series_index"]?.primitive()?.doubleOrNull,
                formats = formats,
                thumbnailPath = json["thumbnail"]?.stringOrNull(),
                coverPath = json["cover"]?.stringOrNull(),
                addedAt = json["timestamp"]?.stringOrNull(),
                tags = json["tags"]?.jsonArrayOrEmpty()
                    ?.mapNotNull { it.stringOrNull() }
                    .orEmpty(),
                summary = json["comments"]?.stringOrNull(),
                pageCount = json["pages"]?.primitive()?.intOrNull?.takeIf { it > 0 },
                sizeBytes = size?.takeIf { it > 0 },
            )
        }

        private fun formatIndex(value: Double): String =
            if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()
    }
}

data class LibraryInfo(val id: String, val name: String)

data class SeriesEntry(val name: String, val count: Int, val booksPath: String)

data class SeriesPage(val items: List<SeriesEntry>, val total: Int)

/** The three categories a book can be narrowed by. Names are hex in the API. */
enum class CategoryKind(val hex: String, val label: String) {
    Authors("617574686f7273", "Author"),
    Tags("74616773", "Tag"),
    Publishers("7075626c6973686572", "Publisher"),
}

data class CategoryItem(val name: String, val count: Int)

data class SearchPage(val ids: List<Int>, val total: Int)

private fun kotlinx.serialization.json.JsonElement.asObject(): JsonObject? =
    this as? JsonObject

private fun kotlinx.serialization.json.JsonElement.primitive(): JsonPrimitive? =
    this as? JsonPrimitive

private fun kotlinx.serialization.json.JsonElement.stringOrNull(): String? =
    (this as? JsonPrimitive)?.takeIf { it.isString }?.content

private fun kotlinx.serialization.json.JsonElement.jsonArrayOrEmpty(): List<kotlinx.serialization.json.JsonElement>? =
    (this as? JsonArray)?.toList()
