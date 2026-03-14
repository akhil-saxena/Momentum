package com.momentum.app.data.dao

import androidx.room.*
import com.momentum.app.data.model.SettingsEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SettingsDao {
    @Query("SELECT value FROM settings WHERE `key` = :key")
    suspend fun get(key: String): String?

    @Upsert
    suspend fun set(entity: SettingsEntity)

    @Query("SELECT * FROM settings WHERE `key` = :key")
    fun observeValue(key: String): Flow<SettingsEntity?>

    @Query("SELECT * FROM settings")
    suspend fun getAll(): List<SettingsEntity>
}
