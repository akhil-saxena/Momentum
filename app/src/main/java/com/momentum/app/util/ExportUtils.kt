package com.momentum.app.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.room.withTransaction
import com.google.gson.Gson
import com.momentum.app.data.db.MomentumDatabase
import com.momentum.app.data.model.*
import java.io.ByteArrayInputStream
import java.io.File
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import java.util.Base64

/**
 * Complete snapshot of all application data used for backup and restore operations.
 *
 * This data class is serialized to/from JSON by [ExportUtils] and represents every
 * entity table in the database. The [version] field allows future migration logic
 * when the backup format changes.
 *
 * @property version the backup format version for forward compatibility
 * @property timestamp the date when the backup was created
 * @property projects all goal/project entities
 * @property tasks all task entities
 * @property logs all progress log entries
 * @property milestones all milestone entities
 * @property tags all tag entities
 * @property tagMappings all project-to-tag mapping entries
 * @property timerSessions all timer session records
 * @property settings all user settings key-value pairs
 * @property habits all habits (format version 2 and later)
 * @property habitLogs each habit's per-day counts (format version 2 and later)
 * @property notes all notes (format version 2 and later)
 * @property journal all journal entries (format version 2 and later)
 * @property journalPhotos the photos those entries name, so they restore on another phone
 */
data class BackupData(
    val version: Int = ExportUtils.BACKUP_FORMAT_VERSION,
    val timestamp: String = DateUtils.today(),
    val projects: List<ProjectEntity> = emptyList(),
    val tasks: List<TaskEntity> = emptyList(),
    val logs: List<LogEntity> = emptyList(),
    val milestones: List<MilestoneEntity> = emptyList(),
    val tags: List<TagEntity> = emptyList(),
    val tagMappings: List<ProjectTagMap> = emptyList(),
    val timerSessions: List<TimerSessionEntity> = emptyList(),
    val settings: List<SettingsEntity> = emptyList(),
    val habits: List<HabitEntity> = emptyList(),
    val habitLogs: List<HabitLogEntity> = emptyList(),
    val notes: List<NoteEntity> = emptyList(),
    val journal: List<JournalEntryEntity> = emptyList(),
    /** Journal photos by file name, each a Base64 JPEG; absent from backups made without them. */
    val journalPhotos: Map<String, String> = emptyMap(),
)

/**
 * Utility object for exporting and importing application data in JSON and CSV formats.
 *
 * Supports full database backup/restore via JSON serialization with Gson, as well as
 * CSV export of progress logs for spreadsheet consumption. Also provides a share-file
 * helper that uses Android's [FileProvider] for safe file sharing via intents.
 */
object ExportUtils {

    private val gson = Gson()

    /**
     * Serializes [BackupData] to a JSON string.
     *
     * @param data the backup data to serialize
     * @return the JSON string representation
     */
    fun exportToJson(data: BackupData): String {
        return gson.toJson(data)
    }

    /** Thrown when a file selected for restore is not a recognisable Momentum backup. */
    class InvalidBackupException(message: String) : IllegalArgumentException(message)

    /**
     * Deserializes a JSON string into [BackupData].
     *
     * Gson ignores Kotlin nullability and default values: a blank file yields `null`, and any
     * unrelated JSON object yields a [BackupData] whose `List` fields are all `null`. Either
     * used to surface later as an opaque [NullPointerException] partway through a restore, so
     * both are rejected up front and the collections are normalised to empty lists.
     *
     * @param json the JSON string to parse
     * @return the deserialized backup data
     * @throws InvalidBackupException if the JSON is not a Momentum backup
     */
    fun importFromJson(json: String): BackupData {
        val parsed = try {
            gson.fromJson(json, BackupData::class.java)
        } catch (e: Exception) {
            throw InvalidBackupException("This file is not a Momentum backup.")
        } ?: throw InvalidBackupException("This file is empty.")

        @Suppress("USELESS_ELVIS") // Gson can leave non-null Kotlin fields null.
        val normalized = parsed.copy(
            projects = parsed.projects ?: emptyList(),
            // Gson builds objects without running Kotlin's defaults, so a text field added
            // after a backup was made arrives as null, and the database refuses null in a
            // required column. Every such field is given its default here. (Numbers are safe:
            // a missing one arrives as 0.) Add to this when adding a required text column.
            tasks = (parsed.tasks ?: emptyList()).map { it.copy(checklist = it.checklist ?: "") },
            logs = parsed.logs ?: emptyList(),
            milestones = parsed.milestones ?: emptyList(),
            tags = parsed.tags ?: emptyList(),
            tagMappings = parsed.tagMappings ?: emptyList(),
            timerSessions = parsed.timerSessions ?: emptyList(),
            settings = parsed.settings ?: emptyList(),
            // Absent from version 1 backups, which predate habits, notes and the journal.
            habits = parsed.habits ?: emptyList(),
            habitLogs = parsed.habitLogs ?: emptyList(),
            notes = (parsed.notes ?: emptyList()).map { it.copy(checklist = it.checklist ?: "") },
            journal = parsed.journal ?: emptyList(),
            journalPhotos = parsed.journalPhotos ?: emptyMap(),
        )

        val isEmpty = normalized.projects.isEmpty() && normalized.tasks.isEmpty() &&
            normalized.logs.isEmpty() && normalized.milestones.isEmpty() &&
            normalized.tags.isEmpty() && normalized.timerSessions.isEmpty() &&
            normalized.settings.isEmpty() && normalized.habits.isEmpty() &&
            normalized.notes.isEmpty() && normalized.journal.isEmpty()
        if (isEmpty) {
            throw InvalidBackupException("No Momentum data found in this file.")
        }
        if (normalized.version > BACKUP_FORMAT_VERSION) {
            throw InvalidBackupException(
                "This backup was made by a newer version of Momentum. Update the app, then try again.",
            )
        }
        return normalized
    }

