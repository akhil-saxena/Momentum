package com.momentum.app.ui.screens.habits

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.momentum.app.data.model.HabitEntity
import com.momentum.app.data.repository.HabitRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Backs the screen that creates a habit or edits an existing one. The route's `id` argument
 * decides which: absent for a new habit.
 */
@HiltViewModel
class HabitEditViewModel @Inject constructor(
    private val habits: HabitRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val habitId: String? = savedStateHandle.get<String>("id")?.takeIf { it.isNotBlank() }
    val isNew: Boolean = habitId == null

    /** The habit being edited; null for a new habit, and until it has loaded. */
    private val _existing = MutableStateFlow<HabitEntity?>(null)
    val existing: StateFlow<HabitEntity?> = _existing.asStateFlow()

    init {
        if (habitId != null) viewModelScope.launch { _existing.value = habits.getById(habitId) }
    }

    /** Creates the habit, or saves the changes to the one being edited, then calls [onDone]. */
    fun save(
        name: String, icon: String, color: String, days: Int, targetCount: Int, unit: String,
        reminderTime: String?, onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            val current = _existing.value
            // A plain check-off habit has nothing to count, so it keeps no unit.
            val cleanUnit = if (targetCount > 1) unit else ""
            if (current == null) {
                habits.create(name, icon, color, days, targetCount, cleanUnit, reminderTime)
            } else {
                habits.update(
                    current.copy(
                        name = name.trim(), icon = icon, color = color, days = days,
                        targetCount = targetCount, unit = cleanUnit.trim(), reminderTime = reminderTime,
                    ),
                )
            }
            onDone()
        }
    }

    fun archive(onDone: () -> Unit) {
        val id = habitId ?: return
        viewModelScope.launch { habits.archive(id); onDone() }
    }

    fun delete(onDone: () -> Unit) {
        val id = habitId ?: return
        // The screen closes on delete, so the undo holds the repository and not this view model.
        val repo = habits
        viewModelScope.launch {
            val deleted = repo.deleteForUndo(id)
            onDone()
            if (deleted != null) {
                com.momentum.app.ui.components.UndoBar.show("Habit deleted") { repo.restore(deleted) }
            }
        }
    }
}
