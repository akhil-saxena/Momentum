package com.momentum.app.widget

import android.content.Context
import androidx.room.Room
import com.momentum.app.data.db.MomentumDatabase

/**
 * Shared Room database accessor for widgets.
 * Widgets run in a separate process context, so they can't share the app's Hilt-provided DB.
 * This singleton ensures all widgets reuse a single connection per process.
 */
object WidgetDatabase {

    @Volatile
    private var INSTANCE: MomentumDatabase? = null

    fun get(context: Context): MomentumDatabase {
        return INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(
                context.applicationContext,
                MomentumDatabase::class.java,
                "momentum.db",
            )
                .addMigrations(MomentumDatabase.MIGRATION_2_3)
                .fallbackToDestructiveMigration()
                .build()
                .also { INSTANCE = it }
        }
    }
}
