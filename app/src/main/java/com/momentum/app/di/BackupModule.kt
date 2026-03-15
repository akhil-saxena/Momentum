package com.momentum.app.di

import android.content.Context
import com.momentum.app.data.repository.GoogleDriveRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt dependency injection module that provides backup and cloud sync dependencies.
 *
 * Installed in [SingletonComponent] to ensure a single [GoogleDriveRepository] instance
 * is shared across the application for Google Drive backup and restore operations.
 */
@Module
@InstallIn(SingletonComponent::class)
object BackupModule {
    /**
     * Provides a singleton [GoogleDriveRepository] for interacting with the Google Drive API.
     *
     * @param context the application context used for Google Sign-In and Drive API initialization
     * @return the configured Google Drive repository instance
     */
    @Provides
    @Singleton
    fun provideGoogleDriveRepository(@ApplicationContext context: Context): GoogleDriveRepository {
        return GoogleDriveRepository(context)
    }
}
