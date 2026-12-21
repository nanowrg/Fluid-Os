package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.IdeaAttachment
import com.example.data.model.IdeaItem
import com.example.data.model.PriorityLevel
import com.example.data.model.ProjectCategory
import com.example.data.model.SubtaskItem
import com.example.data.model.UiState
import com.example.ui.components.AttachmentViewerDialog
import com.example.ui.components.CompactAttachmentChipRow
import com.example.ui.components.FluidCard
import com.example.ui.components.IdeaDetailBottomSheet
import com.example.ui.components.InboxTriageBottomSheet
import com.example.ui.components.LocalFluidContentPadding
import com.example.ui.components.PendingAttachmentsRow
import com.example.ui.components.formatShortDateEs
import com.example.ui.components.formatTimer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import com.example.ui.components.PostCaptureScheduleSheet
import com.example.ui.components.SageCircularProgressRing
import com.example.ui.components.SageGlassCircleButton
import com.example.ui.theme.LocalFluidTokens
import com.example.viewmodel.ActiveFocusSession
import com.example.viewmodel.AttachmentAnalysisUiState
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private const val CAPTURE_MODE_UNCATEGORIZED = ""

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IdeasScreen(
    ideasState: UiState<List<IdeaItem>>,
    projectsState: UiState<List<ProjectCategory>>,
    initialSharedText: String? = null,
    initialSharedUris: List<Uri> = emptyList(),
    openCaptureFocusTrigger: Long = 0L,
    openVoiceCaptureTrigger: Long = 0L,
    onSharedTextConsumed: () -> Unit = {},
    isCapturing: Boolean,
    isCleaningDraft: Boolean = false,
    breakingDownIdeaId: String? = null,
    isOnline: Boolean,
    autoScheduleReminders: Boolean,
    activeFocus: ActiveFocusSession?,
    onCaptureIdea: (String, String?, List<String>, List<Uri>, Long, Long) -> Unit,
    onCleanDraft: ((String, (String, String) -> Unit) -> Unit)? = null,
    onToggleComplete: (IdeaItem) -> Unit,
    onToggleFocusTimer: (IdeaItem) -> Unit,
    onReclassifyIdea: (IdeaItem) -> Unit,
    onGenerateSubtasks: (IdeaItem) -> Unit = {},
    onUpdateSubtasks: (IdeaItem, List<SubtaskItem>) -> Unit = { _, _ -> },
    onUpdateDueDate: (IdeaItem, Long) -> Unit = { _, _ -> },
    onMoveToProjectQuick: (IdeaItem, ProjectCategory) -> Unit = { _, _ -> },
    onSyncPendingOffline: () -> Unit,
    onUpdateIdeaManual: (IdeaItem, String, String, String, ProjectCategory?, PriorityLevel, Int, Int, List<String>) -> Unit,
    onScheduleReminder: (IdeaItem, Int, String) -> Unit,
    onCancelReminder: (IdeaItem) -> Unit,
    onAddManualMinutes: (IdeaItem, Long) -> Unit,
    onDeleteIdea: (IdeaItem) -> Unit,
    getRelatedIdeas: (IdeaItem) -> List<Pair<IdeaItem, String>> = { emptyList() },
    attachmentsByIdea: Map<String, List<IdeaAttachment>> = emptyMap(),
    inspectAttachmentName: (Uri) -> String = { it.lastPathSegment.orEmpty().ifBlank { "archivo" } },
    onAttachFilesToIdea: (String, List<Uri>) -> Unit = { _, _ -> },
    onRemoveAttachment: (String, String) -> Unit = { _, _ -> },
    resolveAttachmentFile: (IdeaAttachment) -> File? = { null },
    attachmentAnalysisState: AttachmentAnalysisUiState = AttachmentAnalysisUiState.Idle,
    onAnalyzeAttachment: (IdeaItem, IdeaAttachment, Boolean, Boolean) -> Unit = { _, _, _, _ -> },
    onClearAttachmentAnalysis: () -> Unit = {},
    onOpenSettings: () -> Unit = {}
) {
    val tokens = LocalFluidTokens.current
    val haptic = LocalHapticFeedback.current
    val captureFocusRequester = remember { FocusRequester() }
    var captureText by remember { mutableStateOf("") }
    var pendingUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var showTaggingPanel by remember { mutableStateOf(false) }
    // "" = sin categoría (default), null = auto Gemini, non-blank = project id
    var selectedCaptureProjectId by remember { mutableStateOf<String?>(CAPTURE_MODE_UNCATEGORIZED) }
    var captureTags by remember { mutableStateOf<List<String>>(emptyList()) }
    var newTagInput by remember { mutableStateOf("") }
    var showCompleted by remember { mutableStateOf(false) }
    var showOlderCompleted by remember { mutableStateOf(false) }
    var showTriageSheet by remember { mutableStateOf(false) }
    var inspectedIdea by remember { mutableStateOf<IdeaItem?>(null) }
    var viewingAttachment by remember { mutableStateOf<IdeaAttachment?>(null) }
    var viewingAttachmentOwner by remember { mutableStateOf<IdeaItem?>(null) }
    var voiceUnavailable by remember { mutableStateOf(false) }
    var pendingSchedulePreview by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(initialSharedText, initialSharedUris) {
        var consumed = false
        if (!initialSharedText.isNullOrBlank()) {
            captureText = initialSharedText
            consumed = true
        }
        if (initialSharedUris.isNotEmpty()) {
            pendingUris = (pendingUris + initialSharedUris).distinct().take(15)
            consumed = true
        }
        if (consumed) {
            onSharedTextConsumed()
            runCatching { captureFocusRequester.requestFocus() }
        }
    }

    LaunchedEffect(openCaptureFocusTrigger) {
        if (openCaptureFocusTrigger > 0L) {
            runCatching { captureFocusRequester.requestFocus() }
        }
    }

    val projects = (projectsState as? UiState.Success)?.data ?: emptyList()
    val allIdeas = (ideasState as? UiState.Success)?.data ?: emptyList()
    val nowMillis = remember(allIdeas.size) { System.currentTimeMillis() }

    // Strict separation: Ideas tab ONLY displays uncategorized ideas (projectId blank).
    val uncategorizedIdeas by remember(allIdeas) {
        derivedStateOf { allIdeas.filter { it.projectId.isBlank() } }
    }
    val pendingCount by remember(uncategorizedIdeas) {
        derivedStateOf { uncategorizedIdeas.count { !it.completed } }
    }
    val recentCompletedCount by remember(uncategorizedIdeas, nowMillis) {
        derivedStateOf { uncategorizedIdeas.count { it.completed && !it.isCompletedOlderThan(nowMillis) } }
    }
    val olderCompletedCount by remember(uncategorizedIdeas, nowMillis) {
        derivedStateOf { uncategorizedIdeas.count { it.isCompletedOlderThan(nowMillis) } }
    }
    val completedCount by remember(uncategorizedIdeas) {
        derivedStateOf { uncategorizedIdeas.count { it.completed } }
    }
    val pendingOfflineCount by remember(uncategorizedIdeas) {
        derivedStateOf { uncategorizedIdeas.count { it.aiPending && !it.completed } }
    }
    val visibleIdeas by remember(uncategorizedIdeas, showCompleted, showOlderCompleted, nowMillis) {
        derivedStateOf {
            uncategorizedIdeas
                .filter { idea ->
                    if (!showCompleted) {
                        !idea.completed
                    } else {
                        idea.completed && (showOlderCompleted || !idea.isCompletedOlderThan(nowMillis))
                    }
                }
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    val attachLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            pendingUris = (pendingUris + uris).distinct().take(15)
        }
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotEmpty()) {
                captureText = if (captureText.isBlank()) spoken else "$captureText $spoken"
            }
        }
    }

    val launchVoiceCapture = {
        try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-ES")
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Dicta tu idea rápida")
            }
            voiceLauncher.launch(intent)
        } catch (_: ActivityNotFoundException) {
            voiceUnavailable = true
        }
    }

    LaunchedEffect(openVoiceCaptureTrigger) {
        if (openVoiceCaptureTrigger > 0L) {
            launchVoiceCapture()
        }
    }

    val addCaptureTag = {
        val cleaned = newTagInput.trim().removePrefix("#").lowercase()
        if (cleaned.isNotEmpty() && cleaned !in captureTags && captureTags.size < 6) {
            captureTags = captureTags + cleaned
        }
        newTagInput = ""
    }

    val finalizeCapture: (Long, Long) -> Unit = { dueAtMillis, reminderAtMillis ->
        val effectiveText = pendingSchedulePreview ?: captureText.trim().ifBlank {
            pendingUris.firstOrNull()?.let { inspectAttachmentName(it) }.orEmpty()
        }
        if (effectiveText.isNotBlank() && !isCapturing) {
            if (reminderAtMillis > 0L && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            onCaptureIdea(effectiveText, selectedCaptureProjectId, captureTags, pendingUris, dueAtMillis, reminderAtMillis)
            pendingSchedulePreview = null
            captureText = ""
            pendingUris = emptyList()
            captureTags = emptyList()
            newTagInput = ""
            selectedCaptureProjectId = CAPTURE_MODE_UNCATEGORIZED
            showTaggingPanel = false
        }
    }

    val submitCapture = {
        if ((captureText.isNotBlank() || pendingUris.isNotEmpty()) && !isCapturing) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            val effectiveText = captureText.trim().ifBlank {
                inspectAttachmentName(pendingUris.first())
            }
            pendingSchedulePreview = effectiveText
        }
    }

    val tagButtonLabel = remember(selectedCaptureProjectId, captureTags, projects) {
        val projName = when {
            selectedCaptureProjectId == null -> "Auto IA"
            selectedCaptureProjectId!!.isNotBlank() ->
                projects.firstOrNull { it.id == selectedCaptureProjectId }?.name
            else -> null
        }
        when {
            projName != null && captureTags.isNotEmpty() -> "$projName · ${captureTags.size}"
            projName != null -> projName
            captureTags.isNotEmpty() -> "Etiquetar (${captureTags.size})"
            else -> "Etiquetar"
        }
    }

    val shellPadding = LocalFluidContentPadding.current
    val greetingText = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Buenos días"
            in 12..19 -> "Buenas tardes"
            else -> "Buenas noches"
        }
    }
    val todayDateLine = remember {
        SimpleDateFormat("EEEE, d 'de' MMMM", Locale.forLanguageTag("es-ES"))
            .format(Calendar.getInstance().time)
            .replaceFirstChar { it.titlecase(Locale.forLanguageTag("es-ES")) }
    }
    val totalUncategorized = uncategorizedIdeas.size
    val totalAllIdeas = allIdeas.size
    val totalAllCompleted = remember(allIdeas) { allIdeas.count { it.completed } }
    val completionRatio = if (totalAllIdeas > 0) totalAllCompleted.toFloat() / totalAllIdeas.toFloat() else 0f
    val inboxProgress = if (totalUncategorized > 0) completedCount.toFloat() / totalUncategorized.toFloat() else 0f
    val attachmentIdeasCount = remember(allIdeas, attachmentsByIdea) {
        allIdeas.count { !attachmentsByIdea[it.id].isNullOrEmpty() }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = shellPadding.calculateTopPadding() + 4.dp,
            bottom = shellPadding.calculateBottomPadding() + 18.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Editorial Greeting Header (mirrors reference Phone #1)
        item(key = "hero_greeting") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "$greetingText, tu mente en calma",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.heroTextColor
                )
                Text(
                    text = todayDateLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.heroSubTextColor
                )
            }
        }

        // Frosted Pill Quick Capture Card
        item(key = "quick_capture") {
            FluidCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = captureText,
                        onValueChange = { captureText = it },
                        placeholder = {
                            Text(
                                text = "Anota una idea rápida…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { attachLauncher.launch(arrayOf("*/*")) },
                                    modifier = Modifier.testTag("capture_attach_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.AttachFile,
                                        contentDescription = "Adjuntar fotos, videos, PDF o archivos",
                                        tint = if (pendingUris.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(
                                    onClick = launchVoiceCapture,
                                    modifier = Modifier.testTag("voice_capture_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Mic,
                                        contentDescription = "Dictar idea por voz",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        },
                        maxLines = 4,
                        shape = RoundedCornerShape(28.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = if (tokens.isDark) Color.White.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceContainerLow,
                            unfocusedContainerColor = if (tokens.isDark) Color.White.copy(alpha = 0.06f) else MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.8f),
                            focusedBorderColor = if (tokens.isDark) Color.White.copy(alpha = 0.34f) else tokens.accentSolid.copy(alpha = 0.50f),
                            unfocusedBorderColor = if (tokens.isDark) Color.White.copy(alpha = 0.14f) else tokens.accentSolid.copy(alpha = 0.14f)
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { submitCapture() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(captureFocusRequester)
                            .testTag("capture_input")
                    )

                    if (pendingUris.isNotEmpty()) {
                        PendingAttachmentsRow(
                            items = pendingUris.map { uri ->
                                inspectAttachmentName(uri) to { pendingUris = pendingUris - uri }
                            }
                        )
                    }

                    if (voiceUnavailable) {
                        Text(
                            text = "El dictado por voz no está disponible en este dispositivo.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val hasCustomLabeling = selectedCaptureProjectId != CAPTURE_MODE_UNCATEGORIZED || captureTags.isNotEmpty()
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { showTaggingPanel = !showTaggingPanel },
                                shape = tokens.chipShape,
                                border = if (showTaggingPanel || hasCustomLabeling) {
                                    BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary)
                                } else {
                                    BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("toggle_capture_tagging_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.Label,
                                    contentDescription = "Etiquetar o asignar proyecto",
                                    tint = if (showTaggingPanel || hasCustomLabeling) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = tagButtonLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (onCleanDraft != null && captureText.trim().length >= 15) {
                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onCleanDraft(captureText) { cleanTitle, cleanSummary ->
                                            captureText = if (cleanSummary.isNotBlank()) {
                                                "$cleanTitle\n$cleanSummary"
                                            } else {
                                                cleanTitle
                                            }
                                        }
                                    },
                                    enabled = !isCleaningDraft,
                                    modifier = Modifier.testTag("clean_capture_draft_button")
                                ) {
                                    if (isCleaningDraft) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Outlined.AutoAwesome,
                                            contentDescription = "Limpiar y ordenar texto con Gemini",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = submitCapture,
                            enabled = (captureText.isNotBlank() || pendingUris.isNotEmpty()) && !isCapturing,
                            shape = tokens.buttonShape,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("capture_submit_button")
                        ) {
                            if (isCapturing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = stringResource(R.string.capture_button),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.capture_button),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }

                    // Collapsible "Etiquetar" drawer — hidden by default to keep Ideas calm and minimal
                    AnimatedVisibility(visible = showTaggingPanel) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Destino al crear",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = selectedCaptureProjectId == CAPTURE_MODE_UNCATEGORIZED,
                                    onClick = { selectedCaptureProjectId = CAPTURE_MODE_UNCATEGORIZED },
                                    label = { Text("Sin categoría", style = MaterialTheme.typography.labelSmall) },
                                    shape = tokens.chipShape
                                )
                                FilterChip(
                                    selected = selectedCaptureProjectId == null,
                                    onClick = { selectedCaptureProjectId = null },
                                    label = { Text("Auto Gemini", style = MaterialTheme.typography.labelSmall) },
                                    shape = tokens.chipShape
                                )
                                projects.forEach { project ->
                                    FilterChip(
                                        selected = selectedCaptureProjectId == project.id,
                                        onClick = { selectedCaptureProjectId = project.id },
                                        label = {
                                            Text(
                                                text = project.name,
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        shape = tokens.chipShape
                                    )
                                }
                            }

                            if (captureTags.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    captureTags.forEach { tag ->
                                        InputChip(
                                            selected = false,
                                            onClick = { captureTags = captureTags - tag },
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

                            if (captureTags.size < 6) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    OutlinedTextField(
                                        value = newTagInput,
                                        onValueChange = { newTagInput = it },
                                        placeholder = { Text("Añadir #etiqueta…", style = MaterialTheme.typography.bodySmall) },
                                        singleLine = true,
                                        shape = tokens.buttonShape,
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                        keyboardActions = KeyboardActions(onDone = { addCaptureTag() }),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("capture_tag_input")
                                    )
                                    IconButton(onClick = addCaptureTag) {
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
                }
            }
        }

        // Horizontal Snapshot Stats Row (mirrors reference Phone #1 orange ring cards)
        item(key = "today_stats_strip") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Resumen de hoy",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.heroTextColor,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "stat_pending") {
                        FluidCard(modifier = Modifier.width(138.dp)) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Pendientes",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "$pendingCount",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (pendingCount == 0) "Libre" else "Bandeja",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (tokens.isDark) Color.White else tokens.onAccentSolid,
                                        modifier = Modifier
                                            .background(
                                                if (tokens.isDark) Color.White.copy(alpha = 0.14f) else tokens.accentSolid,
                                                RoundedCornerShape(50)
                                            )
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                    SageCircularProgressRing(
                                        progress = if (totalUncategorized > 0) pendingCount.toFloat() / totalUncategorized.toFloat() else 0f,
                                        size = 34.dp,
                                        strokeWidth = 3.8.dp,
                                        accentColor = tokens.ringAccentWarm
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Lightbulb,
                                            contentDescription = null,
                                            tint = tokens.ringAccentWarm,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item(key = "stat_progress") {
                        FluidCard(modifier = Modifier.width(138.dp)) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Progreso total",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${(completionRatio * 100).toInt()}%",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "$totalAllCompleted/$totalAllIdeas",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (tokens.isDark) Color.White else tokens.onAccentSolid,
                                        modifier = Modifier
                                            .background(
                                                if (tokens.isDark) Color.White.copy(alpha = 0.14f) else tokens.accentSolid,
                                                RoundedCornerShape(50)
                                            )
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                    SageCircularProgressRing(
                                        progress = completionRatio,
                                        size = 34.dp,
                                        strokeWidth = 3.8.dp,
                                        accentColor = tokens.successColor
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = tokens.successColor,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item(key = "stat_attachments") {
                        FluidCard(modifier = Modifier.width(138.dp)) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Con adjuntos",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "$attachmentIdeasCount",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Archivos",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (tokens.isDark) Color.White else tokens.onAccentSolid,
                                        modifier = Modifier
                                            .background(
                                                if (tokens.isDark) Color.White.copy(alpha = 0.14f) else tokens.accentSolid,
                                                RoundedCornerShape(50)
                                            )
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                    SageCircularProgressRing(
                                        progress = inboxProgress,
                                        size = 34.dp,
                                        strokeWidth = 3.8.dp,
                                        accentColor = tokens.ringAccentWarm
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.AttachFile,
                                            contentDescription = null,
                                            tint = tokens.ringAccentWarm,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Minimalist Inbox Header + Pending/Completed pill toggle
        item(key = "inbox_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Bandeja",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.heroTextColor
                    )
                    Text(
                        text = "Ideas sin categoría",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.heroSubTextColor
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (pendingCount > 0 && !showCompleted) {
                        SageGlassCircleButton(
                            icon = Icons.Outlined.Tune,
                            contentDescription = "Procesar bandeja rápidamente",
                            visualSize = 36.dp,
                            iconSize = 18.dp,
                            onClick = { showTriageSheet = true },
                            testTag = "open_inbox_triage_button"
                        )
                    }
                    if (pendingOfflineCount > 0 && isOnline) {
                        SageGlassCircleButton(
                            icon = Icons.Outlined.Refresh,
                            contentDescription = "Sincronizar $pendingOfflineCount offline con Gemini",
                            visualSize = 36.dp,
                            iconSize = 18.dp,
                            onClick = onSyncPendingOffline,
                            testTag = "sync_pending_ai_button"
                        )
                    }
                    FilterChip(
                        selected = !showCompleted,
                        onClick = { showCompleted = false },
                        label = { Text("Pendientes ($pendingCount)", style = MaterialTheme.typography.labelSmall) },
                        shape = tokens.chipShape,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("ideas_filter_pending")
                    )
                    FilterChip(
                        selected = showCompleted,
                        onClick = { showCompleted = true },
                        label = {
                            val shownCount = if (showOlderCompleted) completedCount else recentCompletedCount
                            Text("Hechas ($shownCount)", style = MaterialTheme.typography.labelSmall)
                        },
                        shape = tokens.chipShape,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("ideas_filter_completed")
                    )
                }
            }
        }

        // Feed State
        when (ideasState) {
            is UiState.Loading -> {
                item(key = "loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }
            is UiState.Error -> {
                item(key = "error") {
                    FluidCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        accentBorderColor = MaterialTheme.colorScheme.error
                    ) {
                        Text(
                            text = ideasState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
            is UiState.Success -> {
                if (visibleIdeas.isEmpty()) {
                    item(key = "empty") {
                        FluidCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Lightbulb,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    text = if (showCompleted) "Sin ideas completadas" else "Tu bandeja está limpia",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (showCompleted) {
                                        "Las ideas que marques como hechas aparecerán aquí."
                                    } else {
                                        "Anota cualquier idea rápida. Las que asignes a un proyecto viven en la pestaña Proyectos."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    itemsIndexed(
                        items = visibleIdeas,
                        key = { _, item -> item.id },
                        contentType = { _, _ -> "idea_card" }
                    ) { _, idea ->
                        val isFocusActive = activeFocus?.ideaId == idea.id
                        MinimalIdeaCard(
                            idea = idea,
                            nowMillis = nowMillis,
                            isFocusActive = isFocusActive,
                            focusElapsedSeconds = if (isFocusActive) activeFocus.displaySeconds else 0L,
                            attachments = attachmentsByIdea[idea.id].orEmpty(),
                            resolveAttachmentFile = resolveAttachmentFile,
                            onOpenAttachment = { att ->
                                viewingAttachmentOwner = idea
                                viewingAttachment = att
                                onClearAttachmentAnalysis()
                            },
                            onToggleComplete = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onToggleComplete(idea)
                            },
                            onToggleFocus = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleFocusTimer(idea)
                            },
                            onDelete = { onDeleteIdea(idea) },
                            onClick = { inspectedIdea = idea },
                            modifier = Modifier.animateItem()
                        )
                    }
                }

                if (showCompleted && olderCompletedCount > 0) {
                    item(key = "ideas_older_completed_toggle") {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            TextButton(
                                onClick = { showOlderCompleted = !showOlderCompleted },
                                modifier = Modifier.testTag("ideas_toggle_older_completed")
                            ) {
                                Text(
                                    text = if (showOlderCompleted) {
                                        "Ocultar anteriores (>3 días)"
                                    } else {
                                        "Ver $olderCompletedCount completadas anteriores (>3 días)"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    pendingSchedulePreview?.let { previewText ->
        PostCaptureScheduleSheet(
            ideaPreviewText = previewText,
            attachmentCount = pendingUris.size,
            onSkip = { finalizeCapture(0L, 0L) },
            onConfirm = { dueAt, reminderAt -> finalizeCapture(dueAt, reminderAt) },
            onDismiss = { pendingSchedulePreview = null }
        )
    }

    val currentInspected = inspectedIdea?.let { selected ->
        allIdeas.firstOrNull { it.id == selected.id } ?: selected
    }

    if (showTriageSheet) {
        val pendingInbox = remember(uncategorizedIdeas) {
            uncategorizedIdeas.filter { !it.completed }
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
        InboxTriageBottomSheet(
            ideas = pendingInbox,
            projects = projects,
            onCompleteIdea = onToggleComplete,
            onSetDueDate = onUpdateDueDate,
            onMoveToProject = onMoveToProjectQuick,
            onDismiss = { showTriageSheet = false }
        )
    }

    if (currentInspected != null) {
        val relatedIdeas = remember(currentInspected.id, allIdeas) {
            getRelatedIdeas(currentInspected)
        }
        IdeaDetailBottomSheet(
            idea = currentInspected,
            projects = projects,
            isBreakingDown = breakingDownIdeaId == currentInspected.id,
            relatedIdeas = relatedIdeas,
            onOpenRelatedIdea = { related -> inspectedIdea = related },
            attachments = attachmentsByIdea[currentInspected.id].orEmpty(),
            resolveAttachmentFile = resolveAttachmentFile,
            isCleaningDraft = isCleaningDraft,
            onCleanDraft = onCleanDraft,
            onAttachFiles = { uris -> onAttachFilesToIdea(currentInspected.id, uris) },
            onOpenAttachment = { att ->
                viewingAttachmentOwner = currentInspected
                viewingAttachment = att
                onClearAttachmentAnalysis()
            },
            onRemoveAttachment = { att -> onRemoveAttachment(currentInspected.id, att.id) },
            onDismiss = { inspectedIdea = null },
            onSaveManual = { title, raw, summary, project, priority, score, estMins, tags ->
                onUpdateIdeaManual(currentInspected, title, raw, summary, project, priority, score, estMins, tags)
                inspectedIdea = null
            },
            onGenerateSubtasks = { onGenerateSubtasks(currentInspected) },
            onUpdateSubtasks = { updated -> onUpdateSubtasks(currentInspected, updated) },
            onUpdateDueDate = { millis -> onUpdateDueDate(currentInspected, millis) },
            onScheduleReminder = { delayMins, msg ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                onScheduleReminder(currentInspected, delayMins, msg)
            },
            onCancelReminder = { onCancelReminder(currentInspected) },
            onAddMinutes = { mins -> onAddManualMinutes(currentInspected, mins) },
            onReclassify = { onReclassifyIdea(currentInspected) },
            onDelete = {
                onDeleteIdea(currentInspected)
                inspectedIdea = null
            },
            onToggleComplete = { onToggleComplete(currentInspected) },
            onStartOrStopFocus = { onToggleFocusTimer(currentInspected) },
            isFocusActive = activeFocus?.ideaId == currentInspected.id,
            focusDisplaySeconds = if (activeFocus?.ideaId == currentInspected.id) activeFocus.displaySeconds else 0L
        )
    }

    viewingAttachment?.let { att ->
        val owner = viewingAttachmentOwner?.let { orig -> allIdeas.firstOrNull { it.id == orig.id } ?: orig }
        val isLoadingAi = attachmentAnalysisState is AttachmentAnalysisUiState.Loading &&
            attachmentAnalysisState.attachmentId == att.id
        val aiResult = (attachmentAnalysisState as? AttachmentAnalysisUiState.Ready)
            ?.takeIf { it.attachmentId == att.id }?.message
        val aiError = (attachmentAnalysisState as? AttachmentAnalysisUiState.Error)
            ?.takeIf { it.attachmentId == att.id }?.message

        AttachmentViewerDialog(
            attachment = att,
            file = resolveAttachmentFile(att),
            canAnalyzeWithAi = owner != null,
            isAnalyzingAi = isLoadingAi,
            aiResultText = aiResult,
            aiErrorText = aiError,
            onSummarizeWithAi = owner?.let { target ->
                { onAnalyzeAttachment(target, att, true, false) }
            },
            onExtractTasksWithAi = owner?.let { target ->
                { onAnalyzeAttachment(target, att, false, true) }
            },
            onOpenSettings = onOpenSettings,
            onDismiss = {
                viewingAttachment = null
                viewingAttachmentOwner = null
                onClearAttachmentAnalysis()
            }
        )
    }
}

@Composable
private fun MinimalIdeaCard(
    idea: IdeaItem,
    nowMillis: Long,
    isFocusActive: Boolean,
    focusElapsedSeconds: Long,
    attachments: List<IdeaAttachment> = emptyList(),
    resolveAttachmentFile: (IdeaAttachment) -> File? = { null },
    onOpenAttachment: (IdeaAttachment) -> Unit = {},
    onToggleComplete: () -> Unit,
    onToggleFocus: () -> Unit,
    onDelete: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalFluidTokens.current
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
        label = "minimalIdeaCardBg"
    )

    FluidCard(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (idea.completed) 0.68f else 1f)
            .testTag("idea_card_${idea.id}"),
        containerColor = cardBg,
        accentBorderColor = if (isFocusActive) MaterialTheme.colorScheme.primary else null,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onToggleComplete,
                    modifier = Modifier.testTag("complete_idea_${idea.id}")
                ) {
                    Icon(
                        imageVector = if (idea.completed) Icons.Rounded.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                        contentDescription = if (idea.completed) "Marcar pendiente" else "Completar idea",
                        tint = if (idea.completed) tokens.successColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 4.dp, horizontal = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = idea.title.ifBlank { idea.rawText },
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        textDecoration = if (idea.completed) TextDecoration.LineThrough else TextDecoration.None,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    val metaParts = buildList {
                        add(if (idea.completed) "Hecha" else "Pendiente")
                        if (idea.dueAtMillis > 0L) {
                            val isOverdue = !idea.completed && idea.dueAtMillis < nowMillis
                            add((if (isOverdue) "Venció " else "Vence ") + formatShortDateEs(idea.dueAtMillis))
                        }
                        if (idea.reminderEnabled && idea.reminderAtMillis > 0L) {
                            add("Rec. ${formatShortDateEs(idea.reminderAtMillis)}")
                        }
                        if (idea.focusMinutesLogged > 0L) {
                            add("${idea.focusMinutesLogged} min")
                        }
                        if (attachments.isNotEmpty()) {
                            add("${attachments.size} ${if (attachments.size == 1) "adjunto" else "adjuntos"}")
                        }
                    }
                    Text(
                        text = metaParts.joinToString("  ·  "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!idea.completed) {
                        if (isFocusActive) {
                            Surface(
                                onClick = onToggleFocus,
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
                                onClick = onToggleFocus,
                                modifier = Modifier.testTag("focus_idea_${idea.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PlayArrow,
                                    contentDescription = "Iniciar foco",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_idea_${idea.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Eliminar idea",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            if (attachments.isNotEmpty()) {
                CompactAttachmentChipRow(
                    attachments = attachments,
                    resolveAttachmentFile = resolveAttachmentFile,
                    onOpenAttachment = onOpenAttachment,
                    modifier = Modifier.padding(start = 48.dp, end = 8.dp, bottom = 4.dp)
                )
            }
        }
    }
}
