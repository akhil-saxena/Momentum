package com.momentum.app.ui.screens.notes

import com.momentum.app.util.Checklist
import com.momentum.app.util.ChecklistItem
import android.content.Context
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import com.momentum.app.data.model.TaskEntity
import com.momentum.app.data.repository.TaskRepository
import com.momentum.app.util.DateUtils
import com.momentum.app.util.JournalPhotos
import com.momentum.app.util.NoteFormat
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID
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
    /** Name of the note's [NoteColor], or null for plain. */
    val color: String? = null,
    /** File name of the note's picture, see [JournalPhotos]. */
    val photo: String? = null,
    val archived: Boolean = false,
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
    private val tasks: TaskRepository,
    @ApplicationContext private val context: Context,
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
                note.title, note.body, note.goalId, note.pinned == 1, Checklist.parse(note.checklist),
                color = note.color, photo = note.photo, archived = note.archivedAt != null, loaded = true,
            )
        }
    }

    fun setTitle(text: String) = _draft.update { it.copy(title = text) }
    fun setBody(text: String) = _draft.update { it.copy(body = text) }
    fun setGoal(goalId: String?) = _draft.update { it.copy(goalId = goalId) }
    fun togglePinned() = _draft.update { it.copy(pinned = !it.pinned) }
    fun setChecklist(items: List<ChecklistItem>) = _draft.update { it.copy(checklist = items) }
    fun setPendingStep(text: String) = _draft.update { it.copy(pendingStep = text) }
    fun setColor(color: NoteColor?) = _draft.update { it.copy(color = color?.name) }

    /** Copies the picked picture into the app and makes it the note's picture. */
    fun setPhoto(uri: Uri) {
        viewModelScope.launch {
            val name = withContext(Dispatchers.IO) { JournalPhotos.import(context, uri, "note") } ?: return@launch
            val old = _draft.value.photo
            _draft.update { it.copy(photo = name) }
            save()
            if (old != null) withContext(Dispatchers.IO) { JournalPhotos.delete(context, old) }
        }
    }

    fun removePhoto() {
        val old = _draft.value.photo ?: return
        _draft.update { it.copy(photo = null) }
        save()
        viewModelScope.launch(Dispatchers.IO) { JournalPhotos.delete(context, old) }
    }

    /** Puts the note away or brings it back, saving what is in the editor first. */
    fun setArchived(archived: Boolean, onDone: () -> Unit) {
        viewModelScope.launch {
            saveNow()
            notes.setArchived(noteId, archived)
            _draft.update { it.copy(archived = archived, pinned = if (archived) false else it.pinned) }
            onDone()
        }
    }

    /**
     * Makes a task out of the note: its title (or first line) becomes the task, its text the
     * task's notes and its checklist the task's steps. The note itself is kept.
     *
     * @return false, having made nothing, if the note has no words to name a task with.
     */
    fun makeTask(onDone: (made: Boolean) -> Unit) {
        val draft = _draft.value
        val plain = NoteFormat.preview(draft.body).trim()
        val title = draft.title.trim().ifEmpty { plain.lineSequence().firstOrNull().orEmpty().trim() }
        if (title.isEmpty()) { onDone(false); return }
        viewModelScope.launch {
            tasks.create(
                TaskEntity(
                    id = UUID.randomUUID().toString(),
                    title = title.take(120),
                    dueDate = null,
                    dueTime = null,
                    goalId = draft.goalId,
                    // With no title the first line became the task, so it is not repeated below it.
                    notes = (if (draft.title.isBlank()) plain.substringAfter('\n', "") else plain).trim().ifEmpty { null },
                    recurring = null,
                    checklist = Checklist.format(draft.checklist),
                    createdAt = DateUtils.today(),
                ),
            )
            onDone(true)
        }
    }

    /** Writes the draft. Called when the editor goes to the background and when it closes. */
    fun save() {
        val draft = _draft.value
        if (!draft.loaded || deleted) return
        notes.saveNoteInBackground(
            noteId, draft.title, draft.body, draft.goalId, draft.pinned, Checklist.format(steps(draft)),
            draft.color, draft.photo,
        )
    }

    private suspend fun saveNow() {
        val draft = _draft.value
        if (!draft.loaded || deleted) return
        notes.saveNote(
            noteId, draft.title, draft.body, draft.goalId, draft.pinned, Checklist.format(steps(draft)),
            draft.color, draft.photo,
        )
    }

    private fun steps(draft: NoteDraft) = if (draft.pendingStep.isBlank()) draft.checklist
        else draft.checklist + ChecklistItem(draft.pendingStep.trim(), false)

    fun delete(onDone: () -> Unit) {
        deleted = true
        val photo = _draft.value.photo
        viewModelScope.launch {
            notes.deleteNote(noteId)
            if (photo != null) withContext(Dispatchers.IO) { JournalPhotos.delete(context, photo) }
            onDone()
        }
    }

    override fun onCleared() {
        save()
    }
}
