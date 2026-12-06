package nz.mckenzie.stacks

import nz.mckenzie.stacks.data.calibre.Book
import nz.mckenzie.stacks.ui.components.bookFacts
import nz.mckenzie.stacks.ui.components.bookFooter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BookFactsTest {

    private fun book(
        format: String? = "cbz",
        size: Long? = 125_829_120,
        pages: Int? = 66,
        added: String? = "2026-12-04T09:15:00+00:00",
        tags: List<String> = listOf("Crossed", "temp", "horror", "extra"),
    ) = Book(
        id = 1,
        title = "Interlude 12",
        authors = listOf("Spurrier"),
        series = "Crossed",
        seriesIndex = 12.0,
        formats = listOfNotNull(format),
        thumbnailPath = null,
        coverPath = null,
        addedAt = added,
        tags = tags,
        summary = null,
        pageCount = pages,
        sizeBytes = size,
    )

    @Test
    fun `facts put the format, size and pages on one line`() {
        assertEquals("CBZ · 120.0 MB · 66 pages", bookFacts(book()))
    }

    @Test
    fun `facts leave out what the server did not send`() {
        assertEquals("CBZ", bookFacts(book(size = null, pages = null)))
        assertEquals("66 pages", bookFacts(book(format = null, size = null)))
        assertNull(bookFacts(book(format = null, size = null, pages = null)))
    }

    @Test
    fun `footer pairs the added date with the first few tags`() {
        assertEquals("Added 4 Dec · Crossed, temp, horror", bookFooter(book()))
    }

    @Test
    fun `footer still reads with no tags or no date`() {
        assertEquals("Added 4 Dec", bookFooter(book(tags = emptyList())))
        assertEquals("Crossed, temp, horror", bookFooter(book(added = null)))
        assertNull(bookFooter(book(added = null, tags = emptyList())))
    }
}