    /**
     * Highest backup format version this build knows how to read, and the one it writes.
     * Version 2 added habits, notes and the journal; a version 1 backup still restores,
     * with none of those.
     */
    const val BACKUP_FORMAT_VERSION = 2

    /**
     * Reads all tables from the database and assembles a complete [BackupData] snapshot.
     *
     * @param db the Room database instance
     * @return a [BackupData] containing all application data
     */
    suspend fun buildBackupData(db: MomentumDatabase): BackupData {
        return BackupData(
            projects = db.projectDao().getAllProjects(),
            tasks = db.taskDao().getAll(),
            logs = db.logDao().getAll(),
            milestones = db.milestoneDao().getAll(),
            tags = db.tagDao().getAll(),
            tagMappings = db.tagDao().getAllMappings(),
            timerSessions = db.timerDao().getAll(),
            settings = db.settingsDao().getAll(),
            habits = db.habitDao().getAll(),
            habitLogs = db.habitDao().getAllLogs(),
            notes = db.noteDao().getAllNotes(),
            journal = db.noteDao().getAllEntries(),
        )
    }

    /**
     * Restores a [BackupData] snapshot into the database, replacing all existing data.
     *
     * Clears all tables first to avoid primary key conflicts, then upserts each entity.
     *
     * @param db the Room database instance
     * @param data the backup data to restore
     */
    suspend fun restoreBackupData(db: MomentumDatabase, data: BackupData) {
        db.withTransaction {
            // Clear all tables first to avoid conflicts
            db.clearAllTables()
            // Restore data — if any insert fails, the entire transaction rolls back
            data.projects.forEach { db.projectDao().upsert(it) }
            data.tasks.forEach { db.taskDao().upsert(it) }
            data.logs.forEach { db.logDao().upsert(it) }
            data.milestones.forEach { db.milestoneDao().upsert(it) }
            data.tags.forEach { db.tagDao().upsert(it) }
            data.tagMappings.forEach { db.tagDao().addTagMapping(it) }
            data.timerSessions.forEach { db.timerDao().insert(it) }
            data.settings.forEach { db.settingsDao().set(it) }
            data.habits.forEach { db.habitDao().upsert(it) }
            data.habitLogs.forEach { db.habitDao().upsertLog(it) }
            data.notes.forEach { db.noteDao().upsertNote(it) }
            data.journal.forEach { db.noteDao().upsertEntry(it) }
        }
    }

    /**
     * Convenience method that builds backup data and serializes it to JSON in one step.
     *
     * @param db the Room database instance
     * @param photoDir the journal's photo folder; when given, the photos go into the backup
     * @return the complete backup as a JSON string
     */
    suspend fun exportJson(db: MomentumDatabase, photoDir: File? = null): String {
        val data = buildBackupData(db)
        val photos = photoDir?.let { dir -> readPhotos(dir, photoNames(data)) }.orEmpty()
        return exportToJson(data.copy(journalPhotos = photos))
    }

    /** Every photo file a backup must carry: each journal entry's, and each note's. */
    internal fun photoNames(data: BackupData): List<String> =
        (data.journal.flatMap { PhotoList.parse(it.photo) } + data.notes.mapNotNull { it.photo }).distinct()

    /** Name of the data file inside a zipped backup, and the folder its photos sit in. */
    private const val ZIP_DATA = "backup.json"
    private const val ZIP_PHOTOS = "photos/"

    /** Whether these bytes are a zip archive rather than a JSON backup. */
    fun isZip(bytes: ByteArray): Boolean =
        bytes.size >= 4 && bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte()

    /**
     * Writes a backup as a zip: the data as `backup.json` and each journal photo as its own
     * file under `photos/`. Photos are streamed straight from disk, so a journal full of
     * pictures does not have to fit in memory the way it would inside the JSON.
     */
    suspend fun exportZip(db: MomentumDatabase, photoDir: File?, out: OutputStream) {
        val data = buildBackupData(db)
        writeZip(exportToJson(data), photoDir, photoNames(data), out)
    }

