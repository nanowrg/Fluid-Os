package com.example.viewmodel

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.attachments.IdeaAttachmentStore
import com.example.data.model.IdeaAttachment
import com.example.ai.BioneuralCacheStore
import com.example.ai.BioneuralEngine
import com.example.ai.ExecutiveGuidanceEngine
import com.example.ai.GeminiApiException
import com.example.ai.GeminiApiKeyMissingException
import com.example.ai.GeminiApiKeyStore
import com.example.ai.GeminiConfigState
import com.example.ai.GeminiIdeaClassifier
import com.example.ai.GeminiRestClient
import com.example.data.model.AiInsightState
import com.example.data.model.BioEnergyLevel
import com.example.data.model.DashboardStats
import com.example.data.model.ExecutiveBrief
import com.example.data.model.IdeaFilterMode
import com.example.data.model.IdeaItem
import com.example.data.model.IdeaSortMode
import com.example.data.model.NeuralPulse
import com.example.data.model.NeuralUiState
import com.example.data.model.PriorityLevel
import com.example.data.model.ProjectAnalyticsItem
import com.example.data.model.ProjectCategory
import com.example.data.model.SubtaskItem
import com.example.data.model.SuggestedProject
import com.example.data.model.UiState
import com.example.data.repository.FluidDataSource
import com.example.data.repository.NetworkConnectivityObserver
import com.example.notifications.ReminderScheduler
import com.example.calendar.GoogleCalendarApiClient
import com.example.calendar.GoogleCalendarEvent
import com.example.calendar.GoogleCalendarUnauthorizedException
import com.example.tasks.GoogleTasksSyncManager
import com.example.tasks.GoogleTasksUnauthorizedException
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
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

enum class FocusMode(val labelEs: String, val subtitleEs: String) {
    POMODORO("Pomodoro simple", "Cuenta atrás enfocada y registro automático"),
    STOPWATCH("Cronómetro", "Cuenta progresiva libre hasta que decidas parar")
}

