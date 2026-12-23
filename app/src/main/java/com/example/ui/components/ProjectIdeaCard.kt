package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.model.IdeaAttachment
import com.example.data.model.IdeaItem
import com.example.ui.theme.LocalFluidTokens
import com.example.ui.theme.ProjectAccentColors
import java.io.File

/**
 * Visual card for ideas inside a project workspace with accent rail, full untruncated title,
 * icon metadata chips, and an inline subtask progress bar.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProjectIdeaCard(
    idea: IdeaItem,
    projectColorIndex: Int,
    isFocusActive: Boolean,
    focusElapsedSeconds: Long,
    isReclassifying: Boolean = false,
    attachments: List<IdeaAttachment> = emptyList(),
    resolveAttachmentFile: (IdeaAttachment) -> File? = { null },
    onOpenAttachment: (IdeaAttachment) -> Unit = {},
    onToggleComplete: () -> Unit,
    onToggleFocus: () -> Unit,
    onReclassify: () -> Unit = {},
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalFluidTokens.current
    val haptic = LocalHapticFeedback.current
    val swatch = ProjectAccentColors[projectColorIndex.coerceIn(0, ProjectAccentColors.lastIndex)]
    val accent = if (idea.completed) tokens.successColor else swatch
    val cardBg by animateColorAsState(
        targetValue = when {
            isFocusActive -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            idea.completed -> MaterialTheme.colorScheme.surfaceContainerLow
            else -> MaterialTheme.colorScheme.surface
        },
        animationSpec = spring(
            dampingRatio = tokens.springDamping,
            stiffness = tokens.springStiffness
        ),
        label = "projectIdeaCardBg"
    )

    val parsedSubtasks = remember(idea.subtasks) { idea.parsedSubtasks }
    val doneSubtasks = remember(parsedSubtasks) { parsedSubtasks.count { it.done } }
    val isOverdue = !idea.completed && idea.dueAtMillis > 0L && idea.dueAtMillis < System.currentTimeMillis()
    val focusPulse = if (isFocusActive) {
        rememberSubtlePulse(minScale = 0.45f, maxScale = 1.0f, durationMillis = 1500, label = "projFocusPulse")
    } else 1f
    val durationText = if (idea.focusMinutesLogged > 0L) {
        "${idea.focusMinutesLogged}/${idea.estimatedMinutes} min"
    } else {
        "${idea.estimatedMinutes} min"
    }

    FluidCard(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (idea.completed) 0.72f else 1f)
            .testTag("project_idea_card_${idea.id}"),
        containerColor = cardBg,
        accentBorderColor = if (isFocusActive) MaterialTheme.colorScheme.primary.copy(alpha = focusPulse) else null,
        accentTintColor = if (!idea.completed) swatch.copy(alpha = if (tokens.isDark) 0.11f else 0.06f) else null,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 8.dp, top = 11.dp, bottom = 11.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CardLeadingAccentBar(color = accent)

                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onToggleComplete()
                    },
                    modifier = Modifier.testTag("complete_idea_${idea.id}")
                ) {
                    Icon(
                        imageVector = if (idea.completed) Icons.Rounded.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                        contentDescription = if (idea.completed) "Marcar pendiente" else "Completar idea",
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Text(
                        text = idea.title.ifBlank { idea.rawText },
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface,
                        textDecoration = if (idea.completed) TextDecoration.LineThrough else TextDecoration.None
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (idea.completed) {
                            CardMetaChip(
                                text = "Hecha",
                                icon = Icons.Rounded.CheckCircle,
                                tint = tokens.successColor,
                                containerColor = tokens.successColor.copy(alpha = 0.12f),
                                borderColor = tokens.successColor.copy(alpha = 0.28f)
                            )
                        }

                        if (idea.dueAtMillis > 0L) {
                            val dueTint = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                            CardMetaChip(
                                text = (if (isOverdue) "Venció " else "") + formatShortDateEs(idea.dueAtMillis),
                                icon = Icons.Outlined.CalendarToday,
                                tint = dueTint,
                                containerColor = if (isOverdue) MaterialTheme.colorScheme.error.copy(alpha = 0.12f) else null,
                                borderColor = if (isOverdue) MaterialTheme.colorScheme.error.copy(alpha = 0.30f) else null
                            )
                        }

                        if (idea.reminderEnabled && idea.reminderAtMillis > 0L) {
                            CardMetaChip(
                                text = formatShortDateEs(idea.reminderAtMillis),
                                icon = Icons.Outlined.NotificationsActive,
                                tint = tokens.accentSolid
                            )
                        }

                        CardMetaChip(
                            text = durationText,
                            icon = Icons.Outlined.Schedule
                        )

                        if (parsedSubtasks.isNotEmpty()) {
                            CardMetaChip(
                                text = "$doneSubtasks/${parsedSubtasks.size}",
                                icon = Icons.Outlined.CheckCircleOutline,
                                tint = if (doneSubtasks == parsedSubtasks.size) tokens.successColor else swatch
                            )
                        }

                        if (attachments.isNotEmpty()) {
                            CardMetaChip(
                                text = "${attachments.size}",
                                icon = Icons.Outlined.AttachFile
                            )
                        }
                    }

                    if (parsedSubtasks.isNotEmpty()) {
                        CardProgressTrack(
                            progress = doneSubtasks.toFloat() / parsedSubtasks.size.toFloat(),
                            accentColor = if (doneSubtasks == parsedSubtasks.size) tokens.successColor else swatch,
                            heightDp = 4
                        )
                    }
                }

                if (!idea.completed) {
                    if (isFocusActive) {
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleFocus()
                            },
                            shape = tokens.chipShape,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("focus_idea_${idea.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PulsingHaloDot(
                                    color = MaterialTheme.colorScheme.onError,
                                    dotSize = 5.dp,
                                    haloSize = 11.dp,
                                    durationMillis = 1200
                                )
                                Icon(
                                    imageVector = Icons.Outlined.Stop,
                                    contentDescription = "Detener foco",
                                    tint = MaterialTheme.colorScheme.onError,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = formatTimer(focusElapsedSeconds),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onError
                                )
                            }
                        }
                    } else {
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleFocus()
                            },
                            modifier = Modifier.testTag("focus_idea_${idea.id}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(
                                        swatch.copy(alpha = if (tokens.isDark) 0.18f else 0.11f),
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PlayArrow,
                                    contentDescription = "Iniciar foco",
                                    tint = swatch,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (attachments.isNotEmpty()) {
                CompactAttachmentChipRow(
                    attachments = attachments,
                    resolveAttachmentFile = resolveAttachmentFile,
                    onOpenAttachment = onOpenAttachment,
                    modifier = Modifier.padding(start = 52.dp, end = 4.dp)
                )
            }
        }
    }
}
