package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ExecutiveBrief
import com.example.data.model.ExecutiveGuidanceSignal
import com.example.data.model.GuidanceActionType
import com.example.data.model.GuidanceSeverity
import com.example.ui.theme.LocalFluidTokens
import java.util.Calendar
import java.util.Locale

/**
 * Full proactive executive guidance panel displayed in Estadísticas → Bioneural.
 * Automatically surfaces operational health, next calendar free window, risk counts,
 * and 1-tap corrective actions without asking the user to prompt anything.
 */
@Composable
fun ExecutiveGuidancePanel(
    brief: ExecutiveBrief,
    isAiFresh: Boolean,
    onAction: (ExecutiveGuidanceSignal) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalFluidTokens.current
    val haptic = LocalHapticFeedback.current
    val healthColor = when {
        brief.healthScore >= 85 -> tokens.successColor
        brief.healthScore >= 68 -> tokens.accentSolid
        brief.healthScore >= 48 -> tokens.priorityHighColor
        else -> tokens.priorityUrgentColor
    }

    FluidCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("executive_guidance_panel"),
        pulseAccent = true,
        pulseColor = healthColor
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header row: Health Ring + Compact KPI pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SageCircularProgressRing(
                    progress = (brief.healthScore / 100f).coerceIn(0f, 1f),
                    size = 64.dp,
                    strokeWidth = 6.dp,
                    accentColor = healthColor
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${brief.healthScore}",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Auto-Guía",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            shape = tokens.chipShape,
                            color = healthColor.copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(healthColor)
                                )
                                Text(
                                    text = if (isAiFresh) "${brief.healthLabel} · IA" else brief.healthLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = healthColor
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GuidanceMiniStat(
                            label = "En riesgo",
                            value = "${brief.overdueCount}",
                            valueColor = if (brief.overdueCount > 0) tokens.priorityUrgentColor else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        GuidanceMiniStat(
                            label = "Hoy",
                            value = if (brief.loadMinutesToday > 0) formatShortLoad(brief.loadMinutesToday) else "0m",
                            valueColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        GuidanceMiniStat(
                            label = if (brief.nextFreeGap != null) "Ventana" else "Fríos",
                            value = brief.nextFreeGap?.let { "${it.durationMinutes}m" } ?: "${brief.staleProjectsCount}",
                            valueColor = if (brief.nextFreeGap != null) tokens.accentSolid else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Free Calendar gap chip (only shown when Google Calendar detected an upcoming open slot)
            brief.nextFreeGap?.let { gap ->
                Surface(
                    shape = tokens.chipShape,
                    color = tokens.accentSolid.copy(alpha = 0.10f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = tokens.accentSolid,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Espacio libre detectado: ${formatHourMinute(gap.startMillis)}–${formatHourMinute(gap.endMillis)} (${gap.durationMinutes} min)",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Automatic Actionable Signals
            if (brief.signals.isEmpty()) {
                Surface(
                    shape = tokens.buttonShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.TrendingUp,
                            contentDescription = null,
                            tint = tokens.successColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Sistema equilibrado. Sin riesgos pendientes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    brief.signals.forEach { signal ->
                        val signalColor = signalAccent(signal.severity)
                        Surface(
                            shape = tokens.buttonShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(signalColor.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = signalIcon(signal.severity, signal.actionType),
                                        contentDescription = null,
                                        tint = signalColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = signal.categoryLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = signalColor
                                    )
                                    Text(
                                        text = signal.title,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = signal.detail,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Surface(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onAction(signal)
                                    },
                                    shape = tokens.chipShape,
                                    color = signalColor,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("guidance_action_${signal.actionType.name.lowercase()}")
                                ) {
                                    Text(
                                        text = signal.actionLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = tokens.onAccentSolid,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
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

/**
 * Compact proactive next-action strip for the Ideas tab. Surfaces the single highest-priority
 * automatic recommendation (full title visible, 1-tap start focus/open) and stays dismissible.
 */
@Composable
fun CompactNextActionStrip(
    signal: ExecutiveGuidanceSignal,
    onAction: (ExecutiveGuidanceSignal) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalFluidTokens.current
    val haptic = LocalHapticFeedback.current
    val signalColor = signalAccent(signal.severity)

    FluidCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("compact_guidance_strip"),
        pulseAccent = true,
        pulseColor = signalColor
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(signalColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = signalIcon(signal.severity, signal.actionType),
                    contentDescription = null,
                    tint = signalColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = signal.categoryLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = signalColor
                )
                Text(
                    text = signal.title,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(Modifier.width(6.dp))
            Surface(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onAction(signal)
                },
                shape = tokens.chipShape,
                color = signalColor,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("compact_guidance_action_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (signal.actionType == GuidanceActionType.START_FOCUS) {
                        Icon(
                            imageVector = Icons.Outlined.PlayArrow,
                            contentDescription = null,
                            tint = tokens.onAccentSolid,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = signal.actionLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = tokens.onAccentSolid
                    )
                }
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("compact_guidance_dismiss_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Ocultar sugerencia",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun GuidanceMiniStat(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val tokens = LocalFluidTokens.current
    Surface(
        shape = tokens.buttonShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.6f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = valueColor
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun signalAccent(severity: GuidanceSeverity): Color {
    val tokens = LocalFluidTokens.current
    return when (severity) {
        GuidanceSeverity.CRITICAL -> tokens.priorityUrgentColor
        GuidanceSeverity.HIGH -> tokens.priorityHighColor
        GuidanceSeverity.OPTIMAL -> tokens.accentSolid
        GuidanceSeverity.INFO -> MaterialTheme.colorScheme.tertiary
    }
}

private fun signalIcon(severity: GuidanceSeverity, actionType: GuidanceActionType) = when {
    severity == GuidanceSeverity.CRITICAL -> Icons.Outlined.WarningAmber
    actionType == GuidanceActionType.START_FOCUS -> Icons.Outlined.Bolt
    actionType == GuidanceActionType.OPEN_CALENDAR -> Icons.Outlined.Schedule
    actionType == GuidanceActionType.SYNC_OFFLINE_AI ||
        actionType == GuidanceActionType.BREAKDOWN_IDEA -> Icons.Outlined.AutoAwesome
    else -> Icons.AutoMirrored.Outlined.TrendingUp
}

private fun formatShortLoad(minutes: Int): String =
    if (minutes >= 60) "${minutes / 60}h${if (minutes % 60 > 0) " ${minutes % 60}m" else ""}" else "${minutes}m"

private fun formatHourMinute(millis: Long): String {
    val cal = Calendar.getInstance().apply { timeInMillis = millis }
    return String.format(
        Locale.getDefault(),
        "%02d:%02d",
        cal.get(Calendar.HOUR_OF_DAY),
        cal.get(Calendar.MINUTE)
    )
}
