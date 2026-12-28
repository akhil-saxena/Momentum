package com.momentum.app.di

import android.content.Context
import com.momentum.app.data.dao.ProjectDao
import com.momentum.app.data.dao.TaskDao
import com.momentum.app.data.db.MomentumDatabase
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

/**
 * Hilt entry point for components that cannot receive constructor injection — most notably
 * [android.appwidget.AppWidgetProvider] broadcast receivers.
 *
 * These used to build their own [MomentumDatabase] with `Room.databaseBuilder(...)`, which
 * silently created a *second* connection configured without the migration chain. In the
 * widget's case it was also configured with `fallbackToDestructiveMigration()`, so tapping a
 * widget checkbox after an app update (before the app itself had been opened and migrated the
 * schema) would erase every goal, task and log. Routing through the singleton removes that
 * class of bug entirely.
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface DatabaseEntryPoint {
    fun database(): MomentumDatabase
    fun taskDao(): TaskDao
    fun projectDao(): ProjectDao
    fun habitDao(): com.momentum.app.data.dao.HabitDao

    companion object {
        /** Resolves the singleton, fully-migrated database graph from any [Context]. */
        fun get(context: Context): DatabaseEntryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            DatabaseEntryPoint::class.java,
        )
    }
}
