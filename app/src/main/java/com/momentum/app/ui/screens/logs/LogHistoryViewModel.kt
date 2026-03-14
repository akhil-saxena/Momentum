package com.momentum.app.ui.screens.logs

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.momentum.app.data.model.LogEntity
import com.momentum.app.data.model.ProjectEntity
import com.momentum.app.data.repository.LogRepository
import com.momentum.app.data.repository.ProjectRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LogHistoryViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val logRepo: LogRepository,
    private val projectRepo: ProjectRepository,
) : ViewModel() {

    private val projectId: String = savedStateHandle["projectId"] ?: ""

    private val _project = MutableStateFlow<ProjectEntity?>(null)
    val project: StateFlow<ProjectEntity?> = _project.asStateFlow()

    private val _logs = MutableStateFlow<List<LogEntity>>(emptyList())
    val logs: StateFlow<List<LogEntity>> = _logs.asStateFlow()

    private val _hasMore = MutableStateFlow(true)
    val hasMore: StateFlow<Boolean> = _hasMore.asStateFlow()

    private var currentPage = 0
    private val pageSize = 20

    init {
        viewModelScope.launch {
            _project.value = projectRepo.getById(projectId)
            loadMore()
        }
    }

    fun loadMore() {
        viewModelScope.launch {
            val page = logRepo.getLogsPaginated(projectId, currentPage, pageSize)
            if (page.size < pageSize) _hasMore.value = false
            _logs.value = _logs.value + page
            currentPage++
        }
    }

    fun editLog(id: String, amount: Double, note: String) {
        viewModelScope.launch {
            logRepo.updateLog(id, amount, note)
            refresh()
        }
    }

    fun deleteLog(id: String) {
        viewModelScope.launch {
            logRepo.deleteLog(id)
            refresh()
        }
    }

    fun batchAddLogs(projectId: String, entries: List<Pair<String, Double>>) {
        viewModelScope.launch {
            entries.forEach { (date, amount) ->
                logRepo.addLog(projectId, date, amount)
            }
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
