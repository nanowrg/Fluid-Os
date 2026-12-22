package com.example.data.repository

import android.content.Context
import com.example.data.model.IdeaItem
import com.example.data.model.PriorityLevel
import com.example.data.model.ProjectCategory
import com.google.firebase.Timestamp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Date
import java.util.UUID

class LocalGuestRepository(context: Context) : FluidDataSource {
    private val storeFile = File(context.applicationContext.filesDir, "fluid_os_local_store.json")
    private val mutex = Mutex()
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var isLoaded = false

    private val _projects = MutableStateFlow<List<ProjectCategory>>(emptyList())
    private val _ideas = MutableStateFlow<List<IdeaItem>>(emptyList())

    init {
        // Load persisted local cache off the main thread to avoid cold-start jank.
        ioScope.launch { ensureLoaded() }
    }

    override fun observeProjects(userId: String): Flow<List<ProjectCategory>> = _projects.asStateFlow()

    override fun observeIdeas(userId: String): Flow<List<IdeaItem>> = _ideas.asStateFlow()

    override suspend fun createProject(
        userId: String,
        name: String,
        description: String,
        colorIndex: Int,
        iconKey: String
    ): Result<String> {
        ensureLoaded()
        return mutex.withLock {
            val id = "proj_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val now = Timestamp.now()
            val project = ProjectCategory(
                id = id,
                userId = userId,
                name = name.trim().take(60),
                description = description.trim().take(500),
                colorIndex = colorIndex.coerceIn(0, 7).toLong(),
                iconKey = iconKey.trim().ifEmpty { "spark" }.take(32),
                totalMinutesSpent = 0L,
                lastActivityAt = now,
                createdAt = now,
                updatedAt = now
            )
            _projects.value = _projects.value + project
            saveToDisk()
            Result.success(id)
        }
    }

    override suspend fun updateProject(
        userId: String,
        projectId: String,
        name: String,
        description: String,
        colorIndex: Int,
        iconKey: String
    ): Result<Unit> {
        ensureLoaded()
        return mutex.withLock {
            val now = Timestamp.now()
            _projects.value = _projects.value.map { proj ->
                if (proj.id == projectId) {
                    proj.copy(
                        name = name.trim().take(60),
                        description = description.trim().take(500),
                        colorIndex = colorIndex.coerceIn(0, 7).toLong(),
                        iconKey = iconKey.trim().ifEmpty { "spark" }.take(32),
                        lastActivityAt = now,
                        updatedAt = now
                    )
                } else {
                    proj
                }
            }
            saveToDisk()
            Result.success(Unit)
        }
    }

    override suspend fun deleteProject(userId: String, projectId: String): Result<Unit> {
        ensureLoaded()
        return mutex.withLock {
            _projects.value = _projects.value.filterNot { it.id == projectId }
            saveToDisk()
            Result.success(Unit)
        }
    }

    override suspend fun createIdea(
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
    ): Result<String> {
        ensureLoaded()
        return mutex.withLock {
        val id = "idea_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val now = Timestamp.now()
        val idea = IdeaItem(
            id = id,
            userId = userId,
            title = title.trim().ifEmpty { rawText.trim() }.take(1200),
            rawText = rawText.trim().take(1200),
            aiSummary = aiSummary.trim().take(400),
            projectId = projectId.trim(),
            projectName = projectName.trim().take(60),
            priorityLevel = priorityLevel.raw,
            priorityScore = priorityScore.coerceIn(1, 100).toLong(),
            estimatedMinutes = estimatedMinutes.coerceIn(1, 600).toLong(),
            focusMinutesLogged = 0L,
            completed = false,
            aiPending = aiPending,
            tags = tags.map { it.trim().take(24) }.filter { it.isNotEmpty() }.take(5),
            reminderText = reminderText.trim().take(200),
            reminderAtMillis = reminderAtMillis.coerceAtLeast(0L),
            reminderEnabled = reminderEnabled,
            completedAt = null,
            createdAt = now,
            updatedAt = now
        )
        _ideas.value = _ideas.value + idea
        if (projectId.isNotBlank()) {
            touchProjectUnlocked(projectId, now)
        }
        saveToDisk()
        Result.success(id)
        }
    }

    override suspend fun toggleIdeaCompletion(
        userId: String,
        ideaId: String,
        completed: Boolean,
        projectId: String
    ): Result<Unit> {
        ensureLoaded()
        return mutex.withLock {
        val now = Timestamp.now()
        _ideas.value = _ideas.value.map { idea ->
            if (idea.id == ideaId) {
                idea.copy(
                    completed = completed,
                    completedAt = if (completed) now else null,
                    updatedAt = now
                )
            } else {
                idea
            }
        }
        if (projectId.isNotBlank()) {
            touchProjectUnlocked(projectId, now)
        }
        saveToDisk()
        Result.success(Unit)
        }
    }

