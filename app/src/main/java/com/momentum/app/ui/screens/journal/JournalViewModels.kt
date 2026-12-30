package com.momentum.app.ui.screens.journal

import com.momentum.app.data.dao.HabitDao
import com.momentum.app.data.dao.LogDao
import com.momentum.app.data.dao.ProjectDao
import com.momentum.app.data.dao.TaskDao
import com.momentum.app.util.PhotoList
import com.momentum.app.util.PlaceFinder
import com.momentum.app.util.TagList
import com.momentum.app.util.formatNum
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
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
    /** File names of the day's photos in the order they were added, see [JournalPhotos]. */
    val photos: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    /** Where the entry was written, if recorded. */
    val place: String? = null,
    /** ISO date-time the entry was first written; null until it has been saved once. */
    val writtenAt: String? = null,
    val loaded: Boolean = false,
)

/** What the app already knows happened on a day, shown beside its journal entry. */
data class DaySummary(
    val tasksDone: List<String> = emptyList(),
    val habitsDone: List<String> = emptyList(),
    /** Each goal worked on, with what was logged ("2 hours"). */
    val goals: List<Pair<String, String>> = emptyList(),
) {
    val isEmpty: Boolean get() = tasksDone.isEmpty() && habitsDone.isEmpty() && goals.isEmpty()
}

/**
 * Backs the editor for one day's journal entry. Like a note, it saves itself whenever the
 * editor is left; a day with no words and no mood keeps no entry.
 */
@HiltViewModel
class JournalEditViewModel @Inject constructor(
    private val notes: NoteRepository,
    private val taskDao: TaskDao,
    private val habitDao: HabitDao,
    private val logDao: LogDao,
    private val projectDao: ProjectDao,
    @ApplicationContext private val context: Context,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val date: String = savedStateHandle.get<String>("date")?.takeIf { it.isNotBlank() } ?: LocalDate.now().toString()

    private val _draft = MutableStateFlow(JournalDraft())
    val draft: StateFlow<JournalDraft> = _draft.asStateFlow()

    init {
        viewModelScope.launch {
            val entry = notes.getEntry(date)
            _draft.value = JournalDraft(
                entry?.body.orEmpty(), Mood.of(entry?.mood), PhotoList.parse(entry?.photo), TagList.parse(entry?.tags),
                entry?.place, entry?.writtenAt, loaded = true,
            )
            _summary.value = summarise()
            _knownTags.value = JournalEngine.tagsInUse(notes.observeJournal().first())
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

    private val _summary = MutableStateFlow(DaySummary())

    /** The tasks finished, habits done and goal progress logged on this day. */
    val summary: StateFlow<DaySummary> = _summary.asStateFlow()

    private val _knownTags = MutableStateFlow<List<String>>(emptyList())

    /** Tags used on other days, most used first, offered so they are spelt the same again. */
    val knownTags: StateFlow<List<String>> = _knownTags.asStateFlow()

    private suspend fun summarise(): DaySummary {
        // A task's completion is stored as a date or a date and time; this takes in both.
        val tasks = taskDao.getCompletedTasksForDateRange(date, date + "T99").map { it.title }
        val counts = habitDao.getLogsOn(date).associate { it.habitId to it.count }
        val habits = habitDao.getAll().filter { (counts[it.id] ?: 0) >= it.targetCount.coerceAtLeast(1) }.map { it.name }
        val goals = logDao.getTotalsByProjectForDate(date).filter { it.total > 0 }.mapNotNull { total ->
            projectDao.getById(total.projectId)?.let { it.name to "${formatNum(total.total)} ${it.unit}".trim() }
        }
        return DaySummary(tasks, habits, goals)
    }

    /** Copies the picked pictures into the journal and adds them to the day, up to [MAX_PHOTOS]. */
    fun addPhotos(uris: List<Uri>) {
        viewModelScope.launch {
            val room = MAX_PHOTOS - _draft.value.photos.size
            val names = withContext(Dispatchers.IO) {
                uris.take(room.coerceAtLeast(0)).mapNotNull { JournalPhotos.import(context, it, date) }
            }
            if (names.isEmpty()) return@launch
            _draft.update { it.copy(photos = it.photos + names) }
            save()
        }
    }

    fun removePhoto(name: String) {
        _draft.update { it.copy(photos = it.photos - name) }
        save()
        viewModelScope.launch(Dispatchers.IO) { JournalPhotos.delete(context, name) }
    }

    fun addTag(tag: String) {
        val clean = TagList.clean(tag)
        if (clean.isNotEmpty()) _draft.update { if (clean in it.tags) it else it.copy(tags = it.tags + clean) }
    }

    fun removeTag(tag: String) = _draft.update { it.copy(tags = it.tags - tag) }
    fun setPlace(place: String?) = _draft.update { it.copy(place = place?.trim()?.takeIf { p -> p.isNotEmpty() }) }

    /** The name of where the phone is now, or null if it cannot be found. Needs the location permission. */
    suspend fun findPlace(exact: Boolean): String? = PlaceFinder.currentPlace(context, exact)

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
        notes.saveEntryInBackground(
            date, draft.body, draft.mood?.value, PhotoList.format(draft.photos), TagList.format(draft.tags), draft.place,
        )
    }

    override fun onCleared() {
        save()
    }

    companion object {
        /** A day can hold this many photos. */
        const val MAX_PHOTOS = 6
    }
}

/** Journal entries of one month, for the list of all entries. */
data class JournalMonth(val label: String, val entries: List<JournalEntryEntity>)

/** Backs the list of every journal entry, grouped by month, newest first. */
@HiltViewModel
class JournalViewModel @Inject constructor(notes: NoteRepository) : ViewModel() {
    private val entries = notes.observeJournal()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()
    private val _tag = MutableStateFlow<String?>(null)

    /** The tag the list is narrowed to, or null for every entry. */
    val tag: StateFlow<String?> = _tag.asStateFlow()

    fun search(text: String) { _query.value = text }
    fun filterBy(tag: String?) { _tag.value = tag }

    /** How many entries there are, whatever the search shows; null until the first load. */
    val total: StateFlow<Int?> = entries.map { it?.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    /** Null until the first load, so the empty state does not flash. */
    val months: StateFlow<List<JournalMonth>?> = combine(entries, _query, _tag) { all, query, tag ->
        all?.filter { JournalEngine.matches(it, query) && (tag == null || tag in TagList.parse(it.tags)) }
            ?.groupBy { it.date.take(7) }?.map { (month, list) ->
                val first = LocalDate.parse("$month-01")
                JournalMonth(
                    label = first.month.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.getDefault()) + " " + first.year,
                    entries = list,
                )
            }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    /** Days in a row with an entry, up to today. */
    val streak: StateFlow<Int> = entries.map { all -> all?.let { JournalEngine.streak(it, LocalDate.now()) } ?: 0 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    /** Every tag in use, most used first. */
    val tags: StateFlow<List<String>> = entries.map { all -> all?.let { JournalEngine.tagsInUse(it) }.orEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Each day's mood by ISO date, for the month view. */
    val moods: StateFlow<Map<String, Int>> = entries.map { all ->
        all.orEmpty().mapNotNull { e -> e.mood?.let { e.date to it } }.toMap()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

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
