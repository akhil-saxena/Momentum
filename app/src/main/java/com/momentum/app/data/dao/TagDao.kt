package com.momentum.app.data.dao

import androidx.room.*
import com.momentum.app.data.model.TagEntity
import com.momentum.app.data.model.ProjectTagMap
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for [TagEntity] and the [ProjectTagMap] junction table.
 *
 * Manages tag CRUD operations and the many-to-many relationship between
 * projects and tags.
 */
@Dao
interface TagDao {
    /** Observes all tags, sorted alphabetically by name. */
    @Query("SELECT * FROM tags ORDER BY name ASC")
    fun getAllTags(): Flow<List<TagEntity>>

    /** Inserts or updates a tag. */
    @Upsert
    suspend fun upsert(tag: TagEntity)

    /** Permanently deletes a tag by ID. */
    @Query("DELETE FROM tags WHERE id = :id")
    suspend fun delete(id: String)

    /**
     * Associates a tag with a project. Replaces the mapping if it already exists.
     *
     * @param mapping the project-tag association to create.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addTagMapping(mapping: ProjectTagMap)

    /**
     * Removes the association between a project and a tag.
     *
     * @param projectId the project to dissociate.
     * @param tagId the tag to dissociate.
     */
    @Query("DELETE FROM project_tag_map WHERE projectId = :projectId AND tagId = :tagId")
    suspend fun removeTagMapping(projectId: String, tagId: String)

    /** Removes all tag associations for a project (used when a goal is deleted). */
    @Query("DELETE FROM project_tag_map WHERE projectId = :projectId")
    suspend fun removeAllMappingsForProject(projectId: String)

    /** Removes all project associations for a tag (used when a tag is deleted). */
    @Query("DELETE FROM project_tag_map WHERE tagId = :tagId")
    suspend fun removeAllMappingsForTag(tagId: String)

    /** Returns all project-tag associations (used for backup/export). */
    @Query("SELECT * FROM project_tag_map")
    suspend fun getAllMappings(): List<ProjectTagMap>

    /** Returns every tag in the database (used for backup/export). */
    @Query("SELECT * FROM tags")
    suspend fun getAll(): List<TagEntity>
}
