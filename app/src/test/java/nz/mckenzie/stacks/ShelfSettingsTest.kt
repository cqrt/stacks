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
    fun `cover sizes map to a grid width and a decode width`() {
        val small = CoverPreference.from(Settings(coverSize = "small", coverQuality = "full"))
        assertEquals(84, small.minWidthDp)
        assertEquals(300, small.decodeWidth)
        assertFalse(small.thumbnail)

        val large = CoverPreference.from(Settings(coverSize = "large", coverQuality = "thumb"))
        assertEquals(132, large.minWidthDp)
        assertEquals(560, large.decodeWidth)
        assertTrue(large.thumbnail)

        val medium = CoverPreference.from(Settings())
        assertEquals(102, medium.minWidthDp)
        assertEquals(420, medium.decodeWidth)
    }

    @Test
    fun `the sort menu lists every option once`() {
        assertEquals(5, ShelfSort.all.size)
        assertEquals("Published", ShelfSort.DatePublished.label)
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
