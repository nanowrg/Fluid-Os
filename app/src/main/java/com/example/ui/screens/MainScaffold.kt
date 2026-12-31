package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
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
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.rounded.KeyboardArrowDown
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
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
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
import com.example.data.model.ExecutiveGuidanceSignal
import com.example.data.model.GuidanceActionType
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
import com.example.ui.components.DailyCrossMetricDay
import com.example.ui.components.EcosystemDashboardData
import com.example.ui.components.EcosystemOverviewOverlay
import com.example.ui.components.FluidBackdrop
import com.example.ui.components.FocusModePickerSheet
import com.example.ui.components.FocusTarget
import com.example.ui.components.IdeaDetailBottomSheet
import com.example.ui.components.LocalFluidContentPadding
import com.example.ui.components.SageGlassCircleButton
import com.example.ui.components.PulsingHaloDot
import com.example.ui.components.formatTimer
import com.example.ui.theme.LocalFluidTokens
import com.example.ui.theme.ThemeAppearanceMode
import com.example.viewmodel.ActiveFocusSession
import com.example.viewmodel.AttachmentAnalysisUiState
import com.example.viewmodel.FluidViewModel
import com.example.viewmodel.FocusMode
import com.example.widget.EcosystemWidgetCache
import com.example.widget.EcosystemWidgetSnapshot
import com.example.widget.FluidEcosystemWidgetProvider
import com.example.widget.FluidIdeasWidgetProvider
import com.example.widget.WidgetSnapshotCache
import com.example.data.crypto.BitgetApiKeyStore
import com.example.data.crypto.BitgetSpotClient
import com.example.data.crypto.CryptoMarketService
import com.example.data.crypto.DcaEquityHistoryStore
import com.example.data.crypto.SimpleFxApiKeyStore
import com.example.data.crypto.SimpleFxClient
import com.example.data.ecosystem.EcosystemPrefsStore
import com.example.data.fit.FitPrefsStore
import com.example.data.model.EcosystemCloudSettings
import com.example.data.model.EcosystemSummary
import com.example.data.model.PriorityLevel
import com.example.data.model.todayDateKey
import com.example.data.repository.EcosystemGuestStore
import com.example.data.repository.EcosystemRepository
import com.example.notifications.EcosystemReminderScheduler
import com.example.notifications.FastingNotificationHelper
import com.example.notifications.NotificationPermissionHelper
import com.example.ui.components.FluidAppSwitcherOverlay
import com.example.ui.screens.dca.DcaScreen
import com.example.ui.screens.fit.FitScreen
import com.example.ui.screens.habits.HabitsScreen
import com.example.ui.theme.FitTab
import com.example.ui.theme.FluidMiniApp
import com.example.ui.theme.HabitsTab
import com.example.ui.theme.LocalActiveMiniApp
import com.example.viewmodel.EcosystemViewModel
import com.example.ui.components.AppUpdateDialog
import com.example.ui.components.UpdateAvailableBanner
import com.example.update.AppUpdateCheckResult
import com.example.update.AppUpdateManager
import com.example.update.AppUpdateRelease
import com.example.update.AppUpdateState
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

