package com.momentum.app.ui.screens.review

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.momentum.app.data.dao.HabitDao
import com.momentum.app.data.dao.LogDao
import com.momentum.app.data.dao.NoteDao
import com.momentum.app.data.dao.ProjectDao
import com.momentum.app.data.dao.TaskDao
import com.momentum.app.engine.ReviewEngine
import com.momentum.app.engine.WeekReview
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

/** Backs the weekly review: gathers a week's tasks, goal logs, habits and journal. */
@HiltViewModel
class ReviewViewModel @Inject constructor(
    private val taskDao: TaskDao,
    private val projectDao: ProjectDao,
    private val logDao: LogDao,
    private val habitDao: HabitDao,
    private val noteDao: NoteDao,
) : ViewModel() {

    /** The review for the week last asked for; null while it loads. */
    private val _review = MutableStateFlow<WeekReview?>(null)
    val review: StateFlow<WeekReview?> = _review.asStateFlow()

    private var job: Job? = null

    /** Loads the week beginning on [start]. A newer request replaces one still in flight. */
    fun load(start: LocalDate) {
        job?.cancel()
        job = viewModelScope.launch {
            val from = start.minusDays(7).toString() // the week before too, for comparison
            val to = start.plusDays(6).toString()
            val goals = projectDao.getAllProjects().filter { it.archived == 0 }
            _review.value = ReviewEngine.build(
                start = start,
                today = LocalDate.now(),
                tasks = taskDao.getAll(),
                goalTotals = goals.associateWith { logDao.getDailyTotalsForRange(it.id, from, to) },
                habits = habitDao.getAll(),
                habitLogs = habitDao.getAllLogs(),
                journal = noteDao.getAllEntries(),
            )
        }
    }
}
