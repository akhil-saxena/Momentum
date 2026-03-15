package com.momentum.app.ui.screens.goals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.momentum.app.data.dao.MilestoneDao
import com.momentum.app.data.model.MilestoneEntity
import com.momentum.app.util.Analytics
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for the Add Milestone screen.
 * Handles persisting a new milestone entity to the database.
 */
@HiltViewModel
class AddMilestoneViewModel @Inject constructor(
    private val milestoneDao: MilestoneDao,
) : ViewModel() {

    /** Saves a new milestone to the database. */
    fun createMilestone(milestone: MilestoneEntity) {
        viewModelScope.launch {
            milestoneDao.upsert(milestone)
            Analytics.milestoneCreated()
        }
    }
}
