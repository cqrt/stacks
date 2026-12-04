package nz.mckenzie.stacks

import nz.mckenzie.stacks.data.epub.EpubBook
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EpubPathTest {

    @Test
    fun `a sibling file stays next to the package`() {
        assertEquals("OEBPS/text/chapter1.xhtml", EpubBook.resolve("OEBPS", "text/chapter1.xhtml"))
    }

    @Test
    fun `a parent reference climbs out of the folder`() {
        assertEquals("OEBPS/images/cover.jpg", EpubBook.resolve("OEBPS/text", "../images/cover.jpg"))
    }

    @Test
    fun `percent escapes are decoded`() {
        assertEquals("OEBPS/my chapter.xhtml", EpubBook.resolve("OEBPS", "my%20chapter.xhtml"))
    }

    @Test
    fun `a fragment is dropped`() {
        assertEquals("OEBPS/text/ch1.xhtml", EpubBook.resolve("OEBPS", "text/ch1.xhtml#part2"))
    }

    @Test
    fun `links off the server are not book pages`() {
        assertNull(EpubBook.resolve("OEBPS", "https://example.com/x.xhtml"))
        assertNull(EpubBook.resolve("OEBPS", ""))
    }

    @Test
    fun `climbing above the root stays inside`() {
        assertEquals("x.xhtml", EpubBook.resolve("", "../../x.xhtml"))
    }
}

