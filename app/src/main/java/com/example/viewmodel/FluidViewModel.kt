package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.GeminiIdeaClassifier
import com.example.data.model.AiInsightState
import com.example.data.model.DashboardStats
import com.example.data.model.IdeaFilterMode
import com.example.data.model.IdeaItem
import com.example.data.model.PriorityLevel
import com.example.data.model.ProjectAnalyticsItem
import com.example.data.model.ProjectCategory
import com.example.data.model.UiState
import com.example.data.repository.FluidDataSource
import com.example.data.repository.NetworkConnectivityObserver
import com.example.notifications.ReminderScheduler
import com.example.tasks.GoogleTasksSyncManager
import com.example.tasks.GoogleTasksUnauthorizedException
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

data class ActiveFocusSession(
    val ideaId: String,
    val ideaTitle: String,
    val projectId: String,
    val elapsedSeconds: Long
)

data class GoogleTasksUiState(
    val isSyncing: Boolean = false,
    val lastSyncMessage: String? = null,
    val errorMessage: String? = null
)

class FluidViewModel(
    private val repository: FluidDataSource,
    private val classifier: GeminiIdeaClassifier,
    private val connectivityObserver: NetworkConnectivityObserver,
    private val reminderScheduler: ReminderScheduler,
    private val currentUserId: String,
    private val tasksSyncManager: GoogleTasksSyncManager? = null
) : ViewModel() {

    val isOnline: StateFlow<Boolean> = connectivityObserver.observeIsOnline()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = connectivityObserver.isCurrentlyOnline()
        )

    val projectsState: StateFlow<UiState<List<ProjectCategory>>> = repository.observeProjects(currentUserId)
        .map<List<ProjectCategory>, UiState<List<ProjectCategory>>> { list ->
            UiState.Success(list.sortedByDescending { it.lastActivityAt?.seconds ?: 0L })
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing projects", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "No se pudieron cargar los proyectos."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val ideasState: StateFlow<UiState<List<IdeaItem>>> = repository.observeIdeas(currentUserId)
        .map<List<IdeaItem>, UiState<List<IdeaItem>>> { list ->
            val sorted = list.sortedWith(
                compareBy<IdeaItem> { it.completed }
                    .thenByDescending { it.priorityScore }
                    .thenByDescending { it.createdAt?.seconds ?: 0L }
            )
            UiState.Success(sorted)
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing ideas", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "No se pudieron cargar las ideas."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    private val _selectedProjectFilterId = MutableStateFlow<String?>(null)
    val selectedProjectFilterId: StateFlow<String?> = _selectedProjectFilterId.asStateFlow()

    private val _filterMode = MutableStateFlow(IdeaFilterMode.PENDING)
    val filterMode: StateFlow<IdeaFilterMode> = _filterMode.asStateFlow()

    private val _isCapturing = MutableStateFlow(false)
    val isCapturing: StateFlow<Boolean> = _isCapturing.asStateFlow()

    private val _reclassifyingIdeaId = MutableStateFlow<String?>(null)
    val reclassifyingIdeaId: StateFlow<String?> = _reclassifyingIdeaId.asStateFlow()

    private val _statusBannerMessage = MutableStateFlow<String?>(null)
    val statusBannerMessage: StateFlow<String?> = _statusBannerMessage.asStateFlow()

    private val _activeFocus = MutableStateFlow<ActiveFocusSession?>(null)
    val activeFocus: StateFlow<ActiveFocusSession?> = _activeFocus.asStateFlow()

    private val _aiDigestState = MutableStateFlow<AiInsightState>(AiInsightState.Idle)
    val aiDigestState: StateFlow<AiInsightState> = _aiDigestState.asStateFlow()

    private val _googleTasksState = MutableStateFlow(GoogleTasksUiState())
    val googleTasksState: StateFlow<GoogleTasksUiState> = _googleTasksState.asStateFlow()

    private var timerJob: Job? = null

    val dashboardStats: StateFlow<DashboardStats> = combine(
        projectsState,
        ideasState
    ) { projUi, ideasUi ->
        val projects = (projUi as? UiState.Success)?.data ?: emptyList()
        val ideas = (ideasUi as? UiState.Success)?.data ?: emptyList()
        computeStats(projects, ideas)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = DashboardStats()
    )

    fun setProjectFilter(projectId: String?) {
        _selectedProjectFilterId.value = projectId
    }

    fun setFilterMode(mode: IdeaFilterMode) {
        _filterMode.value = mode
    }

    fun dismissBanner() {
        _statusBannerMessage.value = null
    }

    fun captureIdea(
        rawText: String,
        manualProjectId: String? = null,
        autoScheduleReminder: Boolean = true
    ) {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty() || _isCapturing.value) return

        val projects = (projectsState.value as? UiState.Success)?.data ?: emptyList()
        val online = isOnline.value

        viewModelScope.launch {
            _isCapturing.value = true
            try {
                val nowLabel = SimpleDateFormat("EEEE dd MMM yyyy, HH:mm", Locale("es", "ES")).format(Date())
                val classification = if (online) {
                    try {
                        classifier.classifyIdea(trimmed, projects, nowLabel)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.e(TAG, "Gemini classification error", e)
                        _statusBannerMessage.value =
                            "Gemini no respondió (${e.localizedMessage ?: "error"}); guardada en modo local para reintento."
                        classifier.classifyOfflineFallback(trimmed, projects)
                    }
                } else {
                    classifier.classifyOfflineFallback(trimmed, projects)
                }

                val forcedProject = manualProjectId?.let { id -> projects.firstOrNull { it.id == id } }
                val finalProjectId = forcedProject?.id ?: classification.matchedProjectId
                val finalProjectName = forcedProject?.name ?: classification.matchedProjectName

                val shouldSchedule = autoScheduleReminder &&
                    reminderScheduler.hasNotificationPermission() &&
                    !classification.isOfflineFallback
                val triggerAt = if (shouldSchedule) {
                    System.currentTimeMillis() + classification.suggestedDelayMinutes * 60_000L
                } else {
                    0L
                }

                val createResult = repository.createIdea(
                    userId = currentUserId,
                    title = classification.title,
                    rawText = trimmed,
                    aiSummary = classification.aiSummary,
                    projectId = finalProjectId,
                    projectName = finalProjectName,
                    priorityLevel = classification.priorityLevel,
                    priorityScore = classification.priorityScore,
                    estimatedMinutes = classification.estimatedMinutes,
                    aiPending = classification.isOfflineFallback,
                    tags = classification.tags,
                    reminderText = classification.reminderText,
                    reminderAtMillis = triggerAt,
                    reminderEnabled = shouldSchedule
                )

                createResult.onSuccess { newId ->
                    if (shouldSchedule && triggerAt > 0L) {
                        reminderScheduler.scheduleReminder(
                            ideaId = newId,
                            title = classification.title,
                            body = classification.reminderText,
                            projectName = finalProjectName,
                            triggerAtMillis = triggerAt
                        )
                    }
                    _statusBannerMessage.value = if (classification.isOfflineFallback) {
                        "Idea guardada offline en «$finalProjectName» · Pendiente de IA"
                    } else {
                        "Gemini clasificó en «$finalProjectName» · Prioridad ${classification.priorityScore}/100"
                    }
                }.onFailure { err ->
                    _statusBannerMessage.value = err.localizedMessage ?: "Error al guardar la idea."
                }
            } finally {
                _isCapturing.value = false
            }
        }
    }

    fun reclassifyIdeaWithGemini(idea: IdeaItem) {
        if (!isOnline.value) {
            _statusBannerMessage.value = "Conéctate a internet para reclasificar con Gemini."
            return
        }
        val projects = (projectsState.value as? UiState.Success)?.data ?: emptyList()
        viewModelScope.launch {
            _reclassifyingIdeaId.value = idea.id
            try {
                val nowLabel = SimpleDateFormat("EEEE dd MMM yyyy, HH:mm", Locale("es", "ES")).format(Date())
                val result = classifier.classifyIdea(idea.rawText, projects, nowLabel)
                repository.updateIdeaClassification(
                    userId = currentUserId,
                    ideaId = idea.id,
                    title = result.title,
                    aiSummary = result.aiSummary,
                    projectId = result.matchedProjectId,
                    projectName = result.matchedProjectName,
                    priorityLevel = result.priorityLevel,
                    priorityScore = result.priorityScore,
                    estimatedMinutes = result.estimatedMinutes,
                    aiPending = false,
                    tags = result.tags,
                    reminderText = result.reminderText
                ).onSuccess {
                    _statusBannerMessage.value = "Reclasificada en «${result.matchedProjectName}» (${result.priorityScore}/100)"
                }.onFailure { err ->
                    _statusBannerMessage.value = err.localizedMessage ?: "Error al actualizar clasificación."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Reclassification failed", e)
                _statusBannerMessage.value = "Error Gemini: ${e.localizedMessage ?: "desconocido"}"
            } finally {
                _reclassifyingIdeaId.value = null
            }
        }
    }

    fun syncPendingOfflineIdeas() {
        val ideas = (ideasState.value as? UiState.Success)?.data ?: return
        val pending = ideas.filter { it.aiPending && !it.completed }
        if (pending.isEmpty()) {
            _statusBannerMessage.value = "Todas tus ideas ya están clasificadas por Gemini."
            return
        }
        if (!isOnline.value) {
            _statusBannerMessage.value = "Sin conexión. Se sincronizarán al volver online."
            return
        }
        val projects = (projectsState.value as? UiState.Success)?.data ?: emptyList()
        viewModelScope.launch {
            var syncedCount = 0
            val nowLabel = SimpleDateFormat("EEEE dd MMM yyyy, HH:mm", Locale("es", "ES")).format(Date())
            for (idea in pending) {
                try {
                    val res = classifier.classifyIdea(idea.rawText, projects, nowLabel)
                    val write = repository.updateIdeaClassification(
                        userId = currentUserId,
                        ideaId = idea.id,
                        title = res.title,
                        aiSummary = res.aiSummary,
                        projectId = res.matchedProjectId,
                        projectName = res.matchedProjectName,
                        priorityLevel = res.priorityLevel,
                        priorityScore = res.priorityScore,
                        estimatedMinutes = res.estimatedMinutes,
                        aiPending = false,
                        tags = res.tags,
                        reminderText = res.reminderText
                    )
                    if (write.isSuccess) syncedCount++
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "Sync pending idea failed: ${idea.id}", e)
                }
            }
            _statusBannerMessage.value = "Gemini clasificó $syncedCount ideas pendientes."
        }
    }

    fun toggleIdeaCompletion(idea: IdeaItem) {
        val nextState = !idea.completed
        viewModelScope.launch {
            if (nextState && _activeFocus.value?.ideaId == idea.id) {
                stopAndSaveFocusSession()
            }
            if (nextState && idea.reminderEnabled) {
                reminderScheduler.cancelReminder(idea.id)
            }
            repository.toggleIdeaCompletion(
                userId = currentUserId,
                ideaId = idea.id,
                completed = nextState,
                projectId = idea.projectId
            ).onFailure { err ->
                _statusBannerMessage.value = err.localizedMessage ?: "No se pudo actualizar el estado."
            }
        }
    }

    fun updateIdeaManual(
        idea: IdeaItem,
        title: String,
        rawText: String,
        aiSummary: String,
        project: ProjectCategory?,
        priorityLevel: PriorityLevel,
        priorityScore: Int,
        estimatedMinutes: Int
    ) {
        viewModelScope.launch {
            repository.updateIdeaManual(
                userId = currentUserId,
                ideaId = idea.id,
                title = title,
                rawText = rawText,
                aiSummary = aiSummary,
                projectId = project?.id ?: "",
                projectName = project?.name ?: "General",
                priorityLevel = priorityLevel,
                priorityScore = priorityScore,
                estimatedMinutes = estimatedMinutes,
                tags = idea.tags
            ).onSuccess {
                _statusBannerMessage.value = "Idea actualizada."
            }.onFailure { err ->
                _statusBannerMessage.value = err.localizedMessage ?: "Error al guardar cambios."
            }
        }
    }

    fun scheduleCustomReminder(idea: IdeaItem, delayMinutes: Int, customMessage: String) {
        val triggerAt = System.currentTimeMillis() + delayMinutes * 60_000L
        val msg = customMessage.trim().ifBlank {
            idea.reminderText.ifBlank { "Retomar: ${idea.title}" }
        }
        viewModelScope.launch {
            repository.updateIdeaReminder(
                userId = currentUserId,
                ideaId = idea.id,
                reminderText = msg,
                reminderAtMillis = triggerAt,
                reminderEnabled = true
            ).onSuccess {
                reminderScheduler.scheduleReminder(
                    ideaId = idea.id,
                    title = idea.title,
                    body = msg,
                    projectName = idea.projectName,
                    triggerAtMillis = triggerAt
                )
                _statusBannerMessage.value = "Recordatorio programado en ${formatDelay(delayMinutes)}."
            }.onFailure { err ->
                _statusBannerMessage.value = err.localizedMessage ?: "Error al programar recordatorio."
            }
        }
    }

    fun cancelIdeaReminder(idea: IdeaItem) {
        viewModelScope.launch {
            reminderScheduler.cancelReminder(idea.id)
            repository.updateIdeaReminder(
                userId = currentUserId,
                ideaId = idea.id,
                reminderText = idea.reminderText,
                reminderAtMillis = 0L,
                reminderEnabled = false
            )
        }
    }

    fun deleteIdea(idea: IdeaItem) {
        viewModelScope.launch {
            if (_activeFocus.value?.ideaId == idea.id) {
                timerJob?.cancel()
                _activeFocus.value = null
            }
            reminderScheduler.cancelReminder(idea.id)
            repository.deleteIdea(currentUserId, idea.id)
        }
    }

    fun createProject(name: String, description: String, colorIndex: Int, iconKey: String) {
        viewModelScope.launch {
            repository.createProject(
                userId = currentUserId,
                name = name,
                description = description,
                colorIndex = colorIndex,
                iconKey = iconKey
            ).onSuccess {
                _statusBannerMessage.value = "Proyecto «$name» creado."
            }.onFailure { err ->
                _statusBannerMessage.value = err.localizedMessage ?: "No se pudo crear el proyecto."
            }
        }
    }

    fun updateProject(
        projectId: String,
        name: String,
        description: String,
        colorIndex: Int,
        iconKey: String
    ) {
        viewModelScope.launch {
            repository.updateProject(
                userId = currentUserId,
                projectId = projectId,
                name = name,
                description = description,
                colorIndex = colorIndex,
                iconKey = iconKey
            ).onSuccess {
                _statusBannerMessage.value = "Proyecto actualizado."
            }.onFailure { err ->
                _statusBannerMessage.value = err.localizedMessage ?: "No se pudo actualizar el proyecto."
            }
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            repository.deleteProject(currentUserId, projectId).onSuccess {
                if (_selectedProjectFilterId.value == projectId) {
                    _selectedProjectFilterId.value = null
                }
            }
        }
    }

    fun toggleFocusTimer(idea: IdeaItem) {
        val current = _activeFocus.value
        if (current != null && current.ideaId == idea.id) {
            stopAndSaveFocusSession()
        } else {
            if (current != null) {
                stopAndSaveFocusSession()
            }
            _activeFocus.value = ActiveFocusSession(
                ideaId = idea.id,
                ideaTitle = idea.title,
                projectId = idea.projectId,
                elapsedSeconds = 0L
            )
            timerJob?.cancel()
            timerJob = viewModelScope.launch {
                while (true) {
                    delay(1000L)
                    _activeFocus.value = _activeFocus.value?.let {
                        it.copy(elapsedSeconds = it.elapsedSeconds + 1L)
                    }
                }
            }
        }
    }

    fun stopAndSaveFocusSession() {
        val session = _activeFocus.value ?: return
        timerJob?.cancel()
        timerJob = null
        _activeFocus.value = null

        val minutesToLog = ((session.elapsedSeconds + 59L) / 60L).coerceAtLeast(1L)
        viewModelScope.launch {
            repository.logFocusMinutes(
                userId = currentUserId,
                ideaId = session.ideaId,
                projectId = session.projectId,
                minutesToAdd = minutesToLog
            ).onSuccess {
                _statusBannerMessage.value = "+$minutesToLog min de enfoque registrados."
            }
        }
    }

    fun addManualFocusMinutes(idea: IdeaItem, minutes: Long) {
        if (minutes <= 0L) return
        viewModelScope.launch {
            repository.logFocusMinutes(
                userId = currentUserId,
                ideaId = idea.id,
                projectId = idea.projectId,
                minutesToAdd = minutes
            ).onSuccess {
                _statusBannerMessage.value = "+$minutes min registrados en «${idea.title.take(28)}»."
            }
        }
    }

    fun generateExecutiveDigest() {
        val ideas = (ideasState.value as? UiState.Success)?.data ?: emptyList()
        val stats = dashboardStats.value
        if (!isOnline.value) {
            _aiDigestState.value = AiInsightState.Error("Necesitas conexión para generar el análisis estratégico con Gemini.")
            return
        }
        viewModelScope.launch {
            _aiDigestState.value = AiInsightState.Loading
            try {
                val nowLabel = SimpleDateFormat("EEEE dd MMM yyyy, HH:mm", Locale("es", "ES")).format(Date())
                var finalResult = ""
                classifier.streamProjectDigest(ideas, stats.projectBreakdown, nowLabel).collect { partial ->
                    finalResult = partial
                    _aiDigestState.value = AiInsightState.Streaming(partial)
                }
                if (finalResult.isNotBlank()) {
                    _aiDigestState.value = AiInsightState.Success(finalResult)
                } else {
                    _aiDigestState.value = AiInsightState.Error("Gemini no devolvió contenido.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Digest failed", e)
                _aiDigestState.value = AiInsightState.Error(e.localizedMessage ?: "Error al consultar Gemini.")
            }
        }
    }

    private fun computeStats(
        projects: List<ProjectCategory>,
        ideas: List<IdeaItem>
    ): DashboardStats {
        val nowMillis = System.currentTimeMillis()
        val startOfDayCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startOfDayMillis = startOfDayCal.timeInMillis

        val totalIdeas = ideas.size
        val completedIdeas = ideas.count { it.completed }
        val pendingIdeas = totalIdeas - completedIdeas
        val completedToday = ideas.count {
            it.completed && (it.completedAt?.toDate()?.time ?: 0L) >= startOfDayMillis
        }
        val completionRate = if (totalIdeas > 0) (completedIdeas * 100) / totalIdeas else 0

        val breakdown = projects.map { project ->
            val projIdeas = ideas.filter { it.projectId == project.id }
            val projCompleted = projIdeas.count { it.completed }
            val projPending = projIdeas.size - projCompleted
            val projFocusFromIdeas = projIdeas.sumOf { it.focusMinutesLogged }
            val totalMins = maxOf(project.totalMinutesSpent, projFocusFromIdeas)

            val lastMillis = project.lastActivityAt?.toDate()?.time
                ?: project.updatedAt?.toDate()?.time
                ?: project.createdAt?.toDate()?.time
                ?: nowMillis
            val daysInactive = TimeUnit.MILLISECONDS.toDays((nowMillis - lastMillis).coerceAtLeast(0L))
            val isAbandoned = (daysInactive >= 4L && projPending > 0) ||
                (daysInactive >= 7L) ||
                (projIdeas.isEmpty() && daysInactive >= 3L)

            ProjectAnalyticsItem(
                project = project,
                totalIdeas = projIdeas.size,
                completedIdeas = projCompleted,
                pendingIdeas = projPending,
                totalMinutes = totalMins,
                daysSinceActivity = daysInactive,
                isAbandoned = isAbandoned
            )
        }

        val totalFocus = maxOf(
            breakdown.sumOf { it.totalMinutes },
            ideas.sumOf { it.focusMinutesLogged }
        )

        val topTime = breakdown.maxByOrNull { it.totalMinutes }?.takeIf { it.totalMinutes > 0L }
        val topVolume = breakdown.maxByOrNull { it.totalIdeas }?.takeIf { it.totalIdeas > 0 }
        val abandoned = breakdown.filter { it.isAbandoned }.sortedByDescending { it.daysSinceActivity }

        val activeIdeas = ideas.filter { !it.completed }

        return DashboardStats(
            totalIdeas = totalIdeas,
            pendingIdeas = pendingIdeas,
            completedIdeas = completedIdeas,
            completedToday = completedToday,
            completionRatePercent = completionRate,
            totalFocusMinutes = totalFocus,
            topTimeProject = topTime,
            topVolumeProject = topVolume,
            abandonedProjects = abandoned,
            projectBreakdown = breakdown.sortedByDescending { it.totalMinutes },
            urgentCount = activeIdeas.count { it.priority == PriorityLevel.URGENT },
            highCount = activeIdeas.count { it.priority == PriorityLevel.HIGH },
            mediumCount = activeIdeas.count { it.priority == PriorityLevel.MEDIUM },
            lowCount = activeIdeas.count { it.priority == PriorityLevel.LOW }
        )
    }

    private fun formatDelay(minutes: Int): String = when {
        minutes < 60 -> "$minutes min"
        minutes % 60 == 0 -> "${minutes / 60} h"
        else -> "${minutes / 60} h ${minutes % 60} m"
    }

    fun syncWithGoogleTasks(accessToken: String, onFinished: (Boolean) -> Unit = {}) {
        val manager = tasksSyncManager ?: run {
            _googleTasksState.value = GoogleTasksUiState(errorMessage = "Sincronizador de Google Tasks no disponible.")
            onFinished(false)
            return
        }
        if (!isOnline.value) {
            _googleTasksState.value = GoogleTasksUiState(errorMessage = "Conéctate a internet para sincronizar Google Tasks.")
            onFinished(false)
            return
        }
        if (_googleTasksState.value.isSyncing) return

        val projects = (projectsState.value as? UiState.Success)?.data ?: emptyList()
        val ideas = (ideasState.value as? UiState.Success)?.data ?: emptyList()

        viewModelScope.launch {
            _googleTasksState.value = GoogleTasksUiState(isSyncing = true)
            val result = manager.sync(
                accessToken = accessToken,
                repository = repository,
                userId = currentUserId,
                currentProjects = projects,
                currentIdeas = ideas
            )
            result.onSuccess { summary ->
                val msg = "Sincronizado: ${summary.pushedToGoogle} enviadas · ${summary.pulledFromGoogle} importadas"
                _googleTasksState.value = GoogleTasksUiState(isSyncing = false, lastSyncMessage = msg)
                _statusBannerMessage.value = "Google Tasks · $msg"
                onFinished(true)
            }.onFailure { err ->
                val msg = if (err is GoogleTasksUnauthorizedException) {
                    "La autorización expiró. Pulsa sincronizar para renovarla."
                } else {
                    err.localizedMessage ?: "No se pudo sincronizar con Google Tasks."
                }
                _googleTasksState.value = GoogleTasksUiState(isSyncing = false, errorMessage = msg)
                onFinished(false)
            }
        }
    }

    fun reportGoogleTasksError(message: String) {
        _googleTasksState.value = GoogleTasksUiState(isSyncing = false, errorMessage = message)
    }

    fun disconnectGoogleTasks() {
        viewModelScope.launch {
            tasksSyncManager?.clearLocalMapping()
            _googleTasksState.value = GoogleTasksUiState()
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }

    private companion object {
        const val TAG = "FluidViewModel"
    }
}
