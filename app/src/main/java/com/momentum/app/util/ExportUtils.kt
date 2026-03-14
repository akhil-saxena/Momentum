package com.momentum.app.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.momentum.app.data.db.MomentumDatabase
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

object ExportUtils {

    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }

    @Serializable
    data class ExportData(
        val projects: List<ProjectExport>,
        val logs: List<LogExport>,
        val tasks: List<TaskExport>,
        val milestones: List<MilestoneExport>,
        val tags: List<TagExport>,
    )

    @Serializable
    data class ProjectExport(
        val id: String, val name: String, val icon: String, val color: String,
        val totalTarget: Double?, val startDate: String?, val deadline: String?,
        val planningMode: String, val unit: String, val dailyTarget: Double,
        val restDays: String, val archived: Int, val createdAt: String,
    )

    @Serializable
    data class LogExport(
        val id: String, val projectId: String, val date: String,
        val amount: Double, val note: String, val metric: String, val createdAt: String,
    )

    @Serializable
    data class TaskExport(
        val id: String, val title: String, val dueDate: String?, val dueTime: String?,
        val goalId: String?, val completedAt: String?, val notes: String?, val createdAt: String,
    )

    @Serializable
    data class MilestoneExport(
        val id: String, val projectId: String, val name: String, val date: String,
        val targetPercent: Double?, val targetUnits: Double?, val status: String,
    )

    @Serializable
    data class TagExport(val id: String, val name: String, val color: String, val createdAt: String)

    suspend fun exportJson(db: MomentumDatabase): String {
        val projects = db.projectDao().getAllProjects().map {
            ProjectExport(it.id, it.name, it.icon, it.color, it.totalTarget, it.startDate,
                it.deadline, it.planningMode, it.unit, it.dailyTarget, it.restDays, it.archived, it.createdAt)
        }
        val data = ExportData(
            projects = projects,
            logs = emptyList(), // TODO: add bulk query
            tasks = emptyList(),
            milestones = emptyList(),
            tags = emptyList(),
        )
        return json.encodeToString(data)
    }

    suspend fun exportCsv(db: MomentumDatabase): String {
        val sb = StringBuilder()
        sb.appendLine("project_id,project_name,date,amount,note,metric")
        // TODO: add bulk log query for CSV export
        return sb.toString()
    }

    suspend fun importJson(db: MomentumDatabase, jsonStr: String) {
        val data = json.decodeFromString<ExportData>(jsonStr)
        data.projects.forEach { p ->
            db.projectDao().upsert(
                com.momentum.app.data.model.ProjectEntity(
                    id = p.id, name = p.name, icon = p.icon, color = p.color,
                    totalTarget = p.totalTarget, startDate = p.startDate, deadline = p.deadline,
                    planningMode = p.planningMode, unit = p.unit, dailyTarget = p.dailyTarget,
                    restDays = p.restDays, archived = p.archived, createdAt = p.createdAt,
                )
            )
        }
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
