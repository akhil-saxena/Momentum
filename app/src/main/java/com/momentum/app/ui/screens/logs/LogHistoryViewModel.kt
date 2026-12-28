package com.momentum.app.ui.screens.logs

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.momentum.app.data.model.LogEntity
import com.momentum.app.data.model.ProjectEntity
import com.momentum.app.data.repository.LogRepository
import com.momentum.app.data.repository.ProjectRepository
import com.momentum.app.util.Analytics
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** What a goal's logs add up to: the amount, how many entries, and on how many days. */
data class LogSummary(val total: Double = 0.0, val entries: Int = 0, val days: Int = 0)

/**
 * ViewModel for the Log History screen.
 * Manages paginated log loading, log editing, deletion with undo support,
 * and the associated project metadata.
 */
@HiltViewModel
class LogHistoryViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val logRepo: LogRepository,
    private val projectRepo: ProjectRepository,
    private val logDao: com.momentum.app.data.dao.LogDao,
) : ViewModel() {

    private val projectId: String = savedStateHandle["projectId"] ?: ""

    private val _project = MutableStateFlow<ProjectEntity?>(null)
    val project: StateFlow<ProjectEntity?> = _project.asStateFlow()

    private val _logs = MutableStateFlow<List<LogEntity>>(emptyList())
    val logs: StateFlow<List<LogEntity>> = _logs.asStateFlow()

    /** Totals over the goal's whole history, not just the pages loaded so far. */
    private val _summary = MutableStateFlow(LogSummary())
    val summary: StateFlow<LogSummary> = _summary.asStateFlow()

    private val _hasMore = MutableStateFlow(true)
    val hasMore: StateFlow<Boolean> = _hasMore.asStateFlow()

    private val _snackbarEvent = MutableSharedFlow<String>()
    val snackbarEvent: SharedFlow<String> = _snackbarEvent.asSharedFlow()

    private var _lastDeletedLog: LogEntity? = null

    private var currentPage = 0
    private val pageSize = 20

    init {
        viewModelScope.launch {
            _project.value = projectRepo.getById(projectId)
            loadMore()
        }
    }

    /** Loads the next page of logs and appends them to the current list. */
    fun loadMore() {
        viewModelScope.launch {
            if (currentPage == 0) {
                _summary.value = LogSummary(
                    total = logDao.getTotalLogged(projectId),
                    entries = logDao.getLogCount(projectId),
                    days = logDao.getLoggedDayCount(projectId),
                )
            }
            val page = logRepo.getLogsPaginated(projectId, currentPage, pageSize)
            if (page.size < pageSize) _hasMore.value = false
            val existingIds = _logs.value.map { it.id }.toSet()
            _logs.value = _logs.value + page.filter { it.id !in existingIds }
            currentPage++
        }
    }

    /** Updates a log entry's amount and note, then refreshes the list. */
    fun editLog(id: String, amount: Double, note: String) {
        viewModelScope.launch {
            logRepo.updateLog(id, amount, note)
            Analytics.logEdited()
            refresh()
        }
    }

    /** Deletes a log entry and emits a snackbar event for undo. */
    fun deleteLog(log: LogEntity) {
        _lastDeletedLog = log
        viewModelScope.launch {
            logRepo.deleteLog(log.id)
            Analytics.logDeleted()
            refresh()
            _snackbarEvent.emit("deleted")
        }
    }

    /** Re-inserts the last deleted log entry (undo action). */
    fun undoDelete() {
        val log = _lastDeletedLog ?: return
        viewModelScope.launch {
            logRepo.reInsertLog(log)
            _lastDeletedLog = null
            refresh()
        }
    }

    private fun refresh() {
        currentPage = 0
        _hasMore.value = true
        _logs.value = emptyList()
        loadMore()
    }
}
