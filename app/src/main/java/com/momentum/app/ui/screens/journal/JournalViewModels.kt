package com.momentum.app.ui.screens.journal

import android.content.Context
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.momentum.app.data.model.JournalEntryEntity
import com.momentum.app.data.repository.NoteRepository
import com.momentum.app.engine.Anniversary
import com.momentum.app.engine.JournalEngine
import com.momentum.app.engine.MoodTrend
import com.momentum.app.util.JournalPhotos
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
data class JournalDraft(
    val body: String = "",
    val mood: Mood? = null,
    /** File name of the day's photo, see [JournalPhotos]. */
    val photo: String? = null,
    val loaded: Boolean = false,
)

/**
 * Backs the editor for one day's journal entry. Like a note, it saves itself whenever the
 * editor is left; a day with no words and no mood keeps no entry.
 */
@HiltViewModel
class JournalEditViewModel @Inject constructor(
    private val notes: NoteRepository,
    @ApplicationContext private val context: Context,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val date: String = savedStateHandle.get<String>("date")?.takeIf { it.isNotBlank() } ?: LocalDate.now().toString()

    private val _draft = MutableStateFlow(JournalDraft())
    val draft: StateFlow<JournalDraft> = _draft.asStateFlow()

    init {
        viewModelScope.launch {
            val entry = notes.getEntry(date)
            _draft.value = JournalDraft(entry?.body.orEmpty(), Mood.of(entry?.mood), entry?.photo, loaded = true)
            val day = LocalDate.parse(date)
            if (day == LocalDate.now()) {
                _anniversary.value = (1..10).firstNotNullOfOrNull { years ->
                    val then = day.minusYears(years.toLong())
                    // 29 February has no match in a year that is not a leap year.
                    if (then.dayOfMonth != day.dayOfMonth) return@firstNotNullOfOrNull null
                    notes.getEntry(then.toString())?.let { Anniversary(years, it) }
                }
            }
        }
    }

    private val _anniversary = MutableStateFlow<Anniversary?>(null)

    /** What was written on this date in the nearest earlier year; only looked up for today. */
    val anniversary: StateFlow<Anniversary?> = _anniversary.asStateFlow()

    /** Copies the picked picture into the journal and makes it the day's photo. */
    fun setPhoto(uri: Uri) {
        viewModelScope.launch {
            val name = withContext(Dispatchers.IO) { JournalPhotos.import(context, uri, date) } ?: return@launch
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
        notes.saveEntryInBackground(date, draft.body, draft.mood?.value, draft.photo)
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
    private val entries = notes.observeJournal()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    /** Null until the first load, so the empty state does not flash. */
    val months: StateFlow<List<JournalMonth>?> = entries.map { all ->
        all?.groupBy { it.date.take(7) }?.map { (month, list) ->
            val first = LocalDate.parse("$month-01")
            JournalMonth(
                label = first.month.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.getDefault()) + " " + first.year,
                entries = list,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    /** Every entry as loaded, for an export; empty until the first load. */
    fun allEntries(): List<JournalEntryEntity> = entries.value.orEmpty()

    /** Mood over the last thirty days. */
    val moodTrend: StateFlow<MoodTrend?> = entries.map { all ->
        all?.let { JournalEngine.moodTrend(it, LocalDate.now()) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    /** Entries from this date in earlier years. */
    val onThisDay: StateFlow<List<Anniversary>> = entries.map { all ->
        all?.let { JournalEngine.onThisDay(it, LocalDate.now()) }.orEmpty()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}
