package com.momentum.app.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.room.withTransaction
import com.google.gson.Gson
import com.momentum.app.data.db.MomentumDatabase
import com.momentum.app.data.model.*
import java.io.File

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
 */
data class BackupData(
    val version: Int = 1,
    val timestamp: String = DateUtils.today(),
    val projects: List<ProjectEntity> = emptyList(),
    val tasks: List<TaskEntity> = emptyList(),
    val logs: List<LogEntity> = emptyList(),
    val milestones: List<MilestoneEntity> = emptyList(),
    val tags: List<TagEntity> = emptyList(),
    val tagMappings: List<ProjectTagMap> = emptyList(),
    val timerSessions: List<TimerSessionEntity> = emptyList(),
    val settings: List<SettingsEntity> = emptyList(),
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

    /**
     * Deserializes a JSON string into [BackupData].
     *
     * @param json the JSON string to parse
     * @return the deserialized backup data
     */
    fun importFromJson(json: String): BackupData {
        return gson.fromJson(json, BackupData::class.java)
    }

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
        }
    }

    /**
     * Convenience method that builds backup data and serializes it to JSON in one step.
     *
     * @param db the Room database instance
     * @return the complete backup as a JSON string
     */
    suspend fun exportJson(db: MomentumDatabase): String {
        return exportToJson(buildBackupData(db))
    }

    /**
     * Convenience method that parses a JSON string and restores it into the database.
     *
     * @param db the Room database instance
     * @param jsonStr the JSON backup string to import
     */
    suspend fun importJson(db: MomentumDatabase, jsonStr: String) {
        val data = importFromJson(jsonStr)
        restoreBackupData(db, data)
    }

    /**
     * Exports all progress logs as a CSV string with columns:
     * project_id, project_name, date, amount, note, metric.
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
            sb.appendLine("${log.projectId},${projectName},${log.date},${log.amount},\"${log.note}\",${log.metric}")
        }
        return sb.toString()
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
