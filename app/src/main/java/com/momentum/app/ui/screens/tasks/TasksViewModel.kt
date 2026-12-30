package com.momentum.app.ui.screens.tasks

import com.momentum.app.util.TaskOrder
import com.momentum.app.util.TaskReschedule
import com.momentum.app.ui.components.UndoBar
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.momentum.app.data.dao.SettingsDao
import com.momentum.app.data.model.ProjectEntity
import com.momentum.app.data.model.SettingsEntity
import com.momentum.app.data.model.TaskEntity
import com.momentum.app.data.model.TaskWithGoal
import com.momentum.app.data.repository.ProjectRepository
import com.momentum.app.data.repository.TaskRepository
import com.momentum.app.ui.sound.SoundManager
import com.momentum.app.util.Analytics
import com.momentum.app.util.DateUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

/**
 * ViewModel for the Tasks tab.
 * Manages active and archived task lists, task creation with recurrence support,
 * completion toggling, archiving, and deletion. Tasks are sorted by completion
 * status and due-date urgency.
 */
@HiltViewModel
class TasksViewModel @Inject constructor(
    private val taskRepo: TaskRepository,
    private val projectRepo: ProjectRepository,
    val soundManager: SoundManager,
    private val settingsDao: SettingsDao,
    private val widgetSync: com.momentum.app.widget.WidgetSync,
) : ViewModel() {

    private val _goals = MutableStateFlow<List<ProjectEntity>>(emptyList())
    val goals: StateFlow<List<ProjectEntity>> = _goals.asStateFlow()

    /**
     * Swaps a dragged task into another's place in the list on screen. Nothing is saved
     * until [saveOrder], so the cards can keep changing places while the drag goes on.
     */
    fun moveTask(fromId: String, toId: String) {
        val list = _tasks.value.toMutableList()
        val from = list.indexOfFirst { it.task.id == fromId }
        val to = list.indexOfFirst { it.task.id == toId }
        if (from < 0 || to < 0 || from == to) return
        list.add(to, list.removeAt(from))
        _tasks.value = list
    }

    /** The task [id] can change places with one step up or down, or null at the end of its run. */
    fun neighbourOf(id: String, up: Boolean): String? =
        TaskOrder.neighbour(_tasks.value.map { it.task }, id, up, DateUtils.today())?.id

    /** Moves a task one place up or down among the tasks it can be ordered with, and saves. */
    fun moveTaskBy(id: String, up: Boolean) {
        val other = neighbourOf(id, up) ?: return
        moveTask(id, other)
        saveOrder()
    }

    /**
     * Keeps the order the list was dragged into. Overdue, today and later tasks stay in
     * their groups and important tasks stay first, so a task dropped outside its own group
     * goes back to it.
     */
    fun saveOrder() {
        val ids = _tasks.value.map { it.task.id }
        viewModelScope.launch { taskRepo.saveOrder(ids) }
    }

    private val _tasks = MutableStateFlow<List<TaskWithGoal>>(emptyList())
    val tasks: StateFlow<List<TaskWithGoal>> = _tasks.asStateFlow()

    private val _archivedTasks = MutableStateFlow<List<TaskWithGoal>>(emptyList())
    val archivedTasks: StateFlow<List<TaskWithGoal>> = _archivedTasks.asStateFlow()

    private val _tasksForDate = MutableStateFlow<List<TaskWithGoal>>(emptyList())
    val tasksForDate: StateFlow<List<TaskWithGoal>> = _tasksForDate.asStateFlow()

    fun loadTasksForDate(date: String?) {
        if (date == null) { _tasksForDate.value = emptyList(); return }
        viewModelScope.launch {
            val dateTasks = taskRepo.getTasksDueOn(date)
            _tasksForDate.value = dateTasks.map { it.toTaskWithGoal() }
        }
    }

    private var projectMap: Map<String, ProjectEntity> = emptyMap()
    private var tasksJob: kotlinx.coroutines.Job? = null
    private var archivedJob: kotlinx.coroutines.Job? = null

    private val _tipDismissed = MutableStateFlow(true)
    val tipDismissed: StateFlow<Boolean> = _tipDismissed.asStateFlow()

    init {
        viewModelScope.launch {
            projectRepo.getActiveProjects().collect { projects ->
                _goals.value = projects
                projectMap = projects.associateBy { it.id }
                loadTasks()
            }
        }
        viewModelScope.launch {
            _tipDismissed.value = settingsDao.get("tip_tasks_shown") != null
        }
    }

    /** Permanently dismisses the onboarding tip for the tasks screen. */
    fun dismissTip() {
        _tipDismissed.value = true
        viewModelScope.launch {
            settingsDao.set(SettingsEntity("tip_tasks_shown", "true"))
        }
    }

    fun refresh() { loadTasks() }

    private fun loadTasks() {
        tasksJob?.cancel()
        archivedJob?.cancel()

        val today = DateUtils.today()
        tasksJob = viewModelScope.launch {
            taskRepo.getActiveAndCompletedToday(today).collect { tasks ->
                _tasks.value = tasks.sortedWith(TaskOrder.comparator(today)).map { it.toTaskWithGoal() }
                widgetSync.sync()
            }
        }
        archivedJob = viewModelScope.launch {
            taskRepo.getArchivedTasks().collect { tasks ->
                _archivedTasks.value = tasks.map { it.toTaskWithGoal() }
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

    /** Creates a new task with optional due date, time, goal link, notes, and recurrence. */
    fun createTask(
        title: String,
        dueDate: String?,
        dueTime: String?,
        goalId: String?,
        notes: String?,
        recurring: String? = null,
        important: Boolean = false,
        checklist: String = "",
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
                    priority = if (important) 1 else 0,
                    checklist = checklist,
                    createdAt = DateUtils.today(),
                )
            )
            Analytics.taskCreated(goalId != null, recurring != null)
        }
    }

    /** Event emitted after toggling, carrying the message to show. */
    private val _toggleEvent = MutableSharedFlow<ToggleResult>()
    val toggleEvent: SharedFlow<ToggleResult> = _toggleEvent.asSharedFlow()

    data class ToggleResult(val completed: Boolean)

    /** Toggles a task between completed and incomplete, handling recurrence on completion. */
    fun toggleTask(id: String, isCompleted: Boolean) {
        viewModelScope.launch {
            // Read current state from DB to avoid race with stale UI
            val task = taskRepo.getById(id) ?: return@launch
            val actuallyCompleted = task.completedAt != null
            if (actuallyCompleted) {
                taskRepo.uncomplete(id)
                _toggleEvent.emit(ToggleResult(completed = false))
            } else {
                taskRepo.completeWithRecurrence(id)
                Analytics.taskCompleted()
                _toggleEvent.emit(ToggleResult(completed = true))
            }
        }
    }

    private val _archiveEvent = MutableSharedFlow<Unit>()
    val archiveEvent: SharedFlow<Unit> = _archiveEvent.asSharedFlow()

    fun archiveTask(id: String) {
        viewModelScope.launch {
            taskRepo.archive(id)
            _archiveEvent.emit(Unit)
        }
    }

    fun unarchiveTask(id: String) {
        viewModelScope.launch { taskRepo.unarchive(id) }
    }

    /** Moves a task to a different goal, or unlinks it if goalId is null. */
    fun moveTaskToGoal(taskId: String, goalId: String?) {
        viewModelScope.launch { taskRepo.updateGoalId(taskId, goalId) }
    }

    /** Archives completed tasks. If goalFilter is set, only archives tasks linked to that goal. */
    fun archiveCompleted(goalFilter: String? = null) {
        viewModelScope.launch {
            if (goalFilter != null) {
                // Archive only completed tasks for this goal
                val tasks = _tasks.value.filter { it.task.completedAt != null && it.task.goalId == goalFilter }
                tasks.forEach { taskRepo.archive(it.task.id) }
            } else {
                taskRepo.archiveAllCompleted()
            }
        }
    }

    /** Deletes a task, and offers for a few seconds to put it back exactly as it was. */
    fun deleteTask(id: String) {
        val repo = taskRepo
        viewModelScope.launch {
            val deleted = repo.deleteForUndo(id) ?: return@launch
            Analytics.taskDeleted()
            UndoBar.show("Task deleted") { repo.restore(listOf(deleted)) }
        }
    }

    /**
     * Moves tasks to today, or to tomorrow, keeping each one's time; the move can be undone
     * for a few seconds. Used for one task from its menu and for every overdue task at once.
     */
    fun rescheduleTasks(ids: List<String>, toTomorrow: Boolean = false) {
        val repo = taskRepo
        viewModelScope.launch {
            val today = DateUtils.today()
            val before = repo.moveToDate(ids, if (toTomorrow) TaskReschedule.tomorrow(today) else today)
            if (before.isEmpty()) return@launch
            UndoBar.show(TaskReschedule.movedMessage(before.size, toTomorrow)) { repo.restore(before) }
        }
    }

    /** Updates an existing task's fields (title, due date, goal link, notes, recurrence). */
    fun updateTask(task: TaskEntity) {
        viewModelScope.launch { taskRepo.update(task) }
    }
}
