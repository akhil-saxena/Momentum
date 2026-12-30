package com.momentum.app.data.model

import androidx.room.*

/**
 * Room entity representing a project (goal) that the user tracks progress against.
 *
 * Projects are the primary organizational unit in Momentum. Each project has a target,
 * a time range, and a daily plan that drives the dashboard and progress calculations.
 */
@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val icon: String = "target",
    val color: String = "#E88D9B",
    val totalTarget: Double? = null,
    val startDate: String? = null,
    val deadline: String? = null,
    /** Planning mode: "fixed" (constant daily target) or "flexible" (auto-adjusting). */
    val planningMode: String = "fixed",
    val unit: String = "hours",
    val dailyTarget: Double = 0.0,
    /**
     * JSON array of day-of-week indices when no work is planned, e.g. `"[0,6]"` for weekends.
     * Indices are **Sunday-based** (0=Sunday … 6=Saturday), matching both the weekday picker in
     * the goal editor and [com.momentum.app.engine.StreakEngine].
     */
    val restDays: String = "[]",
    val reminderEnabled: Int = 0,
    val reminderHour: Int = 20,
    val reminderMinute: Int = 0,
    val effortEstimate: Double? = null,
    /** 1 if archived (hidden from dashboard), 0 otherwise. */
    val archived: Int = 0,
    /** 1 if the completion confetti animation has already been shown. */
    val confettiShown: Int = 0,
    val createdAt: String,
    val updatedAt: String? = null,
    /** Place in the hand-arranged order of the goal list; 0 until the goal has been dragged. */
    val sortOrder: Int = 0,
)

/**
 * Room entity representing a task -- a discrete action item optionally linked to a project.
 *
 * Tasks can be one-off or recurring, and may have a due date, effort estimate, and notes.
 */
@Entity(
    tableName = "tasks",
    indices = [Index(value = ["goalId"]), Index(value = ["dueDate"])],
)
data class TaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val dueDate: String? = null,
    val dueTime: String? = null,
    /** FK to [ProjectEntity.id]; links this task to a project/goal. */
    val goalId: String? = null,
    /** FK to [MilestoneEntity.id]; optional milestone this task contributes to. */
    val milestoneId: String? = null,
    val effortEstimate: Double? = null,
    /** Recurrence pattern: "daily", "weekly", "monthly", or null for one-off tasks. */
    val recurring: String? = null,
    val completedAt: String? = null,
    val archivedAt: String? = null,
    val notes: String? = null,
    val createdAt: String,
    val updatedAt: String? = null,
    /** 1 marks the task as important: it is flagged and listed ahead of others on its day. */
    val priority: Int = 0,
    /** The task's checklist as text; see [com.momentum.app.util.Checklist]. Empty for none. */
    val checklist: String = "",
    /** Place in the hand-arranged order of the task list; 0 until the task has been dragged. */
    val sortOrder: Int = 0,
)

/**
 * Room entity representing a single work-log entry against a project.
 *
 * Each log records the amount of work done on a specific date, driving all progress
 * and streak calculations.
 */
@Entity(
    tableName = "logs",
    indices = [Index(value = ["projectId", "date"])],
)
data class LogEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val date: String,
    val amount: Double,
    val note: String = "",
    val metric: String = "",
    val createdAt: String,
    val updatedAt: String? = null,
)

/**
 * Room entity representing a milestone checkpoint within a project.
 *
 * Milestones define intermediate targets (by percentage or absolute units) with
 * a target date, allowing users to track sub-goals within a larger project.
 */
@Entity(tableName = "milestones")
data class MilestoneEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val name: String,
    val date: String,
    val targetPercent: Double? = null,
    val targetUnits: Double? = null,
    val status: String = "pending",
)

/**
 * Room entity representing a user-defined tag for categorizing projects.
 */
@Entity(tableName = "tags")
data class TagEntity(
    @PrimaryKey val id: String,
    val name: String,
    val color: String = "#6B7280",
    val createdAt: String,
)

/**
 * Junction entity for the many-to-many relationship between projects and tags.
 */
@Entity(
    tableName = "project_tag_map",
    primaryKeys = ["projectId", "tagId"],
)
data class ProjectTagMap(
    val projectId: String,
    val tagId: String,
)

