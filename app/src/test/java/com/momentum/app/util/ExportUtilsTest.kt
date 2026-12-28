package com.momentum.app.util

import com.momentum.app.data.model.HabitEntity
import com.momentum.app.data.model.HabitLogEntity
import com.momentum.app.data.model.JournalEntryEntity
import com.momentum.app.data.model.NoteEntity
import com.momentum.app.data.model.ProjectEntity
import org.junit.Assert.*
import org.junit.Test

/**
 * Covers the pure serialization helpers in [ExportUtils] — CSV field escaping and the
 * validation applied to a JSON backup before it is allowed to replace the database.
 */
class ExportUtilsTest {

    // ── csvField ────────────────────────────────────────────────────────

    @Test
    fun `plain value is written unquoted`() {
        assertEquals("Reading", ExportUtils.csvField("Reading"))
    }

    @Test
    fun `value containing a comma is quoted`() {
        assertEquals("\"Read, then write\"", ExportUtils.csvField("Read, then write"))
    }

    @Test
    fun `embedded quotes are doubled`() {
        assertEquals("\"He said \"\"go\"\"\"", ExportUtils.csvField("He said \"go\""))
    }

    @Test
    fun `newlines force quoting`() {
        assertEquals("\"line one\nline two\"", ExportUtils.csvField("line one\nline two"))
    }

    @Test
    fun `formula prefixes are neutralized`() {
        assertEquals("'=SUM(A1:A9)", ExportUtils.csvField("=SUM(A1:A9)"))
        assertEquals("'@import", ExportUtils.csvField("@import"))
        // Still quoted when the neutralized value also contains a delimiter.
        assertEquals("\"'=a,b\"", ExportUtils.csvField("=a,b"))
    }

    @Test
    fun `empty value survives`() {
        assertEquals("", ExportUtils.csvField(""))
    }

    // ── importFromJson validation ───────────────────────────────────────

    @Test
    fun `blank json is rejected`() {
        assertThrows(ExportUtils.InvalidBackupException::class.java) {
            ExportUtils.importFromJson("")
        }
    }

    @Test
    fun `malformed json is rejected`() {
        assertThrows(ExportUtils.InvalidBackupException::class.java) {
            ExportUtils.importFromJson("{not json")
        }
    }

    @Test
    fun `unrelated json object is rejected rather than wiping the database`() {
        assertThrows(ExportUtils.InvalidBackupException::class.java) {
            ExportUtils.importFromJson("""{"hello":"world"}""")
        }
    }

    @Test
    fun `backup from a newer format version is rejected`() {
        val json = ExportUtils.exportToJson(
            BackupData(
                version = ExportUtils.BACKUP_FORMAT_VERSION + 1,
                projects = listOf(sampleProject),
            ),
        )
        assertThrows(ExportUtils.InvalidBackupException::class.java) {
            ExportUtils.importFromJson(json)
        }
    }

    @Test
    fun `round trips a real backup`() {
        val original = BackupData(projects = listOf(sampleProject))
        val restored = ExportUtils.importFromJson(ExportUtils.exportToJson(original))

        assertEquals(1, restored.projects.size)
        assertEquals("Reading", restored.projects.first().name)
        // Absent collections normalize to empty rather than staying null.
        assertTrue(restored.logs.isEmpty())
        assertTrue(restored.settings.isEmpty())
    }

    @Test
    fun `missing collections in an otherwise valid backup normalize to empty`() {
        val restored = ExportUtils.importFromJson(
            """{"version":1,"projects":[{"id":"p1","name":"Reading","createdAt":"2026-03-01"}]}""",
        )

        assertEquals(1, restored.projects.size)
        assertTrue(restored.tasks.isEmpty())
        assertTrue(restored.tagMappings.isEmpty())
        assertTrue(restored.timerSessions.isEmpty())
    }

    @Test
    fun `habits and their logs round trip`() {
        val habit = HabitEntity(id = "h1", name = "Walk", startDate = "2026-03-01", createdAt = "2026-03-01")
        val original = BackupData(
            habits = listOf(habit),
            habitLogs = listOf(HabitLogEntity("h1", "2026-03-02", 1)),
        )
        val restored = ExportUtils.importFromJson(ExportUtils.exportToJson(original))

        assertEquals(listOf(habit), restored.habits)
        assertEquals(1, restored.habitLogs.single().count)
    }

    @Test
    fun `notes and journal entries round trip`() {
        val note = NoteEntity(id = "n1", title = "List", body = "Milk", createdAt = "2026-03-01", updatedAt = "2026-03-01T09:00")
        val entry = JournalEntryEntity(date = "2026-03-01", body = "A good day", mood = 4, updatedAt = "2026-03-01T21:00")
        val restored = ExportUtils.importFromJson(
            ExportUtils.exportToJson(BackupData(notes = listOf(note), journal = listOf(entry))),
        )

        assertEquals(listOf(note), restored.notes)
        assertEquals(listOf(entry), restored.journal)
    }

