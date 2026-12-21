package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.unit.dp
import com.example.data.model.IdeaAttachment
import com.example.data.model.IdeaItem
import com.example.data.model.PriorityLevel
import com.example.data.model.ProjectCategory
import com.example.data.model.SubtaskItem
import com.example.ui.theme.LocalFluidTokens
import java.io.File
import java.util.Calendar
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IdeaDetailBottomSheet(
    idea: IdeaItem,
    projects: List<ProjectCategory>,
    isBreakingDown: Boolean = false,
    relatedIdeas: List<Pair<IdeaItem, String>> = emptyList(),
    onOpenRelatedIdea: (IdeaItem) -> Unit = {},
    attachments: List<IdeaAttachment> = emptyList(),
    resolveAttachmentFile: (IdeaAttachment) -> File? = { null },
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
    onDelete: () -> Unit,
    onToggleComplete: (() -> Unit)? = null,
    onStartOrStopFocus: (() -> Unit)? = null,
    isFocusActive: Boolean = false,
    focusDisplaySeconds: Long = 0L,
    startInEditMode: Boolean = false
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val tokens = LocalFluidTokens.current

    var isEditing by remember(idea.id) { mutableStateOf(startInEditMode) }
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

    val addSubtaskAction = {
        val trimmed = newSubtaskText.trim()
        if (trimmed.isNotEmpty() && subtasks.size < 12) {
            onUpdateSubtasks(subtasks + SubtaskItem(trimmed, false))
            newSubtaskText = ""
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (tokens.isAmoled) {
            MaterialTheme.colorScheme.surfaceContainerLow
        } else {
            MaterialTheme.colorScheme.surface
        },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        AnimatedContent(
            targetState = isEditing,
            transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(160)) },
            label = "previewToEditTransition"
        ) { editing ->
            if (!editing) {
                IdeaPreviewContent(
                    idea = idea,
                    attachments = attachments,
                    resolveAttachmentFile = resolveAttachmentFile,
                    relatedIdeas = relatedIdeas,
                    isFocusActive = isFocusActive,
                    focusDisplaySeconds = focusDisplaySeconds,
                    onOpenAttachment = onOpenAttachment,
                    onOpenRelatedIdea = { related ->
                        isEditing = false
                        onOpenRelatedIdea(related)
                    },
                    onUpdateSubtasks = onUpdateSubtasks,
                    onToggleComplete = onToggleComplete,
                    onStartOrStopFocus = onStartOrStopFocus,
                    onEditClick = { isEditing = true },
                    onDeleteClick = onDelete
                )
            } else {
                IdeaEditCardsContent(
                    idea = idea,
                    projects = projects,
                    title = title,
                    rawText = rawText,
                    aiSummary = aiSummary,
                    selectedProjectId = selectedProjectId,
                    editedTags = editedTags,
                    newTagText = newTagText,
                    score = score,
                    estMinutes = estMinutes,
                    reminderMsg = reminderMsg,
                    newSubtaskText = newSubtaskText,
                    subtasks = subtasks,
                    attachments = attachments,
                    resolveAttachmentFile = resolveAttachmentFile,
                    isBreakingDown = isBreakingDown,
                    isCleaningDraft = isCleaningDraft,
                    onTitleChange = { title = it },
                    onRawTextChange = { rawText = it },
                    onAiSummaryChange = { aiSummary = it },
                    onSelectProjectId = { selectedProjectId = it },
                    onNewTagTextChange = { newTagText = it },
                    onAddTag = addTagAction,
                    onRemoveTag = { tag -> editedTags = editedTags - tag },
                    onScoreChange = { score = it },
                    onEstMinutesChange = { estMinutes = it },
                    onReminderMsgChange = { reminderMsg = it },
                    onNewSubtaskTextChange = { newSubtaskText = it },
                    onAddSubtask = addSubtaskAction,
                    onUpdateSubtasks = onUpdateSubtasks,
                    onGenerateSubtasks = onGenerateSubtasks,
                    onCleanDraft = onCleanDraft,
                    onLaunchAttachPicker = { attachPickerLauncher.launch(arrayOf("*/*")) },
                    onOpenAttachment = onOpenAttachment,
                    onRemoveAttachment = onRemoveAttachment,
                    onUpdateDueDate = onUpdateDueDate,
                    onOpenDatePicker = { showDatePicker = true },
                    onScheduleReminder = onScheduleReminder,
                    onCancelReminder = onCancelReminder,
                    onAddMinutes = onAddMinutes,
                    onReclassify = onReclassify,
                    onBackToPreview = { isEditing = false },
                    onSave = {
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
                    }
                )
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
    val safe = totalSeconds.coerceAtLeast(0L)
    val mins = safe / 60
    val secs = safe % 60
    return "%02d:%02d".format(mins, secs)
}
