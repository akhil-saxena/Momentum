package com.momentum.app.ui.screens.habits

import com.momentum.app.engine.HabitEngine
import com.momentum.app.engine.HabitInsights
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.momentum.app.data.dao.DailyTotal
import com.momentum.app.data.repository.HabitRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

/**
 * One habit in full.
 *
 * @property item Null while loading, and after the habit has been deleted.
 * @property history Every logged day, for the activity grid.
 */
data class HabitDetailState(
    val loading: Boolean = true,
    val item: HabitItem? = null,
    val history: List<DailyTotal> = emptyList(),
    val today: LocalDate = LocalDate.now(),
    val insights: HabitInsights? = null,
)

/** Backs the habit detail screen: today's check, streaks, the past week and the full history. */
@HiltViewModel
class HabitDetailViewModel @Inject constructor(
    private val habits: HabitRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val habitId: String = savedStateHandle.get<String>("id").orEmpty()
    private val today = MutableStateFlow(LocalDate.now())

    val state: StateFlow<HabitDetailState> = combine(
        habits.observeById(habitId),
        habits.observeLogsFor(habitId),
        today,
    ) { habit, logs, day ->
        HabitDetailState(
            loading = false,
            item = habit?.let { buildHabitItem(it, logs, day) },
            history = logs.map { DailyTotal(it.date, it.count.toDouble()) },
            today = day,
            insights = habit?.let { h ->
                val done = logs.filter { it.count >= h.targetCount }
                    .mapNotNull { runCatching { LocalDate.parse(it.date) }.getOrNull() }.toSet()
                val start = runCatching { LocalDate.parse(h.startDate) }.getOrDefault(day)
                HabitEngine.insights(h.days, start, done, day)
            },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HabitDetailState())

    fun refreshDay() {
        today.value = LocalDate.now()
    }

    /** One tap on the check for [date]; past days can be corrected the same way as today. */
    fun step(date: LocalDate) {
        val habit = state.value.item?.habit ?: return
        if (date.isAfter(today.value)) return
        viewModelScope.launch { habits.step(habit, date.toString()) }
    }

    /** Sets today's count directly (the press-and-hold shortcuts). */
    fun setCount(count: Int) {
        val habit = state.value.item?.habit ?: return
        viewModelScope.launch { habits.setCount(habit, today.value.toString(), count) }
    }
}
