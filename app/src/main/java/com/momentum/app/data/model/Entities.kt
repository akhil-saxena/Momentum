package com.momentum.app.data.model

import androidx.room.*

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val icon: String = "target",
    val color: String = "#E88D9B",
    val totalTarget: Double? = null,
    val startDate: String? = null,
    val deadline: String? = null,
    val planningMode: String = "fixed",
    val unit: String = "hours",
    val dailyTarget: Double = 0.0,
    val restDays: String = "[]",
    val reminderEnabled: Int = 0,
    val reminderHour: Int = 20,
    val reminderMinute: Int = 0,
    val effortEstimate: Double? = null,
    val archived: Int = 0,
    val confettiShown: Int = 0,
    val createdAt: String,
    val updatedAt: String? = null,
)

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val dueDate: String? = null,
    val dueTime: String? = null,
    val goalId: String? = null,
    val milestoneId: String? = null,
    val effortEstimate: Double? = null,
    val recurring: String? = null,
    val completedAt: String? = null,
    val archivedAt: String? = null,
    val notes: String? = null,
    val createdAt: String,
    val updatedAt: String? = null,
)

@Entity(tableName = "logs")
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

@Entity(tableName = "tags")
data class TagEntity(
    @PrimaryKey val id: String,
    val name: String,
    val color: String = "#6B7280",
    val createdAt: String,
)

@Entity(
    tableName = "project_tag_map",
    primaryKeys = ["projectId", "tagId"],
)
data class ProjectTagMap(
    val projectId: String,
    val tagId: String,
)

@Entity(tableName = "timer_sessions")
data class TimerSessionEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val startTime: String,
    val endTime: String? = null,
    val durationMinutes: Double? = null,
    val date: String,
)

@Entity(tableName = "settings")
data class SettingsEntity(
    @PrimaryKey val key: String,
    val value: String,
)
