package nz.mckenzie.stacks

import nz.mckenzie.stacks.data.Settings
import nz.mckenzie.stacks.ui.CoverPreference
import nz.mckenzie.stacks.ui.ReadFilter
import nz.mckenzie.stacks.ui.ShelfFilters
import nz.mckenzie.stacks.ui.shelfQuery
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShelfQueryTest {

    @Test
    fun `an empty shelf has an empty expression`() {
        assertEquals("", shelfQuery("", ShelfFilters()))
    }

    @Test
    fun `a typed search is passed through`() {
        assertEquals("saga", shelfQuery("  saga ", ShelfFilters()))
    }

    @Test
    fun `each filter becomes a calibre field`() {
        val filters = ShelfFilters(
            author = "Neil Gaiman",
            tag = "Fantasy",
            publisher = "DC Comics",
        )
        assertEquals(
            "author:\"Neil Gaiman\" and tags:\"Fantasy\" and publisher:\"DC Comics\"",
            shelfQuery("", filters),
        )
    }

    @Test
    fun `a search and filters are joined with and`() {
        val filters = ShelfFilters(author = "Simon Spurrier")
        assertEquals("crossed and author:\"Simon Spurrier\"", shelfQuery("crossed", filters))
    }

    @Test
    fun `quotes in a name cannot break the expression`() {
        val filters = ShelfFilters(tag = "The \"Best\"")
        assertEquals("tags:\"The Best\"", shelfQuery("", filters))
    }

    @Test
    fun `the read filter is not sent to the server`() {
        val filters = ShelfFilters(read = ReadFilter.Unread)
        assertEquals("", shelfQuery("", filters))
        assertEquals(1, filters.activeCount)
    }

    @Test
    fun `filter count adds up`() {
        val filters = ShelfFilters(read = ReadFilter.Finished, author = "A", tag = "B")
        assertEquals(3, filters.activeCount)
        assertTrue(!filters.isEmpty)
        assertTrue(ShelfFilters().isEmpty)
    }

    @Test
    fun `cover sizes map to a grid width and a decode width`() {
        val small = CoverPreference.from(Settings(coverSize = "small", coverQuality = "full"))
        assertEquals(84, small.minWidthDp)
        assertEquals(300, small.decodeWidth)
        assertTrue(!small.thumbnail)

        val large = CoverPreference.from(Settings(coverSize = "large", coverQuality = "thumb"))
        assertEquals(132, large.minWidthDp)
        assertEquals(560, large.decodeWidth)
        assertTrue(large.thumbnail)

        val medium = CoverPreference.from(Settings())
        assertEquals(102, medium.minWidthDp)
        assertEquals(420, medium.decodeWidth)
    }
}

class ShelfSortTest {
    @Test
    fun `the sort menu lists every option once`() {
        val sorts = nz.mckenzie.stacks.ui.ShelfSort.all
        org.junit.Assert.assertEquals(5, sorts.size)
        org.junit.Assert.assertEquals("Published", nz.mckenzie.stacks.ui.ShelfSort.DatePublished.label)
        org.junit.Assert.assertTrue(sorts.all { it is nz.mckenzie.stacks.ui.ShelfSort })
    }
}
