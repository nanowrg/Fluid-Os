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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.data.model.IdeaAttachment
import com.example.data.model.IdeaItem
import com.example.ui.theme.LocalFluidTokens
import com.example.ui.theme.ProjectAccentColors
import java.io.File

/**
 * Calm, streamlined card for ideas inside a project workspace.
 * Shows the idea title cleanly with a compact status/date/reminder/duration/attachments line underneath.
 */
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
    val cardBg by animateColorAsState(
        targetValue = when {
            isFocusActive -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (tokens.isAmoled) 0.28f else 0.45f)
            idea.completed -> MaterialTheme.colorScheme.surfaceContainerLow
            tokens.isAmoled -> MaterialTheme.colorScheme.surfaceContainerLow
            else -> MaterialTheme.colorScheme.surface
        },
        animationSpec = spring(
            dampingRatio = tokens.springDamping,
            stiffness = tokens.springStiffness
        ),
        label = "projectIdeaCardBg"
    )

    val parsedSubtasks = remember(idea.subtasks) { idea.parsedSubtasks }
    val statusColor = if (idea.completed) tokens.successColor else MaterialTheme.colorScheme.onSurfaceVariant
    val isOverdue = !idea.completed && idea.dueAtMillis > 0L && idea.dueAtMillis < System.currentTimeMillis()
    val errorColor = MaterialTheme.colorScheme.error
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant

    val metadataLine = remember(
        idea.completed,
        idea.dueAtMillis,
        idea.reminderEnabled,
        idea.reminderAtMillis,
        idea.focusMinutesLogged,
        idea.estimatedMinutes,
        parsedSubtasks,
        attachments.size,
        statusColor,
        isOverdue,
        errorColor,
        mutedColor
    ) {
        buildAnnotatedString {
            withStyle(SpanStyle(color = statusColor)) {
                append(if (idea.completed) "Hecha" else "Pendiente")
            }

            if (idea.dueAtMillis > 0L) {
                append("  ·  ")
                withStyle(SpanStyle(color = if (isOverdue) errorColor else mutedColor)) {
                    append(if (isOverdue) "Venció " else "Vence ")
                    append(formatShortDateEs(idea.dueAtMillis))
                }
            }

            if (idea.reminderEnabled && idea.reminderAtMillis > 0L) {
                append("  ·  ")
                withStyle(SpanStyle(color = mutedColor)) {
                    append("Rec. ")
                    append(formatShortDateEs(idea.reminderAtMillis))
                }
            }

            val durationText = if (idea.focusMinutesLogged > 0L) {
                "${idea.focusMinutesLogged}/${idea.estimatedMinutes} min"
            } else {
                "${idea.estimatedMinutes} min"
            }
            append("  ·  ")
            withStyle(SpanStyle(color = mutedColor)) {
                append(durationText)
            }

            if (parsedSubtasks.isNotEmpty()) {
                val done = parsedSubtasks.count { it.done }
                append("  ·  ")
                withStyle(SpanStyle(color = mutedColor)) {
                    append("$done/${parsedSubtasks.size} pasos")
                }
            }

            if (attachments.isNotEmpty()) {
                append("  ·  ")
                withStyle(SpanStyle(color = mutedColor)) {
                    append("${attachments.size} ${if (attachments.size == 1) "adjunto" else "adjuntos"}")
                }
            }
        }
    }

    FluidCard(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (idea.completed) 0.7f else 1f)
            .testTag("project_idea_card_${idea.id}"),
        containerColor = cardBg,
        accentBorderColor = if (isFocusActive) MaterialTheme.colorScheme.primary else null,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 8.dp, top = 8.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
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
                        tint = if (idea.completed) tokens.successColor else swatch,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = idea.title.ifBlank { idea.rawText },
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        textDecoration = if (idea.completed) TextDecoration.LineThrough else TextDecoration.None,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = metadataLine,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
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
                                    .size(30.dp)
                                    .background(
                                        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f),
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PlayArrow,
                                    contentDescription = "Iniciar foco",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(17.dp)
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
                    modifier = Modifier.padding(start = 48.dp, end = 4.dp)
                )
            }
        }
    }
}
