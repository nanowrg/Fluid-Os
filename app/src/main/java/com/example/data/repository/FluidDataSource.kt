package com.example.data.repository

import com.example.data.model.IdeaItem
import com.example.data.model.PriorityLevel
import com.example.data.model.ProjectCategory
import kotlinx.coroutines.flow.Flow

interface FluidDataSource {
    fun observeProjects(userId: String): Flow<List<ProjectCategory>>
    fun observeIdeas(userId: String): Flow<List<IdeaItem>>

    suspend fun createProject(
        userId: String,
        name: String,
        description: String,
        colorIndex: Int,
        iconKey: String
    ): Result<String>

    suspend fun updateProject(
        userId: String,
        projectId: String,
        name: String,
        description: String,
        colorIndex: Int,
        iconKey: String
    ): Result<Unit>

    suspend fun deleteProject(userId: String, projectId: String): Result<Unit>

    suspend fun createIdea(
        userId: String,
        title: String,
        rawText: String,
        aiSummary: String,
        projectId: String,
        projectName: String,
        priorityLevel: PriorityLevel,
        priorityScore: Int,
        estimatedMinutes: Int,
        aiPending: Boolean,
        tags: List<String>,
        reminderText: String,
        reminderAtMillis: Long,
        reminderEnabled: Boolean
    ): Result<String>

    suspend fun toggleIdeaCompletion(
        userId: String,
        ideaId: String,
        completed: Boolean,
        projectId: String
    ): Result<Unit>

    suspend fun updateIdeaClassification(
        userId: String,
        ideaId: String,
        title: String,
        aiSummary: String,
        projectId: String,
        projectName: String,
        priorityLevel: PriorityLevel,
        priorityScore: Int,
        estimatedMinutes: Int,
        aiPending: Boolean,
        tags: List<String>,
        reminderText: String
    ): Result<Unit>

    suspend fun updateIdeaManual(
        userId: String,
        ideaId: String,
        title: String,
        rawText: String,
        aiSummary: String,
        projectId: String,
        projectName: String,
        priorityLevel: PriorityLevel,
        priorityScore: Int,
        estimatedMinutes: Int,
        tags: List<String>
    ): Result<Unit>

    suspend fun updateIdeaReminder(
        userId: String,
        ideaId: String,
        reminderText: String,
        reminderAtMillis: Long,
        reminderEnabled: Boolean
    ): Result<Unit>

    suspend fun updateIdeaSubtasks(
        userId: String,
        ideaId: String,
        subtasks: List<String>
    ): Result<Unit>

    suspend fun updateIdeaDueDate(
        userId: String,
        ideaId: String,
        dueAtMillis: Long
    ): Result<Unit>

    suspend fun logFocusMinutes(
        userId: String,
        ideaId: String,
        projectId: String,
        minutesToAdd: Long
    ): Result<Unit>

    suspend fun deleteIdea(userId: String, ideaId: String): Result<Unit>
}
