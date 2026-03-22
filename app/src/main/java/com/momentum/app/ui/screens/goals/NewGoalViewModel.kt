package com.momentum.app.ui.screens.goals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.momentum.app.data.model.ProjectEntity
import com.momentum.app.data.model.TagEntity
import com.momentum.app.data.repository.ProjectRepository
import com.momentum.app.data.repository.TagRepository
import com.momentum.app.util.Analytics
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

/**
 * ViewModel for the New Goal screen.
 * Handles persisting a newly created goal project to the repository
 * and managing tag selection.
 */
@HiltViewModel
class NewGoalViewModel @Inject constructor(
    private val projectRepo: ProjectRepository,
    private val tagRepo: TagRepository,
) : ViewModel() {

    /** All available tags, observed reactively. */
    val allTags: StateFlow<List<TagEntity>> = tagRepo.getAllTags()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Preset colors for auto-assigning to new tags. */
    private val presetColors = listOf(
        "#E88D9B", "#F0A868", "#F7D070", "#7EC8A0", "#6BBFE0",
        "#9B8FD9", "#D48FD6", "#E0826E", "#8FCACA", "#B0B0B0",
    )

    /** Persists a new goal project and links selected tags. */
    fun createGoalWithTags(project: ProjectEntity, selectedTagIds: Set<String>) {
        viewModelScope.launch {
            projectRepo.create(project)
            selectedTagIds.forEach { tagId ->
                tagRepo.addTagToProject(project.id, tagId)
            }
            Analytics.goalCreated(project.unit, project.deadline != null, project.totalTarget != null)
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
