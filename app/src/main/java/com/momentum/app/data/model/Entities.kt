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
    /** JSON array of day-of-week indices (0=Mon) when no work is planned. */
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
