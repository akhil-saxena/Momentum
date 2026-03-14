package com.momentum.app.data.repository

import com.momentum.app.data.dao.TagDao
import com.momentum.app.data.model.ProjectTagMap
import com.momentum.app.data.model.TagEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TagRepository @Inject constructor(
    private val tagDao: TagDao,
) {
    fun getAllTags(): Flow<List<TagEntity>> = tagDao.getAllTags()

    suspend fun upsert(tag: TagEntity) = tagDao.upsert(tag)

    suspend fun delete(id: String) = tagDao.delete(id)

    suspend fun addTagToProject(projectId: String, tagId: String) =
        tagDao.addTagMapping(ProjectTagMap(projectId, tagId))

    suspend fun removeTagFromProject(projectId: String, tagId: String) =
        tagDao.removeTagMapping(projectId, tagId)

    suspend fun getAllMappings(): List<ProjectTagMap> = tagDao.getAllMappings()

    suspend fun getProjectTagIds(projectId: String): List<String> =
        tagDao.getAllMappings().filter { it.projectId == projectId }.map { it.tagId }
}
