package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.IdeaItem
import com.example.data.model.PriorityLevel
import com.example.data.model.ProjectCategory
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FluidRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) : FluidDataSource {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Debes iniciar sesión con Google para acceder a tus datos.")
        if (expectedUserId != null) {
            check(uid == expectedUserId) { "La sesión de usuario cambió; operación cancelada." }
        }
        return uid
    }

    override fun observeProjects(userId: String): Flow<List<ProjectCategory>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/projects"
        emitAll(
            db.collection("users").document(uid).collection("projects")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ProjectCategory::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override fun observeIdeas(userId: String): Flow<List<IdeaItem>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/ideas"
        emitAll(
            db.collection("users").document(uid).collection("ideas")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        IdeaItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override suspend fun createProject(
        userId: String,
        name: String,
        description: String,
        colorIndex: Int,
        iconKey: String
    ): Result<String> {
        var docPath = "users/$userId/projects"
        return try {
            val uid = requireUserId(userId)
            val cleanName = name.trim().take(60)
            require(cleanName.isNotEmpty()) { "El nombre del proyecto no puede estar vacío." }
            val cleanDesc = description.trim().take(500)
            val boundedColor = colorIndex.coerceIn(0, 7).toLong()
            val cleanIcon = iconKey.trim().ifEmpty { "spark" }.take(32)

            val docRef = db.collection("users").document(uid).collection("projects").document()
            docPath = docRef.path

            val payload = mapOf(
                "userId" to uid,
                "name" to cleanName,
                "description" to cleanDesc,
                "colorIndex" to boundedColor,
                "iconKey" to cleanIcon,
                "totalMinutesSpent" to 0L,
                "lastActivityAt" to FieldValue.serverTimestamp(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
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
        var docPath = "users/$userId/projects/$projectId"
        return try {
            val uid = requireUserId(userId)
            require(projectId.isNotBlank()) { "ID de proyecto inválido." }
            val cleanName = name.trim().take(60)
            require(cleanName.isNotEmpty()) { "El nombre del proyecto no puede estar vacío." }
            val cleanDesc = description.trim().take(500)

            val docRef = db.collection("users").document(uid).collection("projects").document(projectId)
            docPath = docRef.path

            docRef.update(
                mapOf(
                    "name" to cleanName,
                    "description" to cleanDesc,
                    "colorIndex" to colorIndex.coerceIn(0, 7).toLong(),
                    "iconKey" to iconKey.trim().ifEmpty { "spark" }.take(32),
                    "lastActivityAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteProject(userId: String, projectId: String): Result<Unit> {
        var docPath = "users/$userId/projects/$projectId"
        return try {
            val uid = requireUserId(userId)
            require(projectId.isNotBlank()) { "ID de proyecto inválido." }
            val docRef = db.collection("users").document(uid).collection("projects").document(projectId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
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
        var docPath = "users/$userId/ideas"
        return try {
            val uid = requireUserId(userId)
            val cleanRaw = rawText.trim().take(1200)
            require(cleanRaw.isNotEmpty()) { "La idea no puede estar vacía." }
            val cleanTitle = title.trim().ifEmpty { cleanRaw }.take(1200)
            val cleanSummary = aiSummary.trim().take(400)
            val cleanProjectId = projectId.trim().take(128)
            val cleanProjectName = projectName.trim().take(60)
            val boundedScore = priorityScore.coerceIn(1, 100).toLong()
            val boundedMinutes = estimatedMinutes.coerceIn(1, 600).toLong()
            val cleanTags = tags.map { it.trim().take(24) }.filter { it.isNotEmpty() }.take(5)
            val cleanReminderText = reminderText.trim().take(200)

            val docRef = db.collection("users").document(uid).collection("ideas").document()
            docPath = docRef.path

            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "rawText" to cleanRaw,
                "aiSummary" to cleanSummary,
                "projectId" to cleanProjectId,
                "projectName" to cleanProjectName,
                "priorityLevel" to priorityLevel.raw,
                "priorityScore" to boundedScore,
                "estimatedMinutes" to boundedMinutes,
                "focusMinutesLogged" to 0L,
                "completed" to false,
                "aiPending" to aiPending,
                "tags" to cleanTags,
                "reminderText" to cleanReminderText,
                "reminderAtMillis" to reminderAtMillis.coerceAtLeast(0L),
                "reminderEnabled" to reminderEnabled,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()

            if (cleanProjectId.isNotBlank()) {
                touchProjectActivity(uid, cleanProjectId)
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun toggleIdeaCompletion(
        userId: String,
        ideaId: String,
        completed: Boolean,
        projectId: String
    ): Result<Unit> {
        var docPath = "users/$userId/ideas/$ideaId"
        return try {
            val uid = requireUserId(userId)
            require(ideaId.isNotBlank()) { "ID de idea inválido." }
            val docRef = db.collection("users").document(uid).collection("ideas").document(ideaId)
            docPath = docRef.path

            val updatePayload = if (completed) {
                mapOf(
                    "completed" to true,
                    "completedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            } else {
                mapOf(
                    "completed" to false,
                    "completedAt" to FieldValue.delete(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            docRef.update(updatePayload).await()

            if (projectId.isNotBlank()) {
                touchProjectActivity(uid, projectId)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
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
        var docPath = "users/$userId/ideas/$ideaId"
        return try {
            val uid = requireUserId(userId)
            require(ideaId.isNotBlank()) { "ID de idea inválido." }
            val docRef = db.collection("users").document(uid).collection("ideas").document(ideaId)
            docPath = docRef.path

            docRef.update(
                mapOf(
                    "title" to title.trim().ifEmpty { "Idea" }.take(1200),
                    "aiSummary" to aiSummary.trim().take(400),
                    "projectId" to projectId.trim().take(128),
                    "projectName" to projectName.trim().take(60),
                    "priorityLevel" to priorityLevel.raw,
                    "priorityScore" to priorityScore.coerceIn(1, 100).toLong(),
                    "estimatedMinutes" to estimatedMinutes.coerceIn(1, 600).toLong(),
                    "aiPending" to aiPending,
                    "tags" to tags.map { it.trim().take(24) }.filter { it.isNotEmpty() }.take(5),
                    "reminderText" to reminderText.trim().take(200),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (projectId.isNotBlank()) {
                touchProjectActivity(uid, projectId)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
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
        var docPath = "users/$userId/ideas/$ideaId"
        return try {
            val uid = requireUserId(userId)
            require(ideaId.isNotBlank()) { "ID de idea inválido." }
            val docRef = db.collection("users").document(uid).collection("ideas").document(ideaId)
            docPath = docRef.path

            docRef.update(
                mapOf(
                    "title" to title.trim().ifEmpty { rawText.trim() }.take(1200),
                    "rawText" to rawText.trim().ifEmpty { title.trim() }.take(1200),
                    "aiSummary" to aiSummary.trim().take(400),
                    "projectId" to projectId.trim().take(128),
                    "projectName" to projectName.trim().take(60),
                    "priorityLevel" to priorityLevel.raw,
                    "priorityScore" to priorityScore.coerceIn(1, 100).toLong(),
                    "estimatedMinutes" to estimatedMinutes.coerceIn(1, 600).toLong(),
                    "tags" to tags.map { it.trim().take(24) }.filter { it.isNotEmpty() }.take(5),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (projectId.isNotBlank()) {
                touchProjectActivity(uid, projectId)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateIdeaReminder(
        userId: String,
        ideaId: String,
        reminderText: String,
        reminderAtMillis: Long,
        reminderEnabled: Boolean
    ): Result<Unit> {
        var docPath = "users/$userId/ideas/$ideaId"
        return try {
            val uid = requireUserId(userId)
            require(ideaId.isNotBlank()) { "ID de idea inválido." }
            val docRef = db.collection("users").document(uid).collection("ideas").document(ideaId)
            docPath = docRef.path

            docRef.update(
                mapOf(
                    "reminderText" to reminderText.trim().take(200),
                    "reminderAtMillis" to reminderAtMillis.coerceAtLeast(0L),
                    "reminderEnabled" to reminderEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateIdeaSubtasks(
        userId: String,
        ideaId: String,
        subtasks: List<String>
    ): Result<Unit> {
        var docPath = "users/$userId/ideas/$ideaId"
        return try {
            val uid = requireUserId(userId)
            require(ideaId.isNotBlank()) { "ID de idea inválido." }
            val clean = subtasks.map { it.trim().take(130) }.filter { it.isNotEmpty() }.take(12)
            val docRef = db.collection("users").document(uid).collection("ideas").document(ideaId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "subtasks" to clean,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateIdeaDueDate(
        userId: String,
        ideaId: String,
        dueAtMillis: Long
    ): Result<Unit> {
        var docPath = "users/$userId/ideas/$ideaId"
        return try {
            val uid = requireUserId(userId)
            require(ideaId.isNotBlank()) { "ID de idea inválido." }
            val docRef = db.collection("users").document(uid).collection("ideas").document(ideaId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "dueAtMillis" to dueAtMillis.coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun logFocusMinutes(
        userId: String,
        ideaId: String,
        projectId: String,
        minutesToAdd: Long
    ): Result<Unit> {
        if (minutesToAdd <= 0L) return Result.success(Unit)
        var docPath = if (ideaId.isNotBlank()) "users/$userId/ideas/$ideaId" else "users/$userId/projects/$projectId"
        return try {
            val uid = requireUserId(userId)
            require(ideaId.isNotBlank() || projectId.isNotBlank()) { "ID de idea o proyecto inválido." }
            if (ideaId.isNotBlank()) {
                val ideaRef = db.collection("users").document(uid).collection("ideas").document(ideaId)
                docPath = ideaRef.path
                ideaRef.update(
                    mapOf(
                        "focusMinutesLogged" to FieldValue.increment(minutesToAdd),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            if (projectId.isNotBlank()) {
                val projectRef = db.collection("users").document(uid).collection("projects").document(projectId)
                docPath = projectRef.path
                projectRef.update(
                    mapOf(
                        "totalMinutesSpent" to FieldValue.increment(minutesToAdd),
                        "lastActivityAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteIdea(userId: String, ideaId: String): Result<Unit> {
        var docPath = "users/$userId/ideas/$ideaId"
        return try {
            val uid = requireUserId(userId)
            require(ideaId.isNotBlank()) { "ID de idea inválido." }
            val docRef = db.collection("users").document(uid).collection("ideas").document(ideaId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun touchProjectActivity(uid: String, projectId: String) {
        val projectRef = db.collection("users").document(uid).collection("projects").document(projectId)
        try {
            projectRef.update(
                mapOf(
                    "lastActivityAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Non-fatal if the project was deleted while an idea still referenced it
            handleFirestoreError(e, OperationType.UPDATE, projectRef.path)
        }
    }
}
