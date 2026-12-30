package com.momentum.app.di

import android.content.Context
import androidx.room.Room
import com.momentum.app.data.db.MomentumDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt dependency injection module that provides the Room database instance
 * and all DAO (Data Access Object) dependencies for the application.
 *
 * Installed in [SingletonComponent] so all provided dependencies are application-scoped singletons.
 */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    /**
     * Provides the singleton [MomentumDatabase] instance configured with the complete
     * 1→6 migration chain. A destructive rebuild is used only on downgrade.
     *
     * @param context the application context used to build the database
     * @return the configured Room database instance
     */
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): MomentumDatabase {
        return Room.databaseBuilder(
            context,
            MomentumDatabase::class.java,
            "momentum.db",
        )
            .addMigrations(
                MomentumDatabase.MIGRATION_1_2,
                MomentumDatabase.MIGRATION_2_3,
                MomentumDatabase.MIGRATION_3_4,
                MomentumDatabase.MIGRATION_4_5,
                MomentumDatabase.MIGRATION_5_6,
                MomentumDatabase.MIGRATION_6_7,
            )
            // The full migration chain (1→7) is now present, so upgrades never lose data.
            // Only fall back to a destructive rebuild on a downgrade (unavoidable, and rare).
            .fallbackToDestructiveMigrationOnDowngrade()
            .build()
    }

    /** Provides the [ProjectDao] for goal/project CRUD operations. */
    @Provides fun provideProjectDao(db: MomentumDatabase) = db.projectDao()
    /** Provides the [TaskDao] for task CRUD operations. */
    @Provides fun provideTaskDao(db: MomentumDatabase) = db.taskDao()
    /** Provides the [LogDao] for progress log CRUD operations. */
    @Provides fun provideLogDao(db: MomentumDatabase) = db.logDao()
    /** Provides the [MilestoneDao] for milestone CRUD operations. */
    @Provides fun provideMilestoneDao(db: MomentumDatabase) = db.milestoneDao()
    /** Provides the [TagDao] for tag and tag-mapping CRUD operations. */
    @Provides fun provideTagDao(db: MomentumDatabase) = db.tagDao()
    /** Provides the [SettingsDao] for user settings key-value storage. */
    @Provides fun provideSettingsDao(db: MomentumDatabase) = db.settingsDao()
    /** Provides the [TimerDao] for timer session persistence. */
    @Provides fun provideTimerDao(db: MomentumDatabase) = db.timerDao()
    /** Provides the [HabitDao] for habits and their daily counts. */
    @Provides fun provideHabitDao(db: MomentumDatabase) = db.habitDao()
    /** Provides the [NoteDao] for notes and journal entries. */
    @Provides fun provideNoteDao(db: MomentumDatabase) = db.noteDao()
}
