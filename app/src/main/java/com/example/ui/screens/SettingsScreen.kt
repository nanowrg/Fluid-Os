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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.ai.GeminiConfigState
import com.example.auth.onGoogleSignInClicked
import com.example.data.preferences.UserVisualPreferences
import com.example.tasks.GoogleTasksAuth
import com.example.tasks.TasksAuthOutcome
import com.example.ui.components.FluidCard
import com.example.ui.components.LocalFluidContentPadding
import com.example.ui.theme.FluidThemeStyle
import com.example.ui.theme.LocalFluidTokens
import com.example.ui.theme.ThemeAppearanceMode
import com.example.viewmodel.GeminiTestState
import com.example.viewmodel.GoogleTasksUiState
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    preferences: UserVisualPreferences,
    isAuthenticated: Boolean,
    userEmail: String?,
    isOnline: Boolean,
    pendingOfflineIdeasCount: Int,
    onSelectThemeStyle: (FluidThemeStyle) -> Unit,
    onSelectAppearanceMode: (ThemeAppearanceMode) -> Unit,
    onToggleAutoReminders: (Boolean) -> Unit,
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
    onAuthSuccess: () -> Unit,
    onSignOut: () -> Unit
) {
    val tokens = LocalFluidTokens.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var apiKeyInput by remember { mutableStateOf("") }
    var apiKeyVisible by remember { mutableStateOf(false) }
    var modelNameInput by remember(geminiConfigState.modelName) { mutableStateOf(geminiConfigState.modelName) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onToggleAutoReminders(true)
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

    val shellPadding = LocalFluidContentPadding.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = shellPadding.calculateTopPadding() + 8.dp,
            bottom = shellPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "settings_title") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Personaliza tu paleta Material Expressive, IA y recordatorios.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Direct Gemini API Key Configuration
        item(key = "gemini_api_config") {
            FluidCard(
                modifier = Modifier.fillMaxWidth(),
                accentBorderColor = if (geminiConfigState.isConfigured) {
                    tokens.successColor.copy(alpha = 0.6f)
                } else {
                    tokens.warningColor.copy(alpha = 0.6f)
                }
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Key,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "API de Gemini",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Surface(
                            shape = tokens.chipShape,
                            color = if (geminiConfigState.isConfigured) {
                                tokens.successColor.copy(alpha = 0.16f)
                            } else {
                                tokens.warningColor.copy(alpha = 0.16f)
                            }
                        ) {
                            Text(
                                text = if (geminiConfigState.isConfigured) "Configurada" else "Sin configurar",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (geminiConfigState.isConfigured) tokens.successColor else tokens.warningColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        text = "Usa tu propia API Key de Google AI Studio. Se guarda cifrada solo en este dispositivo (Android Keystore AES/GCM) sin depender de App Check.",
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
                        is GeminiTestState.Success -> {
                            Text(
                                text = geminiTestState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.successColor
                            )
                        }
                        is GeminiTestState.Error -> {
                            Text(
                                text = geminiTestState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        else -> Unit
                    }
                }
            }
        }

        // Material Expressive Color Palettes
        item(key = "theme_switcher") {
            FluidCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text(
                                text = "Paleta Material Expressive",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Elige el color base de tu espacio.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    val rows = remember { FluidThemeStyle.entries.chunked(2) }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        rows.forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { style ->
                                    ExpressivePaletteTile(
                                        style = style,
                                        selected = preferences.themeStyle == style,
                                        onClick = { onSelectThemeStyle(style) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Automatic Dark Mode Selector
        item(key = "appearance_mode") {
            FluidCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Apariencia",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeAppearanceMode.entries.forEach { mode ->
                            val icon = when (mode) {
                                ThemeAppearanceMode.AUTO -> Icons.Outlined.BrightnessAuto
                                ThemeAppearanceMode.LIGHT -> Icons.Outlined.LightMode
                                ThemeAppearanceMode.DARK -> Icons.Outlined.DarkMode
                            }
                            FilterChip(
                                selected = preferences.appearanceMode == mode,
                                onClick = { onSelectAppearanceMode(mode) },
                                leadingIcon = { Icon(icon, null, Modifier.size(16.dp)) },
                                label = { Text(mode.label, style = MaterialTheme.typography.labelMedium) },
                                shape = tokens.chipShape,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Smart Reminders
        item(key = "smart_reminders") {
            FluidCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text("Recordatorios contextuales", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Programar automáticamente sugerencias de Gemini",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = preferences.smartRemindersAutoSchedule,
                            onCheckedChange = { enabled ->
                                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                onToggleAutoReminders(enabled)
                            }
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            onTestNotification()
                        },
                        shape = tokens.buttonShape,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Probar notificación contextual ahora")
                    }
                }
            }
        }

        // Cloud Sync & Optional Google Account
        item(key = "cloud_sync") {
            FluidCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = when {
                                !isAuthenticated -> Icons.Outlined.CloudUpload
                                isOnline -> Icons.Outlined.CloudDone
                                else -> Icons.Outlined.CloudOff
                            },
                            contentDescription = null,
                            tint = if (isAuthenticated && isOnline) tokens.successColor else tokens.warningColor
                        )
                        Column {
                            Text(
                                text = when {
                                    !isAuthenticated -> "Modo Local (sin inicio de sesión)"
                                    isOnline -> "Sincronización en la nube activa"
                                    else -> "Modo Offline activo (caché local)"
                                },
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = if (isAuthenticated) {
                                    userEmail?.let { "Cuenta: $it" } ?: "Conectado con Google"
                                } else {
                                    "Tus datos y Gemini AI funcionan directo en el dispositivo. Conecta Google opcionalmente para respaldo cloud."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (pendingOfflineIdeasCount > 0) {
                        Button(
                            onClick = onSyncPendingOffline,
                            enabled = isOnline,
                            shape = tokens.buttonShape,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Outlined.Sync, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Clasificar $pendingOfflineIdeasCount ideas pendientes con Gemini")
                        }
                    }

                    AnimatedVisibility(visible = !authError.isNullOrBlank()) {
                        Text(
                            text = authError.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    if (!isAuthenticated) {
                        Button(
                            onClick = {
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
                            },
                            enabled = !isSigningIn,
                            shape = tokens.buttonShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("google_sign_in_button")
                        ) {
                            if (isSigningIn) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text("Conectar Google para sincronizar en la nube")
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = onSignOut,
                            shape = tokens.buttonShape,
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("sign_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.Logout, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Desconectar cuenta (volver a modo local)")
                        }
                    }
                }
            }
        }

        // Google Tasks Bidirectional Sync
        item(key = "google_tasks_sync") {
            FluidCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.TaskAlt,
                            contentDescription = null,
                            tint = if (preferences.googleTasksEnabled) tokens.successColor else MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = "Google Tasks",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = if (preferences.googleTasksEnabled) {
                                    "Sincronización bidireccional vinculada: cada proyecto se refleja como una lista."
                                } else {
                                    "Conecta tu cuenta de Google para importar y enviar tus ideas como tareas."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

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
                            style = MaterialTheme.typography.bodyMedium,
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
                                Text("Sincronizar con Google Tasks ahora")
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

@Composable
private fun ExpressivePaletteTile(
    style: FluidThemeStyle,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalFluidTokens.current
    val swatch = if (tokens.isDark) style.swatchDark else style.swatchLight

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = if (selected) {
            swatch.copy(alpha = if (tokens.isDark) 0.22f else 0.14f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f)
        },
        modifier = modifier
            .border(
                width = if (selected) 1.6.dp else 1.dp,
                color = if (selected) swatch else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                shape = RoundedCornerShape(20.dp)
            )
            .testTag("theme_card_${style.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(swatch),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Paleta activa",
                        tint = if (tokens.isDark) Color(0xFF10131A) else Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = style.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = style.tagline,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}
