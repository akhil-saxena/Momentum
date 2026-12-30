package com.momentum.app.data.repository

import com.momentum.app.data.dao.HabitDao
import com.momentum.app.data.model.HabitEntity
import com.momentum.app.data.model.HabitLogEntity
import com.momentum.app.util.DateUtils
import com.momentum.app.util.HabitReminderScheduler
import kotlinx.coroutines.flow.Flow
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Reads and changes habits and their daily counts.
 *
 * Two rules are kept here: a day's count never goes below zero or above the habit's target
 * (and a count of zero is stored as no row at all), and every change that affects a habit's
 * reminder is passed on to the [HabitReminderScheduler].
 */
@Singleton
class HabitRepository @Inject constructor(
    private val habitDao: HabitDao,
    private val reminders: HabitReminderScheduler,
) {
    fun observeActive(): Flow<List<HabitEntity>> = habitDao.observeActive()
    fun observeArchived(): Flow<List<HabitEntity>> = habitDao.observeArchived()
    fun observeById(id: String): Flow<HabitEntity?> = habitDao.observeById(id)
    fun observeLogsSince(fromDate: String): Flow<List<HabitLogEntity>> = habitDao.observeLogsSince(fromDate)
    fun observeLogsFor(habitId: String): Flow<List<HabitLogEntity>> = habitDao.observeLogsFor(habitId)

    suspend fun getById(id: String): HabitEntity? = habitDao.getById(id)

    /** Creates a habit starting today and returns its id. */
    suspend fun create(
        name: String, icon: String, color: String, days: Int, targetCount: Int, unit: String,
        reminderTime: String? = null,
    ): String {
        val today = DateUtils.today()
        val habit = HabitEntity(
            id = UUID.randomUUID().toString(),
            name = name.trim(),
            icon = icon,
            color = color,
            days = days,
            targetCount = targetCount.coerceAtLeast(1),
            unit = unit.trim(),
            startDate = today,
            createdAt = today,
            reminderTime = reminderTime,
        )
        habitDao.upsert(habit)
        reminders.schedule(habit)
        return habit.id
    }

    suspend fun update(habit: HabitEntity) {
        val saved = habit.copy(targetCount = habit.targetCount.coerceAtLeast(1))
        habitDao.upsert(saved)
        reminders.schedule(saved)
    }

    suspend fun archive(id: String) {
        habitDao.setArchived(id, DateUtils.today())
        reminders.cancel(id)
    }

    suspend fun unarchive(id: String) {
        habitDao.setArchived(id, null)
        habitDao.getById(id)?.let { reminders.schedule(it) }
    }

    /** Deletes the habit and its whole history. */
    suspend fun delete(id: String) {
        reminders.cancel(id)
        habitDao.deleteLogsFor(id)
        habitDao.deleteHabit(id)
    }

    /**
     * Deletes the habit and hands back the habit with its history, so the delete can be undone
     * with [restore].
     *
     * @return what was deleted, or null if there was no such habit.
     */
    suspend fun deleteForUndo(id: String): DeletedHabit? {
        val habit = habitDao.getById(id) ?: return null
        val deleted = DeletedHabit(habit, habitDao.getLogsFor(id))
        delete(id)
        return deleted
    }

    /** Puts a deleted habit back as it was: same id, every day of its history, and its reminder. */
    suspend fun restore(deleted: DeletedHabit) {
        habitDao.upsert(deleted.habit)
        deleted.logs.forEach { habitDao.upsertLog(it) }
        reminders.schedule(deleted.habit)
    }

    /** Sets the count for one day, clamped to 0..target. */
    suspend fun setCount(habit: HabitEntity, date: String, count: Int) {
        val clamped = count.coerceIn(0, habit.targetCount)
        if (clamped == 0) habitDao.deleteLog(habit.id, date)
        else habitDao.upsertLog(HabitLogEntity(habit.id, date, clamped))
    }

    /**
     * The tap on a habit's check: adds one, and once the target is reached a further tap
     * clears the day. For a plain check-off habit that is simply done / not done.
     *
     * @return the new count.
     */
    suspend fun step(habit: HabitEntity, date: String): Int {
        val current = habitDao.getLog(habit.id, date)?.count ?: 0
        val next = if (current >= habit.targetCount) 0 else current + 1
        setCount(habit, date, next)
        return next
    }

    /** Saves a hand-arranged order: each habit's place is its position in [ids], from 1. */
    suspend fun saveOrder(ids: List<String>) {
        ids.forEachIndexed { index, id -> habitDao.setSortOrder(id, index + 1) }
    }
}

/** A habit and its whole history, held for the few seconds its delete can be undone. */
data class DeletedHabit(val habit: HabitEntity, val logs: List<HabitLogEntity>)