    internal fun writeZip(json: String, photoDir: File?, photoNames: List<String>, out: OutputStream) {
        ZipOutputStream(out).use { zip ->
            zip.putNextEntry(ZipEntry(ZIP_DATA))
            zip.write(json.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
            if (photoDir != null) {
                photoNames.distinct().forEach { name ->
                    val file = File(photoDir, File(name).name)
                    if (!file.isFile) return@forEach
                    zip.putNextEntry(ZipEntry(ZIP_PHOTOS + file.name))
                    file.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                }
            }
        }
    }

    /** The data file's text from a zipped backup. */
    internal fun readZipJson(bytes: ByteArray): String {
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (entry.name == ZIP_DATA) return zip.readBytes().toString(Charsets.UTF_8)
            }
        }
        throw InvalidBackupException("No Momentum data found in this file.")
    }

    /** Copies a zipped backup's photos into [dir]. Names are reduced to a bare file name first. */
    internal fun extractZipPhotos(bytes: ByteArray, dir: File) {
        dir.mkdirs()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (entry.isDirectory || !entry.name.startsWith(ZIP_PHOTOS)) continue
                val name = File(entry.name).name
                if (name.isNotEmpty()) File(dir, name).outputStream().use { zip.copyTo(it) }
            }
        }
    }

    /**
     * Restores a backup of either kind: a zip made by [exportZip], or a JSON file from an
     * earlier version (with or without photos inside it). Photos are written only once the
     * data has been restored.
     */
    suspend fun importBackup(db: MomentumDatabase, bytes: ByteArray, photoDir: File? = null) {
        if (!isZip(bytes)) {
            importJson(db, bytes.toString(Charsets.UTF_8), photoDir)
            return
        }
        restoreBackupData(db, importFromJson(readZipJson(bytes)))
        if (photoDir != null) extractZipPhotos(bytes, photoDir)
    }

    /** Reads the named photo files as Base64; a file that is missing is left out. */
    internal fun readPhotos(dir: File, names: List<String>): Map<String, String> =
        names.distinct().mapNotNull { name ->
            val file = File(dir, File(name).name)
            if (!file.isFile) return@mapNotNull null
            runCatching { name to Base64.getEncoder().encodeToString(file.readBytes()) }.getOrNull()
        }.toMap()

    /** Writes backed-up photos into [dir]. Names are reduced to a bare file name first. */
    internal fun writePhotos(dir: File, photos: Map<String, String>) {
        dir.mkdirs()
        photos.forEach { (name, encoded) ->
            runCatching { File(dir, File(name).name).writeBytes(Base64.getDecoder().decode(encoded)) }
        }
    }

    /**
     * Convenience method that parses a JSON string and restores it into the database.
     *
     * @param db the Room database instance
     * @param jsonStr the JSON backup string to import
     * @param photoDir the journal's photo folder; when given, backed-up photos are restored to it
     */
    suspend fun importJson(db: MomentumDatabase, jsonStr: String, photoDir: File? = null) {
        val data = importFromJson(jsonStr)
        restoreBackupData(db, data)
        if (photoDir != null) writePhotos(photoDir, data.journalPhotos)
    }

    /**
     * Exports all progress logs as a CSV string with columns:
     * project_id, project_name, date, amount, note, metric.
     *
     * Every field is escaped per RFC 4180 — goal names and notes are free text, and an
     * unescaped comma or quote in either used to shift or truncate the remaining columns.
     *
     * @param db the Room database instance
     * @return the CSV content as a string
     */
    suspend fun exportCsv(db: MomentumDatabase): String {
        val sb = StringBuilder()
        sb.appendLine("project_id,project_name,date,amount,note,metric")
        val projects = db.projectDao().getAllProjects()
        val logs = db.logDao().getAll()
        val projectMap = projects.associateBy { it.id }
        logs.forEach { log ->
            val projectName = projectMap[log.projectId]?.name ?: "Unknown"
            sb.appendLine(
                listOf(
                    log.projectId,
                    projectName,
                    log.date,
                    log.amount.toString(),
                    log.note,
                    log.metric,
                ).joinToString(",") { csvField(it) },
            )
        }
        return sb.toString()
    }

    /**
     * Escapes a value for CSV (RFC 4180): quotes fields containing commas, quotes or newlines
     * and doubles embedded quotes. A leading `=`, `+`, `-` or `@` is prefixed with an apostrophe
     * so spreadsheet apps treat it as text rather than a formula.
     */
    internal fun csvField(value: String): String {
        val safe = if (value.isNotEmpty() && value.first() in charArrayOf('=', '+', '-', '@')) "'$value" else value
        return if (safe.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) {
            "\"" + safe.replace("\"", "\"\"") + "\""
        } else {
            safe
        }
    }

    /**
     * Writes content to a temporary file in the cache directory and launches a share intent.
     *
     * @param context the context used for file operations and launching the share chooser
     * @param content the text content to share
     * @param filename the name of the temporary file (e.g., "backup.json")
     */
    fun shareFile(context: Context, content: String, filename: String) {
        val file = File(context.cacheDir, filename)
        file.writeText(content)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/*"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Export"))
    }
}
