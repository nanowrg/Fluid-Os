package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.IdeaAttachment
import com.example.data.model.IdeaItem
import com.example.data.model.PriorityLevel
import com.example.data.model.ProjectCategory
import com.example.data.model.SubtaskItem
import com.example.ui.theme.LocalFluidTokens
import java.io.File
import java.util.Calendar
import kotlin.math.roundToInt

private enum class EditCardSection {
    CATEGORY,
    NOTES_ATTACHMENTS,
    PRIORITY_TIME,
    DATE_REMINDER,
    SUBTASKS
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IdeaEditCardsContent(
    idea: IdeaItem,
    projects: List<ProjectCategory>,
    title: String,
    rawText: String,
    aiSummary: String,
    selectedProjectId: String,
    editedTags: List<String>,
    newTagText: String,
    score: Int,
    estMinutes: Int,
    reminderMsg: String,
    newSubtaskText: String,
    subtasks: List<SubtaskItem>,
    attachments: List<IdeaAttachment>,
    resolveAttachmentFile: (IdeaAttachment) -> File?,
    isBreakingDown: Boolean,
    isCleaningDraft: Boolean,
    onTitleChange: (String) -> Unit,
    onRawTextChange: (String) -> Unit,
    onAiSummaryChange: (String) -> Unit,
    onSelectProjectId: (String) -> Unit,
    onNewTagTextChange: (String) -> Unit,
    onAddTag: () -> Unit,
    onRemoveTag: (String) -> Unit,
    onScoreChange: (Int) -> Unit,
    onEstMinutesChange: (Int) -> Unit,
    onReminderMsgChange: (String) -> Unit,
    onNewSubtaskTextChange: (String) -> Unit,
    onAddSubtask: () -> Unit,
    onUpdateSubtasks: (List<SubtaskItem>) -> Unit,
    onGenerateSubtasks: () -> Unit,
    onCleanDraft: ((String, (String, String) -> Unit) -> Unit)?,
    onLaunchAttachPicker: () -> Unit,
    onOpenAttachment: (IdeaAttachment) -> Unit,
    onRemoveAttachment: (IdeaAttachment) -> Unit,
    onUpdateDueDate: (Long) -> Unit,
    onOpenDatePicker: () -> Unit,
    onScheduleReminder: (Int, String) -> Unit,
    onCancelReminder: () -> Unit,
    onAddMinutes: (Long) -> Unit,
    onReclassify: () -> Unit,
    onBackToPreview: () -> Unit,
    onSave: () -> Unit
) {
    val tokens = LocalFluidTokens.current
    val haptic = LocalHapticFeedback.current
    var expandedSection by remember(idea.id) { mutableStateOf<EditCardSection?>(null) }

    val toggleSection = { section: EditCardSection ->
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        expandedSection = if (expandedSection == section) null else section
    }

    val selectedProjectName = remember(selectedProjectId, projects) {
        projects.firstOrNull { it.id == selectedProjectId }?.name ?: "Sin categoría"
    }
    val derivedPriority = PriorityLevel.fromScore(score)
    val categorySummary = remember(selectedProjectName, editedTags) {
        if (editedTags.isEmpty()) selectedProjectName
        else "$selectedProjectName · ${editedTags.joinToString(" ") { "#$it" }}"
    }
    val notesSummary = remember(aiSummary, attachments.size) {
        buildList {
            if (aiSummary.isNotBlank()) add(aiSummary.take(40))
            if (attachments.isNotEmpty()) add("${attachments.size} ${if (attachments.size == 1) "adjunto" else "adjuntos"}")
        }.joinToString(" · ").ifBlank { "Sin notas ni archivos todavía" }
    }
    val dateSummary = remember(idea.dueAtMillis, idea.reminderEnabled, idea.reminderAtMillis) {
        buildList {
            if (idea.dueAtMillis > 0L) add("Vence ${formatShortDateEs(idea.dueAtMillis)}")
            if (idea.reminderEnabled && idea.reminderAtMillis > 0L) add("Rec. ${formatShortDateEs(idea.reminderAtMillis)}")
        }.joinToString(" · ").ifBlank { "Sin fecha límite (opcional)" }
    }
    val subtasksSummary = remember(subtasks) {
        if (subtasks.isEmpty()) "Sin pasos añadidos"
        else "${subtasks.count { it.done }}/${subtasks.size} completados"
    }

    val hasTitle = title.isNotBlank()

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 20.dp)
            .testTag("idea_edit_cards_container"),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header: back to preview + Gemini auto-classify
        item(key = "edit_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onBackToPreview,
                        modifier = Modifier.testTag("edit_back_to_preview")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Volver a vista previa"
                        )
                    }
                    Text(
                        text = if (selectedProjectId.isBlank()) "Editar idea" else "Editar tarea",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                IconButton(
                    onClick = onReclassify,
                    modifier = Modifier.testTag("edit_reclassify_gemini")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = "Sugerir categoría y prioridad con Gemini",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Primary focus input: Task / Idea name
        item(key = "edit_title_card") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = onTitleChange,
                    label = { Text("Nombre de la tarea o idea") },
                    placeholder = { Text("Escribe un título claro y breve…") },
                    maxLines = 3,
                    shape = tokens.buttonShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("idea_detail_title_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (hasTitle) {
                            "Toca cualquier tarjeta para ajustar detalles."
                        } else {
                            "Empieza por el nombre; todo lo demás tiene valores por defecto."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    if (onCleanDraft != null && (rawText.trim().length >= 10 || title.trim().length >= 10)) {
                        TextButton(
                            onClick = {
                                val source = rawText.ifBlank { title }
                                onCleanDraft(source) { cleanTitle, cleanSummary ->
                                    onTitleChange(cleanTitle)
                                    if (cleanSummary.isNotBlank()) onAiSummaryChange(cleanSummary)
                                }
                            },
                            enabled = !isCleaningDraft,
                            modifier = Modifier.testTag("detail_clean_draft_button")
                        ) {
                            if (isCleaningDraft) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Outlined.AutoAwesome, null, Modifier.size(15.dp))
                            }
                            Spacer(Modifier.width(4.dp))
                            Text("Ordenar IA", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        // Progressive Option Cards (only appear prominently once user has a title, or always accessible cleanly)
        item(key = "edit_card_category") {
            EditOptionCard(
                icon = Icons.AutoMirrored.Outlined.Label,
                title = "Categoría y etiquetas",
                summary = categorySummary,
                badge = if (hasTitle && selectedProjectId.isBlank() && expandedSection != EditCardSection.CATEGORY) "Sugerido" else null,
                isExpanded = expandedSection == EditCardSection.CATEGORY,
                onClick = { toggleSection(EditCardSection.CATEGORY) },
                modifier = Modifier.testTag("edit_card_category")
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedProjectId.isBlank(),
                        onClick = { onSelectProjectId("") },
                        label = { Text("Sin categoría") },
                        shape = tokens.chipShape
                    )
                    projects.forEach { proj ->
                        FilterChip(
                            selected = selectedProjectId == proj.id,
                            onClick = { onSelectProjectId(proj.id) },
                            label = { Text(proj.name) },
                            shape = tokens.chipShape
                        )
                    }
                }
                if (editedTags.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        editedTags.forEach { tag ->
                            InputChip(
                                selected = false,
                                onClick = { onRemoveTag(tag) },
                                label = { Text("#$tag") },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Quitar $tag",
                                        modifier = Modifier.size(14.dp)
                                    )
                                },
                                shape = tokens.chipShape
                            )
                        }
                    }
                }
                if (editedTags.size < 6) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = newTagText,
                            onValueChange = onNewTagTextChange,
                            placeholder = { Text("Añadir #etiqueta…") },
                            singleLine = true,
                            shape = tokens.buttonShape,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { onAddTag() }),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("idea_detail_tag_input")
                        )
                        IconButton(
                            onClick = onAddTag,
                            modifier = Modifier.testTag("idea_detail_add_tag_button")
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = "Añadir etiqueta", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }

        item(key = "edit_card_notes") {
            EditOptionCard(
                icon = Icons.Outlined.AttachFile,
                title = "Notas y adjuntos",
                summary = notesSummary,
                badge = null,
                isExpanded = expandedSection == EditCardSection.NOTES_ATTACHMENTS,
                onClick = { toggleSection(EditCardSection.NOTES_ATTACHMENTS) },
                modifier = Modifier.testTag("edit_card_notes")
            ) {
                OutlinedTextField(
                    value = aiSummary,
                    onValueChange = onAiSummaryChange,
                    label = { Text("Siguiente paso / Notas") },
                    maxLines = 4,
                    shape = tokens.buttonShape,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = rawText,
                    onValueChange = onRawTextChange,
                    label = { Text("Idea original") },
                    maxLines = 3,
                    shape = tokens.buttonShape,
                    modifier = Modifier.fillMaxWidth()
                )
                IdeaAttachmentsSection(
                    attachments = attachments,
                    resolveAttachmentFile = resolveAttachmentFile,
                    onAddAttachmentsClick = onLaunchAttachPicker,
                    onOpenAttachment = onOpenAttachment,
                    onRemoveAttachment = onRemoveAttachment
                )
            }
        }

        item(key = "edit_card_priority") {
            EditOptionCard(
                icon = Icons.Outlined.Flag,
                title = "Prioridad y duración",
                summary = "${derivedPriority.labelEs} ($score/100) · ~$estMinutes min",
                badge = null,
                isExpanded = expandedSection == EditCardSection.PRIORITY_TIME,
                onClick = { toggleSection(EditCardSection.PRIORITY_TIME) },
                modifier = Modifier.testTag("edit_card_priority")
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "Baja" to 25,
                        "Media" to 50,
                        "Alta" to 75,
                        "Urgente" to 92
                    ).forEach { (label, presetScore) ->
                        val selected = PriorityLevel.fromScore(score) == PriorityLevel.fromScore(presetScore)
                        FilterChip(
                            selected = selected,
                            onClick = { onScoreChange(presetScore) },
                            label = { Text(label) },
                            shape = tokens.chipShape,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }
                Slider(
                    value = score.toFloat(),
                    onValueChange = { onScoreChange(it.roundToInt().coerceIn(1, 100)) },
                    valueRange = 1f..100f
                )
                Text(
                    text = "Duración estimada",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(10, 20, 30, 45, 60).forEach { mins ->
                        FilterChip(
                            selected = estMinutes == mins,
                            onClick = { onEstMinutesChange(mins) },
                            label = { Text("${mins}m") },
                            shape = tokens.chipShape
                        )
                    }
                }
                Text(
                    text = "Registrar tiempo ya trabajado",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(10L, 25L, 45L).forEach { mins ->
                        OutlinedButton(
                            onClick = { onAddMinutes(mins) },
                            shape = tokens.buttonShape
                        ) { Text("+$mins min") }
                    }
                }
            }
        }

        item(key = "edit_card_date") {
            EditOptionCard(
                icon = Icons.Outlined.CalendarToday,
                title = "Fecha límite y recordatorio",
                summary = dateSummary,
                badge = null,
                isExpanded = expandedSection == EditCardSection.DATE_REMINDER,
                onClick = { toggleSection(EditCardSection.DATE_REMINDER) },
                modifier = Modifier.testTag("edit_card_date")
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val cal = Calendar.getInstance().apply {
                                set(Calendar.HOUR_OF_DAY, 19)
                                set(Calendar.MINUTE, 0)
                                set(Calendar.SECOND, 0)
                                set(Calendar.MILLISECOND, 0)
                            }
                            onUpdateDueDate(cal.timeInMillis)
                        },
                        shape = tokens.buttonShape
                    ) { Text("Hoy 19:00") }
                    OutlinedButton(
                        onClick = {
                            val cal = Calendar.getInstance().apply {
                                add(Calendar.DAY_OF_YEAR, 1)
                                set(Calendar.HOUR_OF_DAY, 18)
                                set(Calendar.MINUTE, 0)
                                set(Calendar.SECOND, 0)
                                set(Calendar.MILLISECOND, 0)
                            }
                            onUpdateDueDate(cal.timeInMillis)
                        },
                        shape = tokens.buttonShape
                    ) { Text("Mañana") }
                    OutlinedButton(
                        onClick = onOpenDatePicker,
                        shape = tokens.buttonShape,
                        modifier = Modifier.testTag("pick_due_date_button")
                    ) {
                        Icon(Icons.Outlined.CalendarToday, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Elegir fecha")
                    }
                    if (idea.dueAtMillis > 0L) {
                        TextButton(onClick = { onUpdateDueDate(0L) }) { Text("Quitar") }
                    }
                }

                OutlinedTextField(
                    value = reminderMsg,
                    onValueChange = onReminderMsgChange,
                    label = { Text("Mensaje del recordatorio") },
                    singleLine = true,
                    shape = tokens.buttonShape,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(15 to "15m", 60 to "1h", 240 to "4h", 1440 to "Mañana").forEach { (mins, label) ->
                        OutlinedButton(
                            onClick = { onScheduleReminder(mins, reminderMsg) },
                            shape = tokens.buttonShape
                        ) {
                            Icon(Icons.Outlined.NotificationsActive, null, Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(label)
                        }
                    }
                    if (idea.reminderEnabled) {
                        TextButton(onClick = onCancelReminder) {
                            Icon(Icons.Outlined.NotificationsOff, null, Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Desactivar")
                        }
                    }
                }
            }
        }

        item(key = "edit_card_subtasks") {
            EditOptionCard(
                icon = Icons.Outlined.Checklist,
                title = "Pasos / Subtareas",
                summary = subtasksSummary,
                badge = null,
                isExpanded = expandedSection == EditCardSection.SUBTASKS,
                onClick = { toggleSection(EditCardSection.SUBTASKS) },
                modifier = Modifier.testTag("edit_card_subtasks")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Divide tareas grandes en pasos simples",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = onGenerateSubtasks,
                        enabled = !isBreakingDown,
                        modifier = Modifier.testTag("ai_breakdown_button")
                    ) {
                        if (isBreakingDown) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Outlined.AutoAwesome, null, Modifier.size(15.dp))
                        }
                        Spacer(Modifier.width(4.dp))
                        Text("Dividir con IA")
                    }
                }

                subtasks.forEachIndexed { idx, step ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = step.done,
                            onCheckedChange = { checked ->
                                val updated = subtasks.toMutableList()
                                updated[idx] = step.copy(done = checked)
                                onUpdateSubtasks(updated)
                            }
                        )
                        Text(
                            text = step.text,
                            style = MaterialTheme.typography.bodyMedium,
                            textDecoration = if (step.done) TextDecoration.LineThrough else TextDecoration.None,
                            color = if (step.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                val updated = subtasks.toMutableList()
                                updated.removeAt(idx)
                                onUpdateSubtasks(updated)
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Quitar paso",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (subtasks.size < 12) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newSubtaskText,
                            onValueChange = onNewSubtaskTextChange,
                            placeholder = { Text("Agregar paso manual…") },
                            singleLine = true,
                            shape = tokens.buttonShape,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { onAddSubtask() }),
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onAddSubtask,
                            modifier = Modifier.testTag("add_subtask_button")
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = "Agregar paso", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }

        // Bottom Save / Back row
        item(key = "edit_save_bar") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onBackToPreview,
                    shape = tokens.buttonShape,
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("cancel_edit_idea_button")
                ) {
                    Text("Cancelar")
                }
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSave()
                    },
                    shape = tokens.buttonShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("save_idea_detail_button")
                ) {
                    Text("Guardar cambios", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun EditOptionCard(
    icon: ImageVector,
    title: String,
    summary: String,
    badge: String?,
    isExpanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val tokens = LocalFluidTokens.current
    Surface(
        shape = tokens.cardShape,
        color = if (isExpanded) {
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.9f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.62f)
        },
        border = BorderStroke(
            width = if (isExpanded) 1.3.dp else 1.dp,
            color = if (isExpanded) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            }
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Surface(
                onClick = onClick,
                color = androidx.compose.ui.graphics.Color.Transparent,
                modifier = Modifier.fillMaxWidth()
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
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(
                                if (isExpanded) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerHighest
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (isExpanded) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (badge != null) {
                                Text(
                                    text = badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                                        .padding(horizontal = 7.dp, vertical = 1.dp)
                                )
                            }
                        }
                        Text(
                            text = summary,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = if (isExpanded) "Contraer" else "Expandir",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    content()
                }
            }
        }
    }
}
