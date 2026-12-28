package com.momentum.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChecklistTest {

    @Test
    fun `round trips open and done items in order`() {
        val items = listOf(ChecklistItem("Passport", true), ChecklistItem("Adapter", false))
        val stored = Checklist.format(items)
        assertEquals("[x] Passport\n[ ] Adapter", stored)
        assertEquals(items, Checklist.parse(stored))
    }

    @Test
    fun `an empty string is an empty checklist`() {
        assertTrue(Checklist.parse("").isEmpty())
        assertEquals("", Checklist.format(emptyList()))
    }

    @Test
    fun `blank items are dropped and line breaks flattened`() {
        val stored = Checklist.format(listOf(ChecklistItem("  ", false), ChecklistItem("two\nlines", false)))
        assertEquals("[ ] two lines", stored)
    }

    @Test
    fun `a line without a marker is read as an open item`() {
        assertEquals(listOf(ChecklistItem("Loose line", false)), Checklist.parse("Loose line"))
    }

    @Test
    fun `text that looks like a marker further along is kept`() {
        val items = listOf(ChecklistItem("Write [x] in the box", false))
        assertEquals(items, Checklist.parse(Checklist.format(items)))
    }
}