    @Test
    fun `a version 1 backup, from before habits, restores with none`() {
        val restored = ExportUtils.importFromJson(
            """{"version":1,"projects":[{"id":"p1","name":"Reading","createdAt":"2026-03-01"}]}""",
        )

        assertTrue(restored.habits.isEmpty())
        assertTrue(restored.habitLogs.isEmpty())
        assertTrue(restored.notes.isEmpty())
        assertTrue(restored.journal.isEmpty())
    }

    private val sampleProject = ProjectEntity(
        id = "p1",
        name = "Reading",
        totalTarget = 100.0,
        startDate = "2026-03-01",
        deadline = "2026-03-31",
        unit = "pages",
        createdAt = "2026-03-01",
    )
    @Test
    fun `journal photos survive a backup and restore`() {
        val from = java.nio.file.Files.createTempDirectory("photos-from").toFile()
        val to = java.nio.file.Files.createTempDirectory("photos-to").toFile()
        val bytes = byteArrayOf(-1, -40, 1, 2, 3, 0, 127)
        java.io.File(from, "2026-03-01-1.jpg").writeBytes(bytes)

        val photos = ExportUtils.readPhotos(from, listOf("2026-03-01-1.jpg", "missing.jpg"))
        assertEquals(setOf("2026-03-01-1.jpg"), photos.keys)

        val entry = JournalEntryEntity("2026-03-01", "A good day", 4, "t", photo = "2026-03-01-1.jpg")
        val json = ExportUtils.exportToJson(BackupData(journal = listOf(entry), journalPhotos = photos))
        val restored = ExportUtils.importFromJson(json)
        ExportUtils.writePhotos(to, restored.journalPhotos)

        assertEquals("2026-03-01-1.jpg", restored.journal.single().photo)
        assertArrayEquals(bytes, java.io.File(to, "2026-03-01-1.jpg").readBytes())
    }

    @Test
    fun `a zipped backup carries the data and the photos as files`() {
        val from = java.nio.file.Files.createTempDirectory("zip-from").toFile()
        val to = java.nio.file.Files.createTempDirectory("zip-to").toFile()
        val bytes = ByteArray(5000) { (it % 251).toByte() }
        java.io.File(from, "2026-03-01-1.jpg").writeBytes(bytes)
        val entry = JournalEntryEntity("2026-03-01", "A good day", 4, "t", photo = "2026-03-01-1.jpg")
        val json = ExportUtils.exportToJson(BackupData(journal = listOf(entry)))

        val out = java.io.ByteArrayOutputStream()
        ExportUtils.writeZip(json, from, listOf("2026-03-01-1.jpg", "missing.jpg"), out)
        val zip = out.toByteArray()

        assertTrue(ExportUtils.isZip(zip))
        assertFalse(ExportUtils.isZip(json.toByteArray()))
        assertEquals(entry, ExportUtils.importFromJson(ExportUtils.readZipJson(zip)).journal.single())
        ExportUtils.extractZipPhotos(zip, to)
        assertArrayEquals(bytes, java.io.File(to, "2026-03-01-1.jpg").readBytes())
        assertEquals(1, to.listFiles()!!.size)
    }

    @Test
    fun `a zip entry cannot write outside the photo folder`() {
        val dir = java.nio.file.Files.createTempDirectory("zip-slip").toFile()
        val out = java.io.ByteArrayOutputStream()
        java.util.zip.ZipOutputStream(out).use { zip ->
            zip.putNextEntry(java.util.zip.ZipEntry("photos/../../escaped.jpg"))
            zip.write(byteArrayOf(1))
            zip.closeEntry()
        }
        ExportUtils.extractZipPhotos(out.toByteArray(), dir)
        assertFalse(java.io.File(dir.parentFile, "escaped.jpg").exists())
        assertTrue(java.io.File(dir, "escaped.jpg").exists())
    }

    @Test(expected = ExportUtils.InvalidBackupException::class)
    fun `a zip with no data file is refused`() {
        val out = java.io.ByteArrayOutputStream()
        java.util.zip.ZipOutputStream(out).use { zip ->
            zip.putNextEntry(java.util.zip.ZipEntry("something-else.txt"))
            zip.write(byteArrayOf(1))
            zip.closeEntry()
        }
        ExportUtils.readZipJson(out.toByteArray())
    }

    @Test
    fun `a photo name cannot write outside the photo folder`() {
        val dir = java.nio.file.Files.createTempDirectory("photos").toFile()
        val encoded = java.util.Base64.getEncoder().encodeToString(byteArrayOf(1))
        ExportUtils.writePhotos(dir, mapOf("../escaped.jpg" to encoded))
        assertFalse(java.io.File(dir.parentFile, "escaped.jpg").exists())
        assertTrue(java.io.File(dir, "escaped.jpg").exists())
    }

}
