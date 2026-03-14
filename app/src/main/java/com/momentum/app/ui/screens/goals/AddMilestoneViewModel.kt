package com.momentum.app.ui.screens.goals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.momentum.app.data.dao.MilestoneDao
import com.momentum.app.data.model.MilestoneEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AddMilestoneViewModel @Inject constructor(
    private val milestoneDao: MilestoneDao,
) : ViewModel() {

    fun createMilestone(milestone: MilestoneEntity) {
        viewModelScope.launch {
            milestoneDao.upsert(milestone)
        }
    }
}