    override suspend fun updateIdeaClassification(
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
    ): Result<Unit> {
        ensureLoaded()
        return mutex.withLock {
        val now = Timestamp.now()
        _ideas.value = _ideas.value.map { idea ->
            if (idea.id == ideaId) {
                idea.copy(
                    title = title.trim().ifEmpty { idea.title }.take(1200),
                    aiSummary = aiSummary.trim().take(400),
                    projectId = projectId.trim(),
                    projectName = projectName.trim().take(60),
                    priorityLevel = priorityLevel.raw,
                    priorityScore = priorityScore.coerceIn(1, 100).toLong(),
                    estimatedMinutes = estimatedMinutes.coerceIn(1, 600).toLong(),
                    aiPending = aiPending,
                    tags = tags.map { it.trim().take(24) }.filter { it.isNotEmpty() }.take(5),
                    reminderText = reminderText.trim().take(200),
                    updatedAt = now
                )
            } else {
                idea
            }
        }
        if (projectId.isNotBlank()) {
            touchProjectUnlocked(projectId, now)
        }
        saveToDisk()
        Result.success(Unit)
        }
    }

    override suspend fun updateIdeaManual(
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
    ): Result<Unit> {
        ensureLoaded()
        return mutex.withLock {
        val now = Timestamp.now()
        _ideas.value = _ideas.value.map { idea ->
            if (idea.id == ideaId) {
                idea.copy(
                    title = title.trim().ifEmpty { rawText.trim() }.take(1200),
                    rawText = rawText.trim().ifEmpty { title.trim() }.take(1200),
                    aiSummary = aiSummary.trim().take(400),
                    projectId = projectId.trim(),
                    projectName = projectName.trim().take(60),
                    priorityLevel = priorityLevel.raw,
                    priorityScore = priorityScore.coerceIn(1, 100).toLong(),
                    estimatedMinutes = estimatedMinutes.coerceIn(1, 600).toLong(),
                    tags = tags.map { it.trim().take(24) }.filter { it.isNotEmpty() }.take(5),
                    updatedAt = now
                )
            } else {
                idea
            }
        }
        if (projectId.isNotBlank()) {
            touchProjectUnlocked(projectId, now)
        }
        saveToDisk()
        Result.success(Unit)
        }
    }

    override suspend fun updateIdeaReminder(
        userId: String,
        ideaId: String,
        reminderText: String,
        reminderAtMillis: Long,
        reminderEnabled: Boolean
    ): Result<Unit> {
        ensureLoaded()
        return mutex.withLock {
            val now = Timestamp.now()
            _ideas.value = _ideas.value.map { idea ->
                if (idea.id == ideaId) {
                    idea.copy(
                        reminderText = reminderText.trim().take(200),
                        reminderAtMillis = reminderAtMillis.coerceAtLeast(0L),
                        reminderEnabled = reminderEnabled,
                        updatedAt = now
                    )
                } else {
                    idea
                }
            }
            saveToDisk()
            Result.success(Unit)
        }
    }

    override suspend fun updateIdeaSubtasks(
        userId: String,
        ideaId: String,
        subtasks: List<String>
    ): Result<Unit> {
        ensureLoaded()
        return mutex.withLock {
            val now = Timestamp.now()
            val clean = subtasks.map { it.trim().take(130) }.filter { it.isNotEmpty() }.take(12)
            _ideas.value = _ideas.value.map { idea ->
                if (idea.id == ideaId) idea.copy(subtasks = clean, updatedAt = now) else idea
            }
            saveToDisk()
            Result.success(Unit)
        }
    }

    override suspend fun updateIdeaDueDate(
        userId: String,
        ideaId: String,
        dueAtMillis: Long
    ): Result<Unit> {
        ensureLoaded()
        return mutex.withLock {
            val now = Timestamp.now()
            _ideas.value = _ideas.value.map { idea ->
                if (idea.id == ideaId) idea.copy(dueAtMillis = dueAtMillis.coerceAtLeast(0L), updatedAt = now) else idea
            }
            saveToDisk()
            Result.success(Unit)
        }
    }

    override suspend fun logFocusMinutes(
        userId: String,
        ideaId: String,
        projectId: String,
        minutesToAdd: Long
    ): Result<Unit> {
        if (minutesToAdd <= 0L) return Result.success(Unit)
        ensureLoaded()
        return mutex.withLock {
            val now = Timestamp.now()
            if (ideaId.isNotBlank()) {
                _ideas.value = _ideas.value.map { idea ->
                    if (idea.id == ideaId) {
                        idea.copy(
                            focusMinutesLogged = idea.focusMinutesLogged + minutesToAdd,
                            updatedAt = now
                        )
                    } else {
                        idea
                    }
                }
            }
            if (projectId.isNotBlank()) {
                _projects.value = _projects.value.map { proj ->
                    if (proj.id == projectId) {
                        proj.copy(
                            totalMinutesSpent = proj.totalMinutesSpent + minutesToAdd,
                            lastActivityAt = now,
                            updatedAt = now
                        )
                    } else {
                        proj
                    }
                }
            }
            saveToDisk()
            Result.success(Unit)
        }
    }

