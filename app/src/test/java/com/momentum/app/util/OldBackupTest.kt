package com.momentum.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

/**
 * A backup written by an earlier version lacks the fields added since. Restoring it must fill
 * those in, not leave them null: a null in a column the database requires fails the restore.
 */
class OldBackupTest {
    private val v1 = """
        {"version":1,"timestamp":"2026-03-21",
         "projects":[{"id":"p1","name":"Run","icon":"activity","color":"#E88D9B","unit":"km","startDate":"2025-11-21","archived":0,"confettiShown":0,"createdAt":"2025-11-21"}],
         "tasks":[{"id":"t1","title":"Review flashcards","createdAt":"2026-03-01"}],
         "logs":[],"milestones":[],"tags":[],"tagMappings":[],"timerSessions":[],"settings":[]}
    """.trimIndent()

    @Test
    fun `fields added after version 1 are filled in on tasks and goals`() {
        val data = ExportUtils.importFromJson(v1)
        val task = data.tasks.single()
        assertNotNull(task.checklist)
        assertEquals("", task.checklist)
        assertEquals(0, task.priority)
        assertEquals(0, task.sortOrder)
        assertEquals(0, data.projects.single().sortOrder)
    }

    @Test
    fun `notes and habits from a backup without the newer fields are filled in`() {
        val json = """
            {"version":2,"projects":[],"tasks":[],"logs":[],"milestones":[],"tags":[],"tagMappings":[],"timerSessions":[],"settings":[],
             "habits":[{"id":"h1","name":"Walk","icon":"run","color":"#3FA066","days":127,"targetCount":1,"unit":"","startDate":"2026-01-01","createdAt":"2026-01-01"}],
             "habitLogs":[],
             "notes":[{"id":"n1","title":"A","body":"b","pinned":0,"createdAt":"2026-01-01","updatedAt":"2026-01-01T10:00"}],
             "journal":[{"date":"2026-01-01","body":"x","updatedAt":"t"}]}
        """.trimIndent()
        val data = ExportUtils.importFromJson(json)
        assertEquals("", data.notes.single().checklist)
        assertEquals(0, data.habits.single().sortOrder)
        assertEquals(null, data.journal.single().photo)
    }
}
