package com.momentum.app.ui.screens.goals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.momentum.app.data.model.ProjectEntity
import com.momentum.app.data.repository.ProjectRepository
import com.momentum.app.util.Analytics
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for the New Goal screen.
 * Handles persisting a newly created goal project to the repository.
 */
@HiltViewModel
class NewGoalViewModel @Inject constructor(
    private val projectRepo: ProjectRepository,
) : ViewModel() {

    /** Persists a new goal project to the database. */
    fun createGoal(project: ProjectEntity) {
        viewModelScope.launch {
            projectRepo.create(project)
            Analytics.goalCreated(project.unit, project.deadline != null, project.totalTarget != null)
        }
    }
}
