package com.momentum.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.momentum.app.data.dao.ProjectDao
import com.momentum.app.data.repository.LogRepository
import com.momentum.app.util.Analytics
import com.momentum.app.util.DateUtils
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel for [QuickLogActivity] that loads the goal name/unit and submits a log entry.
 *
 * Uses Hilt assisted injection to receive the [goalId] at runtime from the widget intent.
 */
@HiltViewModel(assistedFactory = QuickLogViewModel.Factory::class)
class QuickLogViewModel @AssistedInject constructor(
    @Assisted private val goalId: String,
    private val projectDao: ProjectDao,
    private val logRepo: LogRepository,
) : ViewModel() {

    /** Hilt assisted factory for creating [QuickLogViewModel] with a runtime [goalId]. */
    @AssistedFactory
    interface Factory {
        /**
         * Creates a [QuickLogViewModel] bound to the specified goal.
         *
         * @param goalId the ID of the goal to log progress for
         * @return a new [QuickLogViewModel] instance
         */
        fun create(goalId: String): QuickLogViewModel
    }

    private val _goalName = MutableStateFlow("")
    val goalName: StateFlow<String> = _goalName.asStateFlow()

    private val _unit = MutableStateFlow("hours")
    val unit: StateFlow<String> = _unit.asStateFlow()

    init {
        viewModelScope.launch {
            val project = projectDao.getById(goalId)
            if (project != null) {
                _goalName.value = project.name
                _unit.value = project.unit
            }
        }
    }

    fun log(amount: Double) {
        viewModelScope.launch {
            logRepo.addLog(
                projectId = goalId,
                date = DateUtils.today(),
                amount = amount,
                note = "Quick log from widget",
                metric = _unit.value,
            )
            Analytics.progressLogged("widget")
            Analytics.widgetQuickLog()
        }
    }
}
