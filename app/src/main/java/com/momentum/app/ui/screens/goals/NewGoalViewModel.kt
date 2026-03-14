package com.momentum.app.ui.screens.goals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.momentum.app.data.model.ProjectEntity
import com.momentum.app.data.repository.ProjectRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class NewGoalViewModel @Inject constructor(
    private val projectRepo: ProjectRepository,
) : ViewModel() {

    fun createGoal(project: ProjectEntity) {
        viewModelScope.launch {
            projectRepo.create(project)
        }
    }
}
