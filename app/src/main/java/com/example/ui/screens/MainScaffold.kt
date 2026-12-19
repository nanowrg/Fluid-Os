package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.ai.BioneuralCacheStore
import com.example.ai.GeminiApiKeyStore
import com.example.ai.GeminiIdeaClassifier
import com.example.auth.signOut
import com.example.data.attachments.IdeaAttachmentStore
import com.example.data.model.UiState
import com.example.data.preferences.ThemePreferencesRepository
import com.example.data.preferences.UserVisualPreferences
import com.example.data.repository.FluidRepository
import com.example.data.repository.LocalGuestRepository
import com.example.data.repository.NetworkConnectivityObserver
import com.example.notifications.ReminderScheduler
import com.example.tasks.GoogleTasksSyncManager
import com.example.ui.components.FluidBackdrop
import com.example.ui.components.formatTimer
import com.example.ui.theme.FluidThemeStyle
import com.example.ui.theme.LocalFluidTokens
import com.example.ui.theme.ThemeAppearanceMode
import com.example.viewmodel.ActiveFocusSession
import com.example.viewmodel.FluidViewModel
import com.example.widget.FluidIdeasWidgetProvider
import com.example.widget.WidgetSnapshotCache
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

enum class FluidTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    IDEAS(R.string.nav_ideas, Icons.Filled.Lightbulb, Icons.Outlined.Lightbulb),
    PROJECTS(R.string.nav_projects, Icons.Filled.Folder, Icons.Outlined.Folder),
    STATS(R.string.nav_stats, Icons.Filled.BarChart, Icons.Outlined.BarChart),
    SETTINGS(R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings)
}

