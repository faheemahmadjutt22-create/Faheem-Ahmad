package com.example.data

import kotlinx.coroutines.flow.Flow

class ProjectRepository(private val projectDao: ProjectDao) {
    val allProjects: Flow<List<ProjectEntity>> = projectDao.getAllProjects()

    suspend fun getProjectById(id: Int): ProjectEntity? {
        return projectDao.getProjectById(id)
    }

    suspend fun saveProject(project: ProjectEntity): Long {
        return projectDao.insertOrUpdateProject(project)
    }

    suspend fun deleteProject(id: Int) {
        projectDao.deleteProjectById(id)
    }
}
