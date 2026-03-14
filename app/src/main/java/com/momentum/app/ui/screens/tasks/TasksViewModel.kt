package com.momentum.app.ui.screens.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.momentum.app.data.model.ProjectEntity
import com.momentum.app.data.model.TaskEntity
import com.momentum.app.data.model.TaskWithGoal
import com.momentum.app.data.repository.ProjectRepository
import com.momentum.app.data.repository.TaskRepository
import com.momentum.app.util.DateUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class TasksViewModel @Inject constructor(
    private val taskRepo: TaskRepository,
    private val projectRepo: ProjectRepository,
) : ViewModel() {

    private val _goals = MutableStateFlow<List<ProjectEntity>>(emptyList())
    val goals: StateFlow<List<ProjectEntity>> = _goals.asStateFlow()

    private val _activeTasks = MutableStateFlow<List<TaskWithGoal>>(emptyList())
    val activeTasks: StateFlow<List<TaskWithGoal>> = _activeTasks.asStateFlow()

    private val _completedTasks = MutableStateFlow<List<TaskWithGoal>>(emptyList())
    val completedTasks: StateFlow<List<TaskWithGoal>> = _completedTasks.asStateFlow()

    private val _upcomingTasks = MutableStateFlow<List<TaskWithGoal>>(emptyList())
    val upcomingTasks: StateFlow<List<TaskWithGoal>> = _upcomingTasks.asStateFlow()

    private var projectMap: Map<String, ProjectEntity> = emptyMap()

    init {
        viewModelScope.launch {
            projectRepo.getActiveProjects().collect { projects ->
                _goals.value = projects
                projectMap = projects.associateBy { it.id }
                loadTasks()
            }
        }
    }

    private fun loadTasks() {
        viewModelScope.launch {
            val today = DateUtils.today()

            taskRepo.getActiveTasks().collect { tasks ->
                val active = mutableListOf<TaskWithGoal>()
                val upcoming = mutableListOf<TaskWithGoal>()

                tasks.forEach { task ->
                    val twg = task.toTaskWithGoal()
                    if (task.dueDate != null && DateUtils.isAfter(task.dueDate, today)) {
                        upcoming.add(twg)
                    } else {
                        active.add(twg)
                    }
                }

                _activeTasks.value = active
                _upcomingTasks.value = upcoming

                // Load completed (last 7 days)
                val weekAgo = DateUtils.addDays(today, -7)
                val recentCompleted = taskRepo.getCompletedForDateRange(weekAgo, today)
                _completedTasks.value = recentCompleted.map { it.toTaskWithGoal() }
            }
        }
    }

    private fun TaskEntity.toTaskWithGoal(): TaskWithGoal {
        val goal = goalId?.let { projectMap[it] }
        return TaskWithGoal(
            task = this,
            goalName = goal?.name,
            goalColor = goal?.color,
        )
    }

    fun createTask(
        title: String,
        dueDate: String?,
        dueTime: String?,
        goalId: String?,
        notes: String?,
        recurring: String? = null,
    ) {
        viewModelScope.launch {
            taskRepo.create(
                TaskEntity(
                    id = UUID.randomUUID().toString(),
                    title = title,
                    dueDate = dueDate,
                    dueTime = dueTime,
                    goalId = goalId,
                    notes = notes,
                    recurring = recurring,
                    createdAt = DateUtils.today(),
                )
            )
        }
    }

    fun completeTask(id: String) {
        viewModelScope.launch { taskRepo.completeWithRecurrence(id) }
    }

    fun uncompleteTask(id: String) {
        viewModelScope.launch { taskRepo.uncomplete(id) }
    }

    fun deleteTask(id: String) {
        viewModelScope.launch { taskRepo.delete(id) }
    }

    fun updateTask(task: TaskEntity) {
        viewModelScope.launch { taskRepo.update(task) }
    }
}