    override suspend fun deleteIdea(userId: String, ideaId: String): Result<Unit> {
        ensureLoaded()
        return mutex.withLock {
            _ideas.value = _ideas.value.filterNot { it.id == ideaId }
            saveToDisk()
            Result.success(Unit)
        }
    }

    suspend fun migrateToCloudAndClear(
        cloudRepo: FluidRepository,
        cloudUserId: String
    ) {
        ensureLoaded()
        val snapshotProjects: List<ProjectCategory>
        val snapshotIdeas: List<IdeaItem>
        mutex.withLock {
            snapshotProjects = _projects.value
            snapshotIdeas = _ideas.value
        }
        if (snapshotProjects.isEmpty() && snapshotIdeas.isEmpty()) return

        val projectIdMap = mutableMapOf<String, String>()
        for (proj in snapshotProjects) {
            val res = cloudRepo.createProject(
                userId = cloudUserId,
                name = proj.name,
                description = proj.description,
                colorIndex = proj.colorIndex.toInt(),
                iconKey = proj.iconKey
            )
            res.onSuccess { newId ->
                projectIdMap[proj.id] = newId
                if (proj.totalMinutesSpent > 0L) {
                    // Add minutes via idea or project if needed; focus minutes from ideas migrate below
                }
            }
        }

        for (idea in snapshotIdeas) {
            val mappedProjId = projectIdMap[idea.projectId] ?: ""
            val createRes = cloudRepo.createIdea(
                userId = cloudUserId,
                title = idea.title,
                rawText = idea.rawText,
                aiSummary = idea.aiSummary,
                projectId = mappedProjId,
                projectName = idea.projectName,
                priorityLevel = idea.priority,
                priorityScore = idea.priorityScore.toInt(),
                estimatedMinutes = idea.estimatedMinutes.toInt(),
                aiPending = idea.aiPending,
                tags = idea.tags,
                reminderText = idea.reminderText,
                reminderAtMillis = idea.reminderAtMillis,
                reminderEnabled = idea.reminderEnabled
            )
            createRes.onSuccess { newIdeaId ->
                if (idea.completed) {
                    cloudRepo.toggleIdeaCompletion(cloudUserId, newIdeaId, true, mappedProjId)
                }
                if (idea.focusMinutesLogged > 0L) {
                    cloudRepo.logFocusMinutes(cloudUserId, newIdeaId, mappedProjId, idea.focusMinutesLogged)
                }
                if (idea.subtasks.isNotEmpty()) {
                    cloudRepo.updateIdeaSubtasks(cloudUserId, newIdeaId, idea.subtasks)
                }
                if (idea.dueAtMillis > 0L) {
                    cloudRepo.updateIdeaDueDate(cloudUserId, newIdeaId, idea.dueAtMillis)
                }
            }
        }

        mutex.withLock {
            _projects.value = emptyList()
            _ideas.value = emptyList()
            if (storeFile.exists()) storeFile.delete()
        }
    }

    private fun touchProjectUnlocked(projectId: String, now: Timestamp) {
        _projects.value = _projects.value.map { proj ->
            if (proj.id == projectId) proj.copy(lastActivityAt = now, updatedAt = now) else proj
        }
    }

    private suspend fun ensureLoaded() {
        if (isLoaded) return
        mutex.withLock {
            if (!isLoaded) {
                loadFromDiskUnlocked()
                isLoaded = true
            }
        }
    }

