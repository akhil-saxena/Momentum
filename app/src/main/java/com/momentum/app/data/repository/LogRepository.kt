package com.momentum.app.data.repository

import com.momentum.app.data.dao.LogDao
import com.momentum.app.data.model.LogEntity
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LogRepository @Inject constructor(
    private val logDao: LogDao,
) {
    private val dateFmt = DateTimeFormatter.ISO_LOCAL_DATE

    suspend fun addLog(
        projectId: String,
        date: String,
        amount: Double,
        note: String = "",
        metric: String = "",
    ) {
        val now = LocalDate.now().format(dateFmt)
        logDao.upsert(
            LogEntity(
                id = UUID.randomUUID().toString(),
                projectId = projectId,
                date = date,
                amount = amount,
                note = note,
                metric = metric,
                createdAt = now,
            )
        )
    }

    suspend fun updateLog(id: String, amount: Double, note: String) {
        val now = LocalDate.now().format(dateFmt)
        logDao.updateLog(id, amount, note, now)
    }

    suspend fun deleteLog(id: String) = logDao.delete(id)

    suspend fun reInsertLog(log: LogEntity) {
        logDao.upsert(log)
    }

    suspend fun getLogsPaginated(
        projectId: String,
        page: Int,
        pageSize: Int = 20,
    ): List<LogEntity> = logDao.getLogsPaginated(projectId, pageSize, page * pageSize)

    suspend fun getLogsForDate(projectId: String, date: String): List<LogEntity> =
        logDao.getLogsForDate(projectId, date)

    suspend fun batchAddLogs(entries: List<LogEntity>) = logDao.insertAll(entries)

    suspend fun getLogCount(projectId: String): Int = logDao.getLogCount(projectId)
}
