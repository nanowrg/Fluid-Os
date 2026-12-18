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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.onGoogleSignInClicked
import com.example.data.preferences.UserVisualPreferences
import com.example.ui.components.FluidCard
import com.example.ui.components.FluidSectionDivider
import com.example.ui.theme.FluidThemeStyle
import com.example.ui.theme.LocalFluidTokens
import com.example.ui.theme.ThemeAppearanceMode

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
    onAuthSuccess: () -> Unit,
    onSignOut: () -> Unit
) {
    val tokens = LocalFluidTokens.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onToggleAutoReminders(true)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "settings_title") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = when (tokens.style) {
                        FluidThemeStyle.BRUTALIST -> "CONFIGURACIÓN // CORE"
                        FluidThemeStyle.MINIMALIST -> stringResource(R.string.settings_title)
                        FluidThemeStyle.CYBERPUNK -> "SYSTEM_CONFIG // UI_SHELL"
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Cada estilo transforma la arquitectura completa: formas, barras, tarjetas, tipografía y animaciones.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (tokens.style != FluidThemeStyle.MINIMALIST) {
                    FluidSectionDivider(modifier = Modifier.padding(top = 4.dp))
                }
            }
        }

        // 3 Radical Themes Switcher
        item(key = "theme_switcher") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = if (tokens.uppercaseHeaders) "ARQUITECTURA VISUAL" else "Estilos de interfaz",
                        style = MaterialTheme.typography.titleLarge
                    )
                }

                FluidThemeStyle.entries.forEach { style ->
                    ThemePreviewCard(
                        style = style,
                        selected = preferences.themeStyle == style,
                        onClick = { onSelectThemeStyle(style) }
                    )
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
                        text = if (tokens.uppercaseHeaders) "MODO OSCURO AUTOMÁTICO" else "Modo oscuro automático",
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
    }
}

@Composable
private fun ThemePreviewCard(
    style: FluidThemeStyle,
    selected: Boolean,
    onClick: () -> Unit
) {
    FluidCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("theme_card_${style.id}"),
        accentBorderColor = if (selected) MaterialTheme.colorScheme.primary else null,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Miniature interactive app-architecture wireframe per style
            when (style) {
                FluidThemeStyle.BRUTALIST -> {
                    Box(modifier = Modifier.size(64.dp)) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .offset(x = 3.dp, y = 3.dp)
                                .background(Color(0xFF0D0D0D))
                        )
                        Column(
                            modifier = Modifier
                                .matchParentSize()
                                .background(Color(0xFFF5F5EF))
                                .border(2.dp, Color(0xFF0D0D0D))
                                .padding(5.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Box(Modifier.size(18.dp, 8.dp).background(Color(0xFFFF3B00)))
                                Box(Modifier.size(14.dp, 8.dp).background(Color(0xFF0D0D0D)))
                            }
                            Box(Modifier.fillMaxWidth().height(12.dp).border(1.5.dp, Color(0xFF0D0D0D)))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                Box(Modifier.weight(1f).height(9.dp).background(Color(0xFFFF3B00)))
                                Box(Modifier.weight(1f).height(9.dp).border(1.dp, Color(0xFF0D0D0D)))
                                Box(Modifier.weight(1f).height(9.dp).border(1.dp, Color(0xFF0D0D0D)))
                            }
                        }
                    }
                }

                FluidThemeStyle.MINIMALIST -> {
                    Column(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFFF2F4F8))
                            .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(18.dp))
                            .padding(6.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(10.dp).background(Color(0xFF1D4ED8), CircleShape))
                            Box(Modifier.width(24.dp).height(5.dp).background(Color(0xFF94A3B8), CircleShape))
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(16.dp)
                                .background(Color.White, RoundedCornerShape(8.dp))
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.86f)
                                .height(9.dp)
                                .align(Alignment.CenterHorizontally)
                                .background(Color(0xFF1D4ED8).copy(alpha = 0.2f), CircleShape)
                        )
                    }
                }

                FluidThemeStyle.CYBERPUNK -> {
                    val cyberShape = CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp)
                    Column(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(cyberShape)
                            .background(Color(0xFF060711))
                            .border(
                                1.5.dp,
                                Brush.linearGradient(listOf(Color(0xFF00F0FF), Color(0xFFFF2A85))),
                                cyberShape
                            )
                            .padding(6.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Box(Modifier.weight(1f).height(4.dp).background(Color(0xFF00F0FF)))
                            Box(Modifier.weight(1f).height(4.dp).background(Color(0xFFFF2A85)))
                            Box(Modifier.weight(1f).height(4.dp).background(Color(0xFF1F274A)))
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(14.dp)
                                .border(1.dp, Color(0xFF00F0FF), CutCornerShape(4.dp))
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .background(Brush.horizontalGradient(listOf(Color(0xFF00F0FF), Color(0xFFFF2A85))))
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = style.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = style.tagline,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Tema activo",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}
