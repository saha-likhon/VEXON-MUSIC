package com.likhon.totomusic.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GreetingTextTest {

    // Rough Outfit bold metrics: average glyph ~0.52em wide.
    private fun measure(text: String): (Float) -> Int =
        { sizeSp -> (text.length * sizeSp * 0.52f).toInt() }

    // 360dp screen minus 40dp padding = 320dp greeting width (density 1).
    private val availablePx = 320

    @Test
    fun `short greeting keeps full size`() {
        assertEquals(28f, greetingFontSizeSp(availablePx, measureWidthPx = measure("Good morning"))!!, 0.01f)
    }

    @Test
    fun `Saha Likhon fits one line by shrinking, never ellipsis`() {
        val text = "Good afternoon, Saha Likhon"
        val size = greetingFontSizeSp(availablePx, measureWidthPx = measure(text))
        assertNotNull("full name must fit one line", size)
        assertTrue(size!! in 19f..28f)
        assertTrue(measure(text)(size) <= availablePx)
    }

    @Test
    fun `very long name returns null so caller wraps instead of truncating`() {
        val text = "Good afternoon, Rakesh Saha Likhon Chowdhury Rahman"
        assertNull(greetingFontSizeSp(availablePx, measureWidthPx = measure(text)))
    }

    @Test
    fun `narrow screen shrinks further but stays readable`() {
        val text = "Good morning, Saha Likhon"
        val size = greetingFontSizeSp(280, measureWidthPx = measure(text))
        assertNotNull(size)
        assertTrue(size!! >= 19f)
    }
}
