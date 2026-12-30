package com.momentum.app.data.repository

import com.momentum.app.data.dao.NoteDao
import com.momentum.app.data.model.JournalEntryEntity
import com.momentum.app.data.model.NoteEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Reads and saves notes and journal entries.
 *
 * Both are saved as the user leaves the editor, with no save button, so the rule kept here
 * is what counts as nothing: a note with no title and no text is not stored, and a journal
 * day with no text and no mood has its entry removed.
 */
@Singleton
class NoteRepository @Inject constructor(
    private val noteDao: NoteDao,
) {
    private fun now(): String = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS).toString()

    /** Writes started as an editor closes must finish even though its screen is gone. */
    private val writes = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun newNoteId(): String = UUID.randomUUID().toString()

    /** [saveNote] without waiting: safe to call as the editor is being torn down. */
    fun saveNoteInBackground(
        id: String, title: String, body: String, goalId: String?, pinned: Boolean, checklist: String = "",
        color: String? = null, photo: String? = null,
    ) {
        writes.launch { saveNote(id, title, body, goalId, pinned, checklist, color, photo) }
    }

    /** [saveEntry] without waiting: safe to call as the editor is being torn down. */
    fun saveEntryInBackground(
        date: String, body: String, mood: Int?, photo: String? = null, tags: String? = null, place: String? = null,
    ) {
        writes.launch { saveEntry(date, body, mood, photo, tags, place) }
    }

    fun observeNotes(): Flow<List<NoteEntity>> = noteDao.observeNotes()
    suspend fun getNote(id: String): NoteEntity? = noteDao.getNote(id)

    /**
     * Saves a note. A note with no title, text or checklist is deleted (or never created).
     *
     * @param id The note's id; for a new note, one from [newNoteId], so saving twice while the
     *   editor is open updates the same note.
     * @return The note's id, or null if nothing was stored.
     */
    suspend fun saveNote(
        id: String, title: String, body: String, goalId: String?, pinned: Boolean, checklist: String = "",
        color: String? = null, photo: String? = null,
    ): String? {
        val cleanTitle = title.trim()
        val cleanBody = body.trim()
        val existing = noteDao.getNote(id)
        if (cleanTitle.isEmpty() && cleanBody.isEmpty() && checklist.isEmpty() && photo == null) {
            if (existing != null) noteDao.deleteNote(existing.id)
            return null
        }
        val unchanged = existing != null && existing.title == cleanTitle && existing.body == cleanBody &&
            existing.goalId == goalId && (existing.pinned == 1) == pinned && existing.checklist == checklist &&
            existing.color == color && existing.photo == photo
        if (unchanged) return existing!!.id // keep its place in the list
        val note = NoteEntity(
            id = id,
            title = cleanTitle,
            body = cleanBody,
            goalId = goalId,
            pinned = if (pinned) 1 else 0,
            createdAt = existing?.createdAt ?: LocalDate.now().toString(),
            updatedAt = now(),
            checklist = checklist,
            color = color,
            photo = photo,
            archivedAt = existing?.archivedAt,
        )
        noteDao.upsertNote(note)
        return note.id
    }

    suspend fun setPinned(id: String, pinned: Boolean) = noteDao.setPinned(id, if (pinned) 1 else 0)
    suspend fun deleteNote(id: String) = noteDao.deleteNote(id)

    /** Puts a note away, or brings it back. An archived note is no longer pinned. */
    suspend fun setArchived(id: String, archived: Boolean) =
        noteDao.setArchived(id, if (archived) LocalDate.now().toString() else null)

    fun observeJournal(): Flow<List<JournalEntryEntity>> = noteDao.observeJournal()
    fun observeEntry(date: String): Flow<JournalEntryEntity?> = noteDao.observeEntry(date)
    suspend fun getEntry(date: String): JournalEntryEntity? = noteDao.getEntry(date)

    /**
     * Deletes a day's journal entry and hands back what was deleted, so it can be put back with
     * [restoreEntry]. Its photo files are left where they are, so an undone delete still has them.
     */
    suspend fun deleteEntryForUndo(date: String): JournalEntryEntity? {
        val entry = noteDao.getEntry(date) ?: return null
        noteDao.deleteEntry(date)
        return entry
    }

    /** Puts a deleted journal entry back exactly as it was. */
    suspend fun restoreEntry(entry: JournalEntryEntity) = noteDao.upsertEntry(entry)

    /**
     * Saves a day's journal entry; a day with no text, no mood and no photo has no entry.
     *
     * @param photo file names of the day's photos joined by commas, as [com.momentum.app.util.JournalPhotos] stored them.
     * @param tags the entry's tags joined by commas.
     * @param place where it was written, if the user recorded that.
     */
    suspend fun saveEntry(
        date: String, body: String, mood: Int?, photo: String? = null, tags: String? = null, place: String? = null,
    ) {
        val clean = body.trim()
        if (clean.isEmpty() && mood == null && photo == null) {
            noteDao.deleteEntry(date)
            return
        }
        val existing = noteDao.getEntry(date)
        if (existing != null && existing.body == clean && existing.mood == mood && existing.photo == photo &&
            existing.tags == tags && existing.place == place
        ) return
        noteDao.upsertEntry(
            JournalEntryEntity(
                date = date, body = clean, mood = mood?.coerceIn(1, 5), updatedAt = now(), photo = photo,
                tags = tags?.takeIf { it.isNotBlank() }, place = place?.takeIf { it.isNotBlank() },
                // The moment the day was first written about; later edits keep it.
                writtenAt = existing?.writtenAt ?: now(),
            ),
        )
    }
}
