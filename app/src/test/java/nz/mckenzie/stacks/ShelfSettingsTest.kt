package nz.mckenzie.stacks

import nz.mckenzie.stacks.data.Settings
import nz.mckenzie.stacks.ui.CoverPreference
import nz.mckenzie.stacks.ui.ReadFilter
import nz.mckenzie.stacks.ui.ShelfFilters
import nz.mckenzie.stacks.ui.ShelfMode
import nz.mckenzie.stacks.ui.ShelfSort
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShelfSettingsTest {

    @Test
    fun `the read filter counts as one filter`() {
        assertEquals(0, ShelfFilters().activeCount)
        assertTrue(ShelfFilters().isEmpty)
        assertEquals(1, ShelfFilters(read = ReadFilter.Unread).activeCount)
        assertFalse(ShelfFilters(read = ReadFilter.Finished).isEmpty)
    }

    @Test
    fun `covers per shelf set the cover decode width`() {
        val three = CoverPreference.from(Settings(coversPerShelf = "3", coverQuality = "full"))
        assertEquals(560, three.decodeWidth)
        assertFalse(three.thumbnail)

        val five = CoverPreference.from(Settings(coversPerShelf = "5", coverQuality = "thumb"))
        assertEquals(400, five.decodeWidth)
        assertTrue(five.thumbnail)

        assertEquals(720, CoverPreference.from(Settings(coversPerShelf = "2")).decodeWidth)
        assertEquals(5, nz.mckenzie.stacks.ui.coversPerShelf(Settings(coversPerShelf = "9")))
        assertEquals(2, nz.mckenzie.stacks.ui.coversPerShelf(Settings(coversPerShelf = "1")))
        assertEquals(3, nz.mckenzie.stacks.ui.coversPerShelf(Settings(coversPerShelf = "x")))
    }

    @Test
    fun `list thumbnails come in three sizes`() {
        assertEquals(46, nz.mckenzie.stacks.ui.ListThumb.from(Settings(listCoverSize = "small")).widthDp)
        assertEquals(64, nz.mckenzie.stacks.ui.ListThumb.from(Settings()).widthDp)
        assertEquals(88, nz.mckenzie.stacks.ui.ListThumb.from(Settings(listCoverSize = "large")).widthDp)
        assertEquals(300, nz.mckenzie.stacks.ui.ListThumb.from(Settings(listCoverSize = "large")).decodeWidth)
    }

    @Test
    fun `the sort menu lists every option once`() {
        assertEquals(5, ShelfSort.all.size)
        assertEquals(nz.mckenzie.stacks.R.string.sort_published, ShelfSort.DatePublished.labelRes)
        assertTrue(ShelfSort.all.all { it is ShelfSort })
    }

    @Test
    fun `group modes carry their category and book order`() {
        assertEquals("736572696573", ShelfMode.Series.categoryHex)
        assertEquals("series_index", ShelfMode.Series.bookSort)
        assertEquals("617574686f7273", ShelfMode.Authors.categoryHex)
        assertEquals("title", ShelfMode.Authors.bookSort)
        assertTrue(ShelfMode.Tags.isGroup)
        assertFalse(ShelfMode.Books.isGroup)
    }
}


