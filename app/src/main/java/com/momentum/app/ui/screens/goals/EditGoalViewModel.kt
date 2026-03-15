package com.momentum.app.ui.screens.goals

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.momentum.app.data.model.ProjectEntity
import com.momentum.app.data.repository.ProjectRepository
import com.momentum.app.util.Analytics
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for the Edit Goal screen.
 * Loads an existing project by ID from [SavedStateHandle] and provides
 * update, archive, and delete operations.
 */
@HiltViewModel
class EditGoalViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val projectRepo: ProjectRepository,
) : ViewModel() {

    private val projectId: String = savedStateHandle["id"] ?: ""

    private val _project = MutableStateFlow<ProjectEntity?>(null)
    val project: StateFlow<ProjectEntity?> = _project.asStateFlow()

    init {
        viewModelScope.launch {
            _project.value = projectRepo.getById(projectId)
        }
    }

    /** Persists updated goal properties to the database. */
    fun updateGoal(project: ProjectEntity) {
        viewModelScope.launch {
            projectRepo.update(project)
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

    /** Permanently deletes the goal and all associated data. */
    fun deleteGoal() {
        viewModelScope.launch {
            projectRepo.delete(projectId)
            Analytics.goalDeleted()
        }
    }
}
