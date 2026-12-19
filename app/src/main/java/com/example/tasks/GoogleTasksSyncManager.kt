package com.example.tasks

import android.content.Context
import com.example.data.model.IdeaItem
import com.example.data.model.PriorityLevel
import com.example.data.model.ProjectCategory
import com.example.data.repository.FluidDataSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

data class GoogleTasksSyncSummary(
    val pushedToGoogle: Int,
    val pulledFromGoogle: Int,
    val listsCreated: Int
)

private data class TaskLink(
    val taskListId: String,
    val taskId: String
)

/**
 * Coordinates idempotent bidirectional sync between Fluid OS projects/ideas
 * and Google Tasks lists/tasks. Only opaque ID mappings are stored locally
 * (never OAuth access tokens).
 */
class GoogleTasksSyncManager(
    context: Context,
    private val api: GoogleTasksApiClient = GoogleTasksApiClient()
) {
    private val mapFile = File(context.applicationContext.filesDir, "google_tasks_sync_map.json")

    suspend fun sync(
        accessToken: String,
        repository: FluidDataSource,
        userId: String,
        currentProjects: List<ProjectCategory>,
        currentIdeas: List<IdeaItem>
    ): Result<GoogleTasksSyncSummary> = runCatching {
        var pushed = 0
        var pulled = 0
        var listsCreated = 0

        val links = loadLinks().toMutableMap()
        val remoteLists = api.listTaskLists(accessToken).getOrThrow().toMutableList()

        // Track project name -> RemoteTaskList (case-insensitive)
        val listByNormalizedName = remoteLists.associateBy { it.title.trim().lowercase() }.toMutableMap()

        // Default list for ideas assigned to "General"
        val defaultList = remoteLists.firstOrNull {
            val lower = it.title.trim().lowercase()
            lower == "mis tareas" || lower == "my tasks" || lower == "fluid os"
        } ?: remoteLists.firstOrNull()
            ?: api.createTaskList(accessToken, "Fluid OS").getOrThrow().also {
                remoteLists.add(it)
                listByNormalizedName[it.title.trim().lowercase()] = it
                listsCreated++
            }

        // 1. Ensure each Fluid OS project has a matching Google Tasks list
        val listByProjectId = mutableMapOf<String, RemoteTaskList>()
        for (project in currentProjects) {
            val key = project.name.trim().lowercase()
            val existing = listByNormalizedName[key]
            val targetList = if (existing != null) {
                existing
            } else {
                api.createTaskList(accessToken, project.name).getOrThrow().also { created ->
                    remoteLists.add(created)
                    listByNormalizedName[key] = created
                    listsCreated++
                }
            }
            listByProjectId[project.id] = targetList
        }

        // 2. Fetch existing tasks from all relevant lists
        val remoteTasksByListId = mutableMapOf<String, List<RemoteTask>>()
        val remoteTaskById = mutableMapOf<String, RemoteTask>()
        for (list in remoteLists) {
            val tasks = api.listTasks(accessToken, list.id).getOrElse { emptyList() }
                .filterNot { it.deleted }
            remoteTasksByListId[list.id] = tasks
            tasks.forEach { remoteTaskById[it.id] = it }
        }

        val projectByListId = mutableMapOf<String, ProjectCategory>()
        listByProjectId.forEach { (projId, rList) ->
            currentProjects.firstOrNull { it.id == projId }?.let { projectByListId[rList.id] = it }
        }

        val linkedRemoteTaskIds = mutableSetOf<String>()

        // 3. Push / reconcile Fluid OS ideas -> Google Tasks
        for (idea in currentIdeas) {
            val targetList = if (idea.projectId.isNotBlank()) {
                listByProjectId[idea.projectId] ?: defaultList
            } else {
                defaultList
            }

            val existingLink = links[idea.id]
            val remoteMatch = existingLink?.let { remoteTaskById[it.taskId] }
                ?: remoteTasksByListId[targetList.id]?.firstOrNull {
                    it.title.trim().equals(idea.title.trim(), ignoreCase = true)
                }

            val notes = buildNotes(idea)
            val dueMillis = when {
                idea.dueAtMillis > 0L -> idea.dueAtMillis
                idea.reminderEnabled && idea.reminderAtMillis > 0L -> idea.reminderAtMillis
                else -> 0L
            }

            if (remoteMatch != null) {
                linkedRemoteTaskIds.add(remoteMatch.id)
                links[idea.id] = TaskLink(remoteMatch.taskListId, remoteMatch.id)

                // If Google Tasks says completed while local is pending, honor remote completion
                val ideaUpdatedMs = idea.updatedAt?.toDate()?.time ?: 0L
                if (remoteMatch.completed != idea.completed && remoteMatch.updatedMillis > ideaUpdatedMs) {
                    repository.toggleIdeaCompletion(
                        userId = userId,
                        ideaId = idea.id,
                        completed = remoteMatch.completed,
                        projectId = idea.projectId
                    )
                    pulled++
                } else if (
                    remoteMatch.title != idea.title ||
                    remoteMatch.completed != idea.completed ||
                    remoteMatch.notes != notes
                ) {
                    api.updateTask(
                        accessToken = accessToken,
                        taskListId = remoteMatch.taskListId,
                        taskId = remoteMatch.id,
                        title = idea.title,
                        notes = notes,
                        completed = idea.completed,
                        dueMillis = dueMillis
                    ).onSuccess { pushed++ }
                }
            } else {
                api.createTask(
                    accessToken = accessToken,
                    taskListId = targetList.id,
                    title = idea.title,
                    notes = notes,
                    completed = idea.completed,
                    dueMillis = dueMillis
                ).onSuccess { created ->
                    linkedRemoteTaskIds.add(created.id)
                    links[idea.id] = TaskLink(targetList.id, created.id)
                    pushed++
                }
            }
        }

        // 4. Import new Google Tasks -> Fluid OS ideas
        val existingRemoteIdsInMap = links.values.map { it.taskId }.toSet()
        for (list in remoteLists) {
            val tasks = remoteTasksByListId[list.id].orEmpty()
            val mappedProject = projectByListId[list.id]
            for (task in tasks) {
                if (task.id in linkedRemoteTaskIds || task.id in existingRemoteIdsInMap) continue
                val parsedScore = parsePriorityScoreFromNotes(task.notes) ?: 55
                val cleanNotes = stripFluidMarker(task.notes)
                val createRes = repository.createIdea(
                    userId = userId,
                    title = task.title,
                    rawText = if (cleanNotes.isNotBlank()) "${task.title} — $cleanNotes" else task.title,
                    aiSummary = cleanNotes,
                    projectId = mappedProject?.id ?: "",
                    projectName = mappedProject?.name ?: "General",
                    priorityLevel = PriorityLevel.fromScore(parsedScore),
                    priorityScore = parsedScore,
                    estimatedMinutes = 20,
                    aiPending = false,
                    tags = listOf("google-tasks"),
                    reminderText = task.title,
                    reminderAtMillis = task.dueMillis,
                    reminderEnabled = task.dueMillis > System.currentTimeMillis()
                )
                createRes.onSuccess { newIdeaId ->
                    if (task.completed) {
                        repository.toggleIdeaCompletion(
                            userId = userId,
                            ideaId = newIdeaId,
                            completed = true,
                            projectId = mappedProject?.id ?: ""
                        )
                    }
                    links[newIdeaId] = TaskLink(list.id, task.id)
                    pulled++
                }
            }
        }

        saveLinks(links)
        GoogleTasksSyncSummary(
            pushedToGoogle = pushed,
            pulledFromGoogle = pulled,
            listsCreated = listsCreated
        )
    }

    suspend fun clearLocalMapping() = withContext(Dispatchers.IO) {
        if (mapFile.exists()) mapFile.delete()
    }

    private fun buildNotes(idea: IdeaItem): String {
        val base = buildString {
            if (idea.aiSummary.isNotBlank()) append(idea.aiSummary.trim())
            if (idea.rawText.isNotBlank() && !idea.rawText.equals(idea.title, ignoreCase = true)) {
                if (isNotEmpty()) append("\n\n")
                append(idea.rawText.trim().take(500))
            }
            val subtasks = idea.parsedSubtasks
            if (subtasks.isNotEmpty()) {
                if (isNotEmpty()) append("\n\n")
                append("Pasos:")
                subtasks.forEach { st ->
                    append("\n${if (st.done) "✓" else "○"} ${st.text}")
                }
            }
        }
        return if (base.isBlank()) {
            "[FluidOS:score=${idea.priorityScore}]"
        } else {
            "$base\n\n[FluidOS:score=${idea.priorityScore}]"
        }
    }

    private fun parsePriorityScoreFromNotes(notes: String): Int? {
        val match = Regex("\\[FluidOS:score=(\\d{1,3})]").find(notes) ?: return null
        return match.groupValues[1].toIntOrNull()?.coerceIn(1, 100)
    }

    private fun stripFluidMarker(notes: String): String =
        notes.replace(Regex("\\s*\\[FluidOS:score=\\d{1,3}]"), "").trim()

    private suspend fun loadLinks(): Map<String, TaskLink> = withContext(Dispatchers.IO) {
        if (!mapFile.exists()) return@withContext emptyMap()
        runCatching {
            val root = JSONObject(mapFile.readText())
            buildMap {
                val keys = root.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val obj = root.optJSONObject(key) ?: continue
                    val listId = obj.optString("listId")
                    val taskId = obj.optString("taskId")
                    if (listId.isNotBlank() && taskId.isNotBlank()) {
                        put(key, TaskLink(listId, taskId))
                    }
                }
            }
        }.getOrDefault(emptyMap())
    }

    private suspend fun saveLinks(links: Map<String, TaskLink>) = withContext(Dispatchers.IO) {
        val root = JSONObject()
        links.forEach { (ideaId, link) ->
            root.put(
                ideaId,
                JSONObject()
                    .put("listId", link.taskListId)
                    .put("taskId", link.taskId)
            )
        }
        mapFile.writeText(root.toString())
    }
}
