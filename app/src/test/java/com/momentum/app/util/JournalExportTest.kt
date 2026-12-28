package com.momentum.app.util

import com.momentum.app.data.model.JournalEntryEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class JournalExportTest {
    @Test
    fun `text export lists days oldest first with their mood`() {
        Locale.setDefault(Locale.UK)
        val text = JournalExport.toText(
            listOf(
                JournalEntryEntity("2026-12-29", "Second day.", 4, "t"),
                JournalEntryEntity("2026-12-28", "  First day.  ", null, "t", photo = "a.jpg"),
            ),
        )
        assertEquals(
            """
            Journal
            2 entries

            Monday, 28 December 2026
            First day.
            [Photo]

            Tuesday, 29 December 2026 · Good
            Second day.

            """.trimIndent(),
            text,
        )
    }

    @Test
    fun `a day with only a mood still gets its heading`() {
        Locale.setDefault(Locale.UK)
        val text = JournalExport.toText(listOf(JournalEntryEntity("2026-12-29", "", 2, "t")))
        assertTrue(text.contains("1 entry"))
        assertTrue(text.trimEnd().endsWith("Tuesday, 29 December 2026 · Low"))
    }
}
