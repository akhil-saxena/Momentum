package com.momentum.app.data.dao

import androidx.room.*
import com.momentum.app.data.model.SettingsEntity

@Dao
interface SettingsDao {
    @Query("SELECT value FROM settings WHERE `key` = :key")
    suspend fun get(key: String): String?

    @Upsert
    suspend fun set(entity: SettingsEntity)
}
