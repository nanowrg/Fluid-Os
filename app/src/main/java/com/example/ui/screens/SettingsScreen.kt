package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.BuildConfig
import com.example.R
import com.example.ai.GeminiConfigState
import com.example.auth.onGoogleSignInClicked
import com.example.data.crypto.BitgetConfigState
import com.example.data.crypto.SimpleFxConfigState
import com.example.data.ecosystem.DcaDisplayCurrency
import com.example.data.ecosystem.HabitSchedulePref
import com.example.data.ecosystem.RoutineReminderConfig
import com.example.data.ecosystem.WaterReminderConfig
import com.example.data.fit.WaterQuickPrefs
import com.example.data.model.FitSmokeConfig
import com.example.data.model.HabitItem
import com.example.data.preferences.UserVisualPreferences
import com.example.notifications.FastingNotificationHelper
import com.example.notifications.NotificationPermissionHelper
import com.example.notifications.ReminderReceiver
import com.example.security.BiometricAuthHelper
import com.example.tasks.GoogleTasksAuth
import com.example.tasks.TasksAuthOutcome
import com.example.ui.components.FluidCard
import com.example.ui.components.LocalFluidContentPadding
import com.example.ui.components.SageMiniStatBox
import com.example.ui.components.SagePillRow
import com.example.ui.components.SagePillSegmentRow
import com.example.ui.theme.FluidMiniApp
import com.example.ui.theme.LocalFluidTokens
import com.example.ui.theme.ThemeAppearanceMode
import com.example.update.AppUpdateState
import com.example.viewmodel.GeminiTestState
import com.example.viewmodel.GoogleTasksUiState
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    preferences: UserVisualPreferences,
    isAuthenticated: Boolean,
    userEmail: String?,
    isOnline: Boolean,
    pendingOfflineIdeasCount: Int,
    totalIdeasCount: Int = 0,
    totalProjectsCount: Int = 0,
    onSelectAppearanceMode: (ThemeAppearanceMode) -> Unit,
    onToggleAutoReminders: (Boolean) -> Unit,
    onToggleBiometricLock: (Boolean) -> Unit = {},
    onTestNotification: () -> Unit,
    onSyncPendingOffline: () -> Unit,
    googleTasksState: GoogleTasksUiState,
    onGoogleTasksTokenAcquired: (String) -> Unit,
    onGoogleTasksAuthError: (String) -> Unit,
    onDisconnectGoogleTasks: () -> Unit,
    geminiConfigState: GeminiConfigState = GeminiConfigState(),
    geminiTestState: GeminiTestState = GeminiTestState.Idle,
    onSaveGeminiConfig: (String, String) -> Unit = { _, _ -> },
    onClearGeminiApiKey: () -> Unit = {},
    onTestGeminiConnection: (String, String) -> Unit = { _, _ -> },
    bitgetConfig: BitgetConfigState = BitgetConfigState(),
    isSyncingBitget: Boolean = false,
    simpleFxConfig: SimpleFxConfigState = SimpleFxConfigState(),
    isSyncingSimpleFx: Boolean = false,
    dcaHasSampleData: Boolean = false,
    dcaDisplayCurrency: DcaDisplayCurrency = DcaDisplayCurrency.USD,
    onSelectDcaCurrency: (DcaDisplayCurrency) -> Unit = {},
    bitgetAutoSyncMinutes: Int = 0,
    onSetBitgetAutoSyncMinutes: (Int) -> Unit = {},
    onSaveBitgetCredentials: (String, String, String) -> Boolean = { _, _, _ -> false },
    onClearBitgetCredentials: () -> Unit = {},
    onSyncBitget: () -> Unit = {},
    onSaveSimpleFxCredentials: (String, String) -> Boolean = { _, _ -> false },
    onClearSimpleFxCredentials: () -> Unit = {},
    onSyncSimpleFx: () -> Unit = {},
    onClearSampleDcaData: () -> Unit = {},
    onRestoreSampleDcaData: () -> Unit = {},
    routineReminder: RoutineReminderConfig = RoutineReminderConfig(),
    waterPrefs: WaterQuickPrefs = WaterQuickPrefs(),
    waterReminder: WaterReminderConfig = WaterReminderConfig(),
    smokeConfig: FitSmokeConfig? = null,
    onUpdateRoutineReminder: (RoutineReminderConfig) -> Unit = {},
    onSetWaterGoal: (Long) -> Unit = {},
    onUpdateWaterPresets: (List<Long>) -> Unit = {},
    onUpdateWaterReminder: (WaterReminderConfig) -> Unit = {},
    onSaveSmokeConfig: (quitMillis: Long, cigsPerDay: Long, packPrice: Double, cigsPerPack: Long) -> Unit = { _, _, _, _ -> },
    habits: List<HabitItem> = emptyList(),
    habitSchedules: Map<String, HabitSchedulePref> = emptyMap(),
    onSaveHabitSchedule: (habitId: String, HabitSchedulePref) -> Unit = { _, _ -> },
    onUpdateHabit: (HabitItem, name: String, colorIndex: Int, targetPerWeek: Int, timeOfDay: String, archived: Boolean) -> Unit = { _, _, _, _, _, _ -> },
    onDeleteHabit: (HabitItem) -> Unit = {},
    onRequestNotificationPermission: () -> Unit = {},
    appUpdateState: AppUpdateState = AppUpdateState.Idle,
    onCheckForUpdates: () -> Unit = {},
    onOpenUpdateDialog: () -> Unit = {},
    onAuthSuccess: () -> Unit,
    onSignOut: () -> Unit
) {
    val tokens = LocalFluidTokens.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var geminiExpanded by remember { mutableStateOf(!geminiConfigState.isConfigured) }
    var tasksExpanded by remember { mutableStateOf(false) }
    var apiKeyInput by remember { mutableStateOf("") }
    var apiKeyVisible by remember { mutableStateOf(false) }
    var modelNameInput by remember(geminiConfigState.modelName) { mutableStateOf(geminiConfigState.modelName) }
    var dcaSettingsExpanded by remember { mutableStateOf(false) }
    var bgKeyInput by remember { mutableStateOf("") }
    var bgSecretInput by remember { mutableStateOf("") }
    var bgPassInput by remember { mutableStateOf("") }
    var bgSecretVisible by remember { mutableStateOf(false) }
    var bgPassVisible by remember { mutableStateOf(false) }
    var simpleFxExpanded by remember { mutableStateOf(false) }
    var sfxClientIdInput by remember { mutableStateOf("") }
    var sfxSecretInput by remember { mutableStateOf("") }
    var sfxSecretVisible by remember { mutableStateOf(false) }
    var biometricError by remember { mutableStateOf<String?>(null) }
    var permissionSnapshot by remember(context) {
        mutableStateOf(NotificationPermissionHelper.readSnapshot(context))
    }
    var pendingTestNotification by remember { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissionSnapshot = NotificationPermissionHelper.readSnapshot(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionSnapshot = NotificationPermissionHelper.readSnapshot(context)
        if (granted) {
            if (pendingTestNotification) {
                pendingTestNotification = false
                onTestNotification()
            } else {
                onToggleAutoReminders(true)
            }
        } else {
            pendingTestNotification = false
            NotificationPermissionHelper.openNotificationSettings(context)
        }
    }

    val tasksConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { activityResult ->
        GoogleTasksAuth.extractTokenFromConsentResult(context, activityResult.data)
            .onSuccess { token -> onGoogleTasksTokenAcquired(token) }
            .onFailure { err ->
                onGoogleTasksAuthError(err.localizedMessage ?: "No se completó el permiso de Google Tasks.")
            }
    }

    val launchGoogleTasksSync = {
        scope.launch {
            when (val outcome = GoogleTasksAuth.requestAccessToken(context)) {
                is TasksAuthOutcome.Authorized -> onGoogleTasksTokenAcquired(outcome.accessToken)
                is TasksAuthOutcome.NeedsConsent -> tasksConsentLauncher.launch(outcome.intentSenderRequest)
                is TasksAuthOutcome.Failed -> onGoogleTasksAuthError(outcome.message)
            }
        }
    }

    val appearanceModes = remember {
        listOf(
            ThemeAppearanceMode.LIGHT to Icons.Outlined.LightMode,
            ThemeAppearanceMode.DARK to Icons.Outlined.DarkMode,
            ThemeAppearanceMode.AUTO to Icons.Outlined.BrightnessAuto
        )
    }
    val selectedAppearanceIdx = remember(preferences.appearanceMode) {
        appearanceModes.indexOfFirst { it.first == preferences.appearanceMode }.coerceAtLeast(0)
    }

    val shellPadding = LocalFluidContentPadding.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = shellPadding.calculateTopPadding() + 4.dp,
            bottom = shellPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "settings_title") {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = tokens.heroTextColor,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
        }

        // Frosted Profile Header Card with 3 Mini Stat Boxes (mirrors reference Phone #3)
        item(key = "profile_header_card") {
            FluidCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(tokens.accentSolid)
                                .border(
                                    1.2.dp,
                                    if (tokens.isDark) Color.White.copy(alpha = 0.28f) else tokens.accentSolid.copy(alpha = 0.14f),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            val initial = userEmail?.trim()?.firstOrNull()?.uppercaseChar()?.toString()
                            if (initial != null && isAuthenticated) {
                                Text(
                                    text = initial,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.onAccentSolid
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Person,
                                    contentDescription = "Perfil local",
                                    tint = tokens.onAccentSolid,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = if (isAuthenticated) {
                                    userEmail?.substringBefore("@")?.replaceFirstChar { it.uppercase() } ?: "Cuenta Google"
                                } else {
                                    "Fluid OS Local"
                                },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isAuthenticated) {
                                    userEmail ?: "Sincronización cloud activa"
                                } else {
                                    "Datos privados en este dispositivo"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SageMiniStatBox(
                            label = "Ideas",
                            value = "$totalIdeasCount",
                            modifier = Modifier.weight(1f)
                        )
                        SageMiniStatBox(
                            label = "Proyectos",
                            value = "$totalProjectsCount",
                            modifier = Modifier.weight(1f)
                        )
                        SageMiniStatBox(
                            label = "Estado",
                            value = when {
                                !isAuthenticated -> "Local"
                                isOnline -> "Cloud"
                                else -> "Offline"
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Appearance: Claro, Oscuro, Dinámico (native Material You on Android 12+)
        item(key = "section_appearance") {
            Text(
                text = "Apariencia",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = tokens.heroTextColor,
                modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp)
            )
        }

        item(key = "appearance_mode") {
            SagePillSegmentRow(
                items = appearanceModes.map { (mode, icon) -> mode.label to icon },
                selectedIndex = selectedAppearanceIdx,
                onSelect = { idx ->
                    appearanceModes.getOrNull(idx)?.let { (mode, _) ->
                        onSelectAppearanceMode(mode)
                    }
                },
                testTagPrefix = "appearance_mode"
            )
        }

        // Material You automatic wallpaper palette card (all 3 modes adapt natively)
        item(key = "material_you_info") {
            val isDynamic = tokens.isDynamicColorActive
            FluidCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("material_you_status_card"),
                accentTintColor = tokens.accentSolid.copy(alpha = if (tokens.isDark) 0.14f else 0.08f),
                pulseAccent = true,
                pulseColor = tokens.accentSolid
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(tokens.accentSolid.copy(alpha = if (tokens.isDark) 0.18f else 0.10f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(tokens.accentSolid)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = if (isDynamic) "Material You activo" else "Paleta neutra del sistema",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isDynamic) {
                                "Los colores se adaptan automáticamente a tu fondo de pantalla en Claro, Oscuro y Dinámico."
                            } else {
                                "En Android 12+ los colores se adaptan automáticamente a tu fondo de pantalla."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Preferences section: Gemini & Reminders
        item(key = "section_preferences") {
            Text(
                text = "Inteligencia y recordatorios",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = tokens.heroTextColor,
                modifier = Modifier.padding(start = 2.dp, top = 4.dp)
            )
        }

        // Expandable Gemini API Key Pill Row
        item(key = "gemini_api_config") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SagePillRow(
                    icon = Icons.Outlined.Key,
                    title = "API de Gemini",
                    subtitle = if (geminiConfigState.isConfigured) {
                        "Modelo: ${geminiConfigState.modelName}"
                    } else {
                        "Conecta tu clave de Google AI Studio"
                    },
                    badgeText = if (geminiConfigState.isConfigured) "Activa" else "Pendiente",
                    badgeColor = if (geminiConfigState.isConfigured) tokens.successColor else tokens.warningColor,
                    onClick = { geminiExpanded = !geminiExpanded },
                    testTag = "gemini_api_row_toggle"
                )

                AnimatedVisibility(visible = geminiExpanded) {
                    FluidCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Usa tu propia API Key de Google AI Studio. Se guarda cifrada en este dispositivo (Android Keystore AES/GCM).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            OutlinedTextField(
                                value = apiKeyInput,
                                onValueChange = { apiKeyInput = it },
                                label = {
                                    Text(
                                        if (geminiConfigState.isConfigured) "Nueva Gemini API Key (opcional)"
                                        else "Gemini API Key"
                                    )
                                },
                                placeholder = { Text("Pega tu clave de AI Studio") },
                                singleLine = true,
                                visualTransformation = if (apiKeyVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    autoCorrectEnabled = false
                                ),
                                trailingIcon = {
                                    IconButton(
                                        onClick = { apiKeyVisible = !apiKeyVisible },
                                        modifier = Modifier.testTag("toggle_api_key_visibility")
                                    ) {
                                        Icon(
                                            imageVector = if (apiKeyVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                            contentDescription = if (apiKeyVisible) "Ocultar clave" else "Mostrar clave"
                                        )
                                    }
                                },
                                shape = tokens.buttonShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("gemini_api_key_input")
                            )

                            OutlinedTextField(
                                value = modelNameInput,
                                onValueChange = { modelNameInput = it },
                                label = { Text("Modelo de Gemini") },
                                singleLine = true,
                                shape = tokens.buttonShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("gemini_model_input")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        onSaveGeminiConfig(apiKeyInput, modelNameInput)
                                        if (apiKeyInput.isNotBlank()) apiKeyInput = ""
                                    },
                                    shape = tokens.buttonShape,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("save_gemini_key_button")
                                ) {
                                    Text("Guardar")
                                }
                                OutlinedButton(
                                    onClick = {
                                        apiKeyInput = ""
                                        onClearGeminiApiKey()
                                    },
                                    enabled = geminiConfigState.isConfigured,
                                    shape = tokens.buttonShape,
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error
                                    ),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("clear_gemini_key_button")
                                ) {
                                    Text("Borrar")
                                }
                            }

                            OutlinedButton(
                                onClick = { onTestGeminiConnection(apiKeyInput, modelNameInput) },
                                enabled = geminiTestState !is GeminiTestState.Testing,
                                shape = tokens.buttonShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("test_gemini_connection_button")
                            ) {
                                if (geminiTestState is GeminiTestState.Testing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Probando conexión…")
                                } else {
                                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Probar conexión")
                                }
                            }

                            when (geminiTestState) {
                                is GeminiTestState.Success -> Text(
                                    text = geminiTestState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.successColor
                                )
                                is GeminiTestState.Error -> Text(
                                    text = geminiTestState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                                else -> Unit
                            }
                        }
                    }
                }
            }
        }

        // Smart Reminders Pill Switch Row + Preview Button Row
        item(key = "smart_reminders") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SagePillRow(
                    icon = Icons.Outlined.NotificationsActive,
                    title = "Recordatorios automáticos",
                    subtitle = "Ideas sin hora: solo 8:00 AM y 3:00 PM",
                    checked = preferences.smartRemindersAutoSchedule,
                    onCheckedChange = { enabled ->
                        if (enabled && !NotificationPermissionHelper.canPostNotifications(context)) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !permissionSnapshot.postNotificationGranted
                            ) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                NotificationPermissionHelper.openNotificationSettings(context)
                            }
                        }
                        onToggleAutoReminders(enabled)
                    }
                )
                SagePillRow(
                    icon = Icons.Outlined.AutoAwesome,
                    title = "Probar notificación ahora",
                    subtitle = "Envía un pulso contextual de prueba",
                    onClick = {
                        if (NotificationPermissionHelper.canPostNotifications(context)) {
                            onTestNotification()
                        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !permissionSnapshot.postNotificationGranted
                        ) {
                            pendingTestNotification = true
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            NotificationPermissionHelper.openNotificationSettings(context)
                        }
                    }
                )
                SagePillRow(
                    icon = Icons.Outlined.Fingerprint,
                    title = "Bloqueo biométrico",
                    subtitle = if (preferences.biometricLockEnabled) {
                        "Protegido con huella, rostro o PIN (sin capturas)"
                    } else {
                        "Pide autenticación al abrir Fluid OS"
                    },
                    checked = preferences.biometricLockEnabled,
                    onCheckedChange = { enable ->
                        val activity = context as? FragmentActivity
                        if (activity == null) {
                            biometricError = "No se pudo acceder a la biometría del sistema."
                            return@SagePillRow
                        }
                        if (enable && !BiometricAuthHelper.canAuthenticate(activity)) {
                            biometricError = BiometricAuthHelper.availabilityMessage(activity)
                            return@SagePillRow
                        }
                        biometricError = null
                        BiometricAuthHelper.authenticate(
                            activity = activity,
                            title = if (enable) "Activar bloqueo biométrico" else "Desactivar bloqueo biométrico",
                            subtitle = "Confirma tu identidad para cambiar esta opción",
                            onSuccess = { onToggleBiometricLock(enable) },
                            onError = { msg -> biometricError = msg }
                        )
                    },
                    testTag = "settings_biometric_lock_toggle"
                )
                AnimatedVisibility(visible = !biometricError.isNullOrBlank()) {
                    Text(
                        text = biometricError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
            }
        }

        // System Permissions & Security Health Card
        item(key = "system_permissions_health") {
            val notifOk = permissionSnapshot.postNotificationGranted && permissionSnapshot.notificationsEnabledInSystem
            val fastingOk = permissionSnapshot.fastingOngoingChannelEnabled && permissionSnapshot.fastingDoneChannelEnabled
            FluidCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_permissions_health_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Security,
                            contentDescription = null,
                            tint = if (permissionSnapshot.allNotificationsHealthy) tokens.successColor else MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Permisos del sistema y seguridad",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    PermissionStatusRow(
                        icon = Icons.Outlined.NotificationsActive,
                        label = "Notificaciones del sistema",
                        status = if (notifOk) "Activas" else "Activar",
                        isHealthy = notifOk,
                        testTag = "perm_row_notifications",
                        onClick = {
                            if (!permissionSnapshot.postNotificationGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                NotificationPermissionHelper.openNotificationSettings(context)
                            }
                        }
                    )
                    PermissionStatusRow(
                        icon = Icons.Outlined.Timer,
                        label = "Ayuno persistente y alertas",
                        status = if (fastingOk) "Activo" else "Revisar",
                        isHealthy = fastingOk,
                        testTag = "perm_row_fasting_channel",
                        onClick = {
                            val channel = if (!permissionSnapshot.fastingOngoingChannelEnabled) {
                                FastingNotificationHelper.CHANNEL_ONGOING_ID
                            } else {
                                FastingNotificationHelper.CHANNEL_DONE_ID
                            }
                            NotificationPermissionHelper.openNotificationSettings(context, channel)
                        }
                    )
                    PermissionStatusRow(
                        icon = Icons.Outlined.NotificationsActive,
                        label = "Recordatorios de ideas",
                        status = if (permissionSnapshot.remindersChannelEnabled) "Activo" else "Revisar",
                        isHealthy = permissionSnapshot.remindersChannelEnabled,
                        testTag = "perm_row_reminders_channel",
                        onClick = {
                            NotificationPermissionHelper.openNotificationSettings(context, ReminderReceiver.CHANNEL_ID)
                        }
                    )
                    PermissionStatusRow(
                        icon = Icons.Outlined.Fingerprint,
                        label = "Biometría / bloqueo",
                        status = if (permissionSnapshot.biometricAvailable) "Lista" else "Configurar",
                        isHealthy = permissionSnapshot.biometricAvailable,
                        testTag = "perm_row_biometric",
                        onClick = {
                            NotificationPermissionHelper.openSecuritySettings(context)
                        }
                    )
                    PermissionStatusRow(
                        icon = Icons.Outlined.Mic,
                        label = "Dictado por voz (sistema)",
                        status = if (permissionSnapshot.voiceRecognizerAvailable) "Disponible" else "Sin servicio",
                        isHealthy = permissionSnapshot.voiceRecognizerAvailable,
                        testTag = "perm_row_voice",
                        onClick = null
                    )
                }
            }
        }

        // Account & Sync Section
        item(key = "section_account") {
            Text(
                text = "Cuenta y sincronización",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = tokens.heroTextColor,
                modifier = Modifier.padding(start = 2.dp, top = 4.dp)
            )
        }

        item(key = "cloud_sync") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SagePillRow(
                    icon = when {
                        !isAuthenticated -> Icons.Outlined.CloudUpload
                        isOnline -> Icons.Outlined.CloudDone
                        else -> Icons.Outlined.CloudOff
                    },
                    title = when {
                        !isAuthenticated -> "Conectar cuenta Google"
                        isOnline -> "Sincronización cloud activa"
                        else -> "Modo offline (caché local)"
                    },
                    subtitle = if (isAuthenticated) {
                        "${userEmail ?: "Conectado con Google"} · Ideas, Fit, ayunos, agua, humo, hábitos y DCA en tiempo real"
                    } else {
                        "Opcional para respaldo y sincronización entre dispositivos"
                    },
                    onClick = if (!isAuthenticated && !isSigningIn) {
                        {
                            authError = null
                            isSigningIn = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isSigningIn = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isSigningIn = false
                                    authError = msg
                                },
                                scope = scope,
                                onAuthCancelled = {
                                    isSigningIn = false
                                }
                            )
                        }
                    } else null,
                    showChevron = !isAuthenticated,
                    testTag = if (!isAuthenticated) "google_sign_in_button" else null
                )

                if (isAuthenticated) {
                    SagePillRow(
                        icon = Icons.AutoMirrored.Outlined.Logout,
                        title = "Desconectar cuenta",
                        subtitle = "Volver a modo local privado",
                        onClick = onSignOut,
                        testTag = "sign_out_button"
                    )
                }

                if (pendingOfflineIdeasCount > 0 && isOnline) {
                    SagePillRow(
                        icon = Icons.Outlined.Sync,
                        title = "Clasificar $pendingOfflineIdeasCount ideas pendientes",
                        subtitle = "Sincronizar borradores offline con Gemini",
                        onClick = onSyncPendingOffline
                    )
                }

                AnimatedVisibility(visible = !authError.isNullOrBlank()) {
                    Text(
                        text = authError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
            }
        }

        // Google Tasks Pill Row (expandable)
        item(key = "google_tasks_sync") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SagePillRow(
                    icon = Icons.Outlined.TaskAlt,
                    title = "Google Tasks",
                    subtitle = if (preferences.googleTasksEnabled) {
                        "Sincronización bidireccional vinculada"
                    } else {
                        "Importa y envía tus ideas como tareas"
                    },
                    badgeText = if (preferences.googleTasksEnabled) "Conectado" else null,
                    badgeColor = tokens.successColor,
                    onClick = { tasksExpanded = !tasksExpanded }
                )

                AnimatedVisibility(visible = tasksExpanded) {
                    FluidCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AnimatedVisibility(visible = !googleTasksState.lastSyncMessage.isNullOrBlank()) {
                                Text(
                                    text = googleTasksState.lastSyncMessage.orEmpty(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = tokens.successColor
                                )
                            }
                            AnimatedVisibility(visible = !googleTasksState.errorMessage.isNullOrBlank()) {
                                Text(
                                    text = googleTasksState.errorMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            if (!preferences.googleTasksEnabled) {
                                Button(
                                    onClick = { launchGoogleTasksSync() },
                                    enabled = !googleTasksState.isSyncing && isOnline,
                                    shape = tokens.buttonShape,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("google_tasks_connect_button")
                                ) {
                                    if (googleTasksState.isSyncing) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(Icons.Outlined.TaskAlt, null, Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Conectar Google Tasks")
                                    }
                                }
                            } else {
                                Button(
                                    onClick = { launchGoogleTasksSync() },
                                    enabled = !googleTasksState.isSyncing && isOnline,
                                    shape = tokens.buttonShape,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("google_tasks_sync_button")
                                ) {
                                    if (googleTasksState.isSyncing) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(Icons.Outlined.Sync, null, Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Sincronizar ahora")
                                    }
                                }
                                OutlinedButton(
                                    onClick = onDisconnectGoogleTasks,
                                    enabled = !googleTasksState.isSyncing,
                                    shape = tokens.buttonShape,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("google_tasks_disconnect_button")
                                ) {
                                    Text("Desconectar Google Tasks")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Fit Ecosystem Configuration (moved from Fit daily-use tabs)
        item(key = "section_fit") {
            SettingsMiniAppSectionHeader(
                title = "Fit",
                subtitle = "Recordatorios, meta diaria, envases y parámetros",
                accentColor = FluidMiniApp.FIT.resolvedAccent()
            )
        }

        item(key = "fit_settings_section") {
            FitSettingsSection(
                accentColor = FluidMiniApp.FIT.resolvedAccent(),
                routineReminder = routineReminder,
                waterPrefs = waterPrefs,
                waterReminder = waterReminder,
                smokeConfig = smokeConfig,
                onUpdateRoutineReminder = onUpdateRoutineReminder,
                onSetWaterGoal = onSetWaterGoal,
                onUpdateWaterPresets = onUpdateWaterPresets,
                onUpdateWaterReminder = onUpdateWaterReminder,
                onSaveSmokeConfig = onSaveSmokeConfig,
                onRequestNotificationPermission = onRequestNotificationPermission
            )
        }

        // Hábitos Ecosystem Configuration (moved from Hábitos daily-use tabs)
        item(key = "section_habits") {
            SettingsMiniAppSectionHeader(
                title = "Hábitos",
                subtitle = "Días programados, recordatorios y archivados",
                accentColor = FluidMiniApp.HABITS.resolvedAccent()
            )
        }

        item(key = "habits_settings_section") {
            HabitsSettingsSection(
                accentColor = FluidMiniApp.HABITS.resolvedAccent(),
                habits = habits,
                habitSchedules = habitSchedules,
                onSaveHabitSchedule = onSaveHabitSchedule,
                onUpdateHabit = onUpdateHabit,
                onDeleteHabit = onDeleteHabit,
                onRequestNotificationPermission = onRequestNotificationPermission
            )
        }

        // DCA Ecosystem Configuration (divisa base + Bitget & SimpleFX APIs)
        item(key = "section_dca") {
            SettingsMiniAppSectionHeader(
                title = "DCA",
                subtitle = "Divisa base, APIs de solo lectura y datos demo",
                accentColor = FluidMiniApp.DCA.resolvedAccent()
            )
        }

        item(key = "dca_currency_card") {
            DcaCurrencySettingCard(
                accentColor = FluidMiniApp.DCA.resolvedAccent(),
                selectedCurrency = dcaDisplayCurrency,
                onSelectCurrency = onSelectDcaCurrency
            )
        }

        // DCA Ledger & Bitget Read-Only API Section
        item(key = "dca_bitget_settings") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SagePillRow(
                    icon = Icons.Outlined.Key,
                    title = "DCA · API Bitget (Solo lectura)",
                    subtitle = if (bitgetConfig.isConfigured) {
                        "Vinculada cifrada (${bitgetConfig.maskedKeyHint})"
                    } else {
                        "Configura tus llaves y datos de ejemplo de DCA"
                    },
                    badgeText = if (bitgetConfig.isConfigured) "Cifrada" else null,
                    badgeColor = Color(0xFF7C3AED),
                    onClick = { dcaSettingsExpanded = !dcaSettingsExpanded },
                    testTag = "settings_bitget_row"
                )

                AnimatedVisibility(visible = dcaSettingsExpanded) {
                    FluidCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Las credenciales se cifran localmente con Android Keystore y nunca se suben a la nube. Usa únicamente permisos Read-Only.",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.labelSecondary
                            )
                            OutlinedTextField(
                                value = bgKeyInput,
                                onValueChange = { bgKeyInput = it },
                                label = { Text("Bitget API Key") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = bgSecretInput,
                                onValueChange = { bgSecretInput = it },
                                label = { Text("Bitget Secret Key") },
                                singleLine = true,
                                visualTransformation = if (bgSecretVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(
                                        onClick = { bgSecretVisible = !bgSecretVisible },
                                        modifier = Modifier.testTag("toggle_bitget_secret_visibility")
                                    ) {
                                        Icon(
                                            imageVector = if (bgSecretVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                            contentDescription = if (bgSecretVisible) "Ocultar Secret Key" else "Mostrar Secret Key"
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = bgPassInput,
                                onValueChange = { bgPassInput = it },
                                label = { Text("Bitget Passphrase") },
                                singleLine = true,
                                visualTransformation = if (bgPassVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(
                                        onClick = { bgPassVisible = !bgPassVisible },
                                        modifier = Modifier.testTag("toggle_bitget_pass_visibility")
                                    ) {
                                        Icon(
                                            imageVector = if (bgPassVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                            contentDescription = if (bgPassVisible) "Ocultar Passphrase" else "Mostrar Passphrase"
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    if (onSaveBitgetCredentials(bgKeyInput, bgSecretInput, bgPassInput)) {
                                        bgKeyInput = ""
                                        bgSecretInput = ""
                                        bgPassInput = ""
                                    }
                                },
                                shape = tokens.buttonShape,
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text("Guardar API cifrada")
                            }
                            if (bitgetConfig.isConfigured) {
                                OutlinedButton(
                                    onClick = onSyncBitget,
                                    enabled = !isSyncingBitget,
                                    shape = tokens.buttonShape,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("settings_sync_bitget_button")
                                ) {
                                    if (isSyncingBitget) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Sincronizando Bitget…")
                                    } else {
                                        Icon(Icons.Outlined.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Sincronizar balances Bitget")
                                    }
                                }
                                Text(
                                    text = "Sincronización automática (con app abierta)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.labelSecondary
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(0 to "Off", 15 to "15m", 30 to "30m", 60 to "60m").forEach { (mins, label) ->
                                        val sel = bitgetAutoSyncMinutes == mins
                                        Surface(
                                            onClick = { onSetBitgetAutoSyncMinutes(mins) },
                                            shape = RoundedCornerShape(50),
                                            color = if (sel) Color(0xFF7C3AED) else Color(0xFF7C3AED).copy(alpha = 0.12f),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 42.dp)
                                                .testTag("settings_bitget_autosync_$mins")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (sel) Color.White else Color(0xFF7C3AED)
                                                )
                                            }
                                        }
                                    }
                                }
                                OutlinedButton(
                                    onClick = onClearBitgetCredentials,
                                    shape = tokens.buttonShape,
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Text("Eliminar credenciales Bitget", color = MaterialTheme.colorScheme.error)
                                }
                            }
                            if (dcaHasSampleData) {
                                OutlinedButton(
                                    onClick = onClearSampleDcaData,
                                    shape = tokens.buttonShape,
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_clear_dca_demo")
                                ) {
                                    Text("Borrar datos de ejemplo DCA")
                                }
                            } else {
                                OutlinedButton(
                                    onClick = onRestoreSampleDcaData,
                                    shape = tokens.buttonShape,
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_restore_dca_demo")
                                ) {
                                    Text("Restaurar datos de ejemplo DCA")
                                }
                            }
                        }
                    }
                }
            }
        }

        // DCA SimpleFX Read-Only API Section
        item(key = "dca_simplefx_settings") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SagePillRow(
                    icon = Icons.Outlined.Key,
                    title = "DCA · API SimpleFX (Solo lectura)",
                    subtitle = if (simpleFxConfig.isConfigured) {
                        "Vinculada cifrada (${simpleFxConfig.maskedKeyHint})"
                    } else {
                        "Sincroniza tus cuentas de SimpleFX en local"
                    },
                    badgeText = if (simpleFxConfig.isConfigured) "Cifrada" else null,
                    badgeColor = Color(0xFF0284C7),
                    onClick = { simpleFxExpanded = !simpleFxExpanded },
                    testTag = "settings_simplefx_row"
                )

                AnimatedVisibility(visible = simpleFxExpanded) {
                    FluidCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Client ID y Secret se cifran localmente con Android Keystore y nunca se suben a la nube.",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.labelSecondary
                            )
                            OutlinedTextField(
                                value = sfxClientIdInput,
                                onValueChange = { sfxClientIdInput = it },
                                label = { Text("SimpleFX Client ID") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("settings_simplefx_client_id")
                            )
                            OutlinedTextField(
                                value = sfxSecretInput,
                                onValueChange = { sfxSecretInput = it },
                                label = { Text("SimpleFX Client Secret") },
                                singleLine = true,
                                visualTransformation = if (sfxSecretVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(
                                        onClick = { sfxSecretVisible = !sfxSecretVisible },
                                        modifier = Modifier.testTag("toggle_simplefx_secret_visibility")
                                    ) {
                                        Icon(
                                            imageVector = if (sfxSecretVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                            contentDescription = if (sfxSecretVisible) "Ocultar Secret" else "Mostrar Secret"
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().testTag("settings_simplefx_secret")
                            )
                            Button(
                                onClick = {
                                    if (onSaveSimpleFxCredentials(sfxClientIdInput, sfxSecretInput)) {
                                        sfxClientIdInput = ""
                                        sfxSecretInput = ""
                                    }
                                },
                                shape = tokens.buttonShape,
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_save_simplefx_button")
                            ) {
                                Text("Guardar API SimpleFX")
                            }
                            if (simpleFxConfig.isConfigured) {
                                OutlinedButton(
                                    onClick = onSyncSimpleFx,
                                    enabled = !isSyncingSimpleFx,
                                    shape = tokens.buttonShape,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("settings_sync_simplefx_button")
                                ) {
                                    if (isSyncingSimpleFx) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Sincronizando SimpleFX…")
                                    } else {
                                        Icon(Icons.Outlined.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Sincronizar cuentas SimpleFX")
                                    }
                                }
                                OutlinedButton(
                                    onClick = onClearSimpleFxCredentials,
                                    shape = tokens.buttonShape,
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Text("Eliminar credenciales SimpleFX", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "app_updates") {
                FluidCard {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(tokens.accentSolid.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.SystemUpdate,
                                    contentDescription = null,
                                    tint = tokens.accentSolid,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Actualizaciones",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Versión actual: v${BuildConfig.VERSION_NAME}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = tokens.labelSecondary
                                )
                            }
                        }

                        val statusText = when (appUpdateState) {
                            AppUpdateState.Idle -> "Distribución directa desde GitHub Releases."
                            AppUpdateState.Checking -> "Buscando la última versión en GitHub…"
                            is AppUpdateState.UpToDate -> "Tu app está actualizada."
                            is AppUpdateState.Available -> "Nueva versión disponible: ${appUpdateState.release.tagName}."
                            is AppUpdateState.Downloading -> "Descargando ${appUpdateState.release.tagName}…"
                            is AppUpdateState.NeedsPermission -> "APK descargado. Falta permiso para instalar."
                            is AppUpdateState.ReadyToInstall -> "Listo para instalar ${appUpdateState.release.tagName}."
                            is AppUpdateState.Error -> appUpdateState.message
                        }
                        val statusColor = when (appUpdateState) {
                            is AppUpdateState.UpToDate,
                            is AppUpdateState.ReadyToInstall -> tokens.successColor
                            is AppUpdateState.Available,
                            is AppUpdateState.NeedsPermission -> tokens.accentSolid
                            is AppUpdateState.Error -> MaterialTheme.colorScheme.error
                            else -> tokens.labelSecondary
                        }
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.bodySmall,
                            color = statusColor
                        )

                        val hasActionableUpdate = appUpdateState is AppUpdateState.Available ||
                            appUpdateState is AppUpdateState.Downloading ||
                            appUpdateState is AppUpdateState.NeedsPermission ||
                            appUpdateState is AppUpdateState.ReadyToInstall
                        if (hasActionableUpdate) {
                            Button(
                                onClick = onOpenUpdateDialog,
                                shape = tokens.buttonShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_open_update_dialog_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.SystemUpdate,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    when (appUpdateState) {
                                        is AppUpdateState.NeedsPermission -> "Conceder permiso e instalar"
                                        is AppUpdateState.ReadyToInstall -> "Instalar actualización"
                                        is AppUpdateState.Downloading -> "Ver progreso de descarga"
                                        else -> "Ver nueva versión"
                                    }
                                )
                            }
                        } else {
                            OutlinedButton(
                                onClick = onCheckForUpdates,
                                enabled = appUpdateState !is AppUpdateState.Checking,
                                shape = tokens.buttonShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_check_updates_button")
                            ) {
                                if (appUpdateState is AppUpdateState.Checking) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Buscando…")
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.Sync,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Buscar actualizaciones")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

@Composable
private fun PermissionStatusRow(
    icon: ImageVector,
    label: String,
    status: String,
    isHealthy: Boolean,
    testTag: String,
    onClick: (() -> Unit)?
) {
    val tokens = LocalFluidTokens.current
    val badgeColor = if (isHealthy) tokens.successColor else MaterialTheme.colorScheme.error
    val content: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tokens.labelSecondary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = if (isHealthy) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline,
                    contentDescription = if (isHealthy) "$label activo" else "$label requiere atención",
                    tint = badgeColor,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = status,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = badgeColor
                )
            }
        }
    }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(14.dp),
            color = badgeColor.copy(alpha = 0.06f),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        ) {
            content()
        }
    } else {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = badgeColor.copy(alpha = 0.05f),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        ) {
            content()
        }
    }
}