    private suspend fun loadFromDiskUnlocked() = withContext(Dispatchers.IO) {
        if (!storeFile.exists()) return@withContext
        try {
            val root = JSONObject(storeFile.readText())
            val projArray = root.optJSONArray("projects") ?: JSONArray()
            val loadedProjects = buildList {
                for (i in 0 until projArray.length()) {
                    val obj = projArray.getJSONObject(i)
                    add(
                        ProjectCategory(
                            id = obj.getString("id"),
                            userId = obj.optString("userId", "local_guest"),
                            name = obj.getString("name"),
                            description = obj.optString("description", ""),
                            colorIndex = obj.optLong("colorIndex", 0L),
                            iconKey = obj.optString("iconKey", "spark"),
                            totalMinutesSpent = obj.optLong("totalMinutesSpent", 0L),
                            lastActivityAt = obj.optLong("lastActivityAt", 0L).toTimestampOrNull(),
                            createdAt = obj.optLong("createdAt", 0L).toTimestampOrNull(),
                            updatedAt = obj.optLong("updatedAt", 0L).toTimestampOrNull()
                        )
                    )
                }
            }

            val ideaArray = root.optJSONArray("ideas") ?: JSONArray()
            val loadedIdeas = buildList {
                for (i in 0 until ideaArray.length()) {
                    val obj = ideaArray.getJSONObject(i)
                    val tagsJson = obj.optJSONArray("tags") ?: JSONArray()
                    val tags = (0 until tagsJson.length()).map { tagsJson.getString(it) }
                    val subtasksJson = obj.optJSONArray("subtasks") ?: JSONArray()
                    val subtasks = (0 until subtasksJson.length()).map { subtasksJson.getString(it) }
                    add(
                        IdeaItem(
                            id = obj.getString("id"),
                            userId = obj.optString("userId", "local_guest"),
                            title = obj.getString("title"),
                            rawText = obj.optString("rawText", ""),
                            aiSummary = obj.optString("aiSummary", ""),
                            projectId = obj.optString("projectId", ""),
                            projectName = obj.optString("projectName", "General"),
                            priorityLevel = obj.optString("priorityLevel", PriorityLevel.MEDIUM.raw),
                            priorityScore = obj.optLong("priorityScore", 50L),
                            estimatedMinutes = obj.optLong("estimatedMinutes", 15L),
                            focusMinutesLogged = obj.optLong("focusMinutesLogged", 0L),
                            completed = obj.optBoolean("completed", false),
                            aiPending = obj.optBoolean("aiPending", false),
                            tags = tags,
                            reminderText = obj.optString("reminderText", ""),
                            reminderAtMillis = obj.optLong("reminderAtMillis", 0L),
                            reminderEnabled = obj.optBoolean("reminderEnabled", false),
                            subtasks = subtasks,
                            dueAtMillis = obj.optLong("dueAtMillis", 0L),
                            completedAt = obj.optLong("completedAt", 0L).toTimestampOrNull(),
                            createdAt = obj.optLong("createdAt", 0L).toTimestampOrNull(),
                            updatedAt = obj.optLong("updatedAt", 0L).toTimestampOrNull()
                        )
                    )
                }
            }
            _projects.value = loadedProjects
            _ideas.value = loadedIdeas
        } catch (_: Exception) {
            // Ignore corrupted local cache
        }
    }

    private suspend fun saveToDisk() = withContext(Dispatchers.IO) {
        val root = JSONObject()
        val projArray = JSONArray()
        _projects.value.forEach { p ->
            projArray.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("userId", p.userId)
                    put("name", p.name)
                    put("description", p.description)
                    put("colorIndex", p.colorIndex)
                    put("iconKey", p.iconKey)
                    put("totalMinutesSpent", p.totalMinutesSpent)
                    put("lastActivityAt", p.lastActivityAt?.toDate()?.time ?: 0L)
                    put("createdAt", p.createdAt?.toDate()?.time ?: 0L)
                    put("updatedAt", p.updatedAt?.toDate()?.time ?: 0L)
                }
            )
        }
        val ideaArray = JSONArray()
        _ideas.value.forEach { idea ->
            ideaArray.put(
                JSONObject().apply {
                    put("id", idea.id)
                    put("userId", idea.userId)
                    put("title", idea.title)
                    put("rawText", idea.rawText)
                    put("aiSummary", idea.aiSummary)
                    put("projectId", idea.projectId)
                    put("projectName", idea.projectName)
                    put("priorityLevel", idea.priorityLevel)
                    put("priorityScore", idea.priorityScore)
                    put("estimatedMinutes", idea.estimatedMinutes)
                    put("focusMinutesLogged", idea.focusMinutesLogged)
                    put("completed", idea.completed)
                    put("aiPending", idea.aiPending)
                    put("tags", JSONArray(idea.tags))
                    put("reminderText", idea.reminderText)
                    put("reminderAtMillis", idea.reminderAtMillis)
                    put("reminderEnabled", idea.reminderEnabled)
                    put("subtasks", JSONArray(idea.subtasks))
                    put("dueAtMillis", idea.dueAtMillis)
                    put("completedAt", idea.completedAt?.toDate()?.time ?: 0L)
                    put("createdAt", idea.createdAt?.toDate()?.time ?: 0L)
                    put("updatedAt", idea.updatedAt?.toDate()?.time ?: 0L)
                }
            )
        }
        root.put("projects", projArray)
        root.put("ideas", ideaArray)
        val tmpFile = File(storeFile.parentFile, "${storeFile.name}.tmp")
        tmpFile.writeText(root.toString())
        if (!tmpFile.renameTo(storeFile)) {
            storeFile.writeText(root.toString())
            tmpFile.delete()
        }
    }

    private fun Long.toTimestampOrNull(): Timestamp? =
        if (this > 0L) Timestamp(Date(this)) else null
}
