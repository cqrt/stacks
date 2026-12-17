package nz.mckenzie.stacks

import nz.mckenzie.stacks.data.calibre.Book
import nz.mckenzie.stacks.ui.components.bookFileFacts
import nz.mckenzie.stacks.ui.components.formatDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Locale

class BookFactsTest {

    private fun book(
        format: String? = "cbz",
        size: Long? = 125_829_120,
        added: String? = "2026-12-04T09:15:00+00:00",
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
        tags = listOf("Crossed", "temp"),
        summary = null,
        pageCount = 66,
        sizeBytes = size,
    )

    @Test
    fun `file facts put the format and size on one line`() {
        assertEquals("CBZ · 120.0 MB", bookFileFacts(book()))
    }

    @Test
    fun `file facts leave out what the server did not send`() {
        assertEquals("CBZ", bookFileFacts(book(size = null)))
        assertEquals("120.0 MB", bookFileFacts(book(format = null)))
        assertNull(bookFileFacts(book(format = null, size = null)))
    }

    @Test
    fun `dates read in the given language`() {
        assertEquals("4 Dec", formatDate(book().addedAt, Locale.UK))
        assertNull(formatDate("not a date", Locale.UK))
        assertNull(formatDate(null, Locale.UK))
    }
}
