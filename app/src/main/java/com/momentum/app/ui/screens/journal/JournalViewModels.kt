package com.momentum.app.ui.screens.journal

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.momentum.app.data.model.JournalEntryEntity
import com.momentum.app.data.repository.NoteRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

/** What the journal editor is holding for one day. */
data class JournalDraft(val body: String = "", val mood: Mood? = null, val loaded: Boolean = false)

/**
 * Backs the editor for one day's journal entry. Like a note, it saves itself whenever the
 * editor is left; a day with no words and no mood keeps no entry.
 */
@HiltViewModel
class JournalEditViewModel @Inject constructor(
    private val notes: NoteRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val date: String = savedStateHandle.get<String>("date")?.takeIf { it.isNotBlank() } ?: LocalDate.now().toString()

    private val _draft = MutableStateFlow(JournalDraft())
    val draft: StateFlow<JournalDraft> = _draft.asStateFlow()

    init {
        viewModelScope.launch {
            val entry = notes.getEntry(date)
            _draft.value = JournalDraft(entry?.body.orEmpty(), Mood.of(entry?.mood), loaded = true)
        }
    }

    fun setBody(text: String) = _draft.update { it.copy(body = text) }
    fun setMood(mood: Mood?) = _draft.update { it.copy(mood = mood) }

    /** Adds a prompt as a heading at the end of the entry, ready to write under. */
    fun addPrompt(prompt: String) = _draft.update {
        val start = if (it.body.isBlank()) "" else it.body.trimEnd() + "\n\n"
        it.copy(body = "$start$prompt\n")
    }

    /** Writes the draft. Called when the editor goes to the background and when it closes. */
    fun save() {
        val draft = _draft.value
        if (!draft.loaded) return
        notes.saveEntryInBackground(date, draft.body, draft.mood?.value)
    }

    override fun onCleared() {
        save()
    }
}

/** Journal entries of one month, for the list of all entries. */
data class JournalMonth(val label: String, val entries: List<JournalEntryEntity>)

/** Backs the list of every journal entry, grouped by month, newest first. */
@HiltViewModel
class JournalViewModel @Inject constructor(notes: NoteRepository) : ViewModel() {
    /** Null until the first load, so the empty state does not flash. */
    val months: StateFlow<List<JournalMonth>?> = notes.observeJournal().map { entries ->
        entries.groupBy { it.date.take(7) }.map { (month, list) ->
            val first = LocalDate.parse("$month-01")
            JournalMonth(
                label = first.month.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.getDefault()) + " " + first.year,
                entries = list,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
}
