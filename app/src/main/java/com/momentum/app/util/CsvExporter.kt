package com.momentum.app.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.momentum.app.data.dao.LogDao
import com.momentum.app.data.dao.ProjectDao
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CsvExporter @Inject constructor(
    private val projectDao: ProjectDao,
    private val logDao: LogDao,
) {
    suspend fun exportToCsv(context: Context): Intent {
        val projects = projectDao.getAllProjects()
        val logs = logDao.getAll()

        val sb = StringBuilder()
        sb.appendLine("Goal,Date,Amount,Unit,Note")

        val projectMap = projects.associateBy { it.id }
        logs.sortedBy { it.date }.forEach { log ->
            val project = projectMap[log.projectId]
            val name = project?.name ?: "Unknown"
            val unit = project?.unit ?: "units"
            sb.appendLine(
                listOf(name, log.date, log.amount.toString(), unit, log.note)
                    .joinToString(",") { ExportUtils.csvField(it) },
            )
        }

        val file = File(context.cacheDir, "momentum_export.csv")
        file.writeText(sb.toString())

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Momentum Progress Export")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

}
