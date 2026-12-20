package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AttachmentKind
import com.example.data.model.IdeaAttachment
import com.example.data.model.isCodeOrPineExtension
import com.example.ui.theme.LocalFluidTokens

fun attachmentIcon(kind: AttachmentKind, extension: String = ""): ImageVector = when (kind) {
    AttachmentKind.IMAGE -> Icons.Outlined.Image
    AttachmentKind.VIDEO -> Icons.Outlined.VideoFile
    AttachmentKind.AUDIO -> Icons.Outlined.AudioFile
    AttachmentKind.PDF -> Icons.Outlined.PictureAsPdf
    AttachmentKind.TEXT -> if (isCodeOrPineExtension(extension)) Icons.Outlined.Code else Icons.Outlined.Description
    AttachmentKind.OTHER -> Icons.AutoMirrored.Outlined.InsertDriveFile
}

@Composable
fun PendingAttachmentsRow(
    items: List<Pair<String, () -> Unit>>,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    val tokens = LocalFluidTokens.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEach { (displayName, onRemove) ->
            Row(
                modifier = Modifier
                    .clip(tokens.chipShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer)
                    .padding(start = 10.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.AttachFile,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 140.dp)
                )
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Quitar $displayName",
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CompactAttachmentChipRow(
    attachments: List<IdeaAttachment>,
    onOpenAttachment: (IdeaAttachment) -> Unit,
    modifier: Modifier = Modifier,
    resolveAttachmentFile: (IdeaAttachment) -> java.io.File? = { null }
) {
    if (attachments.isEmpty()) return
    val tokens = LocalFluidTokens.current

    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        attachments.take(4).forEach { att ->
            Surface(
                onClick = { onOpenAttachment(att) },
                shape = tokens.chipShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (tokens.isAmoled) 0.55f else 0.85f),
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("attachment_chip_${att.id}")
            ) {
                Row(
                    modifier = Modifier.padding(start = 5.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (att.kind == AttachmentKind.IMAGE || att.kind == AttachmentKind.PDF) {
                        AttachmentThumbnailBox(
                            attachment = att,
                            file = resolveAttachmentFile(att),
                            size = 20.dp
                        )
                    } else {
                        Icon(
                            imageVector = attachmentIcon(att.kind, att.extension),
                            contentDescription = att.kind.labelEs,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = att.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 124.dp)
                    )
                }
            }
        }
        if (attachments.size > 4) {
            Text(
                text = "+${attachments.size - 4}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
fun IdeaAttachmentsSection(
    attachments: List<IdeaAttachment>,
    onAddAttachmentsClick: () -> Unit,
    onOpenAttachment: (IdeaAttachment) -> Unit,
    onRemoveAttachment: (IdeaAttachment) -> Unit,
    modifier: Modifier = Modifier,
    resolveAttachmentFile: (IdeaAttachment) -> java.io.File? = { null }
) {
    val tokens = LocalFluidTokens.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Adjuntos (${attachments.size})",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            OutlinedButton(
                onClick = onAddAttachmentsClick,
                shape = tokens.chipShape,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("detail_add_attachment_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.AttachFile,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("Adjuntar archivo")
            }
        }

        if (attachments.isEmpty()) {
            Text(
                text = "Agrega fotos, videos, PDF, audio MP3, Markdown, TXT o scripts Pine para abrirlos aquí mismo.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            attachments.forEach { att ->
                val resolvedFile = resolveAttachmentFile(att)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(tokens.buttonShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (tokens.isAmoled) 0.55f else 0.85f))
                        .border(
                            width = 0.8.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                            shape = tokens.buttonShape
                        )
                        .clickable { onOpenAttachment(att) }
                        .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
                        .testTag("detail_attachment_item_${att.id}"),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AttachmentThumbnailBox(
                                attachment = att,
                                file = resolvedFile,
                                size = 40.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = att.displayName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${att.kind.labelEs}${if (att.extension.isNotBlank()) " · .${att.extension}" else ""} · ${att.formattedSize}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        IconButton(
                            onClick = { onRemoveAttachment(att) },
                            modifier = Modifier.testTag("remove_attachment_${att.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Quitar adjunto ${att.displayName}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    if (att.kind == AttachmentKind.AUDIO && resolvedFile != null && resolvedFile.exists()) {
                        InlineAudioMiniPlayer(
                            file = resolvedFile,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 6.dp, bottom = 2.dp)
                        )
                    }
                }
            }
        }
    }
}
