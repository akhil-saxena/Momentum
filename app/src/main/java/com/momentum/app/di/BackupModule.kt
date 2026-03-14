package com.momentum.app.di

import android.content.Context
import com.momentum.app.data.repository.GoogleDriveRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object BackupModule {
    @Provides
    @Singleton
    fun provideGoogleDriveRepository(@ApplicationContext context: Context): GoogleDriveRepository {
        return GoogleDriveRepository(context)
    }
}
