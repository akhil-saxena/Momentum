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
 * @property total How many notes are in the list (not archived), whatever the search shows.
 */
data class NotesUiState(
    val items: List<NoteItem>? = null,
    val total: Int = 0,
    /** Archived notes that match the search, newest first. */
    val archived: List<NoteItem> = emptyList(),
    /** The colours in use, for the filter; empty when fewer than two notes are coloured. */
    val colors: List<NoteColor> = emptyList(),
)

/** Backs the Notes side of the Tasks tab: every note, pinned first, filtered by a search. */
@HiltViewModel
class NotesViewModel @Inject constructor(
    private val notes: NoteRepository,
    projects: ProjectRepository,
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _color = MutableStateFlow<NoteColor?>(null)

    /** The colour the list is narrowed to, or null for every note. */
    val color: StateFlow<NoteColor?> = _color.asStateFlow()

    val state: StateFlow<NotesUiState> = combine(
        notes.observeNotes(), projects.getActiveProjects(), _query, _color,
    ) { all, goals, query, color ->
        val byId = goals.associateBy { it.id }
        val wanted = query.trim()
        val shown = all
            .filter {
                wanted.isEmpty() || it.title.contains(wanted, ignoreCase = true) || it.body.contains(wanted, ignoreCase = true) ||
                    it.checklist.contains(wanted, ignoreCase = true)
            }
            .map { note -> byId[note.goalId].let { goal -> NoteItem(note, goal?.name, goal?.color) } }
        val (archived, active) = shown.partition { it.note.archivedAt != null }
        val inUse = all.filter { it.archivedAt == null }.mapNotNull { NoteColor.of(it.color) }
        NotesUiState(
            items = active.filter { color == null || it.note.color == color.name },
            total = all.count { it.archivedAt == null },
            archived = archived,
            colors = if (inUse.size >= 2) NoteColor.entries.filter { it in inUse } else emptyList(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), NotesUiState())

    fun filterBy(color: NoteColor?) {
        _color.value = color
    }

    fun setArchived(id: String, archived: Boolean) {
        viewModelScope.launch { notes.setArchived(id, archived) }
    }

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
