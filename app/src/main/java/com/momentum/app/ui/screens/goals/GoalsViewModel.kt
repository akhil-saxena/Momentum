package com.momentum.app.ui.screens.goals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.momentum.app.data.dao.SettingsDao
import com.momentum.app.data.model.*
import com.momentum.app.data.repository.ProjectRepository
import com.momentum.app.data.repository.TagRepository
import com.momentum.app.util.Analytics
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for the Goals dashboard screen.
 * Manages the list of active projects, tag-based filtering and project lifecycle
 * actions (archive, unarchive, delete).
 */
@HiltViewModel
class GoalsViewModel @Inject constructor(
    private val projectRepo: ProjectRepository,
    private val tagRepo: TagRepository,
    private val settingsDao: SettingsDao,
    private val widgetSync: com.momentum.app.widget.WidgetSync,
) : ViewModel() {

    private val _projects = MutableStateFlow<List<ProjectDashboardItem>>(emptyList())
    val projects: StateFlow<List<ProjectDashboardItem>> = _projects.asStateFlow()

    private val _tags = MutableStateFlow<List<TagEntity>>(emptyList())
    val tags: StateFlow<List<TagEntity>> = _tags.asStateFlow()

    private val _selectedTagId = MutableStateFlow<String?>(null)
    val selectedTagId: StateFlow<String?> = _selectedTagId.asStateFlow()

    private val _archivedProjects = MutableStateFlow<List<ProjectEntity>>(emptyList())
    val archivedProjects: StateFlow<List<ProjectEntity>> = _archivedProjects.asStateFlow()

    /** True until the first load finishes, so the empty state does not flash on launch. */
    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    /** Goal id to the ids of its tags. Held as state so the UI updates when it loads. */
    private val _tagMappings = MutableStateFlow<Map<String, List<String>>>(emptyMap())

    /** Goal id to the name of its first tag, for the pill on each goal card. */
    val firstTagNames: StateFlow<Map<String, String>> =
        combine(_tagMappings, _tags) { mappings, tags ->
            val namesById = tags.associate { it.id to it.name }
            mappings.mapNotNull { (projectId, tagIds) ->
                tagIds.firstNotNullOfOrNull { namesById[it] }?.let { projectId to it }
            }.toMap()
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val filteredProjects: StateFlow<List<ProjectDashboardItem>> =
        combine(_projects, _selectedTagId, _tagMappings) { projects, tagId, tagMappings ->
            if (tagId == null) projects
            else {
                val projectIds = tagMappings
                    .filter { it.value.contains(tagId) }
                    .keys
                projects.filter { it.project.id in projectIds }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _tipDismissed = MutableStateFlow(true)
    val tipDismissed: StateFlow<Boolean> = _tipDismissed.asStateFlow()

    init {
        refresh()
        // Goals also change away from this screen (a goal deleted from its edit screen, and
        // that delete undone), so follow the table. The first value is the load above.
        viewModelScope.launch {
            projectRepo.getActiveProjects().drop(1).collect { refresh() }
        }
        viewModelScope.launch {
            tagRepo.getAllTags().collect { _tags.value = it }
        }
        viewModelScope.launch {
            _tipDismissed.value = settingsDao.get("tip_goals_shown") != null
        }
    }

    /** Permanently dismisses the onboarding tip for the goals screen. */
    fun dismissTip() {
        _tipDismissed.value = true
        viewModelScope.launch {
            settingsDao.set(SettingsEntity("tip_goals_shown", "true"))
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

    /**
     * Deletes a project and all its associated data, and offers for a few seconds to put the
     * goal back with everything it had.
     */
    fun deleteProject(id: String) {
        viewModelScope.launch {
            val deleted = projectRepo.deleteForUndo(id) ?: return@launch
            Analytics.goalDeleted()
            refresh()
            com.momentum.app.ui.components.UndoBar.show("Goal deleted") {
                projectRepo.restore(deleted)
                refresh()
            }
        }
    }

    /** Swaps a dragged goal into another's place on screen; nothing is saved until [saveOrder]. */
    fun moveGoal(fromId: String, toId: String) {
        val list = _projects.value.toMutableList()
        val from = list.indexOfFirst { it.project.id == fromId }
        val to = list.indexOfFirst { it.project.id == toId }
        if (from < 0 || to < 0 || from == to) return
        list.add(to, list.removeAt(from))
        _projects.value = list
    }

    /** Keeps the order the list was dragged into. */
    fun saveOrder() {
        val ids = _projects.value.map { it.project.id }
        viewModelScope.launch { projectRepo.saveOrder(ids) }
    }

    /** Reloads goals, archived goals and tag mappings, then updates the widgets' data. */
    fun refresh() {
        viewModelScope.launch {
            _projects.value = projectRepo.getDashboard()
            _archivedProjects.value = projectRepo.getArchivedProjects()
            _tagMappings.value = tagRepo.getAllMappings()
                .groupBy({ it.projectId }, { it.tagId })
            _isLoading.value = false
            widgetSync.sync()
        }
    }
}
