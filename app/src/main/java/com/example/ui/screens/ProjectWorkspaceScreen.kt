package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.IdeaAttachment
import com.example.data.model.IdeaFilterMode
import com.example.data.model.IdeaItem
import com.example.data.model.IdeaSortMode
import com.example.data.model.PriorityLevel
import com.example.data.model.ProjectAnalyticsItem
import com.example.data.model.ProjectCategory
import com.example.data.model.SubtaskItem
import com.example.ui.components.AttachmentViewerDialog
import com.example.ui.components.FluidCard
import com.example.ui.components.IdeaDetailBottomSheet
import com.example.ui.components.LocalFluidContentPadding
import com.example.ui.components.PendingAttachmentsRow
import com.example.ui.components.PostCaptureScheduleSheet
import com.example.ui.components.ProjectIdeaCard
import com.example.ui.components.SageGlassCircleButton
import com.example.ui.components.formatTimer
import com.example.ui.theme.LocalFluidTokens
import com.example.ui.theme.ProjectAccentColors
import com.example.viewmodel.ActiveFocusSession
import com.example.viewmodel.AttachmentAnalysisUiState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import java.io.File
import java.util.Calendar

@Composable
fun ProjectWorkspaceScreen(
    projectItem: ProjectAnalyticsItem,
    allProjects: List<ProjectCategory>,
    allIdeas: List<IdeaItem>,
    filterMode: IdeaFilterMode,
    searchQuery: String,
    sortMode: IdeaSortMode,
    isCapturing: Boolean,
    reclassifyingIdeaId: String?,
    breakingDownIdeaId: String?,
    autoScheduleReminders: Boolean,
    activeFocus: ActiveFocusSession?,
    attachmentsByIdea: Map<String, List<IdeaAttachment>> = emptyMap(),
    inspectAttachmentName: (Uri) -> String = { it.lastPathSegment.orEmpty().ifBlank { "archivo" } },
    onAttachFilesToIdea: (String, List<Uri>) -> Unit = { _, _ -> },
    onRemoveAttachment: (String, String) -> Unit = { _, _ -> },
    resolveAttachmentFile: (IdeaAttachment) -> File? = { null },
    isCleaningDraft: Boolean = false,
    onCleanDraft: ((String, (String, String) -> Unit) -> Unit)? = null,
    attachmentAnalysisState: AttachmentAnalysisUiState = AttachmentAnalysisUiState.Idle,
    onAnalyzeAttachment: (IdeaItem, IdeaAttachment, Boolean, Boolean) -> Unit = { _, _, _, _ -> },
    onClearAttachmentAnalysis: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onBack: () -> Unit,
    onEditProject: () -> Unit,
    onDeleteProject: () -> Unit,
    onSelectFilterMode: (IdeaFilterMode) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectSortMode: (IdeaSortMode) -> Unit,
    onCaptureInProject: (String, List<Uri>, Long, Long) -> Unit,
    onToggleComplete: (IdeaItem) -> Unit,
    onToggleFocusTimer: (IdeaItem) -> Unit,
    onToggleProjectFocus: (ProjectCategory) -> Unit = {},
    onReclassifyIdea: (IdeaItem) -> Unit,
    onGenerateSubtasks: (IdeaItem) -> Unit,
    onUpdateSubtasks: (IdeaItem, List<SubtaskItem>) -> Unit,
    onUpdateDueDate: (IdeaItem, Long) -> Unit,
    onUpdateIdeaManual: (IdeaItem, String, String, String, ProjectCategory?, PriorityLevel, Int, Int, List<String>) -> Unit,
    onScheduleReminder: (IdeaItem, Int, String) -> Unit,
    onCancelReminder: (IdeaItem) -> Unit,
    onAddManualMinutes: (IdeaItem, Long) -> Unit,
    onDeleteIdea: (IdeaItem) -> Unit,
    getRelatedIdeas: (IdeaItem) -> List<Pair<IdeaItem, String>> = { emptyList() }
) {
    BackHandler(onBack = onBack)

    val tokens = LocalFluidTokens.current
    val project = projectItem.project
    val swatch = ProjectAccentColors[project.colorIndex.toInt().coerceIn(0, ProjectAccentColors.lastIndex)]

    var captureText by remember(project.id) { mutableStateOf("") }
    var pendingUris by remember(project.id) { mutableStateOf<List<Uri>>(emptyList()) }
    var showSearchControls by remember(project.id) { mutableStateOf(false) }
    var inspectedIdea by remember { mutableStateOf<IdeaItem?>(null) }
    var viewingAttachment by remember { mutableStateOf<IdeaAttachment?>(null) }
    var viewingAttachmentOwner by remember { mutableStateOf<IdeaItem?>(null) }
    var voiceUnavailable by remember { mutableStateOf(false) }
    var showOlderCompleted by remember(project.id) { mutableStateOf(false) }
    var pendingSchedulePreview by remember(project.id) { mutableStateOf<String?>(null) }
    val isProjectFocusActive = activeFocus?.isProjectSession == true && activeFocus.projectId == project.id
    val nowMillis = remember(allIdeas.size) { System.currentTimeMillis() }

    val todayKey = remember(allIdeas.size) {
        Calendar.getInstance().let { "${it.get(Calendar.YEAR)}-${it.get(Calendar.DAY_OF_YEAR)}" }
    }
    val endOfTodayMillis = remember(todayKey) {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
    }

    val projectIdeas by remember(allIdeas, project.id) {
        derivedStateOf { allIdeas.filter { it.projectId == project.id } }
    }

    val olderCompletedCount by remember(projectIdeas, nowMillis) {
        derivedStateOf { projectIdeas.count { it.isCompletedOlderThan(nowMillis) } }
    }

    // By default show pending ideas + completed ideas from the last 3 days.
    // Older completed ideas auto-hide behind a toggle unless user explicitly searches/filters.
    val visibleIdeas by remember(
        projectIdeas,
        showSearchControls,
        filterMode,
        searchQuery,
        sortMode,
        endOfTodayMillis,
        showOlderCompleted,
        nowMillis
    ) {
        derivedStateOf {
            if (!showSearchControls && searchQuery.isBlank()) {
                projectIdeas
                    .filter { showOlderCompleted || !it.isCompletedOlderThan(nowMillis) }
                    .sortedWith(
                        compareBy<IdeaItem> { it.completed }
                            .thenByDescending { it.createdAt?.seconds ?: 0L }
                    )
            } else {
                val q = searchQuery.trim().lowercase()
                val filtered = projectIdeas.filter { idea ->
                    val statusMatch = when (filterMode) {
                        IdeaFilterMode.TODAY -> !idea.completed && (
                            (idea.dueAtMillis in 1L..endOfTodayMillis) ||
                                (idea.reminderEnabled && idea.reminderAtMillis in 1L..endOfTodayMillis) ||
                                idea.priority == PriorityLevel.URGENT
                            )
                        IdeaFilterMode.PENDING -> !idea.completed
                        IdeaFilterMode.COMPLETED -> idea.completed
                        IdeaFilterMode.ALL -> true
                    }
                    val queryMatch = q.isEmpty() ||
                        idea.title.lowercase().contains(q) ||
                        idea.aiSummary.lowercase().contains(q) ||
                        idea.rawText.lowercase().contains(q) ||
                        idea.tags.any { it.lowercase().contains(q) }
                    statusMatch && queryMatch
                }
                when (sortMode) {
                    IdeaSortMode.PRIORITY -> filtered.sortedWith(
                        compareBy<IdeaItem> { it.completed }
                            .thenByDescending { it.priorityScore }
                            .thenByDescending { it.createdAt?.seconds ?: 0L }
                    )
                    IdeaSortMode.DUE_DATE -> filtered.sortedWith(
                        compareBy<IdeaItem> { it.completed }
                            .thenBy { if (it.dueAtMillis > 0L) it.dueAtMillis else Long.MAX_VALUE }
                            .thenByDescending { it.priorityScore }
                    )
                    IdeaSortMode.RECENT -> filtered.sortedWith(
                        compareBy<IdeaItem> { it.completed }
                            .thenByDescending { it.createdAt?.seconds ?: 0L }
                    )
                    IdeaSortMode.DURATION -> filtered.sortedWith(
                        compareBy<IdeaItem> { it.completed }
                            .thenBy { it.estimatedMinutes }
                            .thenByDescending { it.priorityScore }
                    )
                }
            }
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
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Dicta una idea para ${project.name}")
            }
            voiceLauncher.launch(intent)
        } catch (_: ActivityNotFoundException) {
            voiceUnavailable = true
        }
    }

    val finalizeCapture: (Long, Long) -> Unit = { dueAtMillis, reminderAtMillis ->
        val effectiveText = pendingSchedulePreview ?: captureText.trim().ifBlank {
            pendingUris.firstOrNull()?.let { inspectAttachmentName(it) }.orEmpty()
        }
        if (effectiveText.isNotBlank() && !isCapturing) {
            if (reminderAtMillis > 0L && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            onCaptureInProject(effectiveText, pendingUris, dueAtMillis, reminderAtMillis)
            pendingSchedulePreview = null
            captureText = ""
            pendingUris = emptyList()
        }
    }

    val submitCapture = {
        if ((captureText.isNotBlank() || pendingUris.isNotEmpty()) && !isCapturing) {
            val effectiveText = captureText.trim().ifBlank {
                inspectAttachmentName(pendingUris.first())
            }
            pendingSchedulePreview = effectiveText
        }
    }

    val shellPadding = LocalFluidContentPadding.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .testTag("project_workspace_${project.id}"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = shellPadding.calculateTopPadding() + 2.dp,
            bottom = shellPadding.calculateBottomPadding() + 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Minimal glass project header
        item(key = "workspace_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    SageGlassCircleButton(
                        icon = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Volver a proyectos",
                        visualSize = 38.dp,
                        iconSize = 18.dp,
                        onClick = onBack,
                        testTag = "workspace_back_button"
                    )
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(swatch, CircleShape)
                    )
                    Text(
                        text = project.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.heroTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Text(
                        text = "(${projectIdeas.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.heroSubTextColor
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = { onToggleProjectFocus(project) },
                        shape = tokens.chipShape,
                        color = if (isProjectFocusActive) MaterialTheme.colorScheme.error else tokens.accentSolid,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("workspace_project_focus_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isProjectFocusActive) Icons.Outlined.Stop else Icons.Outlined.PlayArrow,
                                contentDescription = if (isProjectFocusActive) "Detener focus del proyecto" else "Iniciar focus del proyecto",
                                tint = if (isProjectFocusActive) MaterialTheme.colorScheme.onError else tokens.onAccentSolid,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (isProjectFocusActive) {
                                    formatTimer(activeFocus.displaySeconds)
                                } else {
                                    "Focus"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isProjectFocusActive) MaterialTheme.colorScheme.onError else tokens.onAccentSolid
                            )
                        }
                    }
                    SageGlassCircleButton(
                        icon = Icons.Outlined.Search,
                        contentDescription = "Buscar o filtrar",
                        visualSize = 36.dp,
                        iconSize = 18.dp,
                        tint = if (showSearchControls) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        onClick = { showSearchControls = !showSearchControls },
                        testTag = "workspace_toggle_search_button"
                    )
                    SageGlassCircleButton(
                        icon = Icons.Outlined.Edit,
                        contentDescription = "Editar proyecto",
                        visualSize = 36.dp,
                        iconSize = 17.dp,
                        onClick = onEditProject
                    )
                    SageGlassCircleButton(
                        icon = Icons.Outlined.DeleteOutline,
                        contentDescription = "Eliminar proyecto",
                        visualSize = 36.dp,
                        iconSize = 17.dp,
                        tint = MaterialTheme.colorScheme.error,
                        onClick = onDeleteProject
                    )
                }
            }
        }

        if (isProjectFocusActive) {
            item(key = "workspace_active_project_focus") {
                FluidCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = tokens.accentSolid,
                    accentBorderColor = Color.White.copy(alpha = if (tokens.isDark) 0.18f else 0.25f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Focus en ${project.name} · ${activeFocus.mode.labelEs}",
                                style = MaterialTheme.typography.labelLarge,
                                color = tokens.onAccentSolid,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${formatTimer(activeFocus.displaySeconds)} · ${activeFocus.completedDuringSession} completadas en esta sesión",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.onAccentSolid.copy(alpha = 0.80f)
                            )
                        }
                        TextButton(onClick = { onToggleProjectFocus(project) }) {
                            Text("Terminar", color = tokens.ringAccentWarm)
                        }
                    }
                }
            }
        }

        // Collapsible search & filters (hidden by default for maximum focus)
        item(key = "workspace_search_collapsible") {
            AnimatedVisibility(visible = showSearchControls) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = { Text("Buscar en ${project.name}…", style = MaterialTheme.typography.bodyMedium) },
                        leadingIcon = {
                            Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchQueryChange("") }) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Limpiar búsqueda")
                                }
                            }
                        },
                        singleLine = true,
                        shape = tokens.buttonShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("workspace_search_input")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IdeaFilterMode.entries.forEach { mode ->
                            FilterChip(
                                selected = filterMode == mode,
                                onClick = { onSelectFilterMode(mode) },
                                label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
                                shape = tokens.chipShape,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Orden:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        IdeaSortMode.entries.forEach { mode ->
                            FilterChip(
                                selected = sortMode == mode,
                                onClick = { onSelectSortMode(mode) },
                                label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
                                shape = tokens.chipShape
                            )
                        }
                    }
                }
            }
        }

        // Compact quick-add idea bar inside the project with attach + voice
        item(key = "workspace_capture") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FluidCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = captureText,
                                onValueChange = { captureText = it },
                                placeholder = {
                                    Text(
                                        text = "Añadir idea a ${project.name}…",
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(28.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = if (tokens.isDark) Color.White.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceContainerLow,
                                    unfocusedContainerColor = if (tokens.isDark) Color.White.copy(alpha = 0.06f) else MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.8f),
                                    focusedBorderColor = if (tokens.isDark) Color.White.copy(alpha = 0.34f) else tokens.accentSolid.copy(alpha = 0.50f),
                                    unfocusedBorderColor = if (tokens.isDark) Color.White.copy(alpha = 0.14f) else tokens.accentSolid.copy(alpha = 0.14f)
                                ),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                keyboardActions = KeyboardActions(onSend = { submitCapture() }),
                                trailingIcon = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { attachLauncher.launch(arrayOf("*/*")) },
                                            modifier = Modifier.testTag("workspace_attach_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.AttachFile,
                                                contentDescription = "Adjuntar foto, video, PDF o archivo",
                                                tint = if (pendingUris.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        IconButton(onClick = launchVoiceCapture) {
                                            Icon(
                                                imageVector = Icons.Outlined.Mic,
                                                contentDescription = "Dictar idea",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("workspace_capture_input")
                            )

                            Button(
                                onClick = submitCapture,
                                enabled = (captureText.isNotBlank() || pendingUris.isNotEmpty()) && !isCapturing,
                                shape = tokens.buttonShape,
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("workspace_capture_submit")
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
                                        contentDescription = "Añadir idea",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        if (pendingUris.isNotEmpty()) {
                            PendingAttachmentsRow(
                                items = pendingUris.map { uri ->
                                    inspectAttachmentName(uri) to { pendingUris = pendingUris - uri }
                                }
                            )
                        }
                    }
                }

                if (voiceUnavailable) {
                    Text(
                        text = "El dictado por voz no está disponible en este dispositivo.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
            }
        }

        // Clean list of ONLY the ideas inside this project
        if (visibleIdeas.isEmpty()) {
            item(key = "workspace_empty") {
                FluidCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FolderOpen,
                            contentDescription = null,
                            tint = swatch,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = if (projectIdeas.isEmpty()) "Sin ideas en este proyecto" else "Sin resultados",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (projectIdeas.isEmpty()) {
                                "Escribe o adjunta archivos arriba para añadir tu primera idea."
                            } else {
                                "Ajusta el filtro o la búsqueda para ver otras ideas."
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
                contentType = { _, _ -> "project_idea_card" }
            ) { _, idea ->
                val isFocusActive = activeFocus?.ideaId == idea.id
                ProjectIdeaCard(
                    idea = idea,
                    projectColorIndex = project.colorIndex.toInt(),
                    isFocusActive = isFocusActive,
                    focusElapsedSeconds = if (isFocusActive) activeFocus.displaySeconds else 0L,
                    isReclassifying = reclassifyingIdeaId == idea.id,
                    attachments = attachmentsByIdea[idea.id].orEmpty(),
                    resolveAttachmentFile = resolveAttachmentFile,
                    onOpenAttachment = { att ->
                        viewingAttachmentOwner = idea
                        viewingAttachment = att
                        onClearAttachmentAnalysis()
                    },
                    onToggleComplete = { onToggleComplete(idea) },
                    onToggleFocus = { onToggleFocusTimer(idea) },
                    onReclassify = { onReclassifyIdea(idea) },
                    onClick = { inspectedIdea = idea },
                    modifier = Modifier.animateItem()
                )
            }
        }

        if (!showSearchControls && searchQuery.isBlank() && olderCompletedCount > 0) {
            item(key = "workspace_older_completed_toggle") {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TextButton(
                        onClick = { showOlderCompleted = !showOlderCompleted },
                        modifier = Modifier.testTag("workspace_toggle_older_completed")
                    ) {
                        Text(
                            text = if (showOlderCompleted) {
                                "Ocultar completadas anteriores (>3 días)"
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

    val currentInspected = inspectedIdea?.let { selected ->
        allIdeas.firstOrNull { it.id == selected.id } ?: selected
    }

    if (currentInspected != null) {
        val relatedIdeas = remember(currentInspected.id, allIdeas) {
            getRelatedIdeas(currentInspected)
        }
        IdeaDetailBottomSheet(
            idea = currentInspected,
            projects = allProjects,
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
            onSaveManual = { title, raw, summary, chosenProject, priority, score, estMins, tags ->
                onUpdateIdeaManual(currentInspected, title, raw, summary, chosenProject, priority, score, estMins, tags)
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

    pendingSchedulePreview?.let { previewText ->
        PostCaptureScheduleSheet(
            ideaPreviewText = previewText,
            attachmentCount = pendingUris.size,
            onSkip = { finalizeCapture(0L, 0L) },
            onConfirm = { dueAt, reminderAt -> finalizeCapture(dueAt, reminderAt) },
            onDismiss = { pendingSchedulePreview = null }
        )
    }
}
