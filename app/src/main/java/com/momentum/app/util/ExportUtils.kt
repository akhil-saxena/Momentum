package com.momentum.app.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.google.gson.Gson
import com.momentum.app.data.db.MomentumDatabase
import com.momentum.app.data.model.*
import java.io.File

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

object ExportUtils {

    private val gson = Gson()

    fun exportToJson(data: BackupData): String {
        return gson.toJson(data)
    }

    fun importFromJson(json: String): BackupData {
        return gson.fromJson(json, BackupData::class.java)
    }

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

    suspend fun restoreBackupData(db: MomentumDatabase, data: BackupData) {
        // Clear all tables first to avoid conflicts
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { db.clearAllTables() }
        // Restore data
        data.projects.forEach { db.projectDao().upsert(it) }
        data.tasks.forEach { db.taskDao().upsert(it) }
        data.logs.forEach { db.logDao().upsert(it) }
        data.milestones.forEach { db.milestoneDao().upsert(it) }
        data.tags.forEach { db.tagDao().upsert(it) }
        data.tagMappings.forEach { db.tagDao().addTagMapping(it) }
        data.timerSessions.forEach { db.timerDao().insert(it) }
        data.settings.forEach { db.settingsDao().set(it) }
    }

    suspend fun exportJson(db: MomentumDatabase): String {
        return exportToJson(buildBackupData(db))
    }

    suspend fun importJson(db: MomentumDatabase, jsonStr: String) {
        val data = importFromJson(jsonStr)
        restoreBackupData(db, data)
    }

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
