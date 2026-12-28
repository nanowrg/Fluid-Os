package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.InstallMobile
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.ui.theme.LocalFluidTokens
import com.example.update.AppUpdateManager
import com.example.update.AppUpdateRelease
import com.example.update.AppUpdateState

@Composable
fun UpdateAvailableBanner(
    visible: Boolean,
    release: AppUpdateRelease?,
    onOpenDialog: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalFluidTokens.current

    AnimatedVisibility(
        visible = visible && release != null,
        enter = fadeIn(tween(200)) + slideInVertically(tween(240)) { it / 2 },
        exit = fadeOut(tween(160)) + slideOutVertically(tween(180)) { it / 2 },
        modifier = modifier
    ) {
        if (release != null) {
            Surface(
                onClick = onOpenDialog,
                shape = RoundedCornerShape(26.dp),
                color = tokens.glassFillStrong,
                border = BorderStroke(1.dp, tokens.accentSolid.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .heightIn(min = 52.dp)
                    .shadow(10.dp, RoundedCornerShape(26.dp), clip = false)
                    .testTag("update_banner_pill")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(tokens.accentSolid.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SystemUpdate,
                            contentDescription = "Actualización disponible",
                            tint = tokens.accentSolid,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Nueva versión ${release.tagName}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "v${BuildConfig.VERSION_NAME} → v${release.versionName} · Toca para actualizar",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.labelSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("update_banner_dismiss")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Descartar aviso de actualización",
                            tint = tokens.labelSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AppUpdateDialog(
    state: AppUpdateState,
    release: AppUpdateRelease,
    onStartDownload: () -> Unit,
    onRequestInstallPermission: () -> Unit,
    onInstallApk: () -> Unit,
    onOpenGitHubRelease: () -> Unit,
    onCancelAndDismiss: () -> Unit
) {
    val tokens = LocalFluidTokens.current
    val isDownloading = state is AppUpdateState.Downloading
    val isNeedsPermission = state is AppUpdateState.NeedsPermission
    val isReadyToInstall = state is AppUpdateState.ReadyToInstall
    val errorMsg = (state as? AppUpdateState.Error)?.message

    val progressFraction = if (state is AppUpdateState.Downloading && state.totalBytes > 0L) {
        (state.bytesRead.toFloat() / state.totalBytes.toFloat()).coerceIn(0f, 1f)
    } else {
        null
    }

    AlertDialog(
        onDismissRequest = onCancelAndDismiss,
        icon = {
            Icon(
                imageVector = when {
                    isNeedsPermission -> Icons.Outlined.Security
                    isReadyToInstall -> Icons.Outlined.InstallMobile
                    errorMsg != null -> Icons.Outlined.ErrorOutline
                    else -> Icons.Outlined.SystemUpdate
                },
                contentDescription = null,
                tint = if (errorMsg != null) MaterialTheme.colorScheme.error else tokens.accentSolid
            )
        },
        title = {
            Text(
                text = "Actualización disponible",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = tokens.accentSolid.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, tokens.accentSolid.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Versión",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.labelSecondary
                            )
                            Text(
                                text = "v${BuildConfig.VERSION_NAME} → v${release.versionName}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Text(
                                text = AppUpdateManager.formatMb(release.apkSizeBytes),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.accentSolid,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                if (release.releaseNotes.isNotBlank()) {
                    Text(
                        text = "Novedades (${release.tagName})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 180.dp)
                    ) {
                        Text(
                            text = release.releaseNotes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .padding(12.dp)
                        )
                    }
                }

                if (state is AppUpdateState.Downloading) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (progressFraction != null) {
                            LinearProgressIndicator(
                                progress = { progressFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50))
                                    .testTag("update_download_progress")
                            )
                        } else {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50))
                                    .testTag("update_download_progress")
                            )
                        }
                        val pctText = progressFraction?.let { "${(it * 100).toInt()}%" } ?: "Descargando…"
                        val totalText = if (state.totalBytes > 0L) {
                            " / ${AppUpdateManager.formatMb(state.totalBytes)}"
                        } else {
                            ""
                        }
                        Text(
                            text = "$pctText · ${AppUpdateManager.formatMb(state.bytesRead)}$totalText",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.labelSecondary
                        )
                    }
                }

                if (isNeedsPermission) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = tokens.accentSolid.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "APK descargado. Activa el permiso \"Instalar apps desconocidas\" para Fluid OS y la instalación continuará automáticamente al volver.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                if (isReadyToInstall) {
                    Text(
                        text = "Descarga completa. Pulsa \"Instalar ahora\" para abrir el instalador de Android.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.successColor,
                        fontWeight = FontWeight.Medium
                    )
                }

                if (errorMsg != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMsg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                if (release.htmlUrl.isNotBlank()) {
                    TextButton(
                        onClick = onOpenGitHubRelease,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("update_open_github_link")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Ver release en GitHub")
                    }
                }
            }
        },
        confirmButton = {
            when {
                isDownloading -> {
                    Button(
                        onClick = {},
                        enabled = false,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Descargando…")
                    }
                }
                isNeedsPermission -> {
                    Button(
                        onClick = onRequestInstallPermission,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("update_grant_permission_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Security,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Dar permiso")
                    }
                }
                isReadyToInstall -> {
                    Button(
                        onClick = onInstallApk,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("update_install_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.InstallMobile,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Instalar ahora")
                    }
                }
                else -> {
                    Button(
                        onClick = onStartDownload,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("update_download_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (errorMsg != null) "Reintentar descarga" else "Descargar APK")
                    }
                }
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onCancelAndDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("update_cancel_button")
            ) {
                Text(if (isDownloading) "Cancelar descarga" else "Cancelar")
            }
        },
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp,
        shape = RoundedCornerShape(24.dp)
    )
}
