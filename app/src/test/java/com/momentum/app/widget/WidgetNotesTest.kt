package com.momentum.app.widget

import com.momentum.app.data.model.NoteEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetNotesTest {
    private fun note(id: String, title: String, body: String, pinned: Int = 0, updated: String = "2026-12-01T10:00", checklist: String = "") =
        NoteEntity(id = id, title = title, body = body, pinned = pinned, createdAt = "2026-12-01", updatedAt = updated, checklist = checklist)

    @Test
    fun `pinned notes lead, then the most recently changed`() {
        val rows = WidgetSync.noteRows(
            listOf(
                note("old", "Old", "x", updated = "2026-12-01T10:00"),
                note("new", "New", "x", updated = "2026-12-20T10:00"),
                note("pin", "Pinned", "x", pinned = 1, updated = "2026-11-01T10:00"),
            ),
        )
        assertEquals(listOf("pin", "new", "old"), rows.map { it.id })
    }

    @Test
    fun `an untitled note takes its first line as the title and the rest as the preview`() {
        val row = WidgetSync.noteRows(listOf(note("a", "", "Ask the landlord\n\nabout the boiler"))).single()
        assertEquals("Ask the landlord", row.title)
        assertEquals("about the boiler", row.preview)
    }

    @Test
    fun `a titled note previews its text on one line and shows checklist progress`() {
        val row = WidgetSync.noteRows(
            listOf(note("a", "Packing", "Carry-on only.\nCheck the weather.", checklist = "[x] Passport\n[ ] Adapter")),
        ).single()
        assertEquals("Packing", row.title)
        assertEquals("Carry-on only. Check the weather.", row.preview)
        assertEquals("1/2", row.detail)
    }
}