/**
 * Room entity representing a stopwatch timer session for a project.
 *
 * An active session has a non-null [startTime] and a null [endTime].
 * When stopped, [endTime] and [durationMinutes] are populated.
 */
@Entity(tableName = "timer_sessions")
data class TimerSessionEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val startTime: String,
    val endTime: String? = null,
    val durationMinutes: Double? = null,
    val date: String,
)

/**
 * Key-value store entity for persisting app-level settings and preferences.
 */
@Entity(tableName = "settings")
data class SettingsEntity(
    @PrimaryKey val key: String,
    val value: String,
)

/**
 * Room entity for a habit: something done repeatedly on chosen weekdays, with no end total.
 *
 * A goal counts towards a finish line; a habit only asks "did you do it today?".
 */
@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey val id: String,
    val name: String,
    val icon: String = "sun",
    val color: String = "#3F9160",
    /**
     * Scheduled weekdays as a bitmask: bit 0 = Monday … bit 6 = Sunday, so 127 is every day.
     * See [com.momentum.app.engine.HabitEngine] for reading and writing it.
     */
    val days: Int = 127,
    /** How many times it should be done on a scheduled day; 1 is a plain check-off. */
    val targetCount: Int = 1,
    /** What is being counted when [targetCount] is above 1 ("glasses"); blank otherwise. */
    val unit: String = "",
    /** First day the habit applies, ISO date. Days before it never count as missed. */
    val startDate: String,
    /** ISO date the habit was archived, or null while it is active. */
    val archivedAt: String? = null,
    val createdAt: String,
    /** Time of day for a reminder on scheduled days, as "HH:mm"; null for no reminder. */
    val reminderTime: String? = null,
    /** Place in the hand-arranged order of the habit list; 0 until the habit has been dragged. */
    val sortOrder: Int = 0,
)

/**
 * How many times a habit was done on one day. A day with no row means "not done"; rows are
 * deleted, never stored with a zero count.
 */
@Entity(
    tableName = "habit_logs",
    primaryKeys = ["habitId", "date"],
    indices = [Index(value = ["date"])],
)
data class HabitLogEntity(
    val habitId: String,
    val date: String,
    val count: Int,
)

/**
 * Room entity for a note: free text the user wants to keep, optionally about one goal.
 */
@Entity(tableName = "notes", indices = [Index(value = ["goalId"])])
data class NoteEntity(
    @PrimaryKey val id: String,
    val title: String,
    val body: String,
    /** The goal this note is about, or null. Cleared, not cascaded, when the goal is deleted. */
    val goalId: String? = null,
    /** 1 keeps the note at the top of the list. */
    val pinned: Int = 0,
    /** ISO date the note was created. */
    val createdAt: String,
    /** ISO date-time of the last change; the list is ordered by it. */
    val updatedAt: String,
    /** The note's checklist as text; see [com.momentum.app.util.Checklist]. Empty for none. */
    val checklist: String = "",
    /** Name of the note's colour, see [com.momentum.app.ui.screens.notes.NoteColor]; null for plain. */
    val color: String? = null,
    /** File name of the note's picture in the app's private photo folder; null for none. */
    val photo: String? = null,
    /** ISO date the note was archived; null while it is in the list. */
    val archivedAt: String? = null,
)

/**
 * Room entity for a journal entry. There is at most one per day, keyed by its ISO date.
 */
@Entity(tableName = "journal_entries")
data class JournalEntryEntity(
    @PrimaryKey val date: String,
    val body: String,
    /** How the day felt, 1 (rough) to 5 (great); null if not chosen. */
    val mood: Int? = null,
    /** ISO date-time of the last change. */
    val updatedAt: String,
    /**
     * File names of the day's photos inside the app's private journal folder, joined by commas
     * in the order they were added; null for none. Before version 7 there was at most one.
     */
    val photo: String? = null,
    /** The entry's tags, joined by commas, without the hash; null for none. */
    val tags: String? = null,
    /** Where the entry was written, as the user chose to record it ("Indiranagar, Bengaluru"); null for none. */
    val place: String? = null,
    /** ISO date-time the entry was first written; null for entries from before version 7. */
    val writtenAt: String? = null,
)