enum class FluidTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    IDEAS(R.string.nav_ideas, Icons.Filled.Lightbulb, Icons.Outlined.Lightbulb),
    PROJECTS(R.string.nav_projects, Icons.Filled.Folder, Icons.Outlined.Folder),
    CALENDAR(R.string.nav_calendar, Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
    STATS(R.string.nav_stats, Icons.Filled.BarChart, Icons.Outlined.BarChart)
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
    val fastingNotifier = remember(appContext) { FastingNotificationHelper(appContext) }
    val ecosystemPrefsStore = remember(appContext) { EcosystemPrefsStore(appContext) }
    val fitPrefsStore = remember(appContext) { FitPrefsStore(appContext) }
    val bitgetKeyStore = remember(appContext) { BitgetApiKeyStore(appContext) }
    val simpleFxKeyStore = remember(appContext) { SimpleFxApiKeyStore(appContext) }
    val ecosystemReminders = remember(appContext) { EcosystemReminderScheduler(appContext) }
    val ecoPrefs by ecosystemPrefsStore.state.collectAsStateWithLifecycle()
    val tokens = LocalFluidTokens.current
    val isAuthenticated = !currentUserId.isNullOrBlank()
    val sessionKey = currentUserId ?: "local_guest"
    val ecoCloudRepo = remember(currentUserId) {
        if (!currentUserId.isNullOrBlank()) {
            val databaseId = appContext.getString(R.string.firestore_database_id)
            EcosystemRepository(FirebaseFirestore.getInstance(databaseId))
        } else null
    }
    var cloudDemoDataDismissed by remember(currentUserId) {
        mutableStateOf(bitgetKeyStore.isDemoDataDismissed())
    }
    var lastSyncedSettingsFingerprint by remember(currentUserId) {
        mutableStateOf<String?>(null)
    }

    fun settingsFingerprint(s: EcosystemCloudSettings): String = listOf(
        s.defaultWaterGoalMl,
        s.waterQuickPresetsMl.joinToString(","),
        s.waterReminderEnabled,
        s.waterReminderIntervalHours,
        s.waterReminderStartHour,
        s.waterReminderEndHour,
        s.routineReminderEnabled,
        s.routineMorningHour,
        s.routineMorningMinute,
        s.routineAfternoonHour,
        s.routineAfternoonMinute,
        s.habitSchedulesJson,
        s.habitNotesJson,
        s.dcaCurrency,
        s.dcaPriceAlertsJson,
        s.dcaDemoDataDismissed,
        s.appearanceMode,
        s.smartRemindersAutoSchedule
    ).joinToString("|")

    fun buildCurrentCloudSettings(
        uid: String,
        demoDismissedOverride: Boolean? = null,
        appearanceOverride: String? = null,
        smartRemOverride: Boolean? = null
    ): EcosystemCloudSettings {
        val water = fitPrefsStore.waterPrefs.value
        val ep = ecosystemPrefsStore.state.value
        return EcosystemCloudSettings(
            userId = uid,
            defaultWaterGoalMl = water.defaultGoalMl,
            waterQuickPresetsMl = water.quickPresetMl,
            waterReminderEnabled = ep.waterReminder.enabled,
            waterReminderIntervalHours = ep.waterReminder.intervalHours.toLong(),
            waterReminderStartHour = ep.waterReminder.startHour.toLong(),
            waterReminderEndHour = ep.waterReminder.endHour.toLong(),
            routineReminderEnabled = ep.routineReminder.enabled,
            routineMorningHour = ep.routineReminder.morningHour.toLong(),
            routineMorningMinute = ep.routineReminder.morningMinute.toLong(),
            routineAfternoonHour = ep.routineReminder.afternoonHour.toLong(),
            routineAfternoonMinute = ep.routineReminder.afternoonMinute.toLong(),
            habitSchedulesJson = ecosystemPrefsStore.exportHabitSchedulesJson(),
            habitNotesJson = ecosystemPrefsStore.exportHabitNotesJson(),
            dcaCurrency = ep.dcaCurrency.code,
            dcaPriceAlertsJson = ecosystemPrefsStore.exportPriceAlertsJson(),
            dcaDemoDataDismissed = demoDismissedOverride ?: cloudDemoDataDismissed,
            appearanceMode = appearanceOverride ?: preferences.appearanceMode.id,
            smartRemindersAutoSchedule = smartRemOverride ?: preferences.smartRemindersAutoSchedule
        )
    }

    fun pushEcosystemSettingsToCloud(
        demoDismissedOverride: Boolean? = null,
        appearanceOverride: String? = null,
        smartRemOverride: Boolean? = null
    ) {
        val uid = currentUserId ?: return
        val repo = ecoCloudRepo ?: return
        val payload = buildCurrentCloudSettings(
            uid = uid,
            demoDismissedOverride = demoDismissedOverride,
            appearanceOverride = appearanceOverride,
            smartRemOverride = smartRemOverride
        )
        val fp = settingsFingerprint(payload)
        if (fp == lastSyncedSettingsFingerprint) return
        lastSyncedSettingsFingerprint = fp
        scope.launch {
            repo.saveEcosystemSettings(uid, payload)
        }
    }

    val appUpdateManager = remember(appContext) { AppUpdateManager(appContext) }
    var appUpdateState by remember { mutableStateOf<AppUpdateState>(AppUpdateState.Idle) }
    var currentUpdateRelease by remember { mutableStateOf<AppUpdateRelease?>(null) }
    var dismissedUpdateTag by remember { mutableStateOf<String?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var pendingInstallAfterPermission by remember { mutableStateOf(false) }
    var updateDownloadJob by remember { mutableStateOf<Job?>(null) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, appUpdateState, pendingInstallAfterPermission) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && pendingInstallAfterPermission) {
                val waiting = appUpdateState as? AppUpdateState.NeedsPermission
                if (waiting != null && appUpdateManager.canInstallPackages()) {
                    pendingInstallAfterPermission = false
                    appUpdateState = AppUpdateState.ReadyToInstall(waiting.release, waiting.apkFile)
                    if (!appUpdateManager.launchApkInstaller(waiting.apkFile)) {
                        appUpdateState = AppUpdateState.Error(
                            message = "No se pudo abrir el instalador de Android.",
                            release = waiting.release
                        )
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val runUpdateCheck: (Boolean) -> Unit = { force ->
        if (appUpdateState !is AppUpdateState.Checking && appUpdateState !is AppUpdateState.Downloading) {
            scope.launch {
                if (force) {
                    appUpdateState = AppUpdateState.Checking
                }
                when (val result = appUpdateManager.checkForUpdate(force = force)) {
                    is AppUpdateCheckResult.UpdateAvailable -> {
                        currentUpdateRelease = result.release
                        appUpdateState = AppUpdateState.Available(result.release)
                        if (force) {
                            dismissedUpdateTag = null
                            showUpdateDialog = true
                        }
                    }
                    AppUpdateCheckResult.UpToDate -> {
                        if (force) {
                            appUpdateState = AppUpdateState.UpToDate(System.currentTimeMillis())
                        }
                    }
                    is AppUpdateCheckResult.Failure -> {
                        if (force) {
                            appUpdateState = AppUpdateState.Error(result.message, currentUpdateRelease)
                        }
                    }
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        if (appUpdateManager.shouldAutoCheck()) {
            runUpdateCheck(false)
        }
    }

    // Migration + real-time settings sync are executed in the LaunchedEffect after ecoHabits is bound.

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

    val ecosystemViewModel: EcosystemViewModel = viewModel(
        key = "eco_$sessionKey",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val ecoSource = if (!currentUserId.isNullOrBlank()) {
                    ecoCloudRepo ?: EcosystemRepository(
                        FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                    )
                } else {
                    EcosystemGuestStore(app)
                }
                EcosystemViewModel(
                    dataSource = ecoSource,
                    marketService = CryptoMarketService(),
                    bitgetKeyStore = bitgetKeyStore,
                    currentUserId = sessionKey,
                    fitPrefsStore = fitPrefsStore,
                    equityHistoryStore = DcaEquityHistoryStore(app),
                    bitgetSpotClient = BitgetSpotClient(),
                    simpleFxKeyStore = simpleFxKeyStore,
                    simpleFxClient = SimpleFxClient(),
                    isCloudDemoDataDismissed = { cloudDemoDataDismissed },
                    onDemoDataDismissedChanged = { dismissed ->
                        cloudDemoDataDismissed = dismissed
                        pushEcosystemSettingsToCloud(demoDismissedOverride = dismissed)
                    },
                    onWaterPrefsChanged = {
                        pushEcosystemSettingsToCloud()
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
    val googleCalendarState by viewModel.googleCalendarState.collectAsStateWithLifecycle()
    val geminiConfigState by viewModel.geminiConfigState.collectAsStateWithLifecycle()
    val geminiTestState by viewModel.geminiTestState.collectAsStateWithLifecycle()
    val openSettingsPrompt by viewModel.openSettingsPrompt.collectAsStateWithLifecycle()
    val bioEnergyLevel by viewModel.bioEnergyLevel.collectAsStateWithLifecycle()
    val hasShownEnergyCheckIn by viewModel.hasShownEnergyCheckIn.collectAsStateWithLifecycle()
    val neuralUiState by viewModel.neuralUiState.collectAsStateWithLifecycle()
    val currentNeuralPulse by viewModel.currentNeuralPulse.collectAsStateWithLifecycle()
    val executiveBrief by viewModel.executiveBrief.collectAsStateWithLifecycle()
    val isCleaningDraft by viewModel.isCleaningDraft.collectAsStateWithLifecycle()
    val attachmentAnalysisState by viewModel.attachmentAnalysisState.collectAsStateWithLifecycle()
    val attachmentsByIdea by viewModel.attachmentsByIdea.collectAsStateWithLifecycle()

    val ecoRoutineLogs by ecosystemViewModel.routineLogs.collectAsStateWithLifecycle()
    val ecoFasts by ecosystemViewModel.fasts.collectAsStateWithLifecycle()
    val ecoFastsLoaded by ecosystemViewModel.fastsLoaded.collectAsStateWithLifecycle()
    val ecoWaterLogs by ecosystemViewModel.waterLogs.collectAsStateWithLifecycle()
    val ecoWaterEntries by ecosystemViewModel.waterEntries.collectAsStateWithLifecycle()
    val ecoWaterPrefs by ecosystemViewModel.waterPrefs.collectAsStateWithLifecycle()
    val ecoSmokeConfig by ecosystemViewModel.smokeConfig.collectAsStateWithLifecycle()
    val ecoSmokeDays by ecosystemViewModel.smokeDays.collectAsStateWithLifecycle()
    val ecoHabits by ecosystemViewModel.habits.collectAsStateWithLifecycle()
    val ecoHabitLogs by ecosystemViewModel.habitLogs.collectAsStateWithLifecycle()
    val ecoDcaHoldings by ecosystemViewModel.dcaHoldings.collectAsStateWithLifecycle()
    val ecoDcaTransactions by ecosystemViewModel.dcaTransactions.collectAsStateWithLifecycle()
    val ecoBitgetConfig by ecosystemViewModel.bitgetConfig.collectAsStateWithLifecycle()
    val ecoSimpleFxConfig by ecosystemViewModel.simpleFxConfig.collectAsStateWithLifecycle()
    val ecoLiveQuotes by ecosystemViewModel.liveQuotes.collectAsStateWithLifecycle()
    val ecoPriceTickDir by ecosystemViewModel.priceTickDirection.collectAsStateWithLifecycle()
    val ecoLastPriceUpdate by ecosystemViewModel.lastPriceUpdateMillis.collectAsStateWithLifecycle()
    val ecoRefreshingPrices by ecosystemViewModel.isRefreshingPrices.collectAsStateWithLifecycle()
    val ecoAssetChart by ecosystemViewModel.selectedAssetChart.collectAsStateWithLifecycle()
    val ecoLoadingChart by ecosystemViewModel.isLoadingChart.collectAsStateWithLifecycle()
    val ecoEquityCurve by ecosystemViewModel.equityCurve.collectAsStateWithLifecycle()
    val ecoEquityTimeframe by ecosystemViewModel.selectedEquityTimeframe.collectAsStateWithLifecycle()
    val ecoLoadingEquity by ecosystemViewModel.isLoadingEquityCurve.collectAsStateWithLifecycle()
    val ecoEquityApprox by ecosystemViewModel.isEquityApproximate.collectAsStateWithLifecycle()
    val ecoSyncingBitget by ecosystemViewModel.isSyncingBitget.collectAsStateWithLifecycle()
    val ecoSyncingSimpleFx by ecosystemViewModel.isSyncingSimpleFx.collectAsStateWithLifecycle()
    val ecoMessage by ecosystemViewModel.message.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showHomeHub by rememberSaveable { mutableStateOf(true) }
    var activeMiniApp by rememberSaveable { mutableStateOf(FluidMiniApp.IDEAS) }
    var selectedTab by rememberSaveable { mutableStateOf(FluidTab.IDEAS) }
    var selectedFitTab by rememberSaveable { mutableStateOf(FitTab.WORKOUT) }
    var selectedHabitsTab by rememberSaveable { mutableStateOf(HabitsTab.TODAY) }
    var showAppSwitcher by remember { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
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
    var showEcosystemOverview by remember { mutableStateOf(false) }
    var confirmEndFastTrigger by remember { mutableStateOf(0L) }

    LaunchedEffect(ecoMessage) {
        val msg = ecoMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
        ecosystemViewModel.clearMessage()
    }

    // Keep persistent status-bar notification synced with active fast.
    // Wait until initial repository emission completes so cold start never cancels an active fast.
    LaunchedEffect(ecoFasts, ecoFastsLoaded) {
        if (!ecoFastsLoaded) return@LaunchedEffect
        val activeFast = ecoFasts.firstOrNull { it.active }
        if (activeFast != null) {
            fastingNotifier.syncOngoingFastNotification(
                fastId = activeFast.id,
                startMillis = activeFast.startMillis,
                targetHours = activeFast.targetHours
            )
        } else {
            fastingNotifier.cancelFastingNotifications()
        }
    }

    LaunchedEffect(currentUserId, ecoCloudRepo) {
        val uid = currentUserId ?: return@LaunchedEffect
        val repo = ecoCloudRepo ?: return@LaunchedEffect
        val app = appContext
        val databaseId = app.getString(R.string.firestore_database_id)
        val cloudRepo = FluidRepository(FirebaseFirestore.getInstance(databaseId))
        LocalGuestRepository(app).migrateToCloudAndClear(cloudRepo, uid)
        val habitIdMap = EcosystemGuestStore(app).migrateToCloudAndClear(repo, uid)
        if (habitIdMap.isNotEmpty()) {
            ecosystemPrefsStore.remapHabitIds(habitIdMap)
            pushEcosystemSettingsToCloud()
        }
        repo.observeEcosystemSettings(uid).collect { remote ->
            if (remote == null) {
                pushEcosystemSettingsToCloud()
                return@collect
            }
            val fp = settingsFingerprint(remote)
            if (fp == lastSyncedSettingsFingerprint) return@collect
            lastSyncedSettingsFingerprint = fp
            fitPrefsStore.applyFromCloud(
                defaultGoalMl = remote.defaultWaterGoalMl,
                quickPresetsMl = remote.waterQuickPresetsMl
            )
            ecosystemPrefsStore.applyFromCloud(
                waterReminder = com.example.data.ecosystem.WaterReminderConfig(
                    enabled = remote.waterReminderEnabled,
                    intervalHours = remote.waterReminderIntervalHours.toInt(),
                    startHour = remote.waterReminderStartHour.toInt(),
                    endHour = remote.waterReminderEndHour.toInt()
                ),
                routineReminder = com.example.data.ecosystem.RoutineReminderConfig(
                    enabled = remote.routineReminderEnabled,
                    morningHour = remote.routineMorningHour.toInt(),
                    morningMinute = remote.routineMorningMinute.toInt(),
                    afternoonHour = remote.routineAfternoonHour.toInt(),
                    afternoonMinute = remote.routineAfternoonMinute.toInt()
                ),
                habitSchedulesJson = remote.habitSchedulesJson,
                habitNotesJson = remote.habitNotesJson,
                dcaCurrency = com.example.data.ecosystem.DcaDisplayCurrency.fromCode(remote.dcaCurrency),
                dcaPriceAlertsJson = remote.dcaPriceAlertsJson
            )
            cloudDemoDataDismissed = remote.dcaDemoDataDismissed
            bitgetKeyStore.setDemoDataDismissed(remote.dcaDemoDataDismissed)
            val remoteMode = ThemeAppearanceMode.fromId(remote.appearanceMode)
            if (remoteMode != preferences.appearanceMode) {
                preferencesRepository.setAppearanceMode(remoteMode)
            }
            if (remote.smartRemindersAutoSchedule != preferences.smartRemindersAutoSchedule) {
                preferencesRepository.setSmartRemindersAutoSchedule(remote.smartRemindersAutoSchedule)
            }
            ecosystemReminders.syncAllFromPrefs(
                ecosystemViewModel.habits.value.associate { it.id to it.name }
            )
        }
    }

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
            viewModel.markEnergyCheckInShown()
        }
    }

    // Fetch live FX rates (USD -> EUR/MXN) if cache is stale
    LaunchedEffect(Unit) {
        ecosystemPrefsStore.refreshFxRatesIfStale()
    }

    // DCA price alerts UI intentionally disabled per user preference.

    // Sync native reminders for Fit (water + routine) and Habits whenever prefs or habit list change
    LaunchedEffect(ecoPrefs.waterReminder, ecoPrefs.routineReminder, ecoPrefs.habitSchedules, ecoHabits) {
        val names = ecoHabits.associate { it.id to it.name }
        ecosystemReminders.syncAllFromPrefs(names)
    }

    // Optional Bitget auto-sync while app is visible in foreground
    val isAppResumed by com.example.ui.components.rememberIsAppResumed()
    LaunchedEffect(ecoPrefs.bitgetAutoSyncMinutes, ecoBitgetConfig.isConfigured, isAppResumed) {
        val mins = ecoPrefs.bitgetAutoSyncMinutes
        if (mins <= 0 || !ecoBitgetConfig.isConfigured || !isAppResumed) return@LaunchedEffect
        while (true) {
            delay(mins * 60_000L)
            ecosystemViewModel.syncBitgetSpotBalances()
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && NotificationPermissionHelper.canPostNotifications(appContext)) {
            ecoFasts.firstOrNull { it.active }?.let { active ->
                fastingNotifier.syncOngoingFastNotification(
                    fastId = active.id,
                    startMillis = active.startMillis,
                    targetHours = active.targetHours
                )
            }
            ecosystemReminders.syncAllFromPrefs(ecoHabits.associate { it.id to it.name })
        } else {
            scope.launch {
                val res = snackbarHostState.showSnackbar(
                    message = "Activa las notificaciones para recibir alertas y el ayuno persistente.",
                    actionLabel = "Ajustes",
                    duration = SnackbarDuration.Long
                )
                if (res == androidx.compose.material3.SnackbarResult.ActionPerformed) {
                    NotificationPermissionHelper.openNotificationSettings(appContext)
                }
            }
        }
    }

    val requestNotificationPermIfNeeded: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !NotificationPermissionHelper.canPostNotifications(appContext)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(launchRequest?.id) {
        val req = launchRequest ?: return@LaunchedEffect
        when {
            req.openFasting -> {
                showHomeHub = false
                showSettings = false
                showEcosystemOverview = false
                activeMiniApp = FluidMiniApp.FIT
                selectedFitTab = FitTab.FASTING
                if (req.confirmEndFast) {
                    confirmEndFastTrigger = req.id
                }
            }
            !req.openMiniApp.isNullOrBlank() -> {
                showHomeHub = false
                showSettings = false
                showEcosystemOverview = false
                when (req.openMiniApp.lowercase()) {
                    "fit" -> {
                        activeMiniApp = FluidMiniApp.FIT
                        req.openMiniTab?.let { t ->
                            FitTab.entries.firstOrNull { it.name.equals(t, ignoreCase = true) }?.let {
                                selectedFitTab = it
                            }
                        }
                    }
                    "habits" -> {
                        activeMiniApp = FluidMiniApp.HABITS
                        req.openMiniTab?.let { t ->
                            HabitsTab.entries.firstOrNull { it.name.equals(t, ignoreCase = true) }?.let {
                                selectedHabitsTab = it
                            }
                        }
                    }
                    "dca" -> activeMiniApp = FluidMiniApp.DCA
                    else -> {
                        activeMiniApp = FluidMiniApp.IDEAS
                        if (req.openCaptureFocus) {
                            selectedTab = FluidTab.IDEAS
                            captureFocusTrigger = req.id
                        }
                    }
                }
            }
            !req.openIdeaId.isNullOrBlank() -> {
                showHomeHub = false
                activeMiniApp = FluidMiniApp.IDEAS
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
            showSettings = true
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

    BackHandler(enabled = showAppSwitcher) {
        showAppSwitcher = false
    }

    BackHandler(enabled = !showAppSwitcher && showSettings) {
        showSettings = false
    }

    BackHandler(enabled = !showAppSwitcher && !showSettings && !showHomeHub && !(activeMiniApp == FluidMiniApp.IDEAS && selectedTab != FluidTab.IDEAS) && !(activeMiniApp == FluidMiniApp.IDEAS && selectedTab == FluidTab.PROJECTS && selectedProjectFilterId != null)) {
        showHomeHub = true
    }

    BackHandler(enabled = !showAppSwitcher && !showSettings && !showHomeHub && activeMiniApp == FluidMiniApp.IDEAS && selectedTab != FluidTab.IDEAS && !(selectedTab == FluidTab.PROJECTS && selectedProjectFilterId != null)) {
        selectedTab = FluidTab.IDEAS
    }

    val allProjects = (projectsState as? UiState.Success)?.data ?: emptyList()
    val allIdeas = (ideasState as? UiState.Success)?.data ?: emptyList()

    LaunchedEffect(reminderScheduler) {
        reminderScheduler.rescheduleAllFromStore()
    }

    LaunchedEffect(ideasState, preferences.smartRemindersAutoSchedule, sessionKey) {
        val loadedIdeas = (ideasState as? UiState.Success)?.data ?: return@LaunchedEffect
        reminderScheduler.syncDailyAutoDigest(
            ideas = loadedIdeas,
            enabled = preferences.smartRemindersAutoSchedule,
            userId = sessionKey
        )
    }

    LaunchedEffect(ideasState, isOnline, geminiConfigState.isConfigured) {
        if (ideasState is UiState.Success && isOnline && geminiConfigState.isConfigured) {
            viewModel.maybeAutoRefreshIntelligence()
        }
    }

    val handleGuidanceAction: (ExecutiveGuidanceSignal) -> Unit = { signal ->
        when (signal.actionType) {
            GuidanceActionType.START_FOCUS -> {
                val target = allIdeas.firstOrNull { it.id == signal.targetIdeaId }
                if (target != null) {
                    viewModel.startFocusSession(
                        idea = target,
                        durationMinutes = signal.suggestedMinutes.coerceIn(5, 90)
                    )
                }
            }
            GuidanceActionType.OPEN_IDEA -> {
                allIdeas.firstOrNull { it.id == signal.targetIdeaId }?.let { idea ->
                    deepLinkedIdea = idea
                }
            }
            GuidanceActionType.OPEN_PROJECT -> {
                if (signal.targetProjectId.isNotBlank()) {
                    viewModel.setProjectFilter(signal.targetProjectId)
                    selectedTab = FluidTab.PROJECTS
                }
            }
            GuidanceActionType.BREAKDOWN_IDEA -> {
                allIdeas.firstOrNull { it.id == signal.targetIdeaId }?.let { idea ->
                    viewModel.generateSubtasksForIdea(idea)
                    deepLinkedIdea = idea
                }
            }
            GuidanceActionType.SYNC_OFFLINE_AI -> {
                viewModel.syncPendingOfflineIdeas()
            }
            GuidanceActionType.OPEN_CALENDAR -> {
                selectedTab = FluidTab.CALENDAR
            }
        }
    }

    val pendingOfflineCount = remember(allIdeas) {
        allIdeas.count { it.aiPending && !it.completed }
    }
    val unassignedGeneralCount = remember(allIdeas) {
        allIdeas.count { it.projectId.isBlank() && !it.completed }
    }

    val todayKey = com.example.ui.components.rememberTodayDateKey()
    val todayDow = remember(todayKey) {
        val cal = Calendar.getInstance()
        com.example.util.DateFormats.parseIsoDate(todayKey)?.let { cal.time = it }
        cal.get(Calendar.DAY_OF_WEEK)
    }
    val routineByDate = remember(ecoRoutineLogs) { ecoRoutineLogs.associateBy { it.dateKey } }
    val waterLogByDate = remember(ecoWaterLogs) { ecoWaterLogs.associateBy { it.dateKey } }
    val waterSumByDate = remember(ecoWaterEntries) {
        ecoWaterEntries.groupBy { it.dateKey }.mapValues { (_, list) -> list.sumOf { it.ml } }
    }
    val doneHabitIdsByDate = remember(ecoHabitLogs) {
        ecoHabitLogs.asSequence()
            .filter { it.completed }
            .groupBy({ it.dateKey }, { it.habitId })
            .mapValues { it.value.toSet() }
    }
    val doneDatesByHabitId = remember(ecoHabitLogs) {
        ecoHabitLogs.asSequence()
            .filter { it.completed }
            .groupBy({ it.habitId }, { it.dateKey })
            .mapValues { it.value.toSet() }
    }
    val activeHabits = remember(ecoHabits) { ecoHabits.filter { !it.archived } }
    val scheduledHabitsToday = remember(activeHabits, ecoPrefs.habitSchedules, todayDow) {
        activeHabits.filter { ecoPrefs.habitSchedule(it.id).isScheduledOn(todayDow) }
    }
    val pendingIdeas = remember(allIdeas) { allIdeas.filter { !it.completed } }
    val completedIdeasByDate = remember(allIdeas) {
        allIdeas.asSequence()
            .filter { it.completed }
            .mapNotNull { it.updatedAt?.toDate()?.time?.let(::todayDateKey) }
            .groupingBy { it }
            .eachCount()
    }
    val activeFast = remember(ecoFasts) { ecoFasts.firstOrNull { it.active } }
    val dcaMetrics = remember(ecoDcaHoldings, ecoLiveQuotes) {
        var valUsd = 0.0
        var costUsd = 0.0
        var hasSample = false
        ecoDcaHoldings.forEach { h ->
            valUsd += h.quantity * (ecoLiveQuotes[h.symbol.uppercase()]?.priceUsd ?: h.avgBuyPriceUsd)
            costUsd += h.quantity * h.avgBuyPriceUsd
            if (h.isSampleData) hasSample = true
        }
        Triple(valUsd, valUsd - costUsd, hasSample)
    }

    val ecoSummary = remember(
        pendingIdeas,
        activeFast,
        waterSumByDate,
        waterLogByDate,
        routineByDate,
        activeHabits,
        doneHabitIdsByDate,
        dcaMetrics,
        todayKey
    ) {
        val entriesSum = waterSumByDate[todayKey] ?: 0L
        val waterToday = if (entriesSum > 0L) entriesSum else (waterLogByDate[todayKey]?.mlConsumed ?: 0L)
        val routineToday = routineByDate[todayKey]
        val doneTodaySet = doneHabitIdsByDate[todayKey].orEmpty()
        EcosystemSummary(
            ideasPending = pendingIdeas.size,
            fitFastingActive = activeFast != null,
            fitWaterMl = waterToday,
            fitRoutineMorningDone = routineToday?.morningDone == true,
            fitRoutineAfternoonDone = routineToday?.afternoonDone == true,
            fitWorkoutsTodayDone = (if (routineToday?.morningDone == true) 1 else 0) + (if (routineToday?.afternoonDone == true) 1 else 0),
            dcaTotalUsd = dcaMetrics.first,
            dcaHasSampleData = dcaMetrics.third,
            habitsDoneToday = activeHabits.count { it.id in doneTodaySet },
            habitsTotal = activeHabits.size
        )
    }

    // Keep home-screen ecosystem widget in sync with latest counts
    LaunchedEffect(ecoSummary, activeFast, waterLogByDate, ecoWaterPrefs, todayKey) {
        val fastLabel = if (activeFast != null) {
            val hrs = ((System.currentTimeMillis() - activeFast.startMillis).coerceAtLeast(0L)) / 3_600_000L
            "${hrs}h/${activeFast.targetHours}h"
        } else {
            "Sin ayuno"
        }
        val goalMl = waterLogByDate[todayKey]?.goalMl ?: ecoWaterPrefs.defaultGoalMl
        EcosystemWidgetCache.save(
            appContext,
            EcosystemWidgetSnapshot(
                fastingActive = activeFast != null,
                fastingLabel = fastLabel,
                waterMl = ecoSummary.fitWaterMl,
                waterGoalMl = goalMl,
                habitsDone = ecoSummary.habitsDoneToday,
                habitsTotal = ecoSummary.habitsTotal,
                routineDone = ecoSummary.fitWorkoutsTodayDone,
                ideasPending = ecoSummary.ideasPending
            )
        )
        FluidEcosystemWidgetProvider.refreshAll(appContext)
    }

    val ecosystemDashboardData = remember(
        showEcosystemOverview,
        pendingIdeas,
        allIdeas.size,
        completedIdeasByDate,
        routineByDate,
        activeFast,
        waterLogByDate,
        waterSumByDate,
        ecoWaterPrefs,
        ecoSmokeConfig,
        ecoSmokeDays,
        activeHabits,
        scheduledHabitsToday,
        doneHabitIdsByDate,
        doneDatesByHabitId,
        dcaMetrics,
        ecoPrefs,
        todayKey
    ) {
        if (!showEcosystemOverview) {
            EcosystemDashboardData()
        } else {
            val urgentCount = pendingIdeas.count { it.priority == PriorityLevel.URGENT || it.priority == PriorityLevel.HIGH }
            val topIdeaTitle = pendingIdeas.maxByOrNull { it.priorityScore }?.title
            val waterGoal = (waterLogByDate[todayKey]?.goalMl ?: ecoWaterPrefs.defaultGoalMl).coerceAtLeast(500L)
            val waterToday = (waterSumByDate[todayKey] ?: 0L).takeIf { it > 0L } ?: (waterLogByDate[todayKey]?.mlConsumed ?: 0L)
            val routineToday = routineByDate[todayKey]
            val smokeFreeDays = ecoSmokeConfig?.let {
                ((System.currentTimeMillis() - it.quitMillis).coerceAtLeast(0L) / 86_400_000L).toInt()
            } ?: ecoSmokeDays.count { it.status == "CLEAN" }

            val doneTodayIds = doneHabitIdsByDate[todayKey].orEmpty()
            val habitsDoneToday = scheduledHabitsToday.count { it.id in doneTodayIds }
            val habitsBestStreak = activeHabits.maxOfOrNull { h ->
                val doneSet = doneDatesByHabitId[h.id].orEmpty()
                if (doneSet.isEmpty()) return@maxOfOrNull 0
                val sched = ecoPrefs.habitSchedule(h.id)
                val c = Calendar.getInstance()
                var s = 0
                for (i in 0 until 365) {
                    val dk = todayDateKey(c.timeInMillis)
                    if (dk in doneSet) s++ else if (i > 0 && sched.isScheduledOn(c.get(Calendar.DAY_OF_WEEK))) break
                    c.add(Calendar.DAY_OF_YEAR, -1)
                }
                s
            } ?: 0

            val dcaValUsd = dcaMetrics.first
            val dcaPnlUsd = dcaMetrics.second
            val dcaIsProfit = dcaPnlUsd >= 0.0

            val fitRatioToday = (
                (if (routineToday?.morningDone == true) 0.25f else 0f) +
                    (if (routineToday?.afternoonDone == true) 0.25f else 0f) +
                    (waterToday.toFloat() / waterGoal.toFloat()).coerceIn(0f, 1f) * 0.35f +
                    (if (activeFast != null) 0.15f else 0f)
                ).coerceIn(0f, 1f)
            val habitsRatioToday = if (scheduledHabitsToday.isEmpty()) 0f else (habitsDoneToday.toFloat() / scheduledHabitsToday.size.toFloat()).coerceIn(0f, 1f)
            val ideasDoneToday = completedIdeasByDate[todayKey] ?: 0
            val ideasRatioToday = if (allIdeas.isEmpty()) 0f else (ideasDoneToday.toFloat() / (ideasDoneToday + pendingIdeas.size).coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
            val scorePct = ((fitRatioToday * 0.4f + habitsRatioToday * 0.35f + ideasRatioToday * 0.25f) * 100f).toInt().coerceIn(0, 100)

            val weekSeries = (6 downTo 0).map { ago ->
                val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -ago) }
                val dk = todayDateKey(cal.timeInMillis)
                val dow = cal.get(Calendar.DAY_OF_WEEK)
                val rLog = routineByDate[dk]
                val wSum = (waterSumByDate[dk] ?: 0L).takeIf { it > 0L } ?: (waterLogByDate[dk]?.mlConsumed ?: 0L)
                val wGoalDay = (waterLogByDate[dk]?.goalMl ?: waterGoal).coerceAtLeast(500L)
                val fitR = ((if (rLog?.morningDone == true) 0.3f else 0f) + (if (rLog?.afternoonDone == true) 0.3f else 0f) + (wSum.toFloat() / wGoalDay.toFloat()).coerceIn(0f, 1f) * 0.4f).coerceIn(0f, 1f)
                val schedDay = activeHabits.filter { ecoPrefs.habitSchedule(it.id).isScheduledOn(dow) }
                val doneDayIds = doneHabitIdsByDate[dk].orEmpty()
                val habDone = schedDay.count { it.id in doneDayIds }
                val habR = if (schedDay.isEmpty()) 0f else (habDone.toFloat() / schedDay.size.toFloat()).coerceIn(0f, 1f)
                val idDone = completedIdeasByDate[dk] ?: 0
                val idR = (idDone / 3f).coerceIn(0f, 1f)
                DailyCrossMetricDay(
                    label = com.example.util.DateFormats.formatShortWeekdayEs(cal.time).take(1).uppercase(),
                    ideasRatio = idR,
                    fitRatio = fitR,
                    habitsRatio = habR
                )
            }

            EcosystemDashboardData(
                ideasPending = pendingIdeas.size,
                ideasUrgent = urgentCount,
                topIdeaTitle = topIdeaTitle,
                fastingActive = activeFast != null,
                fastingStartMillis = activeFast?.startMillis ?: 0L,
                fastingTargetHours = activeFast?.targetHours ?: 16L,
                waterMl = waterToday,
                waterGoalMl = waterGoal,
                routineMorningDone = routineToday?.morningDone == true,
                routineAfternoonDone = routineToday?.afternoonDone == true,
                smokeFreeDays = smokeFreeDays,
                habitsDoneToday = habitsDoneToday,
                habitsScheduledToday = scheduledHabitsToday.size,
                habitsBestStreak = habitsBestStreak,
                dcaTotalFormatted = ecoPrefs.formatMoney(dcaValUsd),
                dcaPnlFormatted = "${if (dcaIsProfit) "+" else ""}${ecoPrefs.formatMoney(dcaPnlUsd)}",
                dcaIsProfit = dcaIsProfit,
                dcaActiveAlertsCount = ecoPrefs.dcaPriceAlerts.count { it.enabled },
                dcaHasSampleData = dcaMetrics.third,
                overallScorePercent = scorePct,
                weekSeries = weekSeries
            )
        }
    }

    val homeHubData = remember(
        pendingIdeas,
        routineByDate,
        activeFast,
        waterLogByDate,
        waterSumByDate,
        ecoWaterPrefs,
        scheduledHabitsToday,
        doneHabitIdsByDate,
        dcaMetrics,
        ecoPrefs,
        todayKey
    ) {
        val priorityIdeas = pendingIdeas
            .filter { it.priority == PriorityLevel.URGENT || it.priority == PriorityLevel.HIGH }
            .sortedByDescending { it.priorityScore }
        val routineToday = routineByDate[todayKey]
        val waterGoal = (waterLogByDate[todayKey]?.goalMl ?: ecoWaterPrefs.defaultGoalMl).coerceAtLeast(500L)
        val waterToday = (waterSumByDate[todayKey] ?: 0L).takeIf { it > 0L } ?: (waterLogByDate[todayKey]?.mlConsumed ?: 0L)
        val doneTodayIds = doneHabitIdsByDate[todayKey].orEmpty()
        val pendingHabitsToday = scheduledHabitsToday.filter { it.id !in doneTodayIds }
        val habitsDoneToday = scheduledHabitsToday.size - pendingHabitsToday.size

        val dcaValUsd = dcaMetrics.first
        val dcaPnlUsd = dcaMetrics.second
        val dcaIsProfit = dcaPnlUsd >= 0.0

        FluidHomeHubData(
            ideasPendingCount = pendingIdeas.size,
            ideasUrgentCount = priorityIdeas.size,
            priorityIdeas = priorityIdeas,
            activeFast = activeFast,
            routineMorningDone = routineToday?.morningDone == true,
            routineAfternoonDone = routineToday?.afternoonDone == true,
            waterMl = waterToday,
            waterGoalMl = waterGoal,
            quickWaterPresetMl = ecoWaterPrefs.quickPresetMl.firstOrNull() ?: 250L,
            habitsDoneToday = habitsDoneToday,
            habitsScheduledToday = scheduledHabitsToday.size,
            pendingHabitsToday = pendingHabitsToday,
            dcaTotalFormatted = ecoPrefs.formatMoney(dcaValUsd),
            dcaPnlFormatted = "${if (dcaIsProfit) "+" else ""}${ecoPrefs.formatMoney(dcaPnlUsd)}",
            dcaIsProfit = dcaIsProfit,
            dcaHasSampleData = dcaMetrics.third,
            triggeredAlerts = emptyList(),
            todayDateKey = todayKey
        )
    }

    val activeAppAccent = if (showHomeHub) {
        tokens.accentSolid
    } else {
        activeMiniApp.accentForTheme(tokens.isDark, tokens.accentSolid)
    }

    CompositionLocalProvider(LocalActiveMiniApp provides activeMiniApp) {
    Box(modifier = Modifier.fillMaxSize()) {
        FluidBackdrop(
            bioEnergyLevel = bioEnergyLevel,
            isFocusActive = activeFocus != null,
            activeAccentOverride = if (showHomeHub) null else activeAppAccent
        )

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail && !showHomeHub && activeMiniApp.hasMultiTabBar) {
                    NavigationRail(
                        containerColor = Color.Transparent,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Start + WindowInsetsSides.Vertical))
                    ) {
                        Spacer(Modifier.size(12.dp))
                        when (activeMiniApp) {
                            FluidMiniApp.IDEAS -> FluidTab.entries.forEach { tab ->
                                val isSelected = !showSettings && selectedTab == tab
                                NavigationRailItem(
                                    selected = isSelected,
                                    onClick = {
                                        showSettings = false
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
                            FluidMiniApp.FIT -> FitTab.entries.forEach { tab ->
                                val isSelected = !showSettings && selectedFitTab == tab
                                NavigationRailItem(
                                    selected = isSelected,
                                    onClick = {
                                        showSettings = false
                                        selectedFitTab = tab
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(text = tab.label) }
                                )
                            }
                            FluidMiniApp.HABITS -> HabitsTab.entries.forEach { tab ->
                                val isSelected = !showSettings && selectedHabitsTab == tab
                                NavigationRailItem(
                                    selected = isSelected,
                                    onClick = {
                                        showSettings = false
                                        selectedHabitsTab = tab
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(text = tab.label) }
                                )
                            }
                            FluidMiniApp.DCA -> Unit
                        }
                    }
                }

                Scaffold(
                    modifier = Modifier.weight(1f),
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    topBar = {
                        ExpressiveTopBar(
                            activeMiniApp = activeMiniApp,
                            activeAppAccent = activeAppAccent,
                            isSwitcherOpen = showAppSwitcher,
                            isInSettings = showSettings,
                            activeFocus = activeFocus,
                            isSymbiosisActive = currentNeuralPulse.isAiGenerated || activeFocus != null,
                            statusBanner = statusBanner,
                            onToggleSwitcher = { showAppSwitcher = !showAppSwitcher },
                            onStopFocus = viewModel::stopAndSaveFocusSession,
                            onOpenSettings = { showSettings = true },
                            onCloseSettings = { showSettings = false },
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
                        if (!useRail && !imeOpen && !showSettings && !showHomeHub && activeMiniApp.hasMultiTabBar) {
                            when (activeMiniApp) {
                                FluidMiniApp.IDEAS -> ExpressiveBottomBar(
                                    selectedTab = selectedTab,
                                    onSelectTab = { tab ->
                                        if (tab == FluidTab.PROJECTS && selectedTab == FluidTab.PROJECTS && selectedProjectFilterId != null) {
                                            viewModel.setProjectFilter(null)
                                        }
                                        selectedTab = tab
                                    }
                                )
                                FluidMiniApp.FIT -> DynamicAppBottomBar(
                                    items = FitTab.entries.map {
                                        DynamicBarItem(it.name.lowercase(), it.label, it.selectedIcon, it.unselectedIcon)
                                    },
                                    selectedIndex = selectedFitTab.ordinal,
                                    accentColor = activeAppAccent,
                                    onSelectIndex = { idx -> selectedFitTab = FitTab.entries[idx] }
                                )
                                FluidMiniApp.HABITS -> DynamicAppBottomBar(
                                    items = HabitsTab.entries.map {
                                        DynamicBarItem(it.name.lowercase(), it.label, it.selectedIcon, it.unselectedIcon)
                                    },
                                    selectedIndex = selectedHabitsTab.ordinal,
                                    accentColor = activeAppAccent,
                                    onSelectIndex = { idx -> selectedHabitsTab = HabitsTab.entries[idx] }
                                )
                                FluidMiniApp.DCA -> Unit
                            }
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
                            if (showHomeHub && !showSettings) {
                                FluidHomeHubScreen(
                                    data = homeHubData,
                                    onOpenMiniApp = { app, fitTab, habitsTab ->
                                        showHomeHub = false
                                        showSettings = false
                                        activeMiniApp = app
                                        if (fitTab != null) selectedFitTab = fitTab
                                        if (habitsTab != null) selectedHabitsTab = habitsTab
                                    },
                                    onOpenIdea = { idea -> deepLinkedIdea = idea },
                                    onToggleHabit = { habit ->
                                        ecosystemViewModel.toggleHabitForDate(habit.id, todayKey)
                                    },
                                    onQuickAddWater = { ml ->
                                        ecosystemViewModel.addWaterIntake(ml, todayKey)
                                    }
                                )
                            } else if (activeMiniApp == FluidMiniApp.IDEAS) {
                            HorizontalPager(
                                state = pagerState,
                                userScrollEnabled = !showSettings && !(selectedTab == FluidTab.PROJECTS && selectedProjectFilterId != null),
                                beyondViewportPageCount = 1,
                                flingBehavior = PagerDefaults.flingBehavior(
                                    state = pagerState,
                                    snapPositionalThreshold = 0.32f
                                ),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer { alpha = if (showSettings) 0f else 1f }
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
                                        onCaptureIdea = { text, projId, tags, uris, dueAt, reminderAt ->
                                            viewModel.captureIdea(
                                                rawText = text,
                                                manualProjectId = projId,
                                                autoScheduleReminder = false,
                                                manualTags = tags,
                                                pendingAttachmentUris = uris,
                                                explicitDueAtMillis = dueAt,
                                                explicitReminderAtMillis = reminderAt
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
                                        topGuidanceSignal = executiveBrief.signals.firstOrNull(),
                                        onGuidanceAction = handleGuidanceAction,
                                        onOpenSettings = { showSettings = true }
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
                                        onCaptureInProject = { text, projectId, uris, dueAt, reminderAt ->
                                            viewModel.captureIdea(
                                                rawText = text,
                                                manualProjectId = projectId,
                                                autoScheduleReminder = false,
                                                pendingAttachmentUris = uris,
                                                explicitDueAtMillis = dueAt,
                                                explicitReminderAtMillis = reminderAt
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
                                        onOpenSettings = { showSettings = true }
                                    )

                                    FluidTab.CALENDAR -> CalendarScreen(
                                        calendarState = googleCalendarState,
                                        allIdeas = allIdeas,
                                        onSyncWithToken = { token, minMillis, maxMillis ->
                                            viewModel.syncGoogleCalendar(token, minMillis, maxMillis)
                                        },
                                        onRefreshIfAuthorized = { minMillis, maxMillis ->
                                            viewModel.refreshGoogleCalendarIfAuthorized(minMillis, maxMillis)
                                        },
                                        onAuthError = viewModel::reportGoogleCalendarError,
                                        onOpenIdea = { idea ->
                                            deepLinkedIdea = idea
                                        }
                                    )

                                    FluidTab.STATS -> StatsScreen(
                                        stats = dashboardStats,
                                        aiDigestState = aiDigestState,
                                        bioEnergyLevel = bioEnergyLevel,
                                        neuralUiState = neuralUiState,
                                        neuralPulse = currentNeuralPulse,
                                        executiveBrief = executiveBrief,
                                        allIdeas = allIdeas,
                                        onSelectEnergy = viewModel::setBioEnergyLevel,
                                        onSyncNeuralPulse = viewModel::syncBioneuralPulse,
                                        onStartFocusIdea = requestFocusForIdea,
                                        onOpenIdea = { idea ->
                                            deepLinkedIdea = idea
                                        },
                                        onGuidanceAction = handleGuidanceAction,
                                        onGenerateDigest = viewModel::generateExecutiveDigest,
                                        onOpenProject = { projectId ->
                                            viewModel.setProjectFilter(projectId)
                                            selectedTab = FluidTab.PROJECTS
                                        },
                                        onOpenSettings = { showSettings = true },
                                        onAutoTagUntagged = viewModel::autoTagUntaggedIdeasWithGemini
                                    )
                                }
                            }
                            } else if (!showSettings) {
                                when (activeMiniApp) {
                                    FluidMiniApp.FIT -> FitScreen(
                                        selectedTab = selectedFitTab,
                                        routineLogs = ecoRoutineLogs,
                                        fasts = ecoFasts,
                                        waterLogs = ecoWaterLogs,
                                        waterEntries = ecoWaterEntries,
                                        waterPrefs = ecoWaterPrefs,
                                        smokeConfig = ecoSmokeConfig,
                                        smokeDays = ecoSmokeDays,
                                        confirmEndFastTrigger = confirmEndFastTrigger,
                                        onConfirmEndFastConsumed = { confirmEndFastTrigger = 0L },
                                        onToggleRoutineSession = ecosystemViewModel::toggleRoutineSession,
                                        onStartFast = ecosystemViewModel::startFast,
                                        onUpdateFast = ecosystemViewModel::updateFast,
                                        onFinishFast = { fast ->
                                            val now = System.currentTimeMillis()
                                            ecosystemViewModel.finishActiveFast(fast)
                                            fastingNotifier.notifyFastEndedSummary(
                                                startMillis = fast.startMillis,
                                                endMillis = now,
                                                targetHours = fast.targetHours
                                            )
                                        },
                                        onDeleteFast = ecosystemViewModel::deleteFast,
                                        onAddWaterIntake = ecosystemViewModel::addWaterIntake,
                                        onUpdateWaterEntry = ecosystemViewModel::updateWaterEntry,
                                        onDeleteWaterEntry = ecosystemViewModel::deleteWaterEntry,
                                        onSetSmokeDayStatus = ecosystemViewModel::setSmokeDayStatus,
                                        onRegisterSmokeRelapse = ecosystemViewModel::registerSmokeRelapse,
                                        onRequestNotificationPermission = requestNotificationPermIfNeeded
                                    )
                                    FluidMiniApp.DCA -> DcaScreen(
                                        holdings = ecoDcaHoldings,
                                        transactions = ecoDcaTransactions,
                                        liveQuotes = ecoLiveQuotes,
                                        priceTickDirection = ecoPriceTickDir,
                                        lastPriceUpdateMillis = ecoLastPriceUpdate,
                                        isRefreshingPrices = ecoRefreshingPrices,
                                        selectedAssetChart = ecoAssetChart,
                                        isLoadingChart = ecoLoadingChart,
                                        equityCurve = ecoEquityCurve,
                                        equityTimeframe = ecoEquityTimeframe,
                                        isLoadingEquityCurve = ecoLoadingEquity,
                                        isEquityApproximate = ecoEquityApprox,
                                        bitgetConfigured = ecoBitgetConfig.isConfigured,
                                        isSyncingBitget = ecoSyncingBitget,
                                        simpleFxConfigured = ecoSimpleFxConfig.isConfigured,
                                        isSyncingSimpleFx = ecoSyncingSimpleFx,
                                        displayCurrency = ecoPrefs.dcaCurrency,
                                        fxRate = ecoPrefs.rateFor(ecoPrefs.dcaCurrency),
                                        onSelectEquityTimeframe = ecosystemViewModel::selectEquityTimeframe,
                                        onEnsureSamples = ecosystemViewModel::ensureSampleDcaDataIfEmpty,
                                        onRefreshPrices = ecosystemViewModel::refreshCryptoPrices,
                                        onRefreshEquityCurveSilent = {
                                            ecosystemViewModel.loadEquityCurve(ecoEquityTimeframe, silent = true)
                                        },
                                        onSyncBitget = ecosystemViewModel::syncBitgetSpotBalances,
                                        onSyncSimpleFx = ecosystemViewModel::syncSimpleFxAccounts,
                                        onLoadAssetChart = ecosystemViewModel::loadAssetChart,
                                        onSaveTransaction = ecosystemViewModel::saveDcaTransaction,
                                        onDeleteTransaction = ecosystemViewModel::deleteDcaTransaction,
                                        onDeleteHolding = ecosystemViewModel::deleteDcaHolding
                                    )
                                    FluidMiniApp.HABITS -> HabitsScreen(
                                        selectedTab = selectedHabitsTab,
                                        habits = ecoHabits,
                                        logs = ecoHabitLogs,
                                        habitSchedules = ecoPrefs.habitSchedules,
                                        habitNotes = ecoPrefs.habitNotes,
                                        onSaveHabitNote = { habitId, dateKey, note ->
                                            ecosystemPrefsStore.saveHabitNote(habitId, dateKey, note)
                                            pushEcosystemSettingsToCloud()
                                        },
                                        onAddHabit = ecosystemViewModel::addHabit,
                                        onUpdateHabit = ecosystemViewModel::updateHabit,
                                        onDeleteHabit = { habit ->
                                            ecosystemPrefsStore.removeHabitData(habit.id)
                                            ecosystemReminders.cancelHabitReminder(habit.id)
                                            pushEcosystemSettingsToCloud()
                                            ecosystemViewModel.deleteHabit(habit)
                                        },
                                        onToggleHabitForDate = ecosystemViewModel::toggleHabitForDate
                                    )
                                    FluidMiniApp.IDEAS -> Unit
                                }
                            }

                            androidx.compose.animation.AnimatedVisibility(
                                visible = showSettings,
                                enter = fadeIn(tween(180)) + slideInHorizontally(tween(220)) { it / 5 },
                                exit = fadeOut(tween(150)) + slideOutHorizontally(tween(190)) { it / 5 },
                                modifier = Modifier.fillMaxSize()
                            ) {
                                SettingsScreen(
                                        preferences = preferences,
                                        isAuthenticated = isAuthenticated,
                                        userEmail = userEmail,
                                        isOnline = isOnline,
                                        pendingOfflineIdeasCount = pendingOfflineCount,
                                        totalIdeasCount = allIdeas.size,
                                        totalProjectsCount = allProjects.size,
                                        onSelectAppearanceMode = { mode: ThemeAppearanceMode ->
                                            scope.launch { preferencesRepository.setAppearanceMode(mode) }
                                            pushEcosystemSettingsToCloud(appearanceOverride = mode.id)
                                        },
                                        onToggleAutoReminders = { enabled ->
                                            scope.launch { preferencesRepository.setSmartRemindersAutoSchedule(enabled) }
                                            pushEcosystemSettingsToCloud(smartRemOverride = enabled)
                                        },
                                        onToggleBiometricLock = { enabled ->
                                            scope.launch { preferencesRepository.setBiometricLockEnabled(enabled) }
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
                                        bitgetConfig = ecoBitgetConfig,
                                        isSyncingBitget = ecoSyncingBitget,
                                        simpleFxConfig = ecoSimpleFxConfig,
                                        isSyncingSimpleFx = ecoSyncingSimpleFx,
                                        dcaHasSampleData = ecoDcaHoldings.any { it.isSampleData } || ecoDcaTransactions.any { it.isSampleData },
                                        dcaDisplayCurrency = ecoPrefs.dcaCurrency,
                                        onSelectDcaCurrency = { curr ->
                                            ecosystemPrefsStore.setDcaCurrency(curr)
                                            pushEcosystemSettingsToCloud()
                                            scope.launch { ecosystemPrefsStore.refreshFxRatesIfStale() }
                                        },
                                        bitgetAutoSyncMinutes = ecoPrefs.bitgetAutoSyncMinutes,
                                        onSetBitgetAutoSyncMinutes = ecosystemPrefsStore::setBitgetAutoSyncMinutes,
                                        onSaveBitgetCredentials = ecosystemViewModel::saveBitgetCredentials,
                                        onClearBitgetCredentials = ecosystemViewModel::clearBitgetCredentials,
                                        onSyncBitget = ecosystemViewModel::syncBitgetSpotBalances,
                                        onSaveSimpleFxCredentials = ecosystemViewModel::saveSimpleFxCredentials,
                                        onClearSimpleFxCredentials = ecosystemViewModel::clearSimpleFxCredentials,
                                        onSyncSimpleFx = ecosystemViewModel::syncSimpleFxAccounts,
                                        onClearSampleDcaData = ecosystemViewModel::clearSampleDcaData,
                                        onRestoreSampleDcaData = ecosystemViewModel::restoreSampleDcaData,
                                        routineReminder = ecoPrefs.routineReminder,
                                        waterPrefs = ecoWaterPrefs,
                                        waterReminder = ecoPrefs.waterReminder,
                                        smokeConfig = ecoSmokeConfig,
                                        onUpdateRoutineReminder = { cfg ->
                                            ecosystemPrefsStore.updateRoutineReminder(cfg)
                                            ecosystemReminders.syncAllFromPrefs(ecoHabits.associate { it.id to it.name })
                                            pushEcosystemSettingsToCloud()
                                        },
                                        onSetWaterGoal = { goalMl ->
                                            ecosystemViewModel.setTodayWaterGoal(goalMl, todayKey)
                                        },
                                        onUpdateWaterPresets = ecosystemViewModel::updateWaterQuickPresets,
                                        onUpdateWaterReminder = { cfg ->
                                            ecosystemPrefsStore.updateWaterReminder(cfg)
                                            ecosystemReminders.syncAllFromPrefs(ecoHabits.associate { it.id to it.name })
                                            pushEcosystemSettingsToCloud()
                                        },
                                        onSaveSmokeConfig = ecosystemViewModel::saveSmokeConfig,
                                        habits = ecoHabits,
                                        habitSchedules = ecoPrefs.habitSchedules,
                                        onSaveHabitSchedule = { habitId, pref ->
                                            ecosystemPrefsStore.saveHabitSchedule(habitId, pref)
                                            ecosystemReminders.syncAllFromPrefs(ecoHabits.associate { it.id to it.name })
                                            pushEcosystemSettingsToCloud()
                                        },
                                        onUpdateHabit = ecosystemViewModel::updateHabit,
                                        onDeleteHabit = { habit ->
                                            ecosystemPrefsStore.removeHabitData(habit.id)
                                            ecosystemReminders.cancelHabitReminder(habit.id)
                                            pushEcosystemSettingsToCloud()
                                            ecosystemViewModel.deleteHabit(habit)
                                        },
                                        onRequestNotificationPermission = requestNotificationPermIfNeeded,
                                        appUpdateState = appUpdateState,
                                        onCheckForUpdates = { runUpdateCheck(true) },
                                        onOpenUpdateDialog = {
                                            if (currentUpdateRelease != null) {
                                                showUpdateDialog = true
                                            }
                                        },
                                        onAuthSuccess = onAuthSuccess,
                                        onSignOut = {
                                            signOut(credentialManager, scope)
                                        }
                                    )
                            }
                            UpdateAvailableBanner(
                                visible = !showSettings &&
                                    !showUpdateDialog &&
                                    currentUpdateRelease != null &&
                                    dismissedUpdateTag != currentUpdateRelease?.tagName &&
                                    (appUpdateState is AppUpdateState.Available ||
                                        appUpdateState is AppUpdateState.ReadyToInstall ||
                                        appUpdateState is AppUpdateState.NeedsPermission),
                                release = currentUpdateRelease,
                                onOpenDialog = { showUpdateDialog = true },
                                onDismiss = { dismissedUpdateTag = currentUpdateRelease?.tagName },
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = innerPadding.calculateBottomPadding() + 10.dp)
                            )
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
                    showSettings = true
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

        if (showEcosystemOverview) {
            EcosystemOverviewOverlay(
                data = ecosystemDashboardData,
                onJumpToMiniApp = { app, fitTab ->
                    showEcosystemOverview = false
                    showHomeHub = false
                    viewModel.markEnergyCheckInShown()
                    showSettings = false
                    activeMiniApp = app
                    if (fitTab != null) {
                        selectedFitTab = fitTab
                    }
                },
                onDismiss = {
                    showEcosystemOverview = false
                    viewModel.markEnergyCheckInShown()
                }
            )
        }
        FluidAppSwitcherOverlay(
            visible = showAppSwitcher,
            activeApp = activeMiniApp,
            isHomeActive = showHomeHub,
            summary = ecoSummary,
            onSelectApp = { app ->
                showHomeHub = false
                activeMiniApp = app
                showSettings = false
                showAppSwitcher = false
            },
            onOpenHome = {
                showHomeHub = true
                showSettings = false
                showAppSwitcher = false
            },
            onOpenOverview = {
                showAppSwitcher = false
                showEcosystemOverview = true
            },
            onDismiss = { showAppSwitcher = false }
        )

        val dialogRelease = currentUpdateRelease
        if (showUpdateDialog && dialogRelease != null) {
            AppUpdateDialog(
                state = appUpdateState,
                release = dialogRelease,
                onStartDownload = {
                    if (updateDownloadJob?.isActive == true) return@AppUpdateDialog
                    appUpdateState = AppUpdateState.Downloading(
                        release = dialogRelease,
                        bytesRead = 0L,
                        totalBytes = dialogRelease.apkSizeBytes
                    )
                    updateDownloadJob = scope.launch {
                        try {
                            val file = appUpdateManager.downloadApk(
                                release = dialogRelease,
                                onProgress = { read, total ->
                                    appUpdateState = AppUpdateState.Downloading(
                                        release = dialogRelease,
                                        bytesRead = read,
                                        totalBytes = total
                                    )
                                },
                                isCancelled = { updateDownloadJob?.isActive == false }
                            )
                            if (appUpdateManager.canInstallPackages()) {
                                pendingInstallAfterPermission = false
                                appUpdateState = AppUpdateState.ReadyToInstall(dialogRelease, file)
                                if (!appUpdateManager.launchApkInstaller(file)) {
                                    appUpdateState = AppUpdateState.Error(
                                        message = "No se pudo abrir el instalador de Android.",
                                        release = dialogRelease
                                    )
                                }
                            } else {
                                pendingInstallAfterPermission = true
                                appUpdateState = AppUpdateState.NeedsPermission(dialogRelease, file)
                            }
                        } catch (_: CancellationException) {
                            appUpdateState = AppUpdateState.Available(dialogRelease)
                        } catch (e: Exception) {
                            appUpdateState = AppUpdateState.Error(
                                message = e.message ?: "Error al descargar la actualización.",
                                release = dialogRelease
                            )
                        } finally {
                            updateDownloadJob = null
                        }
                    }
                },
                onRequestInstallPermission = {
                    val waiting = appUpdateState as? AppUpdateState.NeedsPermission
                    if (waiting != null) {
                        pendingInstallAfterPermission = true
                        if (!appUpdateManager.openUnknownAppSourcesSettings()) {
                            pendingInstallAfterPermission = false
                            appUpdateState = AppUpdateState.Error(
                                message = "Abre Ajustes del sistema y permite instalar apps desconocidas para Fluid OS.",
                                release = waiting.release
                            )
                        }
                    }
                },
                onInstallApk = {
                    val ready = appUpdateState as? AppUpdateState.ReadyToInstall
                    if (ready != null) {
                        if (appUpdateManager.canInstallPackages()) {
                            if (!appUpdateManager.launchApkInstaller(ready.apkFile)) {
                                appUpdateState = AppUpdateState.Error(
                                    message = "No se pudo abrir el instalador de Android.",
                                    release = ready.release
                                )
                            }
                        } else {
                            pendingInstallAfterPermission = true
                            appUpdateState = AppUpdateState.NeedsPermission(ready.release, ready.apkFile)
                        }
                    }
                },
                onOpenGitHubRelease = {
                    appUpdateManager.openReleasePage(dialogRelease.htmlUrl)
                },
                onCancelAndDismiss = {
                    val activeJob = updateDownloadJob
                    if (activeJob?.isActive == true) {
                        activeJob.cancel()
                        updateDownloadJob = null
                        appUpdateState = AppUpdateState.Available(dialogRelease)
                    }
                    pendingInstallAfterPermission = false
                    showUpdateDialog = false
                }
            )
        }
    }
    }
}

@Composable
private fun ExpressiveTopBar(
    activeMiniApp: FluidMiniApp,
    activeAppAccent: Color,
    isSwitcherOpen: Boolean,
    isInSettings: Boolean,
    activeFocus: ActiveFocusSession?,
    isSymbiosisActive: Boolean = false,
    statusBanner: String?,
    onToggleSwitcher: () -> Unit,
    onStopFocus: () -> Unit,
    onOpenSettings: () -> Unit,
    onCloseSettings: () -> Unit,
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
            if (isInSettings) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SageGlassCircleButton(
                        icon = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Volver",
                        visualSize = 38.dp,
                        iconSize = 19.dp,
                        onClick = onCloseSettings,
                        testTag = "topbar_settings_back_button"
                    )
                    Text(
                        text = stringResource(R.string.nav_settings),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.heroTextColor
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.linearGradient(
                                colors = if (tokens.isDark) {
                                    listOf(
                                        Color.White.copy(alpha = 0.12f),
                                        activeAppAccent.copy(alpha = 0.14f)
                                    )
                                } else {
                                    listOf(
                                        Color.White.copy(alpha = 0.90f),
                                        activeAppAccent.copy(alpha = 0.10f)
                                    )
                                }
                            )
                        )
                        .border(
                            width = 0.9.dp,
                            brush = Brush.linearGradient(
                                colors = if (tokens.isDark) {
                                    listOf(
                                        Color.White.copy(alpha = 0.32f),
                                        activeAppAccent.copy(alpha = 0.34f),
                                        Color.White.copy(alpha = 0.08f)
                                    )
                                } else {
                                    listOf(Color.White, activeAppAccent.copy(alpha = 0.28f))
                                }
                            ),
                            shape = RoundedCornerShape(50)
                        )
                        .clickable(onClick = onToggleSwitcher)
                        .padding(start = 5.dp, end = 10.dp, top = 4.dp, bottom = 4.dp)
                        .testTag("topbar_app_switcher_pill"),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_fluid_os_icon),
                        contentDescription = "Fluid OS",
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .border(
                                width = 0.9.dp,
                                color = glassChipBorder,
                                shape = CircleShape
                            ),
                        contentScale = ContentScale.Crop
                    )
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.heroTextColor
                    )
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(activeAppAccent)
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Cambiar app",
                        tint = tokens.heroSubTextColor,
                        modifier = Modifier
                            .size(16.dp)
                            .graphicsLayer { rotationZ = if (isSwitcherOpen) 180f else 0f }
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
                        color = tokens.accentSolid,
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
                                tint = tokens.onAccentSolid,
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
                                color = tokens.onAccentSolid
                            )
                        }
                    }
                }

                if (!isInSettings) {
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
                    .background(tokens.accentSolid.copy(alpha = 0.94f))
                    .border(0.8.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(50))
                    .clickable(onClick = onDismissBanner)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = statusBanner.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    color = tokens.onAccentSolid,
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
    val outerShape = remember { RoundedCornerShape(50) }
    val activePillShape = remember { RoundedCornerShape(50) }

    val dockPulse = com.example.ui.components.rememberLifecycleGatedPulse(
        initialValue = 0f,
        targetValue = 1f,
        durationMillis = 3000,
        easing = FastOutSlowInEasing,
        repeatMode = RepeatMode.Reverse,
        staticValue = 0.5f,
        label = "iosDockPulse"
    )

    val surfaceHigh = MaterialTheme.colorScheme.surfaceContainerHigh
    val surfaceLow = MaterialTheme.colorScheme.surfaceContainerLow
    val tertiary = MaterialTheme.colorScheme.tertiary

    // Authentic iOS 26 Floating Liquid Glass Tab Bar (clean neutral frosted surface + specular rim)
    val dockBrush = remember(tokens.isDark, surfaceHigh, surfaceLow) {
        if (tokens.isDark) {
            Brush.linearGradient(
                colors = listOf(
                    Color(0xFF2C2C2E).copy(alpha = 0.80f),
                    Color(0xFF1C1C1E).copy(alpha = 0.84f),
                    Color(0xFF141416).copy(alpha = 0.80f)
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.90f),
                    Color(0xFFF6F6F9).copy(alpha = 0.78f)
                )
            )
        }
    }

    val activePillBrush = remember(tokens.accentSolid, tertiary) {
        Brush.linearGradient(
            colors = listOf(
                tokens.accentSolid,
                tokens.accentSolid.copy(alpha = 0.90f)
            )
        )
    }
    val inactivePillBg = remember(tokens.isDark) {
        if (tokens.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.045f)
    }

    val dockBorderBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = if (tokens.isDark) 0.24f + 0.14f * dockPulse else 0.80f + 0.14f * dockPulse),
            tokens.accentSolid.copy(alpha = if (tokens.isDark) 0.18f + 0.22f * dockPulse else 0.14f + 0.18f * dockPulse),
            tertiary.copy(alpha = if (tokens.isDark) 0.08f + 0.14f * dockPulse else 0.08f + 0.10f * dockPulse),
            tokens.accentSolid.copy(alpha = if (tokens.isDark) 0.12f + 0.16f * dockPulse else 0.10f + 0.14f * dockPulse)
        )
    )
    val dockBorderWidth = (0.85f + 0.20f * dockPulse).dp

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 22.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 392.dp)
                .shadow(
                    elevation = (if (tokens.isDark) 12f else 16f).dp,
                    shape = outerShape,
                    ambientColor = Color.Black.copy(alpha = if (tokens.isDark) 0.40f else 0.10f),
                    spotColor = tokens.accentSolid.copy(alpha = if (tokens.isDark) 0.16f + 0.10f * dockPulse else 0.14f + 0.06f * dockPulse)
                )
                .clip(outerShape)
                .background(dockBrush)
                .drawWithCache {
                    val dockGlow = Brush.radialGradient(
                        colors = listOf(tokens.accentSolid, tertiary.copy(alpha = 0.24f), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.10f),
                        radius = size.width * 0.68f
                    )
                    onDrawBehind {
                        drawRect(
                            brush = dockGlow,
                            alpha = (if (tokens.isDark) 0.08f else 0.05f) * dockPulse
                        )
                        drawLine(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = if (tokens.isDark) 0.26f + 0.12f * dockPulse else 0.90f),
                                    Color.Transparent
                                )
                            ),
                            start = Offset(size.width * 0.14f, 1.dp.toPx()),
                            end = Offset(size.width * 0.86f, 1.dp.toPx()),
                            strokeWidth = 1.dp.toPx()
                        )
                    }
                }
                .border(width = dockBorderWidth, brush = dockBorderBrush, shape = outerShape)
                .padding(horizontal = 6.dp, vertical = 5.dp)
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                ),
            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FluidTab.entries.forEach { tab ->
                val isSelected = selectedTab == tab
                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()
                val pressScale by animateFloatAsState(
                    targetValue = if (isPressed) 0.88f else 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "navTabScale_${tab.name}"
                )
                val fgTint by animateColorAsState(
                    targetValue = when {
                        isSelected -> tokens.onAccentSolid
                        tokens.isDark -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f)
                        else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.82f)
                    },
                    animationSpec = tween(durationMillis = 160),
                    label = "navTabFg_${tab.name}"
                )
                val activeBreathingScale = if (isSelected && !isPressed) 1f + 0.012f * dockPulse else 1f

                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .graphicsLayer {
                            scaleX = pressScale * activeBreathingScale
                            scaleY = pressScale * activeBreathingScale
                        }
                        .then(
                            if (isSelected) {
                                Modifier
                                    .height(40.dp)
                                    .clip(activePillShape)
                                    .background(activePillBrush)
                                    .drawWithCache {
                                        val pillSheen = Brush.verticalGradient(
                                            colors = listOf(
                                                Color.White.copy(alpha = if (tokens.isDark) 0.26f else 0.38f),
                                                Color.Transparent
                                            ),
                                            startY = 0f,
                                            endY = size.height * 0.65f
                                        )
                                        onDrawBehind {
                                            drawRect(
                                                brush = pillSheen,
                                                alpha = 0.45f + 0.35f * dockPulse
                                            )
                                        }
                                    }
                                    .border(
                                        width = (0.85f + 0.22f * dockPulse).dp,
                                        color = Color.White.copy(alpha = 0.28f + 0.26f * dockPulse),
                                        shape = activePillShape
                                    )
                                    .clickable(
                                        interactionSource = interactionSource,
                                        indication = null
                                    ) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectTab(tab)
                                    }
                                    .padding(horizontal = 14.dp)
                            } else {
                                Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(inactivePillBg)
                                    .border(
                                        width = 0.7.dp,
                                        color = if (tokens.isDark) Color.White.copy(alpha = 0.14f) else tokens.accentSolid.copy(alpha = 0.12f),
                                        shape = CircleShape
                                    )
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
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = stringResource(tab.labelRes),
                            tint = fgTint,
                            modifier = Modifier.size(19.dp)
                        )
                        if (isSelected) {
                            Text(
                                text = stringResource(tab.labelRes),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = fgTint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            PulsingHaloDot(
                                color = tokens.onAccentSolid.copy(alpha = 0.85f),
                                dotSize = 4.dp,
                                haloSize = 10.dp,
                                durationMillis = 2800
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class DynamicBarItem(
    val id: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
private fun DynamicAppBottomBar(
    items: List<DynamicBarItem>,
    selectedIndex: Int,
    accentColor: Color,
    onSelectIndex: (Int) -> Unit
) {
    val tokens = LocalFluidTokens.current
    val haptic = LocalHapticFeedback.current
    val outerShape = remember { RoundedCornerShape(50) }
    val activePillShape = remember { RoundedCornerShape(50) }

    val dockPulse = com.example.ui.components.rememberLifecycleGatedPulse(
        initialValue = 0f,
        targetValue = 1f,
        durationMillis = 3000,
        easing = FastOutSlowInEasing,
        repeatMode = RepeatMode.Reverse,
        staticValue = 0.5f,
        label = "dynamicDockPulse"
    )

    val dockBrush = remember(tokens.isDark) {
        if (tokens.isDark) {
            Brush.linearGradient(
                listOf(
                    Color(0xFF2C2C2E).copy(alpha = 0.82f),
                    Color(0xFF1C1C1E).copy(alpha = 0.86f)
                )
            )
        } else {
            Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.92f),
                    Color(0xFFF6F6F9).copy(alpha = 0.82f)
                )
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 22.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 392.dp)
                .shadow(
                    elevation = (if (tokens.isDark) 12f else 16f).dp,
                    shape = outerShape,
                    ambientColor = Color.Black.copy(alpha = if (tokens.isDark) 0.40f else 0.10f),
                    spotColor = accentColor.copy(alpha = 0.18f)
                )
                .clip(outerShape)
                .background(dockBrush)
                .border(
                    width = (0.85f + 0.18f * dockPulse).dp,
                    brush = Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = if (tokens.isDark) 0.24f else 0.85f),
                            accentColor.copy(alpha = 0.26f + 0.16f * dockPulse)
                        )
                    ),
                    shape = outerShape
                )
                .padding(horizontal = 6.dp, vertical = 5.dp)
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                ),
            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { idx, tab ->
                val isSelected = idx == selectedIndex
                val fgTint = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.84f)
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .then(
                            if (isSelected) {
                                Modifier
                                    .height(40.dp)
                                    .clip(activePillShape)
                                    .background(accentColor)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectIndex(idx)
                                    }
                                    .padding(horizontal = 14.dp)
                            } else {
                                Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (tokens.isDark) Color.White.copy(alpha = 0.08f)
                                        else Color.Black.copy(alpha = 0.045f)
                                    )
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectIndex(idx)
                                    }
                            }
                        )
                        .testTag("eco_nav_tab_${tab.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = tab.label,
                            tint = fgTint,
                            modifier = Modifier.size(19.dp)
                        )
                        if (isSelected) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = fgTint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            PulsingHaloDot(
                                color = Color.White.copy(alpha = 0.88f),
                                dotSize = 4.dp,
                                haloSize = 10.dp,
                                durationMillis = 2800
                            )
                        }
                    }
                }
            }
        }
    }
}

