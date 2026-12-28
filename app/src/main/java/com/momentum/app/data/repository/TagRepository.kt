package com.momentum.app.data.repository

import com.momentum.app.data.dao.TagDao
import com.momentum.app.data.model.ProjectTagMap
import com.momentum.app.data.model.TagEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Repository for tag management and project-tag associations.
 *
 * Wraps [TagDao] to provide tag CRUD and the many-to-many linking
 * between projects and tags.
 */
@Singleton
class TagRepository @Inject constructor(
    private val tagDao: TagDao,
) {
    /** Observes all tags sorted alphabetically. */
    fun getAllTags(): Flow<List<TagEntity>> = tagDao.getAllTags()

    /** Creates or updates a tag. */
    suspend fun upsert(tag: TagEntity) = tagDao.upsert(tag)

    /**
     * Permanently deletes a tag and every project association it had.
     *
     * There are no SQL foreign keys on `project_tag_map`, so deleting only the tag row left
     * orphan mappings behind — they survived into backups and made the deleted tag's filter
     * still match projects.
     */
    suspend fun delete(id: String) {
        tagDao.removeAllMappingsForTag(id)
        tagDao.delete(id)
    }

    /**
     * Associates a tag with a project.
     *
     * @param projectId the project to tag.
     * @param tagId the tag to apply.
     */
    suspend fun addTagToProject(projectId: String, tagId: String) =
        tagDao.addTagMapping(ProjectTagMap(projectId, tagId))

    /**
     * Removes a tag association from a project.
     *
     * @param projectId the project to untag.
     * @param tagId the tag to remove.
     */
    suspend fun removeTagFromProject(projectId: String, tagId: String) =
        tagDao.removeTagMapping(projectId, tagId)

    /** Returns all project-tag mappings (used for backup/export). */
    suspend fun getAllMappings(): List<ProjectTagMap> = tagDao.getAllMappings()

    /**
     * Returns the IDs of all tags associated with a specific project.
     *
     * @param projectId the project to query.
     * @return list of tag IDs linked to the project.
     */
    suspend fun getProjectTagIds(projectId: String): List<String> =
        tagDao.getAllMappings().filter { it.projectId == projectId }.map { it.tagId }
}
