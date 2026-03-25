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
     * Provides the singleton [MomentumDatabase] instance configured with migrations
     * and destructive fallback for unhandled schema changes.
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
            .addMigrations(MomentumDatabase.MIGRATION_2_3, MomentumDatabase.MIGRATION_4_5)
            .fallbackToDestructiveMigration()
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
}
