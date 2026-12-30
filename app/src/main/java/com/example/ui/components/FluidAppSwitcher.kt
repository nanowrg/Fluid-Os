package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.EcosystemSummary
import com.example.ui.theme.FluidMiniApp
import com.example.ui.theme.LocalFluidTokens
import java.text.NumberFormat
import java.util.Locale

/**
 * Floating iOS Liquid Glass app switcher triggered from the top-left pill.
 * Displays all 4 Fluid OS mini-apps with live status subtitles.
 */
@Composable
fun FluidAppSwitcherOverlay(
    visible: Boolean,
    activeApp: FluidMiniApp,
    summary: EcosystemSummary,
    onSelectApp: (FluidMiniApp) -> Unit,
    onOpenHome: () -> Unit = {},
    onOpenOverview: () -> Unit = {},
    onDismiss: () -> Unit,
    isHomeActive: Boolean = false,
    topOffsetDp: Int = 62
) {
    val tokens = LocalFluidTokens.current
    val haptic = LocalHapticFeedback.current
    val usdFmt = remember { NumberFormat.getCurrencyInstance(Locale.US).apply { maximumFractionDigits = 0 } }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(140)),
        exit = fadeOut(tween(120))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (tokens.isDark) 0.42f else 0.18f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(160)) + scaleIn(
                    initialScale = 0.88f,
                    transformOrigin = TransformOrigin(0.15f, 0f)
                ),
                exit = fadeOut(tween(120)) + scaleOut(
                    targetScale = 0.90f,
                    transformOrigin = TransformOrigin(0.15f, 0f)
                ),
                modifier = Modifier
                    .padding(start = 16.dp, top = topOffsetDp.dp, end = 24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(min = 250.dp, max = 300.dp)
                        .shadow(
                            elevation = 20.dp,
                            shape = RoundedCornerShape(26.dp),
                            ambientColor = Color.Black.copy(alpha = 0.35f)
                        )
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = if (tokens.isDark) {
                                    listOf(
                                        Color(0xFF14141B).copy(alpha = 0.98f),
                                        Color(0xFF0A0A0E).copy(alpha = 0.99f)
                                    )
                                } else {
                                    listOf(
                                        Color.White.copy(alpha = 0.96f),
                                        Color(0xFFF6F6FA).copy(alpha = 0.96f)
                                    )
                                }
                            )
                        )
                        .border(
                            width = 0.9.dp,
                            color = if (tokens.isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(26.dp)
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {} // absorb clicks inside popup
                        )
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "FLUID OS",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = tokens.labelSecondary
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Inicio",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isHomeActive) tokens.accentSolid else tokens.labelPrimary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        if (isHomeActive) tokens.accentSolid.copy(alpha = 0.16f)
                                        else Color.Transparent
                                    )
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onOpenHome()
                                    }
                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                                    .testTag("app_switcher_open_home")
                            )
                            Text(
                                text = "Resumen",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = tokens.accentSolid,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onOpenOverview()
                                    }
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                                    .testTag("app_switcher_open_overview")
                            )
                        }
                    }

                    FluidMiniApp.entries.forEach { app ->
                        val isSelected = !isHomeActive && app == activeApp
                        val appAccent = app.accentForTheme(tokens.isDark, tokens.accentSolid)
                        val subtitle = when (app) {
                            FluidMiniApp.IDEAS -> "${summary.ideasPending} pendientes"
                            FluidMiniApp.FIT -> {
                                val liters = String.format(Locale.US, "%.1fL", summary.fitWaterMl / 1000.0)
                                val rDone = (if (summary.fitRoutineMorningDone) 1 else 0) + (if (summary.fitRoutineAfternoonDone) 1 else 0)
                                if (summary.fitFastingActive) {
                                    "Ayuno activo · $liters"
                                } else {
                                    "Rutina $rDone/2 · $liters"
                                }
                            }
                            FluidMiniApp.DCA -> buildString {
                                append(if (summary.dcaTotalUsd > 0) usdFmt.format(summary.dcaTotalUsd) else "Ledger Spot")
                                if (summary.dcaHasSampleData) append(" · Demo")
                            }
                            FluidMiniApp.HABITS -> if (summary.habitsTotal > 0) {
                                "${summary.habitsDoneToday}/${summary.habitsTotal} hoy"
                            } else {
                                app.shortDescription
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    if (isSelected) appAccent.copy(alpha = if (tokens.isDark) 0.22f else 0.12f)
                                    else Color.Transparent
                                )
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectApp(app)
                                }
                                .padding(horizontal = 10.dp, vertical = 10.dp)
                                .testTag("app_switcher_item_${app.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(appAccent.copy(alpha = if (isSelected) 0.95f else 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = app.icon,
                                    contentDescription = app.displayName,
                                    tint = if (isSelected) Color.White else appAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.labelSecondary
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Activa",
                                    tint = appAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
