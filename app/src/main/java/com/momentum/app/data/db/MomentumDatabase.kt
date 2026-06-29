package com.momentum.app.data.db

import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.momentum.app.data.dao.*
import com.momentum.app.data.model.*

/**
 * Room database for the Momentum app.
 *
 * **Current schema version: 5**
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
    exportSchema = true,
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
        /**
         * Migration from v1 to v2: adds the timer_sessions and settings tables.
         * (Previously these were created only via destructive fallback, wiping v1 users.)
         * DDL copied verbatim from the exported Room schema so it matches the expected schema exactly.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `timer_sessions` (`id` TEXT NOT NULL, " +
                        "`projectId` TEXT NOT NULL, `startTime` TEXT NOT NULL, `endTime` TEXT, " +
                        "`durationMinutes` REAL, `date` TEXT NOT NULL, PRIMARY KEY(`id`))",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `settings` (`key` TEXT NOT NULL, " +
                        "`value` TEXT NOT NULL, PRIMARY KEY(`key`))",
                )
            }
        }

        /** Migration from v2 to v3: adds the confettiShown flag to projects. */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE projects ADD COLUMN confettiShown INTEGER NOT NULL DEFAULT 0")
            }
        }

        /**
         * Migration from v3 to v4: adds the nullable archivedAt column to tasks.
         * (Previously the v4 version bump shipped without this migration, wiping v3 users.)
         */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN archivedAt TEXT")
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
