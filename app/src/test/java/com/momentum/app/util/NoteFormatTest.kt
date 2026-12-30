package com.momentum.app.util

import com.momentum.app.util.NoteFormat.Kind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NoteFormatTest {
    @Test
    fun `toggle adds a prefix to the cursor's line and moves the cursor with it`() {
        val edit = NoteFormat.toggle("one\ntwo\nthree", 5, Kind.BULLET)
        assertEquals("one\n- two\nthree", edit.text)
        assertEquals(7, edit.cursor)
    }

    @Test
    fun `toggle removes a prefix the line already has`() {
        assertEquals("one\ntwo", NoteFormat.toggle("one\n- two", 8, Kind.BULLET).text)
        assertEquals("Title", NoteFormat.toggle("# Title", 3, Kind.HEADING).text)
    }

    @Test
    fun `toggle swaps one kind for another`() {
        assertEquals("# two", NoteFormat.toggle("- two", 5, Kind.HEADING).text)
    }

    @Test
    fun `a numbered line follows the number above it`() {
        assertEquals("1. a\n2. b", NoteFormat.toggle("1. a\nb", 6, Kind.NUMBERED).text)
        assertEquals("1. a", NoteFormat.toggle("a", 0, Kind.NUMBERED).text)
    }

    @Test
    fun `enter at the end of a bullet starts the next one`() {
        val edit = NoteFormat.continueList("- milk", "- milk\n", 7)!!
        assertEquals("- milk\n- ", edit.text)
        assertEquals(9, edit.cursor)
    }

    @Test
    fun `enter in a numbered list counts on`() {
        assertEquals("2. b\n3. ", NoteFormat.continueList("2. b", "2. b\n", 5)!!.text)
    }

    @Test
    fun `enter on an empty bullet ends the list`() {
        val edit = NoteFormat.continueList("- a\n- ", "- a\n- \n", 7)!!
        assertEquals("- a\n", edit.text)
        assertEquals(4, edit.cursor)
    }

    @Test
    fun `other edits are left alone`() {
        assertNull(NoteFormat.continueList("plain", "plain\n", 6))
        assertNull(NoteFormat.continueList("- a", "- ab", 4))
        assertNull(NoteFormat.continueList("# Head", "# Head\n", 7))
    }

    @Test
    fun `preview drops heading marks and shows bullets as dots`() {
        assertEquals("Shopping\n\u2022 milk\n1. first\nplain", NoteFormat.preview("# Shopping\n- milk\n1. first\nplain"))
    }
}
