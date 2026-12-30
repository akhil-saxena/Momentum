package com.momentum.app.data.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.momentum.app.data.model.JournalEntryEntity
import com.momentum.app.data.model.NoteEntity
import kotlinx.coroutines.flow.Flow

/** Data access for notes and journal entries: the two kinds of free writing in the app. */
@Dao
interface NoteDao {
    /** Observes every note: pinned first, then most recently changed. */
    @Query("SELECT * FROM notes ORDER BY pinned DESC, updatedAt DESC")
    fun observeNotes(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun getNote(id: String): NoteEntity?

    @Query("SELECT * FROM notes")
    suspend fun getAllNotes(): List<NoteEntity>

    @Upsert
    suspend fun upsertNote(note: NoteEntity)

    @Query("UPDATE notes SET archivedAt = :archivedAt, pinned = 0 WHERE id = :id")
    suspend fun setArchived(id: String, archivedAt: String?)

    @Query("UPDATE notes SET pinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: String, pinned: Int)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteNote(id: String)

    /** Detaches a deleted goal's notes from it; the notes themselves are kept. */
    @Query("UPDATE notes SET goalId = NULL WHERE goalId = :goalId")
    suspend fun unlinkGoal(goalId: String)

    /** Observes every journal entry, newest day first. */
    @Query("SELECT * FROM journal_entries ORDER BY date DESC")
    fun observeJournal(): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entries WHERE date = :date")
    fun observeEntry(date: String): Flow<JournalEntryEntity?>

    @Query("SELECT * FROM journal_entries WHERE date = :date")
    suspend fun getEntry(date: String): JournalEntryEntity?

    @Query("SELECT * FROM journal_entries")
    suspend fun getAllEntries(): List<JournalEntryEntity>

    @Upsert
    suspend fun upsertEntry(entry: JournalEntryEntity)

    @Query("DELETE FROM journal_entries WHERE date = :date")
    suspend fun deleteEntry(date: String)
}
