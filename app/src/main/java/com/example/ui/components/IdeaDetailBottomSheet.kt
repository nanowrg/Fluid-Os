package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun IdeaDetailBottomSheet(
    idea: IdeaItem,
    projects: List<ProjectCategory>,
    isBreakingDown: Boolean = false,
    relatedIdeas: List<Pair<IdeaItem, String>> = emptyList(),
    onOpenRelatedIdea: (IdeaItem) -> Unit = {},
    attachments: List<IdeaAttachment> = emptyList(),
    resolveAttachmentFile: (IdeaAttachment) -> java.io.File? = { null },
    isCleaningDraft: Boolean = false,
    onCleanDraft: ((String, (String, String) -> Unit) -> Unit)? = null,
    onAttachFiles: (List<Uri>) -> Unit = {},
    onOpenAttachment: (IdeaAttachment) -> Unit = {},
    onRemoveAttachment: (IdeaAttachment) -> Unit = {},
    onDismiss: () -> Unit,
    onSaveManual: (String, String, String, ProjectCategory?, PriorityLevel, Int, Int, List<String>) -> Unit,
    onGenerateSubtasks: () -> Unit = {},
    onUpdateSubtasks: (List<SubtaskItem>) -> Unit = {},
    onUpdateDueDate: (Long) -> Unit = {},
    onScheduleReminder: (Int, String) -> Unit,
    onCancelReminder: () -> Unit,
    onAddMinutes: (Long) -> Unit,
    onReclassify: () -> Unit,
    onDelete: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val tokens = LocalFluidTokens.current

    var title by remember(idea.id, idea.title) { mutableStateOf(idea.title) }
    var rawText by remember(idea.id, idea.rawText) { mutableStateOf(idea.rawText) }
    var aiSummary by remember(idea.id, idea.aiSummary) { mutableStateOf(idea.aiSummary) }
    var selectedProjectId by remember(idea.id, idea.projectId) { mutableStateOf(idea.projectId) }
    var editedTags by remember(idea.id, idea.tags) { mutableStateOf(idea.tags) }
    var newTagText by remember(idea.id) { mutableStateOf("") }
    var score by remember(idea.id, idea.priorityScore) { mutableIntStateOf(idea.priorityScore.toInt()) }
    var estMinutes by remember(idea.id, idea.estimatedMinutes) { mutableIntStateOf(idea.estimatedMinutes.toInt()) }
    var reminderMsg by remember(idea.id, idea.reminderText) { mutableStateOf(idea.reminderText) }
    var newSubtaskText by remember(idea.id) { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    var pendingPickedDateMillis by remember { mutableStateOf<Long?>(null) }
    val subtasks = remember(idea.subtasks) { idea.parsedSubtasks }

    val attachPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            onAttachFiles(uris)
        }
    }

    val addTagAction = {
        val cleaned = newTagText.trim().removePrefix("#").lowercase()
        if (cleaned.isNotEmpty() && cleaned !in editedTags && editedTags.size < 6) {
            editedTags = editedTags + cleaned
        }
        newTagText = ""
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (tokens.isAmoled) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (idea.projectId.isBlank()) "Editar idea" else "Detalle de tarea",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row {
                        IconButton(onClick = onReclassify) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = "Analizar con Gemini",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = onDelete) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Eliminar idea",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Título") },
                    singleLine = true,
                    shape = tokens.buttonShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("idea_detail_title_input")
                )
            }

            item {
                OutlinedTextField(
                    value = rawText,
                    onValueChange = { rawText = it },
                    label = { Text("Idea original") },
                    maxLines = 4,
                    shape = tokens.buttonShape,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = aiSummary,
                        onValueChange = { aiSummary = it },
                        label = { Text("Siguiente paso / Notas") },
                        maxLines = 4,
                        shape = tokens.buttonShape,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (onCleanDraft != null && (rawText.trim().length >= 10 || title.trim().length >= 10)) {
                        TextButton(
                            onClick = {
                                val source = rawText.ifBlank { title }
                                onCleanDraft(source) { cleanTitle, cleanSummary ->
                                    title = cleanTitle
                                    if (cleanSummary.isNotBlank()) aiSummary = cleanSummary
                                }
                            },
                            enabled = !isCleaningDraft,
                            modifier = Modifier.testTag("detail_clean_draft_button")
                        ) {
                            if (isCleaningDraft) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Text("Ordenar texto con Gemini")
                        }
                    }
                }
            }

            item(key = "idea_attachments_section") {
                IdeaAttachmentsSection(
                    attachments = attachments,
                    resolveAttachmentFile = resolveAttachmentFile,
                    onAddAttachmentsClick = { attachPickerLauncher.launch(arrayOf("*/*")) },
                    onOpenAttachment = onOpenAttachment,
                    onRemoveAttachment = onRemoveAttachment
                )
            }

            // Etiquetar: Proyecto asignado + etiquetas
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Etiquetar · Proyecto asignado",
                        style = MaterialTheme.typography.labelLarge
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = selectedProjectId.isBlank(),
                            onClick = { selectedProjectId = "" },
                            label = { Text("Sin categoría") },
                            shape = tokens.chipShape
                        )
                        projects.forEach { proj ->
                            FilterChip(
                                selected = selectedProjectId == proj.id,
                                onClick = { selectedProjectId = proj.id },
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
                                    onClick = { editedTags = editedTags - tag },
                                    label = { Text("#$tag") },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = "Quitar etiqueta $tag",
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
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = newTagText,
                                onValueChange = { newTagText = it },
                                placeholder = { Text("Añadir #etiqueta…") },
                                singleLine = true,
                                shape = tokens.buttonShape,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = { addTagAction() }),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("idea_detail_tag_input")
                            )
                            IconButton(
                                onClick = addTagAction,
                                modifier = Modifier.testTag("idea_detail_add_tag_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = "Añadir etiqueta",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            item {
                val derivedLevel = PriorityLevel.fromScore(score)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Prioridad: ${derivedLevel.labelEs} ($score/100)",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text("Est: $estMinutes min", style = MaterialTheme.typography.labelMedium)
                    }
                    Slider(
                        value = score.toFloat(),
                        onValueChange = { score = it.roundToInt().coerceIn(1, 100) },
                        valueRange = 1f..100f
                    )
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Pasos / Subtareas (${subtasks.count { it.done }}/${subtasks.size})",
                            style = MaterialTheme.typography.labelLarge
                        )
                        TextButton(
                            onClick = onGenerateSubtasks,
                            enabled = !isBreakingDown,
                            modifier = Modifier.testTag("ai_breakdown_button")
                        ) {
                            if (isBreakingDown) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Outlined.AutoAwesome, null, Modifier.size(16.dp))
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
                                onValueChange = { newSubtaskText = it },
                                placeholder = { Text("Agregar paso manual…") },
                                singleLine = true,
                                shape = tokens.buttonShape,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    val trimmed = newSubtaskText.trim()
                                    if (trimmed.isNotEmpty()) {
                                        onUpdateSubtasks(subtasks + SubtaskItem(trimmed, false))
                                        newSubtaskText = ""
                                    }
                                },
                                modifier = Modifier.testTag("add_subtask_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = "Agregar paso",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (idea.dueAtMillis > 0L) "Fecha límite: ${formatFullDateEs(idea.dueAtMillis)}" else "Fecha límite: sin definir",
                        style = MaterialTheme.typography.labelLarge
                    )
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
                            onClick = { showDatePicker = true },
                            shape = tokens.buttonShape,
                            modifier = Modifier.testTag("pick_due_date_button")
                        ) {
                            Icon(Icons.Outlined.CalendarToday, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Elegir fecha")
                        }
                        if (idea.dueAtMillis > 0L) {
                            TextButton(onClick = { onUpdateDueDate(0L) }) {
                                Text("Quitar")
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Registrar tiempo rápido", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(10L, 25L, 45L).forEach { mins ->
                            OutlinedButton(
                                onClick = { onAddMinutes(mins) },
                                shape = tokens.buttonShape
                            ) {
                                Text("+$mins min")
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Recordatorio contextual", style = MaterialTheme.typography.labelLarge)
                    OutlinedTextField(
                        value = reminderMsg,
                        onValueChange = { reminderMsg = it },
                        label = { Text("Mensaje de recordatorio") },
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
                                Icon(Icons.Outlined.NotificationsActive, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(label)
                            }
                        }
                        if (idea.reminderEnabled) {
                            TextButton(onClick = onCancelReminder) {
                                Icon(Icons.Outlined.NotificationsOff, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Desactivar")
                            }
                        }
                    }
                }
            }

            if (relatedIdeas.isNotEmpty()) {
                item(key = "related_synapses") {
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
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        relatedIdeas.forEach { (related, reason) ->
                            Surface(
                                onClick = { onOpenRelatedIdea(related) },
                                shape = tokens.buttonShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (tokens.isAmoled) 0.6f else 0.85f),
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

            item {
                Button(
                    onClick = {
                        val chosenProj = projects.firstOrNull { it.id == selectedProjectId }
                        onSaveManual(
                            title,
                            rawText,
                            aiSummary,
                            chosenProj,
                            PriorityLevel.fromScore(score),
                            score,
                            estMinutes,
                            editedTags
                        )
                    },
                    shape = tokens.buttonShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("save_idea_detail_button")
                ) {
                    Text("Guardar cambios", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = idea.dueAtMillis.takeIf { it > 0L } ?: System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val utcMillis = datePickerState.selectedDateMillis
                        showDatePicker = false
                        if (utcMillis != null) {
                            // Convert UTC date selection into local midnight to prevent off-by-one day shifts.
                            val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                                timeInMillis = utcMillis
                            }
                            val localCal = Calendar.getInstance().apply {
                                set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
                                set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
                                set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
                                set(Calendar.HOUR_OF_DAY, 18)
                                set(Calendar.MINUTE, 0)
                                set(Calendar.SECOND, 0)
                                set(Calendar.MILLISECOND, 0)
                            }
                            pendingPickedDateMillis = localCal.timeInMillis
                        }
                    }
                ) { Text("Siguiente") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancelar") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    pendingPickedDateMillis?.let { baseDateMillis ->
        val timeState = rememberTimePickerState(initialHour = 18, initialMinute = 0, is24Hour = true)
        AlertDialog(
            onDismissRequest = { pendingPickedDateMillis = null },
            title = { Text("Elegir hora límite") },
            text = {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TimePicker(state = timeState)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val cal = Calendar.getInstance().apply {
                            timeInMillis = baseDateMillis
                            set(Calendar.HOUR_OF_DAY, timeState.hour)
                            set(Calendar.MINUTE, timeState.minute)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }
                        onUpdateDueDate(cal.timeInMillis)
                        pendingPickedDateMillis = null
                    }
                ) { Text("Guardar fecha") }
            },
            dismissButton = {
                TextButton(onClick = { pendingPickedDateMillis = null }) { Text("Cancelar") }
            }
        )
    }
}

fun formatTimer(totalSeconds: Long): String {
    val mins = totalSeconds / 60
    val secs = totalSeconds % 60
    return "%02d:%02d".format(mins, secs)
}
