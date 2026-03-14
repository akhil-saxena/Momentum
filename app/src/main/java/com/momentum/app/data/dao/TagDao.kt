package com.momentum.app.data.dao

import androidx.room.*
import com.momentum.app.data.model.TagEntity
import com.momentum.app.data.model.ProjectTagMap
import kotlinx.coroutines.flow.Flow

@Dao
interface TagDao {
    @Query("SELECT * FROM tags ORDER BY name ASC")
    fun getAllTags(): Flow<List<TagEntity>>

    @Upsert
    suspend fun upsert(tag: TagEntity)

    @Query("DELETE FROM tags WHERE id = :id")
    suspend fun delete(id: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addTagMapping(mapping: ProjectTagMap)

    @Query("DELETE FROM project_tag_map WHERE projectId = :projectId AND tagId = :tagId")
    suspend fun removeTagMapping(projectId: String, tagId: String)

    @Query("SELECT * FROM project_tag_map")
    suspend fun getAllMappings(): List<ProjectTagMap>

    @Query("SELECT * FROM tags")
    suspend fun getAll(): List<TagEntity>
}
