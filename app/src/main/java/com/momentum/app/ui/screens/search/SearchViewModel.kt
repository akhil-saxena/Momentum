package com.momentum.app.ui.screens.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.momentum.app.data.dao.HabitDao
import com.momentum.app.data.dao.NoteDao
import com.momentum.app.data.dao.ProjectDao
import com.momentum.app.data.dao.TaskDao
import com.momentum.app.data.model.HabitEntity
import com.momentum.app.data.model.JournalEntryEntity
import com.momentum.app.data.model.NoteEntity
import com.momentum.app.data.model.ProjectEntity
import com.momentum.app.data.model.TaskEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Everything that matched a search, by kind. */
data class SearchResults(
    val tasks: List<TaskEntity> = emptyList(),
    val goals: List<ProjectEntity> = emptyList(),
    val habits: List<HabitEntity> = emptyList(),
    val notes: List<NoteEntity> = emptyList(),
    val journal: List<JournalEntryEntity> = emptyList(),
) {
    val count: Int get() = tasks.size + goals.size + habits.size + notes.size + journal.size
}

/** Everything searchable, read once when the search screen opens. */
private data class Corpus(
    val tasks: List<TaskEntity> = emptyList(),
    val goals: List<ProjectEntity> = emptyList(),
    val habits: List<HabitEntity> = emptyList(),
    val notes: List<NoteEntity> = emptyList(),
    val journal: List<JournalEntryEntity> = emptyList(),
)

/**
 * Backs the search across the whole app. The data is small and local, so it is read once and
 * filtered in memory as the user types; every word of the query must appear somewhere in an
 * item's text.
 */
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val taskDao: TaskDao,
    private val projectDao: ProjectDao,
    private val habitDao: HabitDao,
    private val noteDao: NoteDao,
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val corpus = MutableStateFlow(Corpus())

    init {
        viewModelScope.launch {
            corpus.value = Corpus(
                tasks = taskDao.getAll(),
                goals = projectDao.getAllProjects(),
                habits = habitDao.getAll(),
                notes = noteDao.getAllNotes().sortedByDescending { it.updatedAt },
                journal = noteDao.getAllEntries().sortedByDescending { it.date },
            )
        }
    }

    val results: StateFlow<SearchResults> = combine(_query, corpus) { query, all ->
        val words = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return@combine SearchResults()
        fun matches(vararg text: String?): Boolean {
            val hay = text.filterNotNull().joinToString(" ").lowercase()
            return words.all { it in hay }
        }
        SearchResults(
            // Open tasks first, then finished and archived ones.
            tasks = all.tasks.filter { matches(it.title, it.notes) }
                .sortedBy { (if (it.archivedAt != null) 2 else 0) + (if (it.completedAt != null) 1 else 0) },
            goals = all.goals.filter { matches(it.name) }.sortedBy { it.archived },
            habits = all.habits.filter { matches(it.name) }.sortedBy { it.archivedAt != null },
            notes = all.notes.filter { matches(it.title, it.body, it.checklist) },
            journal = all.journal.filter { matches(it.body, it.tags.orEmpty(), it.place.orEmpty()) },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SearchResults())

    fun search(text: String) {
        _query.value = text
    }
}
