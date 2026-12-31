package com.momentum.app.ui.screens.today

import kotlinx.coroutines.flow.flatMapLatest
import com.momentum.app.data.model.JournalEntryEntity
import com.momentum.app.data.repository.NoteRepository
import java.time.LocalDate
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.combine
import com.momentum.app.ui.screens.habits.buildHabitItem
import com.momentum.app.ui.screens.habits.HabitItem
import com.momentum.app.engine.HabitEngine
import com.momentum.app.data.model.HabitEntity
import com.momentum.app.data.repository.HabitRepository
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.momentum.app.data.model.ProjectDashboardItem
import com.momentum.app.data.model.ProjectEntity
import com.momentum.app.data.model.TaskEntity
import com.momentum.app.data.model.TaskWithGoal
import com.momentum.app.data.repository.LogRepository
import com.momentum.app.data.repository.ProjectRepository
import com.momentum.app.data.repository.TaskRepository
import com.momentum.app.util.Analytics
import com.momentum.app.util.DateUtils
import com.momentum.app.util.TaskReschedule
import com.momentum.app.ui.components.UndoBar
import com.momentum.app.util.TimeOfDay
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

/**
 * ViewModel for the Today tab: one day's tasks and goals in a single list.
 *
 * For the current day the task list also carries overdue, still-open tasks so nothing
 * silently falls off the plan. Other days show only what is due on that date.
 */
