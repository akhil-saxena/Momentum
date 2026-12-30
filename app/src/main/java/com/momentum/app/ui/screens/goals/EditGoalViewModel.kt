package com.momentum.app.ui.screens.goals

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.momentum.app.data.model.ProjectEntity
import com.momentum.app.data.model.TagEntity
import com.momentum.app.data.repository.ProjectRepository
import com.momentum.app.data.repository.TagRepository
import com.momentum.app.util.Analytics
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

/**
 * ViewModel for the Edit Goal screen.
 * Loads an existing project by ID from [SavedStateHandle] and provides
 * update, archive, delete, and tag management operations.
 */
@HiltViewModel
class EditGoalViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val projectRepo: ProjectRepository,
    private val tagRepo: TagRepository,
) : ViewModel() {

    private val projectId: String = savedStateHandle["id"] ?: ""

    private val _project = MutableStateFlow<ProjectEntity?>(null)
    val project: StateFlow<ProjectEntity?> = _project.asStateFlow()

    /** All available tags, observed reactively. */
    val allTags: StateFlow<List<TagEntity>> = tagRepo.getAllTags()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Tag IDs currently linked to this goal. */
    private val _currentTagIds = MutableStateFlow<Set<String>>(emptySet())
    val currentTagIds: StateFlow<Set<String>> = _currentTagIds.asStateFlow()

    /** Preset colors for auto-assigning to new tags. */
    private val presetColors = listOf(
        "#E88D9B", "#F0A868", "#F7D070", "#7EC8A0", "#6BBFE0",
        "#9B8FD9", "#D48FD6", "#E0826E", "#8FCACA", "#B0B0B0",
    )

    init {
        viewModelScope.launch {
            _project.value = projectRepo.getById(projectId)
            _currentTagIds.value = tagRepo.getProjectTagIds(projectId).toSet()
        }
    }

    /** Persists updated goal properties and syncs tag associations. */
    fun updateGoalWithTags(project: ProjectEntity, selectedTagIds: Set<String>) {
        viewModelScope.launch {
            projectRepo.update(project)
            val existing = _currentTagIds.value
            // Remove tags that were deselected
            (existing - selectedTagIds).forEach { tagId ->
                tagRepo.removeTagFromProject(projectId, tagId)
            }
            // Add newly selected tags
            (selectedTagIds - existing).forEach { tagId ->
                tagRepo.addTagToProject(projectId, tagId)
            }
            Analytics.goalEdited()
        }
    }

    /** Archives the goal, hiding it from the active dashboard. */
    fun archiveGoal() {
        viewModelScope.launch {
            projectRepo.archive(projectId)
            Analytics.goalArchived()
        }
    }

    /**
     * Deletes the goal and all associated data, and offers for a few seconds to put it back.
     * This screen closes on delete, so the undo holds the repository and not this view model.
     */
    fun deleteGoal() {
        val repo = projectRepo
        viewModelScope.launch {
            val deleted = repo.deleteForUndo(projectId) ?: return@launch
            Analytics.goalDeleted()
            com.momentum.app.ui.components.UndoBar.show("Goal deleted") { repo.restore(deleted) }
        }
    }

    /** Creates a new tag with an auto-assigned color. */
    fun createTag(name: String, onCreated: (TagEntity) -> Unit) {
        viewModelScope.launch {
            val colorIndex = allTags.value.size % presetColors.size
            val tag = TagEntity(
                id = UUID.randomUUID().toString(),
                name = name.trim(),
                color = presetColors[colorIndex],
                createdAt = java.time.LocalDate.now().toString(),
            )
            tagRepo.upsert(tag)
            onCreated(tag)
        }
    }
}
