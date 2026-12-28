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

    val state: StateFlow<HabitsUiState> = combine(
        habits.observeActive(),
        habits.observeLogsSince(LocalDate.now().minusDays(HabitEngine.LOOKBACK_DAYS).toString()),
        habits.observeArchived(),
        today,
    ) { active, logs, archived, day ->
        val byHabit = logs.groupBy { it.habitId }
        HabitsUiState(
            items = active.map { buildHabitItem(it, byHabit[it.id].orEmpty(), day) },
            archived = archived,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HabitsUiState())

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

    fun delete(id: String) {
        viewModelScope.launch { habits.delete(id) }
    }
}
