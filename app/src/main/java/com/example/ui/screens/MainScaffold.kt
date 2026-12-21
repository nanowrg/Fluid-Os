package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.example.LaunchRequest
import com.example.R
import com.example.ai.BioneuralCacheStore
import com.example.ai.GeminiApiKeyStore
import com.example.ai.GeminiIdeaClassifier
import com.example.auth.signOut
import com.example.data.attachments.IdeaAttachmentStore
import com.example.data.model.IdeaAttachment
import com.example.data.model.IdeaItem
import com.example.data.model.ProjectCategory
import com.example.data.model.UiState
import com.example.data.preferences.ThemePreferencesRepository
import com.example.data.preferences.UserVisualPreferences
import com.example.data.repository.FluidRepository
import com.example.data.repository.LocalGuestRepository
import com.example.data.repository.NetworkConnectivityObserver
import com.example.notifications.ReminderScheduler
import com.example.tasks.GoogleTasksSyncManager
import com.example.ui.components.AttachmentViewerDialog
import com.example.ui.components.EnergyCheckInSheet
import com.example.ui.components.FluidBackdrop
import com.example.ui.components.FocusModePickerSheet
import com.example.ui.components.FocusTarget
import com.example.ui.components.IdeaDetailBottomSheet
import com.example.ui.components.LocalFluidContentPadding
import com.example.ui.components.SageGlassCircleButton
import com.example.ui.components.formatTimer
import com.example.ui.theme.LocalFluidTokens
import com.example.ui.theme.PetrolDeep
import com.example.ui.theme.ThemeAppearanceMode
import com.example.viewmodel.ActiveFocusSession
import com.example.viewmodel.AttachmentAnalysisUiState
import com.example.viewmodel.FluidViewModel
import com.example.viewmodel.FocusMode
import com.example.widget.FluidIdeasWidgetProvider
import com.example.widget.WidgetSnapshotCache
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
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
    launchRequest: LaunchRequest? = null,
    onLaunchRequestConsumed: () -> Unit = {},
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
    val hasShownEnergyCheckIn by viewModel.hasShownEnergyCheckIn.collectAsStateWithLifecycle()
    val neuralUiState by viewModel.neuralUiState.collectAsStateWithLifecycle()
    val currentNeuralPulse by viewModel.currentNeuralPulse.collectAsStateWithLifecycle()
    val isCleaningDraft by viewModel.isCleaningDraft.collectAsStateWithLifecycle()
    val attachmentAnalysisState by viewModel.attachmentAnalysisState.collectAsStateWithLifecycle()
    val attachmentsByIdea by viewModel.attachmentsByIdea.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by rememberSaveable { mutableStateOf(FluidTab.IDEAS) }
    val pagerState = rememberPagerState(
        initialPage = selectedTab.ordinal,
        pageCount = { FluidTab.entries.size }
    )
    var pendingSharedText by remember { mutableStateOf<String?>(null) }
    var pendingSharedUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var captureFocusTrigger by remember { mutableStateOf(0L) }
    var voiceCaptureTrigger by remember { mutableStateOf(0L) }
    var pendingDeepLinkIdeaId by remember { mutableStateOf<String?>(null) }
    var deepLinkedIdea by remember { mutableStateOf<IdeaItem?>(null) }
    var deepLinkViewingAttachment by remember { mutableStateOf<IdeaAttachment?>(null) }
    var pendingFocusTarget by remember { mutableStateOf<FocusTarget?>(null) }
    var showEnergyCheckInSheet by remember { mutableStateOf(false) }

    val requestFocusForIdea: (IdeaItem) -> Unit = { idea ->
        if (activeFocus?.ideaId == idea.id) {
            viewModel.stopAndSaveFocusSession()
        } else {
            pendingFocusTarget = FocusTarget.Idea(idea)
        }
    }

    val requestFocusForProject: (ProjectCategory) -> Unit = { project ->
        if (activeFocus?.isProjectSession == true && activeFocus?.projectId == project.id) {
            viewModel.stopAndSaveFocusSession()
        } else {
            pendingFocusTarget = FocusTarget.Project(project)
        }
    }

    LaunchedEffect(statusBanner) {
        if (!statusBanner.isNullOrBlank()) {
            delay(3500L)
            viewModel.dismissBanner()
        }
    }

    LaunchedEffect(pagerState.settledPage) {
        val swipedTab = FluidTab.entries[pagerState.settledPage]
        if (selectedTab != swipedTab) {
            selectedTab = swipedTab
        }
    }

    LaunchedEffect(selectedTab) {
        if (pagerState.currentPage != selectedTab.ordinal) {
            pagerState.animateScrollToPage(selectedTab.ordinal)
        }
    }

    LaunchedEffect(ideasState, hasShownEnergyCheckIn, launchRequest) {
        if (!hasShownEnergyCheckIn && ideasState is UiState.Success) {
            if (launchRequest?.hasAction == true) {
                viewModel.markEnergyCheckInShown()
            } else {
                showEnergyCheckInSheet = true
            }
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LaunchedEffect(launchRequest?.id) {
        val req = launchRequest ?: return@LaunchedEffect
        when {
            !req.openIdeaId.isNullOrBlank() -> {
                if (!req.openProjectId.isNullOrBlank()) {
                    viewModel.setProjectFilter(req.openProjectId)
                    selectedTab = FluidTab.PROJECTS
                }
                pendingDeepLinkIdeaId = req.openIdeaId
            }
            req.openVoiceCapture -> {
                selectedTab = FluidTab.IDEAS
                voiceCaptureTrigger = req.id
            }
            !req.sharedText.isNullOrBlank() || req.sharedUris.isNotEmpty() -> {
                selectedTab = FluidTab.IDEAS
                pendingSharedText = req.sharedText
                pendingSharedUris = req.sharedUris
            }
            req.openCaptureFocus -> {
                selectedTab = FluidTab.IDEAS
                captureFocusTrigger = req.id
            }
        }
        onLaunchRequestConsumed()
    }

    LaunchedEffect(pendingDeepLinkIdeaId, ideasState) {
        val targetId = pendingDeepLinkIdeaId ?: return@LaunchedEffect
        val loaded = (ideasState as? UiState.Success)?.data ?: return@LaunchedEffect
        val match = loaded.firstOrNull { it.id == targetId }
        if (match != null) {
            if (match.projectId.isNotBlank()) {
                viewModel.setProjectFilter(match.projectId)
                selectedTab = FluidTab.PROJECTS
            } else {
                selectedTab = FluidTab.IDEAS
            }
            deepLinkedIdea = match
            pendingDeepLinkIdeaId = null
        } else {
            pendingDeepLinkIdeaId = null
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
                        containerColor = Color.Transparent,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Start + WindowInsetsSides.Vertical))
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
                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    },
                    bottomBar = {
                        @OptIn(ExperimentalLayoutApi::class)
                        val imeOpen = WindowInsets.isImeVisible
                        if (!useRail && !imeOpen) {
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
                    CompositionLocalProvider(LocalFluidContentPadding provides innerPadding) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .widthIn(max = 760.dp)
                            ) {
                            HorizontalPager(
                                state = pagerState,
                                userScrollEnabled = !(selectedTab == FluidTab.PROJECTS && selectedProjectFilterId != null),
                                beyondViewportPageCount = 1,
                                flingBehavior = PagerDefaults.flingBehavior(
                                    state = pagerState,
                                    snapPositionalThreshold = 0.32f
                                ),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("main_tab_pager")
                            ) { page ->
                                when (FluidTab.entries[page]) {
                                    FluidTab.IDEAS -> IdeasScreen(
                                        ideasState = ideasState,
                                        projectsState = projectsState,
                                        initialSharedText = pendingSharedText,
                                        initialSharedUris = pendingSharedUris,
                                        openCaptureFocusTrigger = captureFocusTrigger,
                                        openVoiceCaptureTrigger = voiceCaptureTrigger,
                                        onSharedTextConsumed = {
                                            pendingSharedText = null
                                            pendingSharedUris = emptyList()
                                        },
                                        isCapturing = isCapturing,
                                        isCleaningDraft = isCleaningDraft,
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
                                        onCleanDraft = viewModel::cleanDraftWithGemini,
                                        onToggleComplete = { viewModel.toggleIdeaCompletion(it) },
                                        onToggleFocusTimer = requestFocusForIdea,
                                        onReclassifyIdea = viewModel::reclassifyIdeaWithGemini,
                                        onGenerateSubtasks = viewModel::generateSubtasksForIdea,
                                        onUpdateSubtasks = viewModel::updateIdeaSubtasks,
                                        onUpdateDueDate = viewModel::updateIdeaDueDate,
                                        onMoveToProjectQuick = viewModel::moveIdeaToProjectQuick,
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
                                        resolveAttachmentFile = viewModel::resolveAttachmentFile,
                                        attachmentAnalysisState = attachmentAnalysisState,
                                        onAnalyzeAttachment = viewModel::analyzeAttachmentWithGemini,
                                        onClearAttachmentAnalysis = viewModel::clearAttachmentAnalysisState,
                                        onOpenSettings = { selectedTab = FluidTab.SETTINGS }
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
                                        onToggleFocusTimer = requestFocusForIdea,
                                        onToggleProjectFocus = requestFocusForProject,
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
                                        resolveAttachmentFile = viewModel::resolveAttachmentFile,
                                        isCleaningDraft = isCleaningDraft,
                                        onCleanDraft = viewModel::cleanDraftWithGemini,
                                        attachmentAnalysisState = attachmentAnalysisState,
                                        onAnalyzeAttachment = viewModel::analyzeAttachmentWithGemini,
                                        onClearAttachmentAnalysis = viewModel::clearAttachmentAnalysisState,
                                        onOpenSettings = { selectedTab = FluidTab.SETTINGS }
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
                                        onStartFocusIdea = requestFocusForIdea,
                                        onOpenIdea = { idea ->
                                            deepLinkedIdea = idea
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
                                        totalIdeasCount = allIdeas.size,
                                        totalProjectsCount = allProjects.size,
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

        // Global Idea Detail Sheet for deep-links (widget item, reminder notification, bioneural links)
        val activeDeepLink = deepLinkedIdea?.let { sel ->
            allIdeas.firstOrNull { it.id == sel.id } ?: sel
        }
        if (activeDeepLink != null) {
            val related = remember(activeDeepLink.id, allIdeas) {
                viewModel.getRelatedIdeas(activeDeepLink)
            }
            IdeaDetailBottomSheet(
                idea = activeDeepLink,
                projects = allProjects,
                isBreakingDown = breakingDownId == activeDeepLink.id,
                relatedIdeas = related,
                onOpenRelatedIdea = { deepLinkedIdea = it },
                attachments = attachmentsByIdea[activeDeepLink.id].orEmpty(),
                resolveAttachmentFile = viewModel::resolveAttachmentFile,
                isCleaningDraft = isCleaningDraft,
                onCleanDraft = viewModel::cleanDraftWithGemini,
                onAttachFiles = { uris -> viewModel.attachFilesToIdea(activeDeepLink.id, uris) },
                onOpenAttachment = { att ->
                    deepLinkViewingAttachment = att
                    viewModel.clearAttachmentAnalysisState()
                },
                onRemoveAttachment = { att -> viewModel.removeAttachmentFromIdea(activeDeepLink.id, att.id) },
                onDismiss = { deepLinkedIdea = null },
                onSaveManual = { title, raw, summary, proj, prio, score, estMins, tags ->
                    viewModel.updateIdeaManual(activeDeepLink, title, raw, summary, proj, prio, score, estMins, tags)
                    deepLinkedIdea = null
                },
                onGenerateSubtasks = { viewModel.generateSubtasksForIdea(activeDeepLink) },
                onUpdateSubtasks = { updated -> viewModel.updateIdeaSubtasks(activeDeepLink, updated) },
                onUpdateDueDate = { millis -> viewModel.updateIdeaDueDate(activeDeepLink, millis) },
                onScheduleReminder = { delayMins, msg ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    viewModel.scheduleCustomReminder(activeDeepLink, delayMins, msg)
                },
                onCancelReminder = { viewModel.cancelIdeaReminder(activeDeepLink) },
                onAddMinutes = { mins -> viewModel.addManualFocusMinutes(activeDeepLink, mins) },
                onReclassify = { viewModel.reclassifyIdeaWithGemini(activeDeepLink) },
                onDelete = {
                    viewModel.deleteIdea(activeDeepLink)
                    deepLinkedIdea = null
                },
                onToggleComplete = { viewModel.toggleIdeaCompletion(activeDeepLink) },
                onStartOrStopFocus = { requestFocusForIdea(activeDeepLink) },
                isFocusActive = activeFocus?.ideaId == activeDeepLink.id,
                focusDisplaySeconds = if (activeFocus?.ideaId == activeDeepLink.id) activeFocus?.displaySeconds ?: 0L else 0L
            )
        }

        deepLinkViewingAttachment?.let { att ->
            val owner = activeDeepLink
            val isLoadingAi = attachmentAnalysisState is AttachmentAnalysisUiState.Loading &&
                (attachmentAnalysisState as AttachmentAnalysisUiState.Loading).attachmentId == att.id
            val aiResult = (attachmentAnalysisState as? AttachmentAnalysisUiState.Ready)
                ?.takeIf { it.attachmentId == att.id }?.message
            val aiError = (attachmentAnalysisState as? AttachmentAnalysisUiState.Error)
                ?.takeIf { it.attachmentId == att.id }?.message

            AttachmentViewerDialog(
                attachment = att,
                file = viewModel.resolveAttachmentFile(att),
                canAnalyzeWithAi = owner != null,
                isAnalyzingAi = isLoadingAi,
                aiResultText = aiResult,
                aiErrorText = aiError,
                onSummarizeWithAi = owner?.let { target ->
                    { viewModel.analyzeAttachmentWithGemini(target, att, true, false) }
                },
                onExtractTasksWithAi = owner?.let { target ->
                    { viewModel.analyzeAttachmentWithGemini(target, att, false, true) }
                },
                onOpenSettings = {
                    deepLinkedIdea = null
                    selectedTab = FluidTab.SETTINGS
                },
                onDismiss = {
                    deepLinkViewingAttachment = null
                    viewModel.clearAttachmentAnalysisState()
                }
            )
        }

        pendingFocusTarget?.let { focusTarget ->
            FocusModePickerSheet(
                target = focusTarget,
                onStart = { mode, minutes ->
                    when (focusTarget) {
                        is FocusTarget.Idea -> viewModel.startFocusSession(
                            idea = focusTarget.item,
                            mode = mode,
                            durationMinutes = minutes
                        )
                        is FocusTarget.Project -> viewModel.startProjectFocusSession(
                            project = focusTarget.item,
                            mode = mode,
                            durationMinutes = minutes
                        )
                    }
                    pendingFocusTarget = null
                },
                onDismiss = { pendingFocusTarget = null }
            )
        }

        if (showEnergyCheckInSheet) {
            EnergyCheckInSheet(
                currentLevel = bioEnergyLevel,
                allIdeas = allIdeas,
                onSelectEnergy = viewModel::setBioEnergyLevel,
                onStartFocus = { idea ->
                    showEnergyCheckInSheet = false
                    viewModel.markEnergyCheckInShown()
                    requestFocusForIdea(idea)
                },
                onOpenIdea = { idea ->
                    showEnergyCheckInSheet = false
                    viewModel.markEnergyCheckInShown()
                    deepLinkedIdea = idea
                },
                onDismiss = {
                    showEnergyCheckInSheet = false
                    viewModel.markEnergyCheckInShown()
                }
            )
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
    val glassChipBorder = remember(tokens.isDark) {
        if (tokens.isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.78f)
    }
    val cutoutTopPadding = WindowInsets.displayCutout
        .only(WindowInsetsSides.Top)
        .asPaddingValues()
        .calculateTopPadding()
        .coerceAtMost(14.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
            .padding(top = cutoutTopPadding + 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_fluid_os_icon),
                    contentDescription = "Fluid OS",
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .border(
                            width = 0.9.dp,
                            color = glassChipBorder,
                            shape = CircleShape
                        ),
                    contentScale = ContentScale.Crop
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.heroTextColor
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
                                .size(6.dp)
                                .graphicsLayer { alpha = pulseAlpha }
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }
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
                        color = PetrolDeep,
                        border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.25f)),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Stop,
                                contentDescription = "Guardar foco",
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = buildString {
                                    if (focus.mode == FocusMode.POMODORO) append("⏱ ")
                                    append(formatTimer(focus.displaySeconds))
                                    if (focus.isProjectSession && focus.completedDuringSession > 0) {
                                        append(" · ${focus.completedDuringSession}✓")
                                    }
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White
                            )
                        }
                    }
                }

                SageGlassCircleButton(
                    icon = when {
                        !isAuthenticated -> Icons.Outlined.PhoneAndroid
                        isOnline -> Icons.Outlined.CloudDone
                        else -> Icons.Outlined.CloudOff
                    },
                    contentDescription = when {
                        !isAuthenticated -> "Modo local"
                        isOnline -> "Sincronizado en la nube"
                        else -> "Sin conexión"
                    },
                    tint = when {
                        !isAuthenticated -> MaterialTheme.colorScheme.onSurface
                        isOnline -> tokens.successColor
                        else -> tokens.warningColor
                    },
                    visualSize = 38.dp,
                    iconSize = 18.dp,
                    onClick = onOpenSettings,
                    testTag = "topbar_sync_button"
                )

                SageGlassCircleButton(
                    icon = Icons.Outlined.Settings,
                    contentDescription = "Ajustes",
                    visualSize = 38.dp,
                    iconSize = 18.dp,
                    onClick = onOpenSettings,
                    testTag = "topbar_settings_button"
                )
            }
        }

        AnimatedVisibility(
            visible = !statusBanner.isNullOrBlank(),
            enter = fadeIn(tween(220)) + slideInVertically { -it / 2 },
            exit = fadeOut(tween(280)) + slideOutVertically { -it / 2 }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(PetrolDeep.copy(alpha = 0.92f))
                    .border(0.8.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(50))
                    .clickable(onClick = onDismissBanner)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = statusBanner.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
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
    val haptic = LocalHapticFeedback.current
    val outerShape = remember { RoundedCornerShape(40.dp) }
    val activePillShape = remember { RoundedCornerShape(50) }

    val dockBg = if (tokens.isDark) Color(0xFF121A1D).copy(alpha = 0.94f) else Color.White.copy(alpha = 0.92f)
    val dockBorder = if (tokens.isDark) {
        Color.White.copy(alpha = 0.16f)
    } else {
        Color(0xFF04292E).copy(alpha = 0.10f)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .shadow(
                    elevation = if (tokens.isDark) 16.dp else 18.dp,
                    shape = outerShape,
                    ambientColor = if (tokens.isDark) Color.Black.copy(alpha = 0.55f) else PetrolDeep.copy(alpha = 0.18f),
                    spotColor = if (tokens.isDark) Color.Black.copy(alpha = 0.65f) else PetrolDeep.copy(alpha = 0.16f)
                )
                .clip(outerShape)
                .background(dockBg)
                .border(width = 1.dp, color = dockBorder, shape = outerShape)
                .padding(horizontal = 7.dp, vertical = 6.dp)
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FluidTab.entries.forEach { tab ->
                val isSelected = selectedTab == tab
                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()
                val pressScale by animateFloatAsState(
                    targetValue = if (isPressed) 0.90f else 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "navTabScale_${tab.name}"
                )
                val pillBg by animateColorAsState(
                    targetValue = when {
                        isSelected && tokens.isDark -> Color.White
                        isSelected -> PetrolDeep
                        tokens.isDark -> Color.White.copy(alpha = 0.08f)
                        else -> Color(0xFF04292E).copy(alpha = 0.06f)
                    },
                    animationSpec = tween(durationMillis = 160),
                    label = "navTabBg_${tab.name}"
                )
                val fgTint by animateColorAsState(
                    targetValue = when {
                        isSelected && tokens.isDark -> Color(0xFF081417)
                        isSelected -> Color.White
                        tokens.isDark -> Color(0xFFD5E2E4)
                        else -> PetrolDeep
                    },
                    animationSpec = tween(durationMillis = 160),
                    label = "navTabFg_${tab.name}"
                )

                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .graphicsLayer {
                            scaleX = pressScale
                            scaleY = pressScale
                        }
                        .then(
                            if (isSelected) {
                                Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(activePillShape)
                                    .background(pillBg)
                                    .clickable(
                                        interactionSource = interactionSource,
                                        indication = null
                                    ) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectTab(tab)
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            } else {
                                Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(pillBg)
                                    .clickable(
                                        interactionSource = interactionSource,
                                        indication = null
                                    ) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectTab(tab)
                                    }
                            }
                        )
                        .testTag("nav_tab_${tab.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = stringResource(tab.labelRes),
                            tint = fgTint,
                            modifier = Modifier.size(21.dp)
                        )
                        if (isSelected) {
                            Text(
                                text = stringResource(tab.labelRes),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = fgTint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
