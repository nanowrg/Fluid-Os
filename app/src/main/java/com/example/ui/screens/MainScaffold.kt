package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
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
import androidx.compose.ui.graphics.Brush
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
import com.example.ai.GeminiIdeaClassifier
import com.example.auth.signOut
import com.example.data.model.UiState
import com.example.data.preferences.ThemePreferencesRepository
import com.example.data.preferences.UserVisualPreferences
import com.example.data.repository.FluidRepository
import com.example.data.repository.LocalGuestRepository
import com.example.data.repository.NetworkConnectivityObserver
import com.example.notifications.ReminderScheduler
import com.example.ui.components.FluidBackdrop
import com.example.ui.components.FluidSectionDivider
import com.example.ui.theme.FluidThemeStyle
import com.example.ui.theme.LocalFluidTokens
import com.example.ui.theme.ThemeAppearanceMode
import com.example.viewmodel.ActiveFocusSession
import com.example.viewmodel.FluidViewModel
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

enum class FluidTab(
    val labelRes: Int,
    val brutalCode: String,
    val cyberCode: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    IDEAS(R.string.nav_ideas, "IDEAS", "01_IDEAS", Icons.Filled.Lightbulb, Icons.Outlined.Lightbulb),
    PROJECTS(R.string.nav_projects, "PROY", "02_MODS", Icons.Filled.Folder, Icons.Outlined.Folder),
    STATS(R.string.nav_stats, "STATS", "03_DATA", Icons.Filled.BarChart, Icons.Outlined.BarChart),
    SETTINGS(R.string.nav_settings, "AJUST", "04_SYS", Icons.Filled.Settings, Icons.Outlined.Settings)
}

