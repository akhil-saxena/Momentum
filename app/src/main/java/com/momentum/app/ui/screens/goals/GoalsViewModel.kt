package com.momentum.app.ui.screens.goals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.momentum.app.data.model.ProjectDashboardItem
import com.momentum.app.data.model.ProjectEntity
import com.momentum.app.data.model.Quote
import com.momentum.app.data.model.TagEntity
import com.momentum.app.data.repository.ProjectRepository
import com.momentum.app.data.repository.TagRepository
import com.momentum.app.util.Analytics
import com.momentum.app.util.QuoteRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for the Goals dashboard screen.
 * Manages the list of active projects, tag-based filtering, daily motivational quotes,
 * and project lifecycle actions (archive, unarchive, delete).
 */
@HiltViewModel
class GoalsViewModel @Inject constructor(
    private val projectRepo: ProjectRepository,
    private val tagRepo: TagRepository,
    private val quoteRepo: QuoteRepository,
) : ViewModel() {

    private val _projects = MutableStateFlow<List<ProjectDashboardItem>>(emptyList())
    val projects: StateFlow<List<ProjectDashboardItem>> = _projects.asStateFlow()

    private val _tags = MutableStateFlow<List<TagEntity>>(emptyList())
    val tags: StateFlow<List<TagEntity>> = _tags.asStateFlow()

    private val _selectedTagId = MutableStateFlow<String?>(null)
    val selectedTagId: StateFlow<String?> = _selectedTagId.asStateFlow()

    private val _quote = MutableStateFlow<Quote?>(null)
    val quote: StateFlow<Quote?> = _quote.asStateFlow()

    private val _archivedProjects = MutableStateFlow<List<ProjectEntity>>(emptyList())
    val archivedProjects: StateFlow<List<ProjectEntity>> = _archivedProjects.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private var tagMappings: Map<String, List<String>> = emptyMap()

    val filteredProjects: StateFlow<List<ProjectDashboardItem>> =
        combine(_projects, _selectedTagId) { projects, tagId ->
            if (tagId == null) projects
            else {
                val projectIds = tagMappings
                    .filter { it.value.contains(tagId) }
                    .keys
                projects.filter { it.project.id in projectIds }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        refresh()
        viewModelScope.launch {
            tagRepo.getAllTags().collect { _tags.value = it }
        }
    }

    /** Filters the project list by tag. Pass null to clear the filter. */
    fun selectTag(tagId: String?) {
        _selectedTagId.value = tagId
    }

    /** Archives a project, hiding it from the dashboard. */
    fun archiveProject(id: String) {
        viewModelScope.launch {
            projectRepo.archive(id)
            Analytics.goalArchived()
            refresh()
        }
    }

    /** Restores a previously archived project back to the dashboard. */
    fun unarchiveProject(id: String) {
        viewModelScope.launch {
            projectRepo.unarchive(id)
            refresh()
        }
    }

    /** Permanently deletes a project and all its associated data. */
    fun deleteProject(id: String) {
        viewModelScope.launch {
            projectRepo.delete(id)
            Analytics.goalDeleted()
            refresh()
        }
    }

    /** Loads a new random motivational quote, avoiding the currently displayed one. */
    fun refreshQuote() {
        viewModelScope.launch {
            val current = _quote.value
            var newQuote = quoteRepo.getRandomQuote()
            // Ensure we never show the same quote
            var retries = 0
            while (newQuote.text == current?.text && retries < 5) {
                newQuote = quoteRepo.getRandomQuote()
                retries++
            }
            _quote.value = newQuote
        }
    }

    /** Full refresh: reloads data + quote in a single coroutine so isLoading stays true until both complete. */
    fun fullRefresh() {
        viewModelScope.launch {
            _isLoading.value = true
            // Refresh quote
            val current = _quote.value
            var newQuote = quoteRepo.getRandomQuote()
            var retries = 0
            while (newQuote.text == current?.text && retries < 5) {
                newQuote = quoteRepo.getRandomQuote()
                retries++
            }
            _quote.value = newQuote
            // Refresh data
            _projects.value = projectRepo.getDashboard()
            _archivedProjects.value = projectRepo.getArchivedProjects()
            tagMappings = tagRepo.getAllMappings()
                .groupBy({ it.projectId }, { it.tagId })
            _isLoading.value = false
        }
    }

    /** Reloads projects, tag mappings, and optionally the daily quote. */
    fun refresh(refreshQuote: Boolean = true) {
        viewModelScope.launch {
            _isLoading.value = true
            _projects.value = projectRepo.getDashboard()
            _archivedProjects.value = projectRepo.getArchivedProjects()
            tagMappings = tagRepo.getAllMappings()
                .groupBy({ it.projectId }, { it.tagId })
            if (refreshQuote && _quote.value == null) {
                _quote.value = quoteRepo.getDailyQuote()
            }
            _isLoading.value = false
        }
    }
}
