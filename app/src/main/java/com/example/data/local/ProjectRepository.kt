package com.example.data.local

import com.example.data.model.Project
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import java.util.UUID

class ProjectRepository(private val projectDao: ProjectDao) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    val allProjects: Flow<List<Project>> = projectDao.observeAllProjects().map { entities ->
        entities.mapNotNull { entity ->
            runCatching { json.decodeFromString<Project>(entity.projectJson) }.getOrNull()
        }
    }

    suspend fun getProject(id: String): Project? {
        val entity = projectDao.getProjectById(id) ?: return null
        return runCatching { json.decodeFromString<Project>(entity.projectJson) }.getOrNull()
    }

    suspend fun saveProject(project: Project) {
        val updated = project.copy(updatedAt = System.currentTimeMillis())
        val entity = ProjectEntity(
            id = updated.id,
            name = updated.name,
            updatedAt = updated.updatedAt,
            createdAt = updated.createdAt,
            totalDurationMs = updated.totalDurationMs,
            coverThumbnailPath = updated.coverThumbnailPath,
            projectJson = json.encodeToString(Project.serializer(), updated)
        )
        projectDao.upsertProject(entity)
    }

    suspend fun renameProject(projectId: String, newName: String) {
        val current = getProject(projectId) ?: return
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        saveProject(current.copy(name = trimmed))
    }

    suspend fun duplicateProject(projectId: String, copySuffix: String): Project? {
        val original = getProject(projectId) ?: return null
        val now = System.currentTimeMillis()
        val copy = original.copy(
            id = UUID.randomUUID().toString(),
            name = "${original.name} ($copySuffix)",
            createdAt = now,
            updatedAt = now
        )
        saveProject(copy)
        return copy
    }

    suspend fun deleteProject(projectId: String) {
        projectDao.deleteProjectById(projectId)
    }
}
