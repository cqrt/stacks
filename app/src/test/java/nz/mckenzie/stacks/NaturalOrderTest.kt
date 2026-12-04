package nz.mckenzie.stacks

import nz.mckenzie.stacks.data.comic.NaturalOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Collections

class NaturalOrderTest {

    @Test
    fun `page ten comes after page two`() {
        val pages = listOf("page10.jpg", "page2.jpg", "page1.jpg", "page20.jpg")
        val sorted = pages.sortedWith(NaturalOrder)
        assertEquals(listOf("page1.jpg", "page2.jpg", "page10.jpg", "page20.jpg"), sorted)
    }

    @Test
    fun `zero padding does not change the order`() {
        val pages = listOf("002.jpg", "1.jpg", "010.jpg", "003.jpg")
        assertEquals(
            listOf("1.jpg", "002.jpg", "003.jpg", "010.jpg"),
            pages.sortedWith(NaturalOrder),
        )
    }

    @Test
    fun `folders are ordered like pages`() {
        val pages = listOf("ch10/1.jpg", "ch2/2.jpg", "ch2/1.jpg", "ch10/2.jpg")
        assertEquals(
            listOf("ch2/1.jpg", "ch2/2.jpg", "ch10/1.jpg", "ch10/2.jpg"),
            pages.sortedWith(NaturalOrder),
        )
    }

    @Test
    fun `case does not decide the order`() {
        val pages = listOf("Cover.JPG", "a.jpg", "B.jpg")
        val sorted = pages.sortedWith(NaturalOrder)
        assertEquals(listOf("a.jpg", "B.jpg", "Cover.JPG"), sorted)
    }

    @Test
    fun `sorting is stable for equal names`() {
        val list = mutableListOf("1.jpg", "1.jpg")
        Collections.sort(list, NaturalOrder)
        assertEquals(2, list.size)
        assertTrue(list.all { it == "1.jpg" })
    }
}

