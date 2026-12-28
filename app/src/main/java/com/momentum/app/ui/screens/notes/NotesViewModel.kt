package com.momentum.app.ui.screens.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.momentum.app.data.model.NoteEntity
import com.momentum.app.data.repository.NoteRepository
import com.momentum.app.data.repository.ProjectRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** A note as the list shows it, with the goal it is about (if that goal still exists). */
data class NoteItem(val note: NoteEntity, val goalName: String?, val goalColor: String?)

/**
 * @property items Null until the first load, so the empty state does not flash.
 * @property total How many notes exist, whatever the search shows.
 */
data class NotesUiState(val items: List<NoteItem>? = null, val total: Int = 0)

/** Backs the Notes side of the Tasks tab: every note, pinned first, filtered by a search. */
@HiltViewModel
class NotesViewModel @Inject constructor(
    private val notes: NoteRepository,
    projects: ProjectRepository,
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    val state: StateFlow<NotesUiState> = combine(notes.observeNotes(), projects.getActiveProjects(), _query) { all, goals, query ->
        val byId = goals.associateBy { it.id }
        val wanted = query.trim()
        NotesUiState(
            items = all
                .filter { wanted.isEmpty() || it.title.contains(wanted, ignoreCase = true) || it.body.contains(wanted, ignoreCase = true) ||
                        it.checklist.contains(wanted, ignoreCase = true)
                }
                .map { note -> byId[note.goalId].let { goal -> NoteItem(note, goal?.name, goal?.color) } },
            total = all.size,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), NotesUiState())

    fun search(text: String) {
        _query.value = text
    }

    fun setPinned(id: String, pinned: Boolean) {
        viewModelScope.launch { notes.setPinned(id, pinned) }
    }

    fun delete(id: String) {
        viewModelScope.launch { notes.deleteNote(id) }
    }
}
