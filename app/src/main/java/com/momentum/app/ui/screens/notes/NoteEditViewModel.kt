package com.momentum.app.ui.screens.notes

import com.momentum.app.util.Checklist
import com.momentum.app.util.ChecklistItem
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.momentum.app.data.model.ProjectEntity
import com.momentum.app.data.repository.NoteRepository
import com.momentum.app.data.repository.ProjectRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** What the note editor is holding. [loaded] is false until an existing note has been read. */
data class NoteDraft(
    val title: String = "",
    val body: String = "",
    val goalId: String? = null,
    val pinned: Boolean = false,
    val checklist: List<ChecklistItem> = emptyList(),
    /** Typed into the "add a step" field but not added yet; kept as a step on save. */
    val pendingStep: String = "",
    val loaded: Boolean = false,
)

/**
 * Backs the note editor. There is no save button: the draft is written whenever the editor
 * is left (see [save]), and an empty note is not kept.
 */
@HiltViewModel
class NoteEditViewModel @Inject constructor(
    private val notes: NoteRepository,
    projects: ProjectRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val existingId: String? = savedStateHandle.get<String>("id")?.takeIf { it.isNotBlank() }
    val isNew: Boolean = existingId == null
    // A new note gets its id now, so saving twice while the editor is open updates one note.
    private val noteId: String = existingId ?: notes.newNoteId()
    private var deleted = false

    private val _draft = MutableStateFlow(NoteDraft(loaded = isNew))
    val draft: StateFlow<NoteDraft> = _draft.asStateFlow()

    val goals: StateFlow<List<ProjectEntity>> = projects.getActiveProjects()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        if (existingId != null) viewModelScope.launch {
            val note = notes.getNote(existingId)
            _draft.value = if (note == null) NoteDraft(loaded = true)
            else NoteDraft(
                note.title, note.body, note.goalId, note.pinned == 1, Checklist.parse(note.checklist), loaded = true,
            )
        }
    }

    fun setTitle(text: String) = _draft.update { it.copy(title = text) }
    fun setBody(text: String) = _draft.update { it.copy(body = text) }
    fun setGoal(goalId: String?) = _draft.update { it.copy(goalId = goalId) }
    fun togglePinned() = _draft.update { it.copy(pinned = !it.pinned) }
    fun setChecklist(items: List<ChecklistItem>) = _draft.update { it.copy(checklist = items) }
    fun setPendingStep(text: String) = _draft.update { it.copy(pendingStep = text) }

    /** Writes the draft. Called when the editor goes to the background and when it closes. */
    fun save() {
        val draft = _draft.value
        if (!draft.loaded || deleted) return
        val steps = if (draft.pendingStep.isBlank()) draft.checklist
            else draft.checklist + ChecklistItem(draft.pendingStep.trim(), false)
        notes.saveNoteInBackground(
            noteId, draft.title, draft.body, draft.goalId, draft.pinned, Checklist.format(steps),
        )
    }

    fun delete(onDone: () -> Unit) {
        deleted = true
        viewModelScope.launch { notes.deleteNote(noteId); onDone() }
    }

    override fun onCleared() {
        save()
    }
}
