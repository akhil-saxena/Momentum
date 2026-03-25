package com.momentum.app.data.db

import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.momentum.app.data.dao.*
import com.momentum.app.data.model.*

/**
 * Room database for the Momentum app.
 *
 * **Current schema version: 4**
 *
 * Contains tables for projects, tasks, logs, milestones, tags, project-tag mappings,
 * timer sessions, and key-value settings. Schema export is disabled; migrations are
 * defined in the companion object.
 */
@Database(
    entities = [
        ProjectEntity::class,
        TaskEntity::class,
        LogEntity::class,
        MilestoneEntity::class,
        TagEntity::class,
        ProjectTagMap::class,
        TimerSessionEntity::class,
        SettingsEntity::class,
    ],
    version = 5,
    exportSchema = false,
)
abstract class MomentumDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun taskDao(): TaskDao
    abstract fun logDao(): LogDao
    abstract fun milestoneDao(): MilestoneDao
    abstract fun tagDao(): TagDao
    abstract fun settingsDao(): SettingsDao
    abstract fun timerDao(): TimerDao

    companion object {
        /** Migration from v2 to v3: adds the confettiShown flag to projects. */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE projects ADD COLUMN confettiShown INTEGER NOT NULL DEFAULT 0")
            }
        }

        /** Migration from v4 to v5: adds performance indices on logs and tasks. */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS index_logs_projectId_date ON logs (projectId, date)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_tasks_goalId ON tasks (goalId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_tasks_dueDate ON tasks (dueDate)")
            }
        }
    }
}