@HiltViewModel
class TodayViewModel @Inject constructor(
    private val taskRepo: TaskRepository,
    private val projectRepo: ProjectRepository,
    private val logRepo: LogRepository,
    private val habitRepo: HabitRepository,
    private val noteRepo: NoteRepository,
) : ViewModel() {

    private val _today = MutableStateFlow(DateUtils.today())
    /** The current calendar day; advances when the app is resumed after midnight. */
    val today: StateFlow<String> = _today.asStateFlow()

    private val _timeOfDay = MutableStateFlow(TimeOfDay.current())
    val timeOfDay: StateFlow<TimeOfDay> = _timeOfDay.asStateFlow()

    private val _selectedDate = MutableStateFlow(_today.value)
    val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

    private val _tasks = MutableStateFlow<List<TaskWithGoal>>(emptyList())
    val tasks: StateFlow<List<TaskWithGoal>> = _tasks.asStateFlow()

    private val _goals = MutableStateFlow<List<ProjectDashboardItem>>(emptyList())
    val goals: StateFlow<List<ProjectDashboardItem>> = _goals.asStateFlow()

    /** Active goals, for the goal picker in the task sheets. */
    private val _activeGoals = MutableStateFlow<List<ProjectEntity>>(emptyList())
    val activeGoals: StateFlow<List<ProjectEntity>> = _activeGoals.asStateFlow()

    /**
     * Habits that apply on the selected day, with that day's count. Unlike tasks and goals
     * these are observed, so a check made anywhere shows up here without a reload.
     */
    val habits: StateFlow<List<HabitItem>> = combine(
        habitRepo.observeActive(),
        habitRepo.observeLogsSince(LocalDate.now().minusDays(HabitEngine.LOOKBACK_DAYS).toString()),
        _selectedDate,
        _today,
    ) { active, logs, date, today ->
        val byHabit = logs.groupBy { it.habitId }
        val day = LocalDate.parse(date)
        active.map { buildHabitItem(it, byHabit[it.id].orEmpty(), LocalDate.parse(today), day) }
            // A day the habit is not scheduled on still lists it if it was done anyway.
            .filter { it.scheduled || it.count > 0 }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** The journal entry for the selected day, if one has been written. */
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val journalEntry: StateFlow<JournalEntryEntity?> = _selectedDate
        .flatMapLatest { noteRepo.observeEntry(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    /** Colours of the goals logged against on each day, for the classic look's striped week. */
    private val _dayColors = MutableStateFlow<Map<String, List<String>>>(emptyMap())
    val dayColors: StateFlow<Map<String, List<String>>> = _dayColors.asStateFlow()

    /** The load in flight. A new one cancels it, so an older result can never land last. */
    private var loadJob: Job? = null

    init {
        viewModelScope.launch {
            projectRepo.getActiveProjects().collect {
                _activeGoals.value = it
                reload()
            }
        }
    }

    fun selectDate(date: String) {
        if (date == _selectedDate.value) return
        _selectedDate.value = date
        reload()
    }

    /**
     * Called when the screen comes back. Picks up a day change (the app left open past
     * midnight) and reloads, since other tabs edit the same data.
     */
    fun refresh() {
        val now = DateUtils.today()
        if (now != _today.value) {
            // Follow the day only if the user was looking at "today".
            if (_selectedDate.value == _today.value) _selectedDate.value = now
            _today.value = now
        }
        _timeOfDay.value = TimeOfDay.current()
        reload()
    }

    private fun reload() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch { load() }
    }

    private suspend fun load() {
        val date = _selectedDate.value
        val today = _today.value
        val goalsById = _activeGoals.value.associateBy { it.id }

        val due = taskRepo.getTasksDueOn(date)
        // Overdue tasks stay on today's list, including ones ticked off today, so completing
        // one strikes it through instead of making it disappear.
        val overdue = if (date == today) {
            taskRepo.getActiveAndCompletedToday(today).first()
                .filter { it.dueDate != null && DateUtils.isBefore(it.dueDate, today) }
        } else emptyList()

        // Goals only make sense for days that have happened; a future day has nothing logged.
        // Finished goals are left out too: there is nothing more to log against them.
        val goals = if (DateUtils.isAfter(date, today)) emptyList() else projectRepo.getDashboard(date)
            .filterNot { item -> (item.project.totalTarget ?: 0.0).let { it > 0 && item.totalLogged >= it } }

        _tasks.value = (overdue + due)
            .distinctBy { it.id }
            .sortedWith(
                compareBy<TaskEntity> { it.completedAt != null }
                    .thenByDescending { it.priority }
                    .thenBy { it.sortOrder }
                    .thenBy { it.dueDate ?: "" }
                    .thenBy { it.dueTime.isNullOrBlank() }
                    .thenBy { it.dueTime ?: "" }
            )
            .map { task ->
                val goal = task.goalId?.let { goalsById[it] }
                TaskWithGoal(task = task, goalName = goal?.name, goalColor = goal?.color)
            }
        _goals.value = goals
        _loaded.value = true

        // As far back as the week row can be paged.
        val active = _activeGoals.value
        _dayColors.value = projectRepo.goalsByDaySince(LocalDate.parse(today).minusWeeks(53).toString())
            .mapValues { (_, ids) -> active.filter { it.id in ids }.take(4).map { it.color } }
            .filterValues { it.isNotEmpty() }
    }

    /** Toggles completion; returns through [onDone] whether the task is now completed. */
    fun toggleTask(id: String, onDone: (completed: Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val task = taskRepo.getById(id) ?: return@launch
            if (task.completedAt != null) {
                taskRepo.uncomplete(id)
                onDone(false)
            } else {
                taskRepo.completeWithRecurrence(id)
                Analytics.taskCompleted()
                onDone(true)
            }
            reload()
        }
    }

    fun createTask(
        title: String,
        dueDate: String?,
        dueTime: String?,
        goalId: String?,
        notes: String?,
        recurring: String?,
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
            reload()
        }
    }

    fun updateTask(task: TaskEntity) {
        viewModelScope.launch { taskRepo.update(task); reload() }
    }

    /** Deletes a task, and offers for a few seconds to put it back exactly as it was. */
    fun deleteTask(id: String) {
        viewModelScope.launch {
            val deleted = taskRepo.deleteForUndo(id) ?: return@launch
            Analytics.taskDeleted()
            reload()
            UndoBar.show("Task deleted") { taskRepo.restore(listOf(deleted)); reload() }
        }
    }

    /**
     * Moves tasks to today, or to tomorrow, keeping each one's time; the move can be undone
     * for a few seconds. Used for one task from its menu and for every overdue task at once.
     */
    fun rescheduleTasks(ids: List<String>, toTomorrow: Boolean = false) {
        viewModelScope.launch {
            val today = _today.value
            val before = taskRepo.moveToDate(ids, if (toTomorrow) TaskReschedule.tomorrow(today) else today)
            if (before.isEmpty()) return@launch
            reload()
            UndoBar.show(TaskReschedule.movedMessage(before.size, toTomorrow)) { taskRepo.restore(before); reload() }
        }
    }

    /** Archives a habit from its menu on the day's list; it can be brought back for a few seconds. */
    fun archiveHabit(id: String) {
        viewModelScope.launch {
            habitRepo.archive(id)
            UndoBar.show("Habit archived") { habitRepo.unarchive(id) }
        }
    }

    /** Archives a goal from its menu on the day's list; it can be brought back for a few seconds. */
    fun archiveGoal(id: String) {
        viewModelScope.launch {
            projectRepo.archive(id)
            Analytics.goalArchived()
            UndoBar.show("Goal archived") { projectRepo.unarchive(id) }
        }
    }

    /** Deletes the selected day's journal entry; it can be put back whole for a few seconds. */
    fun deleteJournalEntry() {
        val date = _selectedDate.value
        viewModelScope.launch {
            val deleted = noteRepo.deleteEntryForUndo(date) ?: return@launch
            UndoBar.show("Journal entry deleted") { noteRepo.restoreEntry(deleted) }
        }
    }

    /** One tap on a habit's check for the selected day. Days that have not happened are ignored. */
    fun stepHabit(habit: HabitEntity) {
        val date = _selectedDate.value
        if (DateUtils.isAfter(date, _today.value)) return
        viewModelScope.launch { habitRepo.step(habit, date) }
    }

    /** Sets a habit's count for the selected day directly (the press-and-hold shortcuts). */
    fun setHabitCount(habit: HabitEntity, count: Int) {
        val date = _selectedDate.value
        if (DateUtils.isAfter(date, _today.value)) return
        viewModelScope.launch { habitRepo.setCount(habit, date, count) }
    }

    /** Logs progress against a goal for today. */
    fun logProgress(project: ProjectEntity, amount: Double, note: String) {
        viewModelScope.launch {
            logRepo.addLog(project.id, DateUtils.today(), amount, note, project.unit)
            reload()
        }
    }
}
