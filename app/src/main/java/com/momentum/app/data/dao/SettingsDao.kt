package com.momentum.app.data.dao

import androidx.room.*
import com.momentum.app.data.model.SettingsEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for [SettingsEntity].
 *
 * Provides a simple key-value store for app preferences and configuration,
 * with both one-shot reads and observable (Flow-based) access.
 */
@Dao
interface SettingsDao {
    /**
     * Retrieves a setting value by key.
     *
     * @param key the setting key to look up.
     * @return the stored value string, or null if the key does not exist.
     */
    @Query("SELECT value FROM settings WHERE `key` = :key")
    suspend fun get(key: String): String?

    /** Inserts or updates a key-value setting. */
    @Upsert
    suspend fun set(entity: SettingsEntity)

    /**
     * Observes a setting by key, emitting updates whenever the value changes.
     *
     * @param key the setting key to observe.
     * @return a [Flow] that emits the current [SettingsEntity] or null if absent.
     */
    @Query("SELECT * FROM settings WHERE `key` = :key")
    fun observeValue(key: String): Flow<SettingsEntity?>

    /** Returns every setting in the database (used for backup/export). */
    @Query("SELECT * FROM settings")
    suspend fun getAll(): List<SettingsEntity>
}
