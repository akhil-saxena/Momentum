package com.momentum.app.data.db

import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.momentum.app.data.dao.*
import com.momentum.app.data.model.*

/**
 * Room database for the Momentum app.
 *
 * **Current schema version: 6**
 *
 * Contains tables for projects, tasks, logs, milestones, tags, project-tag mappings,
 * timer sessions, key-value settings, habits with their daily counts, notes, and journal
 * entries.
 *
 * Migrations are defined in the companion object and registered in
 * [com.momentum.app.di.DatabaseModule]. Schemas are exported to `app/schemas/` so each
 * migration is validated against the real DDL.
 *
 * Build this database **only** through `DatabaseModule`. Components that cannot receive
 * constructor injection should resolve the singleton via
 * [com.momentum.app.di.DatabaseEntryPoint] — a private `Room.databaseBuilder` call omits the
 * migration chain and has previously caused data loss.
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
        HabitEntity::class,
        HabitLogEntity::class,
        NoteEntity::class,
        JournalEntryEntity::class,
    ],
    version = 7,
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
    abstract fun habitDao(): HabitDao
    abstract fun noteDao(): NoteDao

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

        /**
         * Migration from v5 to v6: adds habits and their per-day counts, notes, and journal
         * entries, and gives tasks an importance flag and a checklist.
         * DDL copied verbatim from the exported Room schema (app/schemas/.../6.json).
         */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `habits` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, " +
                        "`icon` TEXT NOT NULL, `color` TEXT NOT NULL, `days` INTEGER NOT NULL, " +
                        "`targetCount` INTEGER NOT NULL, `unit` TEXT NOT NULL, `startDate` TEXT NOT NULL, " +
                        "`archivedAt` TEXT, `createdAt` TEXT NOT NULL, `reminderTime` TEXT, " +
                        "`sortOrder` INTEGER NOT NULL, PRIMARY KEY(`id`))",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `habit_logs` (`habitId` TEXT NOT NULL, `date` TEXT NOT NULL, " +
                        "`count` INTEGER NOT NULL, PRIMARY KEY(`habitId`, `date`))",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_habit_logs_date` ON `habit_logs` (`date`)")
                // Tasks gain an "important" flag and a checklist.
                db.execSQL("ALTER TABLE tasks ADD COLUMN priority INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE tasks ADD COLUMN checklist TEXT NOT NULL DEFAULT ''")
                // And a place in the order the list was dragged into.
                db.execSQL("ALTER TABLE tasks ADD COLUMN sortOrder INTEGER NOT NULL DEFAULT 0")
                // Goals can be dragged into order too.
                db.execSQL("ALTER TABLE projects ADD COLUMN sortOrder INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `notes` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, " +
                        "`body` TEXT NOT NULL, `goalId` TEXT, `pinned` INTEGER NOT NULL, " +
                        "`createdAt` TEXT NOT NULL, `updatedAt` TEXT NOT NULL, `checklist` TEXT NOT NULL, PRIMARY KEY(`id`))",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_notes_goalId` ON `notes` (`goalId`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `journal_entries` (`date` TEXT NOT NULL, `body` TEXT NOT NULL, " +
                        "`mood` INTEGER, `updatedAt` TEXT NOT NULL, `photo` TEXT, PRIMARY KEY(`date`))",
                )
            }
        }

        /**
         * Migration from v6 to v7: notes gain a colour, a picture and an archive; journal
         * entries gain tags, a place and the time they were first written. All are optional,
         * so existing rows need no values.
         */
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE notes ADD COLUMN color TEXT")
                db.execSQL("ALTER TABLE notes ADD COLUMN photo TEXT")
                db.execSQL("ALTER TABLE notes ADD COLUMN archivedAt TEXT")
                db.execSQL("ALTER TABLE journal_entries ADD COLUMN tags TEXT")
                db.execSQL("ALTER TABLE journal_entries ADD COLUMN place TEXT")
                db.execSQL("ALTER TABLE journal_entries ADD COLUMN writtenAt TEXT")
            }
        }
    }
}
