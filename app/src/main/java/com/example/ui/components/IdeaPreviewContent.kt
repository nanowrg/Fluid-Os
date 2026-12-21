package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AttachmentKind
import com.example.data.model.IdeaAttachment
import com.example.data.model.IdeaItem
import com.example.data.model.SubtaskItem
import com.example.ui.theme.LocalFluidTokens
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IdeaPreviewContent(
    idea: IdeaItem,
    attachments: List<IdeaAttachment>,
    resolveAttachmentFile: (IdeaAttachment) -> File?,
    relatedIdeas: List<Pair<IdeaItem, String>>,
    isFocusActive: Boolean,
    focusDisplaySeconds: Long,
    onOpenAttachment: (IdeaAttachment) -> Unit,
    onOpenRelatedIdea: (IdeaItem) -> Unit,
    onUpdateSubtasks: (List<SubtaskItem>) -> Unit,
    onToggleComplete: (() -> Unit)?,
    onStartOrStopFocus: (() -> Unit)?,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val tokens = LocalFluidTokens.current
    val haptic = LocalHapticFeedback.current
    val subtasks = remember(idea.subtasks) { idea.parsedSubtasks }

    val visualAttachments = remember(attachments) {
        attachments.filter { it.kind == AttachmentKind.IMAGE || it.kind == AttachmentKind.PDF }
    }
    val audioAttachments = remember(attachments) {
        attachments.filter { it.kind == AttachmentKind.AUDIO }
    }
    val otherAttachments = remember(attachments) {
        attachments.filter {
            it.kind != AttachmentKind.IMAGE &&
                it.kind != AttachmentKind.PDF &&
                it.kind != AttachmentKind.AUDIO
        }
    }

    val isOverdue = !idea.completed && idea.dueAtMillis > 0L && idea.dueAtMillis < System.currentTimeMillis()
    val hasDistinctRawText = idea.rawText.isNotBlank() &&
        idea.rawText.trim() != idea.title.trim() &&
        idea.rawText.trim() != idea.aiSummary.trim()

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .testTag("idea_preview_container"),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Status & Project header pills + Delete icon
        item(key = "preview_top_badges") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    PreviewBadge(
                        icon = if (idea.completed) Icons.Rounded.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                        label = if (idea.completed) "Completada" else "Pendiente",
                        container = if (idea.completed) {
                            tokens.successColor.copy(alpha = 0.16f)
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = if (tokens.isAmoled) 0.55f else 0.85f)
                        },
                        contentColor = if (idea.completed) tokens.successColor else MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    PreviewBadge(
                        icon = Icons.Outlined.Folder,
                        label = idea.projectName.ifBlank { "Sin categoría" },
                        container = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.testTag("preview_delete_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Eliminar idea",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }

        // Main title & summary
        item(key = "preview_title") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = idea.title.ifBlank { idea.rawText.ifBlank { "Idea sin título" } },
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (idea.completed) TextDecoration.LineThrough else TextDecoration.None
                )

                if (idea.aiSummary.isNotBlank()) {
                    Text(
                        text = idea.aiSummary,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (hasDistinctRawText) {
                    Surface(
                        shape = tokens.buttonShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (tokens.isAmoled) 0.5f else 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "Nota original",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = idea.rawText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Metadata pills
        item(key = "preview_meta_chips") {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PreviewBadge(
                    icon = Icons.Outlined.Flag,
                    label = "${idea.priority.labelEs} (${idea.priorityScore.toInt()})",
                    container = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
                PreviewBadge(
                    icon = Icons.Outlined.Schedule,
                    label = if (idea.focusMinutesLogged > 0L) {
                        "${idea.focusMinutesLogged}/${idea.estimatedMinutes} min"
                    } else {
                        "~${idea.estimatedMinutes} min"
                    },
                    container = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
                if (idea.dueAtMillis > 0L) {
                    PreviewBadge(
                        icon = Icons.Outlined.CalendarToday,
                        label = (if (isOverdue) "Venció " else "Vence ") + formatShortDateEs(idea.dueAtMillis),
                        container = if (isOverdue) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        contentColor = if (isOverdue) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                }
                if (idea.reminderEnabled && idea.reminderAtMillis > 0L) {
                    PreviewBadge(
                        icon = Icons.Outlined.NotificationsActive,
                        label = "Rec. ${formatShortDateEs(idea.reminderAtMillis)}",
                        container = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                idea.tags.forEach { tag ->
                    PreviewBadge(
                        icon = null,
                        label = "#$tag",
                        container = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Prominent Attachment Previews
        if (attachments.isNotEmpty()) {
            item(key = "preview_attachments") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AttachFile,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Archivos adjuntos (${attachments.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    if (visualAttachments.isNotEmpty()) {
                        if (visualAttachments.size == 1) {
                            val att = visualAttachments.first()
                            LargeVisualAttachmentCard(
                                attachment = att,
                                file = resolveAttachmentFile(att),
                                onClick = { onOpenAttachment(att) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                visualAttachments.forEach { att ->
                                    LargeVisualAttachmentCard(
                                        attachment = att,
                                        file = resolveAttachmentFile(att),
                                        onClick = { onOpenAttachment(att) },
                                        modifier = Modifier.width(210.dp)
                                    )
                                }
                            }
                        }
                    }

                    audioAttachments.forEach { att ->
                        val file = resolveAttachmentFile(att)
                        Surface(
                            onClick = { onOpenAttachment(att) },
                            shape = tokens.cardShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (tokens.isAmoled) 0.58f else 0.78f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = attachmentIcon(att.kind, att.extension),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = att.displayName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "Abrir",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (file != null && file.exists()) {
                                    InlineAudioMiniPlayer(
                                        file = file,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }

                    otherAttachments.forEach { att ->
                        Surface(
                            onClick = { onOpenAttachment(att) },
                            shape = tokens.cardShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (tokens.isAmoled) 0.58f else 0.78f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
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
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = attachmentIcon(att.kind, att.extension),
                                        contentDescription = att.kind.labelEs,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = att.displayName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${att.kind.labelEs}${if (att.extension.isNotBlank()) " · .${att.extension}" else ""} · Tocar para ver",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Interactive Subtasks right inside preview
        if (subtasks.isNotEmpty()) {
            item(key = "preview_subtasks") {
                Surface(
                    shape = tokens.cardShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (tokens.isAmoled) 0.45f else 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Pasos (${subtasks.count { it.done }}/${subtasks.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                        subtasks.forEachIndexed { idx, step ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = step.done,
                                    onCheckedChange = { checked ->
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val updated = subtasks.toMutableList()
                                        updated[idx] = step.copy(done = checked)
                                        onUpdateSubtasks(updated)
                                    }
                                )
                                Text(
                                    text = step.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    textDecoration = if (step.done) TextDecoration.LineThrough else TextDecoration.None,
                                    color = if (step.done) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Related Synapses
        if (relatedIdeas.isNotEmpty()) {
            item(key = "preview_related") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Hub,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Sinapsis relacionadas (${relatedIdeas.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    relatedIdeas.forEach { (related, reason) ->
                        Surface(
                            onClick = { onOpenRelatedIdea(related) },
                            shape = tokens.buttonShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (tokens.isAmoled) 0.55f else 0.78f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = related.title.ifBlank { related.rawText.take(48) },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${related.projectName.ifBlank { "Ideas" }} · $reason",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Primary Actions: Completar / Focus / Editar
        item(key = "preview_actions") {
            Column(
                modifier = Modifier.padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onToggleComplete != null) {
                        OutlinedButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onToggleComplete()
                            },
                            shape = tokens.buttonShape,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("preview_complete_button")
                        ) {
                            Icon(
                                imageVector = if (idea.completed) Icons.Outlined.RadioButtonUnchecked else Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (idea.completed) "Reabrir" else "Completar",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (!idea.completed && onStartOrStopFocus != null) {
                        OutlinedButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onStartOrStopFocus()
                            },
                            shape = tokens.buttonShape,
                            colors = if (isFocusActive) {
                                ButtonDefaults.outlinedButtonColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                                )
                            } else {
                                ButtonDefaults.outlinedButtonColors()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("preview_focus_button")
                        ) {
                            Icon(
                                imageVector = if (isFocusActive) Icons.Outlined.Stop else Icons.Outlined.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isFocusActive) formatTimer(focusDisplaySeconds) else "Focus",
                                maxLines = 1
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onEditClick()
                    },
                    shape = tokens.buttonShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("preview_edit_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Editar", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun LargeVisualAttachmentCard(
    attachment: IdeaAttachment,
    file: File?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalFluidTokens.current
    var bitmap by remember(attachment.id, file?.absolutePath) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(file?.absolutePath, attachment.kind) {
        if (file != null && file.exists()) {
            bitmap = AttachmentThumbnailCache.getOrLoad(file, attachment.kind, maxDimPx = 480)
        }
    }

    Surface(
        onClick = onClick,
        shape = tokens.cardShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = modifier
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(156.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)),
                contentAlignment = Alignment.Center
            ) {
                val bmp = bitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = attachment.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                } else {
                    Icon(
                        imageVector = attachmentIcon(attachment.kind, attachment.extension),
                        contentDescription = attachment.kind.labelEs,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(42.dp)
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                ) {
                    Text(
                        text = if (attachment.kind == AttachmentKind.PDF) "PDF" else attachment.extension.uppercase().ifBlank { "IMG" },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = attachment.displayName,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Ver",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun PreviewBadge(
    icon: ImageVector?,
    label: String,
    container: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color
) {
    val tokens = LocalFluidTokens.current
    Surface(
        shape = tokens.chipShape,
        color = container
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