data class ActiveFocusSession(
    val ideaId: String,
    val ideaTitle: String,
    val projectId: String,
    val elapsedSeconds: Long,
    val mode: FocusMode = FocusMode.POMODORO,
    val targetSeconds: Long = 25L * 60L,
    val projectName: String = "",
    val completedDuringSession: Int = 0
) {
    val isProjectSession: Boolean
        get() = ideaId.isBlank() && projectId.isNotBlank()
    val displaySeconds: Long
        get() = if (mode == FocusMode.POMODORO && targetSeconds > 0L) {
            (targetSeconds - elapsedSeconds).coerceAtLeast(0L)
        } else {
            elapsedSeconds
        }

    val progressFraction: Float
        get() = if (mode == FocusMode.POMODORO && targetSeconds > 0L) {
            (elapsedSeconds.toFloat() / targetSeconds.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
}

data class GoogleTasksUiState(
    val isSyncing: Boolean = false,
    val lastSyncMessage: String? = null,
    val errorMessage: String? = null
)

data class GoogleCalendarUiState(
    val isConnected: Boolean = false,
    val isSyncing: Boolean = false,
    val events: List<GoogleCalendarEvent> = emptyList(),
    val lastSyncMillis: Long = 0L,
    val errorMessage: String? = null
)

sealed interface UndoEvent {
    val message: String

    data class IdeaDeleted(
        val idea: IdeaItem,
        override val message: String = "Idea eliminada"
    ) : UndoEvent

    data class IdeaToggled(
        val idea: IdeaItem,
        val previousCompleted: Boolean,
        override val message: String = if (!previousCompleted) "Idea completada" else "Idea reabierta"
    ) : UndoEvent
}

sealed interface GeminiTestState {
    data object Idle : GeminiTestState
    data object Testing : GeminiTestState
    data class Success(val message: String) : GeminiTestState
    data class Error(val message: String) : GeminiTestState
}

sealed interface AttachmentAnalysisUiState {
    data object Idle : AttachmentAnalysisUiState
    data class Loading(val attachmentId: String) : AttachmentAnalysisUiState
    data class Ready(val attachmentId: String, val message: String) : AttachmentAnalysisUiState
    data class Error(val attachmentId: String, val message: String) : AttachmentAnalysisUiState
}

class FluidViewModel(
    private val repository: FluidDataSource,
    private val classifier: GeminiIdeaClassifier,
    private val connectivityObserver: NetworkConnectivityObserver,
    private val reminderScheduler: ReminderScheduler,
    private val currentUserId: String,
    private val tasksSyncManager: GoogleTasksSyncManager? = null,
    private val geminiKeyStore: GeminiApiKeyStore? = null,
    private val geminiRestClient: GeminiRestClient = GeminiRestClient(),
    private val bioneuralCacheStore: BioneuralCacheStore? = null,
    private val attachmentStore: IdeaAttachmentStore? = null,
    private val calendarApiClient: GoogleCalendarApiClient = GoogleCalendarApiClient(),
    private val onIdeasSnapshotUpdated: (List<IdeaItem>) -> Unit = {}
) : ViewModel() {

    val attachmentsByIdea: StateFlow<Map<String, List<IdeaAttachment>>> =
        attachmentStore?.attachmentsByIdea ?: MutableStateFlow(emptyMap<String, List<IdeaAttachment>>()).asStateFlow()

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
            viewModelScope.launch(Dispatchers.IO) {
                runCatching { onIdeasSnapshotUpdated(sorted) }
            }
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

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _sortMode = MutableStateFlow(IdeaSortMode.PRIORITY)
    val sortMode: StateFlow<IdeaSortMode> = _sortMode.asStateFlow()

    private val _isCapturing = MutableStateFlow(false)
    val isCapturing: StateFlow<Boolean> = _isCapturing.asStateFlow()

    private val _reclassifyingIdeaId = MutableStateFlow<String?>(null)
    val reclassifyingIdeaId: StateFlow<String?> = _reclassifyingIdeaId.asStateFlow()

    private val _breakingDownIdeaId = MutableStateFlow<String?>(null)
    val breakingDownIdeaId: StateFlow<String?> = _breakingDownIdeaId.asStateFlow()

    private val _isReclassifyingUnassigned = MutableStateFlow(false)
    val isReclassifyingUnassigned: StateFlow<Boolean> = _isReclassifyingUnassigned.asStateFlow()

    private val _isSuggestingProject = MutableStateFlow(false)
    val isSuggestingProject: StateFlow<Boolean> = _isSuggestingProject.asStateFlow()

    private val _suggestedProject = MutableStateFlow<SuggestedProject?>(null)
    val suggestedProject: StateFlow<SuggestedProject?> = _suggestedProject.asStateFlow()

    private val _undoEvent = MutableStateFlow<UndoEvent?>(null)
    val undoEvent: StateFlow<UndoEvent?> = _undoEvent.asStateFlow()

    private val _statusBannerMessage = MutableStateFlow<String?>(null)
    val statusBannerMessage: StateFlow<String?> = _statusBannerMessage.asStateFlow()

    private val _activeFocus = MutableStateFlow<ActiveFocusSession?>(null)
    val activeFocus: StateFlow<ActiveFocusSession?> = _activeFocus.asStateFlow()

    private val _aiDigestState = MutableStateFlow<AiInsightState>(AiInsightState.Idle)
    val aiDigestState: StateFlow<AiInsightState> = _aiDigestState.asStateFlow()

    private val _googleTasksState = MutableStateFlow(GoogleTasksUiState())
    val googleTasksState: StateFlow<GoogleTasksUiState> = _googleTasksState.asStateFlow()

    private val _googleCalendarState = MutableStateFlow(GoogleCalendarUiState())
    val googleCalendarState: StateFlow<GoogleCalendarUiState> = _googleCalendarState.asStateFlow()

    private var inMemoryCalendarToken: String? = null

    val geminiConfigState: StateFlow<GeminiConfigState> = geminiKeyStore?.configState
        ?: MutableStateFlow(GeminiConfigState()).asStateFlow()

    private val _geminiTestState = MutableStateFlow<GeminiTestState>(GeminiTestState.Idle)
    val geminiTestState: StateFlow<GeminiTestState> = _geminiTestState.asStateFlow()

    private val _openSettingsPrompt = MutableStateFlow<String?>(null)
    val openSettingsPrompt: StateFlow<String?> = _openSettingsPrompt.asStateFlow()

    private val _isCleaningDraft = MutableStateFlow(false)
    val isCleaningDraft: StateFlow<Boolean> = _isCleaningDraft.asStateFlow()

    private val _attachmentAnalysisState = MutableStateFlow<AttachmentAnalysisUiState>(AttachmentAnalysisUiState.Idle)
    val attachmentAnalysisState: StateFlow<AttachmentAnalysisUiState> = _attachmentAnalysisState.asStateFlow()

    private val _bioEnergyLevel = MutableStateFlow(
        bioneuralCacheStore?.loadEnergyLevel() ?: BioEnergyLevel.BALANCED
    )
    val bioEnergyLevel: StateFlow<BioEnergyLevel> = _bioEnergyLevel.asStateFlow()

    private val _hasShownEnergyCheckIn = MutableStateFlow(false)
    val hasShownEnergyCheckIn: StateFlow<Boolean> = _hasShownEnergyCheckIn.asStateFlow()

    fun markEnergyCheckInShown() {
        _hasShownEnergyCheckIn.value = true
    }

    private val _cachedAiPulse = MutableStateFlow<NeuralPulse?>(
        bioneuralCacheStore?.loadCachedPulse()
    )

    private val _neuralUiState = MutableStateFlow<NeuralUiState>(
        _cachedAiPulse.value?.let { NeuralUiState.Ready(it) } ?: NeuralUiState.Idle
    )
    val neuralUiState: StateFlow<NeuralUiState> = _neuralUiState.asStateFlow()

    // Strictly in-memory OAuth token for silent session auto-sync; never persisted or logged.
    @Volatile
    private var inMemoryTasksToken: String? = null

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

    val currentNeuralPulse: StateFlow<NeuralPulse> = combine(
        ideasState,
        projectsState,
        bioEnergyLevel,
        _cachedAiPulse
    ) { ideasUi, projUi, energy, aiPulse ->
        val ideas = (ideasUi as? UiState.Success)?.data ?: emptyList()
        val projects = (projUi as? UiState.Success)?.data ?: emptyList()
        val localPulse = BioneuralEngine.buildLocalPulse(ideas, projects, energy)
        if (aiPulse != null && aiPulse.isAiGenerated) {
            val activeIds = ideas.filter { !it.completed }.map { it.id }.toSet()
            val validAiLinks = aiPulse.synapseLinks.filter {
                it.sourceId in activeIds && it.targetId in activeIds
            }
            val mergedLinks = if (validAiLinks.isNotEmpty()) validAiLinks else localPulse.synapseLinks
            val validRecId = aiPulse.recommendedIdeaId.takeIf { it in activeIds }
                ?: localPulse.recommendedIdeaId
            val validRecTitle = ideas.firstOrNull { it.id == validRecId }?.title
                ?: localPulse.recommendedIdeaTitle
            aiPulse.copy(
                synapseLinks = mergedLinks,
                recommendedIdeaId = validRecId,
                recommendedIdeaTitle = validRecTitle,
                suggestedEnergy = energy,
                peakHourWindow = localPulse.peakHourWindow,
                isPeakHourNow = localPulse.isPeakHourNow,
                untaggedCount = localPulse.untaggedCount,
                batchHint = localPulse.batchHint,
                proactiveNudges = localPulse.proactiveNudges
            )
        } else {
            localPulse
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = BioneuralEngine.buildLocalPulse(emptyList(), emptyList(), _bioEnergyLevel.value)
    )

    val executiveBrief: StateFlow<ExecutiveBrief> = combine(
        ideasState,
        dashboardStats,
        _googleCalendarState,
        bioEnergyLevel
    ) { ideasUi, stats, calState, energy ->
        val ideas = (ideasUi as? UiState.Success)?.data ?: emptyList()
        ExecutiveGuidanceEngine.evaluate(
            ideas = ideas,
            projectBreakdown = stats.projectBreakdown,
            calendarEvents = calState.events,
            energy = energy
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = ExecutiveBrief()
    )

    @Volatile
    private var lastAutoBioneuralAttemptMillis: Long = 0L

    @Volatile
    private var lastAutoIdeaCount: Int = -1

    @Volatile
    private var lastAutoCompletedCount: Int = -1

    @Volatile
    private var lastAutoEnergy: BioEnergyLevel? = null

    /**
     * Silently refreshes Gemini Bioneural synthesis in the background when the user has
     * an API key configured, is online, and the cached pulse is missing, older than 6 hours,
     * or when significant ecosystem drift occurs (≥3 new/completed ideas or energy shift).
     * Rate-limited so it never spams API calls during normal navigation.
     */
    fun maybeAutoRefreshIntelligence() {
        val now = System.currentTimeMillis()
        if (now - lastAutoBioneuralAttemptMillis < AUTO_BIONEURAL_COOLDOWN_MILLIS) return
        if (_neuralUiState.value is NeuralUiState.Loading) return
        if (!classifier.hasApiKey() || !isOnline.value) return
        val ideas = (ideasState.value as? UiState.Success)?.data ?: return
        if (ideas.none { !it.completed }) return

        val energy = _bioEnergyLevel.value
        val activeCount = ideas.count { !it.completed }
        val completedCount = ideas.count { it.completed }
        val hasSignificantDrift = lastAutoIdeaCount >= 0 && (
            kotlin.math.abs(activeCount - lastAutoIdeaCount) >= 3 ||
                kotlin.math.abs(completedCount - lastAutoCompletedCount) >= 3 ||
                (lastAutoEnergy != null && lastAutoEnergy != energy)
            )

        val cached = _cachedAiPulse.value
        val isFresh = cached != null &&
            cached.isAiGenerated &&
            (now - cached.generatedAtMillis) < AUTO_BIONEURAL_STALE_MILLIS
        if (isFresh && !hasSignificantDrift) return

        lastAutoBioneuralAttemptMillis = now
        lastAutoIdeaCount = activeCount
        lastAutoCompletedCount = completedCount
        lastAutoEnergy = energy
        val analytics = dashboardStats.value.projectBreakdown
        viewModelScope.launch {
            runCatching {
                classifier.analyzeBioneuralEcosystem(
                    ideas = ideas,
                    analytics = analytics,
                    energy = energy,
                    currentTimeContext = formatNowEs()
                )
            }.onSuccess { pulse ->
                _cachedAiPulse.value = pulse
                bioneuralCacheStore?.savePulse(pulse)
                _neuralUiState.value = NeuralUiState.Ready(pulse)
            }
        }
    }

    /**
     * Preserves any existing real user tags verbatim (ignoring synthetic "offline" markers).
     * AI-suggested tags are applied ONLY when the idea has no real tags assigned yet.
     */
    private fun resolveAiTags(existingTags: List<String>, aiTags: List<String>): List<String> {
        val normalizedAi = aiTags
            .map { it.trim().removePrefix("#").lowercase() }
            .filter { it.isNotEmpty() && it != "offline" }
            .distinct()
            .take(5)
        return if (BioneuralEngine.hasRealTags(existingTags)) {
            existingTags
                .map { it.trim().removePrefix("#").lowercase() }
                .filter { it.isNotEmpty() && it != "offline" }
                .distinct()
        } else {
            normalizedAi
        }
    }

    /**
     * Assigns Gemini tags strictly to active ideas that currently have NO real tags.
     * Existing tags, titles, projects, priorities and estimates are left untouched.
     */
    fun autoTagUntaggedIdeasWithGemini() {
        val ideas = (ideasState.value as? UiState.Success)?.data ?: return
        val untagged = ideas.filter { !it.completed && !BioneuralEngine.hasRealTags(it.tags) }
        if (untagged.isEmpty()) {
            _statusBannerMessage.value = "Todas tus ideas activas ya tienen etiquetas."
            return
        }
        if (!classifier.hasApiKey()) {
            _openSettingsPrompt.value = "Configura tu API Key de Gemini en Ajustes para etiquetar ideas sin etiqueta."
            return
        }
        if (!isOnline.value) {
            _statusBannerMessage.value = "Conéctate a internet para etiquetar ideas con Gemini."
            return
        }
        val projects = (projectsState.value as? UiState.Success)?.data ?: emptyList()
        viewModelScope.launch {
            var taggedCount = 0
            val nowLabel = formatNowEs()
            for (idea in untagged.take(12)) {
                try {
                    val res = classifier.classifyIdea(idea.rawText.ifBlank { idea.title }, projects, nowLabel)
                    val newTags = resolveAiTags(idea.tags, res.tags)
                    if (newTags.isNotEmpty() && !BioneuralEngine.hasRealTags(idea.tags)) {
                        val write = repository.updateIdeaManual(
                            userId = currentUserId,
                            ideaId = idea.id,
                            title = idea.title,
                            rawText = idea.rawText,
                            aiSummary = idea.aiSummary,
                            projectId = idea.projectId,
                            projectName = idea.projectName,
                            priorityLevel = idea.priority,
                            priorityScore = idea.priorityScore.toInt(),
                            estimatedMinutes = idea.estimatedMinutes.toInt(),
                            tags = newTags
                        )
                        if (write.isSuccess) taggedCount++
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Auto-tag failed for idea ${idea.id}: ${e.message}")
                }
            }
            _statusBannerMessage.value = if (taggedCount > 0) {
                "Bioneural etiquetó $taggedCount ${if (taggedCount == 1) "idea sin etiqueta" else "ideas sin etiqueta"}."
            } else {
                "No se generaron nuevas etiquetas para las ideas pendientes."
            }
        }
    }

    fun setProjectFilter(projectId: String?) {
        _selectedProjectFilterId.value = projectId
    }

    fun setFilterMode(mode: IdeaFilterMode) {
        _filterMode.value = mode
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSortMode(mode: IdeaSortMode) {
        _sortMode.value = mode
    }

    fun dismissBanner() {
        _statusBannerMessage.value = null
    }

    fun clearUndoEvent() {
        _undoEvent.value = null
    }

    fun consumeSuggestedProject() {
        _suggestedProject.value = null
    }

    fun clearOpenSettingsPrompt() {
        _openSettingsPrompt.value = null
    }

    fun setBioEnergyLevel(level: BioEnergyLevel) {
        _bioEnergyLevel.value = level
        bioneuralCacheStore?.saveEnergyLevel(level)
    }

    fun getRelatedIdeas(idea: IdeaItem): List<Pair<IdeaItem, String>> {
        val ideas = (ideasState.value as? UiState.Success)?.data ?: return emptyList()
        val synapses = _cachedAiPulse.value?.synapseLinks.orEmpty()
        return BioneuralEngine.findRelatedIdeas(
            target = idea,
            allIdeas = ideas,
            aiSynapses = synapses,
            limit = 3
        )
    }

    fun syncBioneuralPulse() {
        if (_neuralUiState.value is NeuralUiState.Loading) return
        val ideas = (ideasState.value as? UiState.Success)?.data ?: emptyList()
        if (ideas.none { !it.completed }) {
            _neuralUiState.value = NeuralUiState.Error("Añade al menos una idea o tarea activa para sincronizar la red bioneural.")
            return
        }
        if (!classifier.hasApiKey()) {
            _neuralUiState.value = NeuralUiState.Error("Configura tu API Key de Gemini en Ajustes para sincronizar sinapsis.")
            return
        }
        if (!isOnline.value) {
            _neuralUiState.value = NeuralUiState.Error("Necesitas conexión a internet para analizar tu red con Gemini.")
            return
        }
        val analytics = dashboardStats.value.projectBreakdown
        val energy = _bioEnergyLevel.value
        viewModelScope.launch {
            _neuralUiState.value = NeuralUiState.Loading
            try {
                val pulse = classifier.analyzeBioneuralEcosystem(
                    ideas = ideas,
                    analytics = analytics,
                    energy = energy,
                    currentTimeContext = formatNowEs()
                )
                _cachedAiPulse.value = pulse
                bioneuralCacheStore?.savePulse(pulse)
                _neuralUiState.value = NeuralUiState.Ready(pulse)
                _statusBannerMessage.value = "Red bioneural sincronizada (${pulse.synapseLinks.size} sinapsis)."
            } catch (e: CancellationException) {
                throw e
            } catch (e: GeminiApiKeyMissingException) {
                _neuralUiState.value = NeuralUiState.Error(e.message ?: "Configura tu API Key de Gemini en Ajustes.")
            } catch (e: GeminiApiException) {
                _neuralUiState.value = NeuralUiState.Error(e.message)
            } catch (e: Exception) {
                Log.w(TAG, "Bioneural sync failed: ${e.message}")
                _neuralUiState.value = NeuralUiState.Error(e.localizedMessage ?: "No se pudo sincronizar con Gemini.")
            }
        }
    }

    fun saveGeminiConfig(rawApiKey: String, modelName: String) {
        val store = geminiKeyStore ?: return
        val savedModel = store.saveModelName(modelName)
        val trimmedKey = rawApiKey.trim()
        if (trimmedKey.isNotEmpty()) {
            val ok = store.saveApiKey(trimmedKey)
            if (ok) {
                _geminiTestState.value = GeminiTestState.Success("API Key guardada cifrada (modelo: $savedModel).")
                _statusBannerMessage.value = "API de Gemini configurada."
            } else {
                _geminiTestState.value = GeminiTestState.Error("No se pudo cifrar y guardar la API Key en este dispositivo.")
            }
        } else {
            _geminiTestState.value = if (store.hasApiKey()) {
                GeminiTestState.Success("Modelo actualizado a $savedModel.")
            } else {
                GeminiTestState.Error("Pega tu API Key de Gemini antes de guardar.")
            }
        }
    }

    fun clearGeminiApiKey() {
        geminiKeyStore?.clearApiKey()
        _geminiTestState.value = GeminiTestState.Idle
        _statusBannerMessage.value = "API Key de Gemini eliminada."
    }

    fun testGeminiConnection(rawInputKey: String, modelName: String) {
        val store = geminiKeyStore ?: return
        val keyToTest = rawInputKey.trim().ifBlank { store.getApiKey().orEmpty() }
        val modelToTest = modelName.trim().ifBlank { store.getModelName() }
        if (keyToTest.isEmpty()) {
            _geminiTestState.value = GeminiTestState.Error("Ingresa o guarda una API Key de Gemini para probar la conexión.")
            return
        }
        if (!isOnline.value) {
            _geminiTestState.value = GeminiTestState.Error("Sin conexión a internet para probar Gemini.")
            return
        }
        viewModelScope.launch {
            _geminiTestState.value = GeminiTestState.Testing
            val res = geminiRestClient.testConnection(keyToTest, modelToTest)
            res.onSuccess { reply ->
                _geminiTestState.value = GeminiTestState.Success(
                    "Conexión exitosa con $modelToTest (respuesta: ${reply.take(30)})."
                )
            }.onFailure { err ->
                _geminiTestState.value = GeminiTestState.Error(
                    err.message ?: "No se pudo conectar con la API de Gemini."
                )
            }
        }
    }

    fun inspectAttachmentDisplayName(uri: Uri): String =
        attachmentStore?.inspectUriDisplayName(uri) ?: uri.lastPathSegment?.substringAfterLast('/').orEmpty().ifBlank { "archivo" }

    fun resolveAttachmentFile(attachment: IdeaAttachment): java.io.File? =
        attachmentStore?.resolveFile(attachment)

    fun attachFilesToIdea(ideaId: String, uris: List<Uri>) {
        val store = attachmentStore ?: return
        if (ideaId.isBlank() || uris.isEmpty()) return
        viewModelScope.launch {
            val summary = store.importFromUris(ideaId, uris)
            _statusBannerMessage.value = when {
                summary.added > 0 && summary.skippedTooLarge > 0 ->
                    "Se adjuntaron ${summary.added} (${summary.skippedTooLarge} superan 50 MB)."
                summary.added > 0 ->
                    if (summary.added == 1) "Archivo adjuntado a la idea." else "${summary.added} archivos adjuntados."
                summary.skippedTooLarge > 0 -> "El archivo supera el límite de 50 MB."
                else -> "No se pudo adjuntar el archivo seleccionado."
            }
        }
    }

    fun removeAttachmentFromIdea(ideaId: String, attachmentId: String) {
        val store = attachmentStore ?: return
        viewModelScope.launch {
            store.removeAttachment(ideaId, attachmentId)
            _statusBannerMessage.value = "Adjunto eliminado."
        }
    }

    fun clearAttachmentAnalysisState() {
        _attachmentAnalysisState.value = AttachmentAnalysisUiState.Idle
    }

    fun cleanDraftWithGemini(rawText: String, onCleaned: (String, String) -> Unit) {
        val trimmed = rawText.trim()
        if (trimmed.length < 10 || _isCleaningDraft.value) return
        if (!classifier.hasApiKey()) {
            _openSettingsPrompt.value = "Configura tu API Key de Gemini en Ajustes para limpiar y ordenar texto."
            return
        }
        if (!isOnline.value) {
            _statusBannerMessage.value = "Necesitas conexión a internet para limpiar texto con Gemini."
            return
        }
        viewModelScope.launch {
            _isCleaningDraft.value = true
            try {
                val cleaned = classifier.cleanAndStructureIdea(trimmed)
                onCleaned(cleaned.title, cleaned.summary)
                _statusBannerMessage.value = "Texto ordenado con Gemini."
            } catch (e: CancellationException) {
                throw e
            } catch (e: GeminiApiKeyMissingException) {
                _openSettingsPrompt.value = e.message
            } catch (e: GeminiApiException) {
                _statusBannerMessage.value = e.message
            } catch (e: Exception) {
                Log.w(TAG, "Clean draft failed: ${e.message}")
                _statusBannerMessage.value = "No se pudo limpiar el texto con Gemini."
            } finally {
                _isCleaningDraft.value = false
            }
        }
    }

    fun analyzeAttachmentWithGemini(
        idea: IdeaItem,
        attachment: IdeaAttachment,
        saveSummaryToIdea: Boolean,
        appendTasksToIdea: Boolean
    ) {
        if (_attachmentAnalysisState.value is AttachmentAnalysisUiState.Loading) return
        if (!classifier.hasApiKey()) {
            _attachmentAnalysisState.value = AttachmentAnalysisUiState.Error(
                attachment.id,
                "Configura tu API Key de Gemini en Ajustes para analizar adjuntos."
            )
            return
        }
        if (!isOnline.value) {
            _attachmentAnalysisState.value = AttachmentAnalysisUiState.Error(
                attachment.id,
                "Conéctate a internet para analizar este adjunto con Gemini."
            )
            return
        }
        val file = resolveAttachmentFile(attachment)
        if (file == null || !file.exists()) {
            _attachmentAnalysisState.value = AttachmentAnalysisUiState.Error(
                attachment.id,
                "El archivo adjunto no está disponible en este dispositivo."
            )
            return
        }

        viewModelScope.launch {
            _attachmentAnalysisState.value = AttachmentAnalysisUiState.Loading(attachment.id)
            try {
                val result = classifier.analyzeAttachment(attachment, file)
                val projects = (projectsState.value as? UiState.Success)?.data ?: emptyList()
                val currentProject = projects.firstOrNull { it.id == idea.projectId }

                if (saveSummaryToIdea && result.summary.isNotBlank()) {
                    val updatedSummary = if (idea.aiSummary.isBlank()) {
                        result.summary
                    } else {
                        "${idea.aiSummary}\n\n[${attachment.displayName}] ${result.summary}".take(600)
                    }
                    repository.updateIdeaManual(
                        userId = currentUserId,
                        ideaId = idea.id,
                        title = idea.title,
                        rawText = idea.rawText,
                        aiSummary = updatedSummary,
                        projectId = idea.projectId,
                        projectName = currentProject?.name ?: idea.projectName.ifBlank { "General" },
                        priorityLevel = idea.priority,
                        priorityScore = idea.priorityScore.toInt(),
                        estimatedMinutes = idea.estimatedMinutes.toInt(),
                        tags = idea.tags
                    )
                }

                var addedTasksCount = 0
                if (appendTasksToIdea && result.tasks.isNotEmpty()) {
                    val existing = idea.parsedSubtasks
                    val newItems = result.tasks.map { SubtaskItem(it, false) }
                    val merged = (existing + newItems).distinctBy { it.text.lowercase() }.take(12)
                    addedTasksCount = (merged.size - existing.size).coerceAtLeast(0)
                    repository.updateIdeaSubtasks(
                        userId = currentUserId,
                        ideaId = idea.id,
                        subtasks = merged.map { it.encode() }
                    )
                }

                val feedback = buildString {
                    if (saveSummaryToIdea && result.summary.isNotBlank()) {
                        append(result.summary)
                        append(" (guardado en notas)")
                    }
                    if (appendTasksToIdea) {
                        if (isNotEmpty()) append("\n")
                        append(
                            if (addedTasksCount > 0) "Se agregaron $addedTasksCount tareas a esta idea."
                            else "No había tareas nuevas para agregar."
                        )
                    }
                }.ifBlank { result.summary.ifBlank { "Análisis completado." } }

                _attachmentAnalysisState.value = AttachmentAnalysisUiState.Ready(attachment.id, feedback)
                triggerSilentTasksAutoSync()
            } catch (e: CancellationException) {
                throw e
            } catch (e: GeminiApiKeyMissingException) {
                _attachmentAnalysisState.value = AttachmentAnalysisUiState.Error(
                    attachment.id,
                    e.message ?: "Configura tu API Key de Gemini en Ajustes."
                )
            } catch (e: GeminiApiException) {
                _attachmentAnalysisState.value = AttachmentAnalysisUiState.Error(attachment.id, e.message)
            } catch (e: Exception) {
                Log.w(TAG, "Attachment analysis failed: ${e.message}")
                _attachmentAnalysisState.value = AttachmentAnalysisUiState.Error(
                    attachment.id,
                    "No se pudo analizar el archivo con Gemini."
                )
            }
        }
    }

    fun moveIdeaToProjectQuick(idea: IdeaItem, project: ProjectCategory) {
        viewModelScope.launch {
            repository.updateIdeaManual(
                userId = currentUserId,
                ideaId = idea.id,
                title = idea.title,
                rawText = idea.rawText,
                aiSummary = idea.aiSummary,
                projectId = project.id,
                projectName = project.name,
                priorityLevel = idea.priority,
                priorityScore = idea.priorityScore.toInt(),
                estimatedMinutes = idea.estimatedMinutes.toInt(),
                tags = idea.tags
            ).onSuccess {
                _statusBannerMessage.value = "Movida a «${project.name}»."
                triggerSilentTasksAutoSync()
            }
        }
    }

    fun captureIdea(
        rawText: String,
        manualProjectId: String? = null,
        autoScheduleReminder: Boolean = false,
        manualTags: List<String> = emptyList(),
        pendingAttachmentUris: List<Uri> = emptyList(),
        explicitDueAtMillis: Long = 0L,
        explicitReminderAtMillis: Long = 0L
    ) {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty() || _isCapturing.value) return

        val projects = (projectsState.value as? UiState.Success)?.data ?: emptyList()
        val online = isOnline.value
        val forceUncategorized = manualProjectId != null && manualProjectId.isEmpty()
        val forcedProject = manualProjectId?.takeIf { it.isNotBlank() }?.let { id ->
            projects.firstOrNull { it.id == id }
        }
        val cleanedManualTags = manualTags
            .map { it.trim().removePrefix("#").lowercase() }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(5)

        viewModelScope.launch {
            _isCapturing.value = true
            try {
                val nowLabel = formatNowEs()
                val hasKey = classifier.hasApiKey()
                val classification = when {
                    forceUncategorized -> classifier.classifyOfflineFallback(trimmed, projects)
                    !hasKey -> {
                        if (forcedProject == null) {
                            _openSettingsPrompt.value = "Configura tu API Key de Gemini en Ajustes para clasificar con IA."
                        }
                        classifier.classifyOfflineFallback(trimmed, projects)
                    }
                    online -> {
                        try {
                            classifier.classifyIdea(trimmed, projects, nowLabel)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: GeminiApiKeyMissingException) {
                            if (forcedProject == null) {
                                _openSettingsPrompt.value = e.message
                            }
                            classifier.classifyOfflineFallback(trimmed, projects)
                        } catch (e: Exception) {
                            Log.w(TAG, "Gemini classification error: ${e.message}")
                            _statusBannerMessage.value = e.message ?: "Gemini no respondió; guardada localmente."
                            classifier.classifyOfflineFallback(trimmed, projects)
                        }
                    }
                    else -> classifier.classifyOfflineFallback(trimmed, projects)
                }

                val finalProjectId = when {
                    forceUncategorized -> ""
                    forcedProject != null -> forcedProject.id
                    else -> classification.matchedProjectId
                }
                val finalProjectName = when {
                    forceUncategorized -> "General"
                    forcedProject != null -> forcedProject.name
                    else -> classification.matchedProjectName
                }
                val finalTags = if (forceUncategorized || cleanedManualTags.isNotEmpty()) {
                    cleanedManualTags
                } else {
                    resolveAiTags(emptyList(), classification.tags)
                }
                val finalAiPending = !forceUncategorized && classification.isOfflineFallback
                val finalTitle = if (forceUncategorized) trimmed.lines().first().take(500) else classification.title

                val hasExplicitReminder = explicitReminderAtMillis > System.currentTimeMillis()
                val shouldAutoSchedule = !hasExplicitReminder &&
                    autoScheduleReminder &&
                    reminderScheduler.hasNotificationPermission() &&
                    !forceUncategorized &&
                    !classification.isOfflineFallback
                val shouldSchedule = hasExplicitReminder || shouldAutoSchedule
                val triggerAt = when {
                    hasExplicitReminder -> explicitReminderAtMillis
                    shouldAutoSchedule -> System.currentTimeMillis() + classification.suggestedDelayMinutes * 60_000L
                    else -> 0L
                }
                val finalReminderText = when {
                    hasExplicitReminder -> classification.reminderText.ifBlank { "Recordatorio programado para tu idea." }
                    forceUncategorized -> ""
                    else -> classification.reminderText
                }

                val createResult = repository.createIdea(
                    userId = currentUserId,
                    title = finalTitle,
                    rawText = trimmed,
                    aiSummary = if (forceUncategorized) "" else classification.aiSummary,
                    projectId = finalProjectId,
                    projectName = finalProjectName,
                    priorityLevel = classification.priorityLevel,
                    priorityScore = classification.priorityScore,
                    estimatedMinutes = classification.estimatedMinutes,
                    aiPending = finalAiPending,
                    tags = finalTags,
                    reminderText = finalReminderText,
                    reminderAtMillis = triggerAt,
                    reminderEnabled = shouldSchedule
                )

                createResult.onSuccess { newId ->
                    var attachMsg = ""
                    if (pendingAttachmentUris.isNotEmpty() && attachmentStore != null) {
                        val summary = attachmentStore.importFromUris(newId, pendingAttachmentUris)
                        if (summary.added > 0) {
                            attachMsg = " · ${summary.added} ${if (summary.added == 1) "adjunto" else "adjuntos"}"
                        } else if (summary.skippedTooLarge > 0) {
                            attachMsg = " · archivo >50 MB omitido"
                        }
                    }
                    if (explicitDueAtMillis > 0L) {
                        repository.updateIdeaDueDate(currentUserId, newId, explicitDueAtMillis)
                    }
                    if (shouldSchedule && triggerAt > 0L) {
                        reminderScheduler.scheduleReminder(
                            ideaId = newId,
                            title = finalTitle,
                            body = finalReminderText,
                            projectName = finalProjectName,
                            triggerAtMillis = triggerAt,
                            projectId = finalProjectId,
                            userId = currentUserId,
                            isAutoScheduled = !hasExplicitReminder
                        )
                    }
                    val scheduleMsg = when {
                        hasExplicitReminder && explicitDueAtMillis > 0L -> " · alerta y fecha"
                        hasExplicitReminder -> " · alerta programada"
                        explicitDueAtMillis > 0L -> " · con fecha"
                        else -> ""
                    }
                    _statusBannerMessage.value = when {
                        forceUncategorized -> "Idea añadida a tu bandeja$scheduleMsg$attachMsg."
                        classification.isOfflineFallback -> "Guardada en «$finalProjectName» · Pendiente de IA$scheduleMsg$attachMsg"
                        else -> "Clasificada en «$finalProjectName» · Prioridad ${classification.priorityScore}/100$scheduleMsg$attachMsg"
                    }
                    triggerSilentTasksAutoSync()
                }.onFailure { err ->
                    _statusBannerMessage.value = err.localizedMessage ?: "Error al guardar la idea."
                }
            } finally {
                _isCapturing.value = false
            }
        }
    }

    fun reclassifyIdeaWithGemini(idea: IdeaItem) {
        if (!classifier.hasApiKey()) {
            _openSettingsPrompt.value = "Configura tu API Key de Gemini en Ajustes para reclasificar."
            return
        }
        if (!isOnline.value) {
            _statusBannerMessage.value = "Conéctate a internet para reclasificar con Gemini."
            return
        }
        val projects = (projectsState.value as? UiState.Success)?.data ?: emptyList()
        viewModelScope.launch {
            _reclassifyingIdeaId.value = idea.id
            try {
                val nowLabel = formatNowEs()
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
                    tags = resolveAiTags(idea.tags, result.tags),
                    reminderText = result.reminderText
                ).onSuccess {
                    _statusBannerMessage.value = "Reclasificada en «${result.matchedProjectName}» (${result.priorityScore}/100)"
                }.onFailure { err ->
                    _statusBannerMessage.value = err.localizedMessage ?: "Error al actualizar clasificación."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: GeminiApiKeyMissingException) {
                _openSettingsPrompt.value = e.message
            } catch (e: GeminiApiException) {
                _statusBannerMessage.value = e.message
            } catch (e: Exception) {
                Log.w(TAG, "Reclassification failed: ${e.message}")
                _statusBannerMessage.value = "No se pudo reclasificar con Gemini."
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
        if (!classifier.hasApiKey()) {
            _openSettingsPrompt.value = "Configura tu API Key de Gemini en Ajustes para clasificar ideas pendientes."
            return
        }
        if (!isOnline.value) {
            _statusBannerMessage.value = "Sin conexión. Se sincronizarán al volver online."
            return
        }
        val projects = (projectsState.value as? UiState.Success)?.data ?: emptyList()
        viewModelScope.launch {
            var syncedCount = 0
            val nowLabel = formatNowEs()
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
                        tags = resolveAiTags(idea.tags, res.tags),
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

    fun reclassifyUnassignedIdeas() {
        if (_isReclassifyingUnassigned.value) return
        val projects = (projectsState.value as? UiState.Success)?.data ?: emptyList()
        if (projects.isEmpty()) {
            _statusBannerMessage.value = "Crea al menos un proyecto antes de reclasificar ideas de General."
            return
        }
        val ideas = (ideasState.value as? UiState.Success)?.data ?: emptyList()
        val unassigned = ideas.filter { it.projectId.isBlank() && !it.completed }
        if (unassigned.isEmpty()) {
            _statusBannerMessage.value = "No hay ideas pendientes en General."
            return
        }
        if (!classifier.hasApiKey()) {
            _openSettingsPrompt.value = "Configura tu API Key de Gemini en Ajustes para reclasificar ideas de General."
            return
        }
        if (!isOnline.value) {
            _statusBannerMessage.value = "Necesitas conexión para reclasificar con Gemini."
            return
        }
        viewModelScope.launch {
            _isReclassifyingUnassigned.value = true
            var moved = 0
            try {
                val nowLabel = formatNowEs()
                for (idea in unassigned) {
                    try {
                        val res = classifier.classifyIdea(idea.rawText.ifBlank { idea.title }, projects, nowLabel)
                        if (res.matchedProjectId.isNotBlank()) {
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
                                tags = resolveAiTags(idea.tags, res.tags),
                                reminderText = res.reminderText
                            )
                            if (write.isSuccess) moved++
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w(TAG, "Failed to reclassify unassigned idea ${idea.id}", e)
                    }
                }
                _statusBannerMessage.value = if (moved > 0) {
                    "Gemini reubicó $moved ${if (moved == 1) "idea" else "ideas"} desde General."
                } else {
                    "Las ideas en General no encajaron claramente en tus proyectos actuales."
                }
            } finally {
                _isReclassifyingUnassigned.value = false
            }
        }
    }

    fun suggestProjectFromGeneral() {
        if (_isSuggestingProject.value) return
        val ideas = (ideasState.value as? UiState.Success)?.data ?: emptyList()
        val unassigned = ideas.filter { it.projectId.isBlank() && !it.completed }
        if (unassigned.size < 2) {
            _statusBannerMessage.value = "Acumula al menos 2 ideas en General para sugerir un proyecto."
            return
        }
        if (!classifier.hasApiKey()) {
            _openSettingsPrompt.value = "Configura tu API Key de Gemini en Ajustes para sugerir proyectos."
            return
        }
        if (!isOnline.value) {
            _statusBannerMessage.value = "Necesitas conexión para que Gemini sugiera un proyecto."
            return
        }
        val projects = (projectsState.value as? UiState.Success)?.data ?: emptyList()
        viewModelScope.launch {
            _isSuggestingProject.value = true
            try {
                val suggestion = classifier.suggestProjectFromUnassigned(unassigned, projects)
                _suggestedProject.value = suggestion
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Project suggestion failed", e)
                _statusBannerMessage.value = "No se pudo sugerir proyecto: ${e.localizedMessage ?: "error"}"
            } finally {
                _isSuggestingProject.value = false
            }
        }
    }

    fun generateSubtasksForIdea(idea: IdeaItem) {
        if (_breakingDownIdeaId.value != null) return
        if (!classifier.hasApiKey()) {
            _openSettingsPrompt.value = "Configura tu API Key de Gemini en Ajustes para dividir en pasos."
            return
        }
        if (!isOnline.value) {
            _statusBannerMessage.value = "Conéctate a internet para dividir en pasos con Gemini."
            return
        }
        viewModelScope.launch {
            _breakingDownIdeaId.value = idea.id
            try {
                val steps = classifier.breakdownIdeaIntoSubtasks(idea)
                if (steps.isEmpty()) {
                    _statusBannerMessage.value = "Gemini no devolvió pasos concretos para esta idea."
                    return@launch
                }
                val encoded = steps.take(12).map { SubtaskItem(it, false).encode() }
                repository.updateIdeaSubtasks(currentUserId, idea.id, encoded)
                    .onSuccess {
                        _statusBannerMessage.value = "Gemini creó ${encoded.size} pasos accionables."
                        triggerSilentTasksAutoSync()
                    }
                    .onFailure { err ->
                        _statusBannerMessage.value = err.localizedMessage ?: "No se pudieron guardar los pasos."
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Subtasks breakdown failed", e)
                _statusBannerMessage.value = "Error Gemini: ${e.localizedMessage ?: "desconocido"}"
            } finally {
                _breakingDownIdeaId.value = null
            }
        }
    }

    fun updateIdeaSubtasks(idea: IdeaItem, items: List<SubtaskItem>) {
        val encoded = items
            .filter { it.text.isNotBlank() }
            .take(12)
            .map { it.encode() }
        viewModelScope.launch {
            repository.updateIdeaSubtasks(currentUserId, idea.id, encoded)
                .onSuccess { triggerSilentTasksAutoSync() }
                .onFailure { err ->
                    _statusBannerMessage.value = err.localizedMessage ?: "Error al actualizar subtareas."
                }
        }
    }

    fun updateIdeaDueDate(idea: IdeaItem, dueAtMillis: Long) {
        viewModelScope.launch {
            repository.updateIdeaDueDate(currentUserId, idea.id, dueAtMillis.coerceAtLeast(0L))
                .onSuccess {
                    _statusBannerMessage.value = if (dueAtMillis > 0L) "Fecha límite actualizada." else "Fecha límite quitada."
                    triggerSilentTasksAutoSync()
                }
                .onFailure { err ->
                    _statusBannerMessage.value = err.localizedMessage ?: "No se pudo guardar la fecha límite."
                }
        }
    }

    fun toggleIdeaCompletion(idea: IdeaItem, emitUndo: Boolean = true) {
        val previousCompleted = idea.completed
        val nextState = !previousCompleted
        viewModelScope.launch {
            if (nextState && _activeFocus.value?.ideaId == idea.id) {
                stopAndSaveFocusSession()
            }
            if (nextState) {
                reminderScheduler.cancelReminder(idea.id)
            }
            repository.toggleIdeaCompletion(
                userId = currentUserId,
                ideaId = idea.id,
                completed = nextState,
                projectId = idea.projectId
            ).onSuccess {
                if (nextState) {
                    val active = _activeFocus.value
                    if (active != null && active.isProjectSession && active.projectId == idea.projectId) {
                        _activeFocus.value = active.copy(
                            completedDuringSession = active.completedDuringSession + 1
                        )
                    }
                }
                if (emitUndo) {
                    _undoEvent.value = UndoEvent.IdeaToggled(
                        idea = idea,
                        previousCompleted = previousCompleted
                    )
                }
                triggerSilentTasksAutoSync()
            }.onFailure { err ->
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
        estimatedMinutes: Int,
        tags: List<String> = idea.tags
    ) {
        val cleanedTags = tags
            .map { it.trim().removePrefix("#").lowercase() }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(5)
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
                tags = cleanedTags
            ).onSuccess {
                _statusBannerMessage.value = when {
                    idea.projectId.isBlank() && project != null -> "Movida al proyecto «${project.name}»."
                    idea.projectId.isNotBlank() && project == null -> "Movida a tu bandeja de Ideas."
                    else -> "Idea actualizada."
                }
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
                    triggerAtMillis = triggerAt,
                    projectId = idea.projectId,
                    userId = currentUserId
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
                .onSuccess {
                    _undoEvent.value = UndoEvent.IdeaDeleted(idea = idea)
                    triggerSilentTasksAutoSync()
                }
        }
    }

    fun undoLastAction(event: UndoEvent) {
        _undoEvent.value = null
        viewModelScope.launch {
            when (event) {
                is UndoEvent.IdeaToggled -> {
                    repository.toggleIdeaCompletion(
                        userId = currentUserId,
                        ideaId = event.idea.id,
                        completed = event.previousCompleted,
                        projectId = event.idea.projectId
                    ).onSuccess { triggerSilentTasksAutoSync() }
                }
                is UndoEvent.IdeaDeleted -> {
                    val orig = event.idea
                    repository.createIdea(
                        userId = currentUserId,
                        title = orig.title,
                        rawText = orig.rawText,
                        aiSummary = orig.aiSummary,
                        projectId = orig.projectId,
                        projectName = orig.projectName,
                        priorityLevel = orig.priority,
                        priorityScore = orig.priorityScore.toInt(),
                        estimatedMinutes = orig.estimatedMinutes.toInt(),
                        aiPending = orig.aiPending,
                        tags = orig.tags,
                        reminderText = orig.reminderText,
                        reminderAtMillis = orig.reminderAtMillis,
                        reminderEnabled = orig.reminderEnabled
                    ).onSuccess { restoredId ->
                        attachmentStore?.rebindIdeaId(orig.id, restoredId)
                        if (orig.subtasks.isNotEmpty()) {
                            repository.updateIdeaSubtasks(currentUserId, restoredId, orig.subtasks)
                        }
                        if (orig.dueAtMillis > 0L) {
                            repository.updateIdeaDueDate(currentUserId, restoredId, orig.dueAtMillis)
                        }
                        if (orig.completed) {
                            repository.toggleIdeaCompletion(currentUserId, restoredId, true, orig.projectId)
                        }
                        if (orig.reminderEnabled && orig.reminderAtMillis > System.currentTimeMillis()) {
                            reminderScheduler.scheduleReminder(
                                ideaId = restoredId,
                                title = orig.title,
                                body = orig.reminderText,
                                projectName = orig.projectName,
                                triggerAtMillis = orig.reminderAtMillis,
                                projectId = orig.projectId,
                                userId = currentUserId
                            )
                        }
                        triggerSilentTasksAutoSync()
                    }
                }
            }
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
                val unassignedCount = ((ideasState.value as? UiState.Success)?.data ?: emptyList())
                    .count { it.projectId.isBlank() && !it.completed }
                _statusBannerMessage.value = if (unassignedCount > 0) {
                    "Proyecto «$name» creado. Tienes $unassignedCount ideas en General listas para reclasificar."
                } else {
                    "Proyecto «$name» creado."
                }
                triggerSilentTasksAutoSync()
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
            val allIdeas = (ideasState.value as? UiState.Success)?.data ?: emptyList()
            val orphaned = allIdeas.filter { it.projectId == projectId }
            for (idea in orphaned) {
                repository.updateIdeaManual(
                    userId = currentUserId,
                    ideaId = idea.id,
                    title = idea.title,
                    rawText = idea.rawText,
                    aiSummary = idea.aiSummary,
                    projectId = "",
                    projectName = "General",
                    priorityLevel = idea.priority,
                    priorityScore = idea.priorityScore.toInt(),
                    estimatedMinutes = idea.estimatedMinutes.toInt(),
                    tags = idea.tags
                )
            }
            repository.deleteProject(currentUserId, projectId).onSuccess {
                if (_selectedProjectFilterId.value == projectId) {
                    _selectedProjectFilterId.value = null
                }
                _statusBannerMessage.value = if (orphaned.isNotEmpty()) {
                    "Proyecto eliminado. ${orphaned.size} ideas se movieron a General."
                } else {
                    "Proyecto eliminado."
                }
            }
        }
    }

    fun toggleFocusTimer(idea: IdeaItem) {
        val current = _activeFocus.value
        if (current != null && current.ideaId == idea.id) {
            stopAndSaveFocusSession()
        } else {
            startFocusSession(idea = idea, mode = FocusMode.POMODORO, durationMinutes = 25)
        }
    }

    fun startFocusSession(
        idea: IdeaItem,
        mode: FocusMode = FocusMode.POMODORO,
        durationMinutes: Int = 25
    ) {
        startFocusSessionInternal(
            ideaId = idea.id,
            title = idea.title.ifBlank { idea.rawText.take(500) },
            projectId = idea.projectId,
            projectName = idea.projectName,
            mode = mode,
            durationMinutes = durationMinutes
        )
    }

    fun startProjectFocusSession(
        project: ProjectCategory,
        mode: FocusMode = FocusMode.POMODORO,
        durationMinutes: Int = 25
    ) {
        startFocusSessionInternal(
            ideaId = "",
            title = project.name,
            projectId = project.id,
            projectName = project.name,
            mode = mode,
            durationMinutes = durationMinutes
        )
    }

    private fun startFocusSessionInternal(
        ideaId: String,
        title: String,
        projectId: String,
        projectName: String,
        mode: FocusMode,
        durationMinutes: Int
    ) {
        val current = _activeFocus.value
        if (current != null) {
            stopAndSaveFocusSession()
        }
        val safeMinutes = durationMinutes.coerceIn(1, 180)
        val targetSeconds = if (mode == FocusMode.POMODORO) safeMinutes * 60L else 0L
        _activeFocus.value = ActiveFocusSession(
            ideaId = ideaId,
            ideaTitle = title,
            projectId = projectId,
            elapsedSeconds = 0L,
            mode = mode,
            targetSeconds = targetSeconds,
            projectName = projectName,
            completedDuringSession = 0
        )
        val scopePrefix = if (ideaId.isBlank() && projectName.isNotBlank()) "Proyecto «$projectName» · " else ""
        _statusBannerMessage.value = if (mode == FocusMode.POMODORO) {
            "${scopePrefix}Pomodoro de $safeMinutes min iniciado."
        } else {
            "${scopePrefix}Cronómetro de enfoque iniciado."
        }
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val updated = _activeFocus.value?.let {
                    it.copy(elapsedSeconds = it.elapsedSeconds + 1L)
                } ?: break
                _activeFocus.value = updated
                if (updated.mode == FocusMode.POMODORO &&
                    updated.targetSeconds > 0L &&
                    updated.elapsedSeconds >= updated.targetSeconds
                ) {
                    completePomodoroSession(updated)
                    break
                }
            }
        }
    }

    private fun completePomodoroSession(session: ActiveFocusSession) {
        timerJob?.cancel()
        timerJob = null
        _activeFocus.value = null

        val minutesToLog = (session.targetSeconds / 60L).coerceAtLeast(1L)
        viewModelScope.launch {
            repository.logFocusMinutes(
                userId = currentUserId,
                ideaId = session.ideaId,
                projectId = session.projectId,
                minutesToAdd = minutesToLog
            ).onSuccess {
                val doneSuffix = if (session.isProjectSession && session.completedDuringSession > 0) {
                    " · ${session.completedDuringSession} completadas"
                } else {
                    ""
                }
                _statusBannerMessage.value = "¡Pomodoro completado! +$minutesToLog min registrados$doneSuffix."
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
                val label = if (session.mode == FocusMode.POMODORO) "Pomodoro detenido" else "Sesión guardada"
                val doneSuffix = if (session.isProjectSession && session.completedDuringSession > 0) {
                    " · ${session.completedDuringSession} completadas"
                } else {
                    ""
                }
                _statusBannerMessage.value = "$label · +$minutesToLog min registrados$doneSuffix."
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
        if (!classifier.hasApiKey()) {
            _aiDigestState.value = AiInsightState.Error("Configura tu API Key de Gemini en Ajustes para generar el análisis estratégico.")
            return
        }
        if (!isOnline.value) {
            _aiDigestState.value = AiInsightState.Error("Necesitas conexión para generar el análisis estratégico con Gemini.")
            return
        }
        viewModelScope.launch {
            _aiDigestState.value = AiInsightState.Loading
            try {
                val nowLabel = formatNowEs()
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
            } catch (e: GeminiApiKeyMissingException) {
                _aiDigestState.value = AiInsightState.Error(e.message ?: "Configura tu API Key de Gemini en Ajustes.")
            } catch (e: GeminiApiException) {
                _aiDigestState.value = AiInsightState.Error(e.message)
            } catch (e: Exception) {
                Log.w(TAG, "Digest failed: ${e.message}")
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
            projectBreakdown = breakdown.sortedWith(
                compareByDescending<ProjectAnalyticsItem> { it.pendingIdeas }
                    .thenByDescending { it.totalMinutes }
                    .thenByDescending { it.totalIdeas }
            ),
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

    fun syncWithGoogleTasks(accessToken: String, silent: Boolean = false, onFinished: (Boolean) -> Unit = {}) {
        inMemoryTasksToken = accessToken
        val manager = tasksSyncManager ?: run {
            if (!silent) {
                _googleTasksState.value = GoogleTasksUiState(errorMessage = "Sincronizador de Google Tasks no disponible.")
            }
            onFinished(false)
            return
        }
        if (!isOnline.value) {
            if (!silent) {
                _googleTasksState.value = GoogleTasksUiState(errorMessage = "Conéctate a internet para sincronizar Google Tasks.")
            }
            onFinished(false)
            return
        }
        if (_googleTasksState.value.isSyncing) return

        val projects = (projectsState.value as? UiState.Success)?.data ?: emptyList()
        val ideas = (ideasState.value as? UiState.Success)?.data ?: emptyList()

        viewModelScope.launch {
            if (!silent) {
                _googleTasksState.value = GoogleTasksUiState(isSyncing = true)
            }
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
                if (!silent) {
                    _statusBannerMessage.value = "Google Tasks · $msg"
                }
                onFinished(true)
            }.onFailure { err ->
                if (err is GoogleTasksUnauthorizedException) {
                    inMemoryTasksToken = null
                }
                if (!silent) {
                    val msg = if (err is GoogleTasksUnauthorizedException) {
                        "La autorización expiró. Pulsa sincronizar para renovarla."
                    } else {
                        err.localizedMessage ?: "No se pudo sincronizar con Google Tasks."
                    }
                    _googleTasksState.value = GoogleTasksUiState(isSyncing = false, errorMessage = msg)
                }
                onFinished(false)
            }
        }
    }

    private fun triggerSilentTasksAutoSync() {
        val token = inMemoryTasksToken ?: return
        if (!isOnline.value || _googleTasksState.value.isSyncing) return
        syncWithGoogleTasks(accessToken = token, silent = true)
    }

    fun reportGoogleTasksError(message: String) {
        _googleTasksState.value = GoogleTasksUiState(isSyncing = false, errorMessage = message)
    }

    fun disconnectGoogleTasks() {
        inMemoryTasksToken = null
        viewModelScope.launch {
            tasksSyncManager?.clearLocalMapping()
            _googleTasksState.value = GoogleTasksUiState()
        }
    }

    fun syncGoogleCalendar(
        accessToken: String,
        timeMinMillis: Long,
        timeMaxMillis: Long,
        silent: Boolean = false,
        onFinished: (Boolean) -> Unit = {}
    ) {
        inMemoryCalendarToken = accessToken
        if (!isOnline.value) {
            if (!silent) {
                _googleCalendarState.value = _googleCalendarState.value.copy(
                    isSyncing = false,
                    errorMessage = "Conéctate a internet para actualizar Google Calendar."
                )
            }
            onFinished(false)
            return
        }
        if (_googleCalendarState.value.isSyncing) return

        viewModelScope.launch {
            if (!silent) {
                _googleCalendarState.value = _googleCalendarState.value.copy(
                    isSyncing = true,
                    errorMessage = null
                )
            }
            val result = calendarApiClient.fetchEventsForWindow(
                accessToken = accessToken,
                timeMinMillis = timeMinMillis,
                timeMaxMillis = timeMaxMillis
            )
            result.onSuccess { fetched ->
                _googleCalendarState.value = GoogleCalendarUiState(
                    isConnected = true,
                    isSyncing = false,
                    events = fetched,
                    lastSyncMillis = System.currentTimeMillis(),
                    errorMessage = null
                )
                if (!silent) {
                    val count = fetched.size
                    _statusBannerMessage.value = if (count == 0) {
                        "Google Calendar sincronizado · sin eventos en este periodo."
                    } else {
                        "Google Calendar sincronizado · $count ${if (count == 1) "evento" else "eventos"}."
                    }
                }
                onFinished(true)
            }.onFailure { err ->
                if (err is GoogleCalendarUnauthorizedException) {
                    inMemoryCalendarToken = null
                    _googleCalendarState.value = _googleCalendarState.value.copy(
                        isConnected = false,
                        isSyncing = false,
                        errorMessage = "La sesión de Google Calendar expiró. Toca sincronizar para renovarla."
                    )
                } else {
                    if (!silent) {
                        _googleCalendarState.value = _googleCalendarState.value.copy(
                            isSyncing = false,
                            errorMessage = err.localizedMessage ?: "No se pudieron cargar los eventos de Google Calendar."
                        )
                    }
                }
                onFinished(false)
            }
        }
    }

    fun refreshGoogleCalendarIfAuthorized(timeMinMillis: Long, timeMaxMillis: Long) {
        val token = inMemoryCalendarToken ?: return
        if (!isOnline.value || _googleCalendarState.value.isSyncing) return
        syncGoogleCalendar(
            accessToken = token,
            timeMinMillis = timeMinMillis,
            timeMaxMillis = timeMaxMillis,
            silent = true
        )
    }

    fun hasCalendarSessionToken(): Boolean = !inMemoryCalendarToken.isNullOrBlank()

    fun reportGoogleCalendarError(message: String) {
        _googleCalendarState.value = _googleCalendarState.value.copy(
            isSyncing = false,
            errorMessage = message
        )
    }

    fun disconnectGoogleCalendar() {
        inMemoryCalendarToken = null
        _googleCalendarState.value = GoogleCalendarUiState()
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }

    private fun formatNowEs(): String =
        NOW_ES_FORMATTER.get()?.format(Date()).orEmpty()

    private companion object {
        const val TAG = "FluidViewModel"
        const val AUTO_BIONEURAL_COOLDOWN_MILLIS = 30L * 60_000L
        const val AUTO_BIONEURAL_STALE_MILLIS = 6L * 60L * 60_000L
        val ES_LOCALE: Locale = Locale.forLanguageTag("es-ES")
        val NOW_ES_FORMATTER = object : ThreadLocal<SimpleDateFormat>() {
            override fun initialValue(): SimpleDateFormat =
                SimpleDateFormat("EEEE dd MMM yyyy, HH:mm", ES_LOCALE)
        }
    }
}
