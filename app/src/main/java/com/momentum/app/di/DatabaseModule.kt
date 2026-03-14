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

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): MomentumDatabase {
        return Room.databaseBuilder(
            context,
            MomentumDatabase::class.java,
            "momentum.db",
        )
            .addMigrations(MomentumDatabase.MIGRATION_2_3)
            .fallbackToDestructiveMigration()
            .build()
    }

    @Provides fun provideProjectDao(db: MomentumDatabase) = db.projectDao()
    @Provides fun provideTaskDao(db: MomentumDatabase) = db.taskDao()
    @Provides fun provideLogDao(db: MomentumDatabase) = db.logDao()
    @Provides fun provideMilestoneDao(db: MomentumDatabase) = db.milestoneDao()
    @Provides fun provideTagDao(db: MomentumDatabase) = db.tagDao()
    @Provides fun provideSettingsDao(db: MomentumDatabase) = db.settingsDao()
    @Provides fun provideTimerDao(db: MomentumDatabase) = db.timerDao()
}
