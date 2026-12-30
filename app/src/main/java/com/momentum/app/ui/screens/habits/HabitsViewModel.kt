package com.momentum.app.ui.screens.habits

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.momentum.app.data.model.HabitEntity
import com.momentum.app.data.repository.HabitRepository
import com.momentum.app.engine.HabitEngine
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

/** What the Habits list shows. [items] is null until the first load, so nothing flashes empty. */
data class HabitsUiState(
    val items: List<HabitItem>? = null,
    val archived: List<HabitEntity> = emptyList(),
)

/** Backs the Habits side of the Goals tab: active habits with today's state, and archived ones. */
@HiltViewModel
class HabitsViewModel @Inject constructor(
    private val habits: HabitRepository,
) : ViewModel() {

    /** The current day; refreshed when the screen resumes so a day change is picked up. */
    private val today = MutableStateFlow(LocalDate.now())

    /** Habit ids in the order a drag in progress has put them; null when nothing is being dragged. */
    private val dragOrder = MutableStateFlow<List<String>?>(null)

    val state: StateFlow<HabitsUiState> = combine(
        habits.observeActive(),
        habits.observeLogsSince(LocalDate.now().minusDays(HabitEngine.LOOKBACK_DAYS).toString()),
        habits.observeArchived(),
        today,
        dragOrder,
    ) { active, logs, archived, day, order ->
        val byHabit = logs.groupBy { it.habitId }
        // While a habit is being dragged the list follows the drag, not the saved order.
        val shown = if (order == null) active else active.sortedBy { order.indexOf(it.id).let { i -> if (i < 0) Int.MAX_VALUE else i } }
        HabitsUiState(
            items = shown.map { buildHabitItem(it, byHabit[it.id].orEmpty(), day) },
            archived = archived,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HabitsUiState())

    /** Swaps a dragged habit into another's place on screen; nothing is saved until [saveOrder]. */
    fun moveHabit(fromId: String, toId: String) {
        val ids = state.value.items.orEmpty().map { it.habit.id }.toMutableList()
        val from = ids.indexOf(fromId)
        val to = ids.indexOf(toId)
        if (from < 0 || to < 0 || from == to) return
        ids.add(to, ids.removeAt(from))
        dragOrder.value = ids
    }

    /** Keeps the order the list was dragged into. */
    fun saveOrder() {
        val ids = dragOrder.value ?: return
        viewModelScope.launch {
            habits.saveOrder(ids)
            dragOrder.value = null
        }
    }

    fun refreshDay() {
        today.value = LocalDate.now()
    }

    /** One tap on a habit's check for today. */
    fun step(habit: HabitEntity) {
        viewModelScope.launch { habits.step(habit, today.value.toString()) }
    }

    /** Sets today's count directly (the press-and-hold shortcuts). */
    fun setCount(habit: HabitEntity, count: Int) {
        viewModelScope.launch { habits.setCount(habit, today.value.toString(), count) }
    }

    fun archive(id: String) {
        viewModelScope.launch { habits.archive(id) }
    }

    fun unarchive(id: String) {
        viewModelScope.launch { habits.unarchive(id) }
    }

    /** Deletes a habit and its history, and offers for a few seconds to put both back. */
    fun delete(id: String) {
        val repo = habits
        viewModelScope.launch {
            val deleted = repo.deleteForUndo(id) ?: return@launch
            com.momentum.app.ui.components.UndoBar.show("Habit deleted") { repo.restore(deleted) }
        }
    }
}