@Composable
fun MainScaffold(
    currentUserId: String?,
    userEmail: String?,
    preferences: UserVisualPreferences,
    preferencesRepository: ThemePreferencesRepository,
    initialSharedText: String? = null,
    onSharedTextConsumed: () -> Unit = {},
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val appContext = remember(context) { context.applicationContext }
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val reminderScheduler = remember(appContext) { ReminderScheduler(appContext) }
    val tokens = LocalFluidTokens.current
    val isAuthenticated = !currentUserId.isNullOrBlank()
    val sessionKey = currentUserId ?: "local_guest"

    LaunchedEffect(currentUserId) {
        if (!currentUserId.isNullOrBlank()) {
            val app = context.applicationContext
            val databaseId = app.getString(R.string.firestore_database_id)
            val cloudRepo = FluidRepository(FirebaseFirestore.getInstance(databaseId))
            LocalGuestRepository(app).migrateToCloudAndClear(cloudRepo, currentUserId)
        }
    }

    val viewModel: FluidViewModel = viewModel(
        key = sessionKey,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dataSource = if (!currentUserId.isNullOrBlank()) {
                    val databaseId = app.getString(R.string.firestore_database_id)
                    FluidRepository(FirebaseFirestore.getInstance(databaseId))
                } else {
                    LocalGuestRepository(app)
                }
                val keyStore = GeminiApiKeyStore(app)
                FluidViewModel(
                    repository = dataSource,
                    classifier = GeminiIdeaClassifier(keyStore),
                    connectivityObserver = NetworkConnectivityObserver(app),
                    reminderScheduler = ReminderScheduler(app),
                    currentUserId = sessionKey,
                    tasksSyncManager = GoogleTasksSyncManager(app),
                    geminiKeyStore = keyStore,
                    bioneuralCacheStore = BioneuralCacheStore(app),
                    attachmentStore = IdeaAttachmentStore(app),
                    onIdeasSnapshotUpdated = { snapshot ->
                        WidgetSnapshotCache.saveSnapshot(app, snapshot)
                        FluidIdeasWidgetProvider.refreshAll(app)
                    }
                )
            }
        }
    )

    val projectsState by viewModel.projectsState.collectAsStateWithLifecycle()
    val ideasState by viewModel.ideasState.collectAsStateWithLifecycle()
    val selectedProjectFilterId by viewModel.selectedProjectFilterId.collectAsStateWithLifecycle()
    val filterMode by viewModel.filterMode.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val sortMode by viewModel.sortMode.collectAsStateWithLifecycle()
    val isCapturing by viewModel.isCapturing.collectAsStateWithLifecycle()
    val reclassifyingId by viewModel.reclassifyingIdeaId.collectAsStateWithLifecycle()
    val breakingDownId by viewModel.breakingDownIdeaId.collectAsStateWithLifecycle()
    val isReclassifyingUnassigned by viewModel.isReclassifyingUnassigned.collectAsStateWithLifecycle()
    val isSuggestingProject by viewModel.isSuggestingProject.collectAsStateWithLifecycle()
    val suggestedProject by viewModel.suggestedProject.collectAsStateWithLifecycle()
    val undoEvent by viewModel.undoEvent.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBannerMessage.collectAsStateWithLifecycle()
    val activeFocus by viewModel.activeFocus.collectAsStateWithLifecycle()
    val dashboardStats by viewModel.dashboardStats.collectAsStateWithLifecycle()
    val aiDigestState by viewModel.aiDigestState.collectAsStateWithLifecycle()
    val googleTasksState by viewModel.googleTasksState.collectAsStateWithLifecycle()
    val geminiConfigState by viewModel.geminiConfigState.collectAsStateWithLifecycle()
    val geminiTestState by viewModel.geminiTestState.collectAsStateWithLifecycle()
    val openSettingsPrompt by viewModel.openSettingsPrompt.collectAsStateWithLifecycle()
    val bioEnergyLevel by viewModel.bioEnergyLevel.collectAsStateWithLifecycle()
    val neuralUiState by viewModel.neuralUiState.collectAsStateWithLifecycle()
    val currentNeuralPulse by viewModel.currentNeuralPulse.collectAsStateWithLifecycle()
    val attachmentsByIdea by viewModel.attachmentsByIdea.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by rememberSaveable { mutableStateOf(FluidTab.IDEAS) }

    LaunchedEffect(initialSharedText) {
        if (!initialSharedText.isNullOrBlank()) {
            selectedTab = FluidTab.IDEAS
        }
    }

    LaunchedEffect(openSettingsPrompt) {
        val msg = openSettingsPrompt ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = msg,
            actionLabel = "Ir a Ajustes",
            duration = SnackbarDuration.Long
        )
        viewModel.clearOpenSettingsPrompt()
        if (result == SnackbarResult.ActionPerformed) {
            selectedTab = FluidTab.SETTINGS
        }
    }

    LaunchedEffect(undoEvent) {
        val event = undoEvent ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = event.message,
            actionLabel = "Deshacer",
            duration = SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed) {
            viewModel.undoLastAction(event)
        } else {
            viewModel.clearUndoEvent()
        }
    }

    BackHandler(enabled = selectedTab != FluidTab.IDEAS && !(selectedTab == FluidTab.PROJECTS && selectedProjectFilterId != null)) {
        selectedTab = FluidTab.IDEAS
    }

    val allProjects = (projectsState as? UiState.Success)?.data ?: emptyList()
    val allIdeas = (ideasState as? UiState.Success)?.data ?: emptyList()
    val pendingOfflineCount = remember(allIdeas) {
        allIdeas.count { it.aiPending && !it.completed }
    }
    val unassignedGeneralCount = remember(allIdeas) {
        allIdeas.count { it.projectId.isBlank() && !it.completed }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        FluidBackdrop(
            bioEnergyLevel = bioEnergyLevel,
            isFocusActive = activeFocus != null
        )

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail) {
                    NavigationRail(
                        containerColor = if (tokens.isAmoled) {
                            Color.Black
                        } else {
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                        },
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                    ) {
                        Spacer(Modifier.size(12.dp))
                        FluidTab.entries.forEach { tab ->
                            val isSelected = selectedTab == tab
                            NavigationRailItem(
                                selected = isSelected,
                                onClick = {
                                    if (tab == FluidTab.PROJECTS && selectedTab == FluidTab.PROJECTS && selectedProjectFilterId != null) {
                                        viewModel.setProjectFilter(null)
                                    }
                                    selectedTab = tab
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(text = stringResource(tab.labelRes)) }
                            )
                        }
                    }
                }

                Scaffold(
                    modifier = Modifier.weight(1f),
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    topBar = {
                        ExpressiveTopBar(
                            subtitle = preferences.themeStyle.title,
                            isAuthenticated = isAuthenticated,
                            isOnline = isOnline,
                            activeFocus = activeFocus,
                            isSymbiosisActive = currentNeuralPulse.isAiGenerated || activeFocus != null,
                            statusBanner = statusBanner,
                            onStopFocus = viewModel::stopAndSaveFocusSession,
                            onOpenSettings = { selectedTab = FluidTab.SETTINGS },
                            onDismissBanner = viewModel::dismissBanner
                        )
                    },
                    snackbarHost = {
                        SnackbarHost(hostState = snackbarHostState)
                    },
                    bottomBar = {
                        if (!useRail) {
                            ExpressiveBottomBar(
                                selectedTab = selectedTab,
                                onSelectTab = { tab ->
                                    if (tab == FluidTab.PROJECTS && selectedTab == FluidTab.PROJECTS && selectedProjectFilterId != null) {
                                        viewModel.setProjectFilter(null)
                                    }
                                    selectedTab = tab
                                }
                            )
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 760.dp)
                        ) {
                            AnimatedContent(
                                targetState = selectedTab,
                                transitionSpec = {
                                    fadeIn(tween(tokens.animationDurationMs)) togetherWith
                                        fadeOut(tween(tokens.animationDurationMs))
                                },
                                label = "tabTransition"
                            ) { tab ->
                                when (tab) {
                                    FluidTab.IDEAS -> IdeasScreen(
                                        ideasState = ideasState,
                                        projectsState = projectsState,
                                        initialSharedText = initialSharedText,
                                        onSharedTextConsumed = onSharedTextConsumed,
                                        isCapturing = isCapturing,
                                        breakingDownIdeaId = breakingDownId,
                                        isOnline = isOnline,
                                        autoScheduleReminders = preferences.smartRemindersAutoSchedule,
                                        activeFocus = activeFocus,
                                        onCaptureIdea = { text, projId, tags, uris ->
                                            viewModel.captureIdea(
                                                rawText = text,
                                                manualProjectId = projId,
                                                autoScheduleReminder = preferences.smartRemindersAutoSchedule,
                                                manualTags = tags,
                                                pendingAttachmentUris = uris
                                            )
                                        },
                                        onToggleComplete = { viewModel.toggleIdeaCompletion(it) },
                                        onToggleFocusTimer = viewModel::toggleFocusTimer,
                                        onReclassifyIdea = viewModel::reclassifyIdeaWithGemini,
                                        onGenerateSubtasks = viewModel::generateSubtasksForIdea,
                                        onUpdateSubtasks = viewModel::updateIdeaSubtasks,
                                        onUpdateDueDate = viewModel::updateIdeaDueDate,
                                        onSyncPendingOffline = viewModel::syncPendingOfflineIdeas,
                                        onUpdateIdeaManual = viewModel::updateIdeaManual,
                                        onScheduleReminder = viewModel::scheduleCustomReminder,
                                        onCancelReminder = viewModel::cancelIdeaReminder,
                                        onAddManualMinutes = viewModel::addManualFocusMinutes,
                                        onDeleteIdea = viewModel::deleteIdea,
                                        getRelatedIdeas = viewModel::getRelatedIdeas,
                                        attachmentsByIdea = attachmentsByIdea,
                                        inspectAttachmentName = viewModel::inspectAttachmentDisplayName,
                                        onAttachFilesToIdea = viewModel::attachFilesToIdea,
                                        onRemoveAttachment = viewModel::removeAttachmentFromIdea,
                                        resolveAttachmentFile = viewModel::resolveAttachmentFile
                                    )

                                    FluidTab.PROJECTS -> ProjectsScreen(
                                        stats = dashboardStats,
                                        allProjects = allProjects,
                                        allIdeas = allIdeas,
                                        selectedProjectId = selectedProjectFilterId,
                                        onSelectProjectId = viewModel::setProjectFilter,
                                        filterMode = filterMode,
                                        searchQuery = searchQuery,
                                        sortMode = sortMode,
                                        isCapturing = isCapturing,
                                        reclassifyingIdeaId = reclassifyingId,
                                        breakingDownIdeaId = breakingDownId,
                                        autoScheduleReminders = preferences.smartRemindersAutoSchedule,
                                        activeFocus = activeFocus,
                                        unassignedGeneralCount = unassignedGeneralCount,
                                        isReclassifyingUnassigned = isReclassifyingUnassigned,
                                        isSuggestingProject = isSuggestingProject,
                                        suggestedProject = suggestedProject,
                                        onConsumeSuggestedProject = viewModel::consumeSuggestedProject,
                                        onReclassifyUnassigned = viewModel::reclassifyUnassignedIdeas,
                                        onSuggestProject = viewModel::suggestProjectFromGeneral,
                                        onCreateProject = viewModel::createProject,
                                        onUpdateProject = viewModel::updateProject,
                                        onDeleteProject = viewModel::deleteProject,
                                        onSelectFilterMode = viewModel::setFilterMode,
                                        onSearchQueryChange = viewModel::setSearchQuery,
                                        onSelectSortMode = viewModel::setSortMode,
                                        onCaptureInProject = { text, projectId, uris ->
                                            viewModel.captureIdea(
                                                rawText = text,
                                                manualProjectId = projectId,
                                                autoScheduleReminder = preferences.smartRemindersAutoSchedule,
                                                pendingAttachmentUris = uris
                                            )
                                        },
                                        onToggleComplete = { viewModel.toggleIdeaCompletion(it) },
                                        onToggleFocusTimer = viewModel::toggleFocusTimer,
                                        onReclassifyIdea = viewModel::reclassifyIdeaWithGemini,
                                        onGenerateSubtasks = viewModel::generateSubtasksForIdea,
                                        onUpdateSubtasks = viewModel::updateIdeaSubtasks,
                                        onUpdateDueDate = viewModel::updateIdeaDueDate,
                                        onUpdateIdeaManual = viewModel::updateIdeaManual,
                                        onScheduleReminder = viewModel::scheduleCustomReminder,
                                        onCancelReminder = viewModel::cancelIdeaReminder,
                                        onAddManualMinutes = viewModel::addManualFocusMinutes,
                                        onDeleteIdea = viewModel::deleteIdea,
                                        getRelatedIdeas = viewModel::getRelatedIdeas,
                                        attachmentsByIdea = attachmentsByIdea,
                                        inspectAttachmentName = viewModel::inspectAttachmentDisplayName,
                                        onAttachFilesToIdea = viewModel::attachFilesToIdea,
                                        onRemoveAttachment = viewModel::removeAttachmentFromIdea,
                                        resolveAttachmentFile = viewModel::resolveAttachmentFile
                                    )

                                    FluidTab.STATS -> StatsScreen(
                                        stats = dashboardStats,
                                        aiDigestState = aiDigestState,
                                        bioEnergyLevel = bioEnergyLevel,
                                        neuralUiState = neuralUiState,
                                        neuralPulse = currentNeuralPulse,
                                        allIdeas = allIdeas,
                                        onSelectEnergy = viewModel::setBioEnergyLevel,
                                        onSyncNeuralPulse = viewModel::syncBioneuralPulse,
                                        onStartFocusIdea = { idea ->
                                            viewModel.toggleFocusTimer(idea)
                                        },
                                        onGenerateDigest = viewModel::generateExecutiveDigest,
                                        onOpenProject = { projectId ->
                                            viewModel.setProjectFilter(projectId)
                                            selectedTab = FluidTab.PROJECTS
                                        },
                                        onOpenSettings = { selectedTab = FluidTab.SETTINGS }
                                    )

                                    FluidTab.SETTINGS -> SettingsScreen(
                                        preferences = preferences,
                                        isAuthenticated = isAuthenticated,
                                        userEmail = userEmail,
                                        isOnline = isOnline,
                                        pendingOfflineIdeasCount = pendingOfflineCount,
                                        onSelectThemeStyle = { style: FluidThemeStyle ->
                                            scope.launch { preferencesRepository.setThemeStyle(style) }
                                        },
                                        onSelectAppearanceMode = { mode: ThemeAppearanceMode ->
                                            scope.launch { preferencesRepository.setAppearanceMode(mode) }
                                        },
                                        onToggleAutoReminders = { enabled ->
                                            scope.launch { preferencesRepository.setSmartRemindersAutoSchedule(enabled) }
                                        },
                                        onTestNotification = {
                                            reminderScheduler.triggerImmediatePreviewNotification(
                                                title = "Pulso inteligente Fluid OS",
                                                body = "Tus recordatorios contextuales están activos y listos.",
                                                projectName = "Sistema"
                                            )
                                        },
                                        onSyncPendingOffline = viewModel::syncPendingOfflineIdeas,
                                        googleTasksState = googleTasksState,
                                        onGoogleTasksTokenAcquired = { token ->
                                            viewModel.syncWithGoogleTasks(token) { ok ->
                                                if (ok) {
                                                    scope.launch { preferencesRepository.setGoogleTasksEnabled(true) }
                                                }
                                            }
                                        },
                                        onGoogleTasksAuthError = viewModel::reportGoogleTasksError,
                                        onDisconnectGoogleTasks = {
                                            viewModel.disconnectGoogleTasks()
                                            scope.launch { preferencesRepository.setGoogleTasksEnabled(false) }
                                        },
                                        geminiConfigState = geminiConfigState,
                                        geminiTestState = geminiTestState,
                                        onSaveGeminiConfig = viewModel::saveGeminiConfig,
                                        onClearGeminiApiKey = viewModel::clearGeminiApiKey,
                                        onTestGeminiConnection = viewModel::testGeminiConnection,
                                        onAuthSuccess = onAuthSuccess,
                                        onSignOut = {
                                            signOut(credentialManager, scope)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpressiveTopBar(
    subtitle: String,
    isAuthenticated: Boolean,
    isOnline: Boolean,
    activeFocus: ActiveFocusSession?,
    isSymbiosisActive: Boolean = false,
    statusBanner: String?,
    onStopFocus: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismissBanner: () -> Unit
) {
    val tokens = LocalFluidTokens.current
    val headerBg = if (tokens.isAmoled) {
        Color.Black
    } else {
        MaterialTheme.colorScheme.background.copy(alpha = 0.88f)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(headerBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_fluid_os_icon),
                    contentDescription = "Fluid OS",
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .border(
                            width = 1.2.dp,
                            color = MaterialTheme.colorScheme.outlineVariant,
                            shape = CircleShape
                        ),
                    contentScale = ContentScale.Crop
                )
                Column {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (isSymbiosisActive) {
                            val pulseTransition = rememberInfiniteTransition(label = "topBarBioPulse")
                            val pulseAlpha by pulseTransition.animateFloat(
                                initialValue = 0.35f,
                                targetValue = 1f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
                                    repeatMode = RepeatMode.Reverse
                                ),
                                label = "topBarDotAlpha"
                            )
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = pulseAlpha))
                            )
                        }
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                activeFocus?.let { focus ->
                    Surface(
                        onClick = onStopFocus,
                        shape = tokens.chipShape,
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Stop,
                                contentDescription = "Guardar foco",
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = formatTimer(focus.elapsedSeconds),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }

                Surface(
                    onClick = onOpenSettings,
                    shape = tokens.chipShape,
                    color = when {
                        !isAuthenticated -> MaterialTheme.colorScheme.secondaryContainer
                        isOnline -> MaterialTheme.colorScheme.surfaceContainerHigh
                        else -> MaterialTheme.colorScheme.tertiaryContainer
                    },
                    border = BorderStroke(
                        width = if (tokens.isAmoled) 1.dp else 0.8.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = when {
                                !isAuthenticated -> Icons.Outlined.PhoneAndroid
                                isOnline -> Icons.Outlined.CloudDone
                                else -> Icons.Outlined.CloudOff
                            },
                            contentDescription = null,
                            tint = when {
                                !isAuthenticated -> MaterialTheme.colorScheme.onSecondaryContainer
                                isOnline -> tokens.successColor
                                else -> tokens.warningColor
                            },
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = when {
                                !isAuthenticated -> "Local"
                                isOnline -> "Cloud"
                                else -> "Offline"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        AnimatedVisibility(visible = !statusBanner.isNullOrBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = statusBanner.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismissBanner) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Cerrar aviso",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpressiveBottomBar(
    selectedTab: FluidTab,
    onSelectTab: (FluidTab) -> Unit
) {
    val tokens = LocalFluidTokens.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = if (tokens.isAmoled) {
                MaterialTheme.colorScheme.surfaceContainerLow
            } else {
                MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
            },
            tonalElevation = if (tokens.isAmoled) 0.dp else 6.dp,
            shadowElevation = if (tokens.isAmoled || tokens.isDark) 0.dp else 8.dp,
            border = BorderStroke(
                width = if (tokens.isAmoled) 1.dp else 0.8.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (tokens.isAmoled) 0.9f else 0.65f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FluidTab.entries.forEach { tab ->
                    val isSelected = selectedTab == tab
                    val pillColor = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        Color.Transparent
                    }
                    val fgColor = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(26.dp))
                            .background(pillColor)
                            .clickable { onSelectTab(tab) }
                            .padding(vertical = 6.dp)
                            .testTag("nav_tab_${tab.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = stringResource(tab.labelRes),
                                tint = fgColor,
                                modifier = Modifier.size(21.dp)
                            )
                            Text(
                                text = stringResource(tab.labelRes),
                                style = MaterialTheme.typography.labelSmall,
                                color = fgColor,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