@Composable
fun MainScaffold(
    currentUserId: String?,
    userEmail: String?,
    preferences: UserVisualPreferences,
    preferencesRepository: ThemePreferencesRepository,
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val reminderScheduler = remember(context) { ReminderScheduler(context) }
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
                FluidViewModel(
                    repository = dataSource,
                    classifier = GeminiIdeaClassifier(),
                    connectivityObserver = NetworkConnectivityObserver(app),
                    reminderScheduler = ReminderScheduler(app),
                    currentUserId = sessionKey
                )
            }
        }
    )

    val projectsState by viewModel.projectsState.collectAsStateWithLifecycle()
    val ideasState by viewModel.ideasState.collectAsStateWithLifecycle()
    val selectedProjectFilterId by viewModel.selectedProjectFilterId.collectAsStateWithLifecycle()
    val filterMode by viewModel.filterMode.collectAsStateWithLifecycle()
    val isCapturing by viewModel.isCapturing.collectAsStateWithLifecycle()
    val reclassifyingId by viewModel.reclassifyingIdeaId.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBannerMessage.collectAsStateWithLifecycle()
    val activeFocus by viewModel.activeFocus.collectAsStateWithLifecycle()
    val dashboardStats by viewModel.dashboardStats.collectAsStateWithLifecycle()
    val aiDigestState by viewModel.aiDigestState.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableStateOf(FluidTab.IDEAS) }

    BackHandler(enabled = selectedTab != FluidTab.IDEAS) {
        selectedTab = FluidTab.IDEAS
    }

    val allIdeas = (ideasState as? UiState.Success)?.data ?: emptyList()
    val pendingOfflineCount = remember(allIdeas) {
        allIdeas.count { it.aiPending && !it.completed }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        FluidBackdrop()

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                    ) {
                        Spacer(Modifier.size(12.dp))
                        FluidTab.entries.forEach { tab ->
                            val isSelected = selectedTab == tab
                            NavigationRailItem(
                                selected = isSelected,
                                onClick = { selectedTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = when (tokens.style) {
                                            FluidThemeStyle.BRUTALIST -> tab.brutalCode
                                            FluidThemeStyle.MINIMALIST -> stringResource(tab.labelRes)
                                            FluidThemeStyle.CYBERPUNK -> tab.cyberCode
                                        }
                                    )
                                }
                            )
                        }
                    }
                }

                Scaffold(
                    modifier = Modifier.weight(1f),
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    topBar = {
                        ThemedTopBar(
                            style = tokens.style,
                            themeTitle = preferences.themeStyle.title,
                            isAuthenticated = isAuthenticated,
                            isOnline = isOnline,
                            activeFocus = activeFocus,
                            statusBanner = statusBanner,
                            onStopFocus = viewModel::stopAndSaveFocusSession,
                            onOpenSettings = { selectedTab = FluidTab.SETTINGS },
                            onDismissBanner = viewModel::dismissBanner
                        )
                    },
                    bottomBar = {
                        if (!useRail) {
                            ThemedBottomBar(
                                style = tokens.style,
                                selectedTab = selectedTab,
                                onSelectTab = { selectedTab = it }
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
                                        selectedProjectFilterId = selectedProjectFilterId,
                                        filterMode = filterMode,
                                        isCapturing = isCapturing,
                                        reclassifyingIdeaId = reclassifyingId,
                                        isOnline = isOnline,
                                        autoScheduleReminders = preferences.smartRemindersAutoSchedule,
                                        activeFocus = activeFocus,
                                        onSelectProjectFilter = viewModel::setProjectFilter,
                                        onSelectFilterMode = viewModel::setFilterMode,
                                        onCaptureIdea = { text, projId ->
                                            viewModel.captureIdea(
                                                rawText = text,
                                                manualProjectId = projId,
                                                autoScheduleReminder = preferences.smartRemindersAutoSchedule
                                            )
                                        },
                                        onToggleComplete = viewModel::toggleIdeaCompletion,
                                        onToggleFocusTimer = viewModel::toggleFocusTimer,
                                        onReclassifyIdea = viewModel::reclassifyIdeaWithGemini,
                                        onSyncPendingOffline = viewModel::syncPendingOfflineIdeas,
                                        onUpdateIdeaManual = viewModel::updateIdeaManual,
                                        onScheduleReminder = viewModel::scheduleCustomReminder,
                                        onCancelReminder = viewModel::cancelIdeaReminder,
                                        onAddManualMinutes = viewModel::addManualFocusMinutes,
                                        onDeleteIdea = viewModel::deleteIdea,
                                        onNavigateToProjects = { selectedTab = FluidTab.PROJECTS }
                                    )

                                    FluidTab.PROJECTS -> ProjectsScreen(
                                        stats = dashboardStats,
                                        onCreateProject = viewModel::createProject,
                                        onUpdateProject = viewModel::updateProject,
                                        onDeleteProject = viewModel::deleteProject,
                                        onOpenProjectIdeas = { projectId ->
                                            viewModel.setProjectFilter(projectId)
                                            selectedTab = FluidTab.IDEAS
                                        }
                                    )

                                    FluidTab.STATS -> StatsScreen(
                                        stats = dashboardStats,
                                        aiDigestState = aiDigestState,
                                        onGenerateDigest = viewModel::generateExecutiveDigest,
                                        onOpenProject = { projectId ->
                                            viewModel.setProjectFilter(projectId)
                                            selectedTab = FluidTab.IDEAS
                                        }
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
private fun ThemedTopBar(
    style: FluidThemeStyle,
    themeTitle: String,
    isAuthenticated: Boolean,
    isOnline: Boolean,
    activeFocus: ActiveFocusSession?,
    statusBanner: String?,
    onStopFocus: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismissBanner: () -> Unit
) {
    val tokens = LocalFluidTokens.current
    val headerBg = when (style) {
        FluidThemeStyle.BRUTALIST -> MaterialTheme.colorScheme.surface
        FluidThemeStyle.MINIMALIST -> MaterialTheme.colorScheme.background.copy(alpha = 0.88f)
        FluidThemeStyle.CYBERPUNK -> MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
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
                .padding(
                    horizontal = if (style == FluidThemeStyle.MINIMALIST) 20.dp else 16.dp,
                    vertical = if (style == FluidThemeStyle.MINIMALIST) 12.dp else 10.dp
                ),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val logoShape = when (style) {
                    FluidThemeStyle.BRUTALIST -> RoundedCornerShape(0.dp)
                    FluidThemeStyle.MINIMALIST -> CircleShape
                    FluidThemeStyle.CYBERPUNK -> CutCornerShape(8.dp)
                }
                Image(
                    painter = painterResource(id = R.drawable.img_fluid_os_icon),
                    contentDescription = "Fluid OS",
                    modifier = Modifier
                        .size(36.dp)
                        .clip(logoShape)
                        .border(
                            width = if (style == FluidThemeStyle.BRUTALIST) 2.dp else 1.5.dp,
                            color = if (style == FluidThemeStyle.CYBERPUNK) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outline
                            },
                            shape = logoShape
                        ),
                    contentScale = ContentScale.Crop
                )
                Column {
                    Text(
                        text = when (style) {
                            FluidThemeStyle.BRUTALIST -> "FLUID // OS"
                            FluidThemeStyle.MINIMALIST -> "Fluid OS"
                            FluidThemeStyle.CYBERPUNK -> "[FLUID_OS :: V4]"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = when (style) {
                            FluidThemeStyle.BRUTALIST -> "SISTEMA_IDEA_INDEX // 001"
                            FluidThemeStyle.MINIMALIST -> themeTitle
                            FluidThemeStyle.CYBERPUNK -> "SYS://NEURAL_CORE_ONLINE"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (style == FluidThemeStyle.CYBERPUNK) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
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
                        border = if (style != FluidThemeStyle.MINIMALIST) {
                            BorderStroke(1.5.dp, MaterialTheme.colorScheme.error)
                        } else {
                            null
                        },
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
                    border = when (style) {
                        FluidThemeStyle.BRUTALIST -> BorderStroke(2.dp, tokens.borderColor)
                        FluidThemeStyle.MINIMALIST -> BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                        FluidThemeStyle.CYBERPUNK -> BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary)
                    },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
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
                                !isAuthenticated && style == FluidThemeStyle.BRUTALIST -> "LOCAL"
                                !isAuthenticated && style == FluidThemeStyle.CYBERPUNK -> "LCL_MEM"
                                !isAuthenticated -> "Local"
                                isOnline && style == FluidThemeStyle.CYBERPUNK -> "NET_OK"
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

        if (style != FluidThemeStyle.MINIMALIST) {
            FluidSectionDivider()
        }

        AnimatedVisibility(visible = !statusBanner.isNullOrBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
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
private fun ThemedBottomBar(
    style: FluidThemeStyle,
    selectedTab: FluidTab,
    onSelectTab: (FluidTab) -> Unit
) {
    val tokens = LocalFluidTokens.current
    when (style) {
        FluidThemeStyle.BRUTALIST -> {
            // Stark full-width grid dock with inverted solid active cell & 2dp structural dividers
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .background(tokens.borderColor)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(62.dp)
                ) {
                    FluidTab.entries.forEachIndexed { idx, tab ->
                        val isSelected = selectedTab == tab
                        val cellBg = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
                        val cellFg = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(cellBg)
                                .clickable { onSelectTab(tab) }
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
                                    tint = cellFg,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = if (isSelected) "[${tab.brutalCode}]" else tab.brutalCode,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cellFg
                                )
                            }
                        }
                        if (idx < FluidTab.entries.lastIndex) {
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .fillMaxHeight()
                                    .background(tokens.borderColor)
                            )
                        }
                    }
                }
            }
        }

        FluidThemeStyle.MINIMALIST -> {
            // Detached floating capsule pill dock
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(32.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    tonalElevation = 6.dp,
                    shadowElevation = 10.dp,
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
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

        FluidThemeStyle.CYBERPUNK -> {
            // Angled chamfered HUD command deck with glowing neon underline
            val primary = MaterialTheme.colorScheme.primary
            val secondary = MaterialTheme.colorScheme.secondary
            val deckShape = CutCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 4.dp, bottomEnd = 4.dp)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Surface(
                    shape = deckShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    border = BorderStroke(1.5.dp, Brush.horizontalGradient(listOf(primary, secondary))),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FluidTab.entries.forEach { tab ->
                            val isSelected = selectedTab == tab
                            val fg = if (isSelected) primary else MaterialTheme.colorScheme.onSurfaceVariant
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 56.dp)
                                    .clip(CutCornerShape(topStart = 8.dp, bottomEnd = 8.dp))
                                    .background(if (isSelected) primary.copy(alpha = 0.14f) else Color.Transparent)
                                    .clickable { onSelectTab(tab) }
                                    .padding(vertical = 6.dp)
                                    .testTag("nav_tab_${tab.name.lowercase()}"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Icon(
                                    imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = stringResource(tab.labelRes),
                                    tint = fg,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = tab.cyberCode,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = fg,
                                    maxLines = 1
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.65f)
                                        .height(2.dp)
                                        .background(
                                            if (isSelected) Brush.horizontalGradient(listOf(primary, secondary))
                                            else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
