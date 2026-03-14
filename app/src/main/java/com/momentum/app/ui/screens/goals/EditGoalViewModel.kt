package com.momentum.app.ui.screens.goals

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.momentum.app.data.model.ProjectEntity
import com.momentum.app.data.repository.ProjectRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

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

    fun updateGoal(project: ProjectEntity) {
        viewModelScope.launch { projectRepo.update(project) }
    }

    fun duplicateGoal() {
        viewModelScope.launch { projectRepo.duplicate(projectId) }
    }

    fun archiveGoal() {
        viewModelScope.launch { projectRepo.archive(projectId) }
    }

    fun deleteGoal() {
        viewModelScope.launch { projectRepo.delete(projectId) }
    }
}
