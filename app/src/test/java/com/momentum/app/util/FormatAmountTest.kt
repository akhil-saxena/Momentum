package com.momentum.app.util

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatAmountTest {
    @Test
    fun `exactly one uses the singular`() = assertEquals("1 book", formatAmount(1.0, "books"))

    @Test
    fun `other amounts keep the plural`() {
        assertEquals("2 books", formatAmount(2.0, "books"))
        assertEquals("1.5 hours", formatAmount(1.5, "hours"))
        assertEquals("0 books", formatAmount(0.0, "books"))
    }

    @Test
    fun `units that are not simple plurals are left alone`() {
        assertEquals("1 km", formatAmount(1.0, "km"))
        assertEquals("1 class", formatAmount(1.0, "class"))
        assertEquals("1 ms", formatAmount(1.0, "ms"))
    }

    @Test
    fun `a blank unit leaves no trailing space`() = assertEquals("3", formatAmount(3.0, ""))
}
