package nz.mckenzie.stacks

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import nz.mckenzie.stacks.data.StoredPosition
import nz.mckenzie.stacks.data.calibre.Book
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ServerJsonTest {

    private val sample = """
        {
          "title": "Threshold 49",
          "authors": ["Bobby Nash", "Juan Jose Ryp"],
          "series": "Threshold",
          "series_index": 49.0,
          "formats": ["cbz"],
          "thumbnail": "/get/thumb/7/lib",
          "cover": "/get/cover/7/lib",
          "timestamp": "2026-12-04T13:33:45+00:00",
          "tags": ["Threshold", "temp"],
          "comments": "<p>An anthology.</p>",
          "pages": 2,
          "format_metadata": {"cbz": {"size": 348565}}
        }
    """.trimIndent()

    @Test
    fun `a book is read from the server's own json`() {
        val book = Book.from(7, Json.parseToJsonElement(sample).jsonObject)
        assertEquals("Threshold 49", book.title)
        assertEquals(listOf("Bobby Nash", "Juan Jose Ryp"), book.authors)
        assertEquals("cbz", book.primaryFormat)
        assertEquals(2, book.pageCount)
        assertEquals(348565L, book.sizeBytes)
        assertEquals("Threshold · Book 49", book.seriesLine)
        assertEquals("/get/cover/7/lib", book.coverPath)
        assertTrue(book.isComic)
    }

    @Test
    fun `epub is preferred for a novel with several formats`() {
        val json = """
            {"title": "A Novel", "formats": ["azw3", "epub", "pdf"], "authors": []}
        """.trimIndent()
        val book = Book.from(1, Json.parseToJsonElement(json).jsonObject)
        assertEquals("epub", book.primaryFormat)
    }

    @Test
    fun `a position survives the trip through json`() {
        val position = StoredPosition(page = 12, pages = 66, percent = 0.18f, bookId = 3, format = "cbz")
        val decoded = StoredPosition.decode(position.encode())
        assertEquals(12, decoded?.page)
        assertEquals(66, decoded?.pages)
        assertEquals(3, decoded?.bookId)
        assertEquals("cbz", decoded?.format)
    }

    @Test
    fun `a browser cfi is not mistaken for a position`() {
        assertNull(StoredPosition.decode("epubcfi(/6/14[chap01]!/4/2/2:0)"))
        assertNull(StoredPosition.decode(""))
        assertNull(StoredPosition.decode(null))
    }
}
