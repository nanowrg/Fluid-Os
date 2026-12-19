package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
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
import com.example.data.model.IdeaFilterMode
import com.example.data.model.IdeaItem
import com.example.data.model.IdeaSortMode
import com.example.data.model.PriorityLevel
import com.example.data.model.ProjectAnalyticsItem
import com.example.data.model.ProjectCategory
import com.example.data.model.SubtaskItem
import com.example.ui.components.FluidCard
import com.example.ui.components.IdeaDetailBottomSheet
import com.example.ui.components.ProjectIdeaCard
import com.example.ui.components.projectIconForKey
import com.example.ui.theme.LocalFluidTokens
import com.example.ui.theme.ProjectAccentColors
import com.example.viewmodel.ActiveFocusSession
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
    onBack: () -> Unit,
    onEditProject: () -> Unit,
    onDeleteProject: () -> Unit,
    onSelectFilterMode: (IdeaFilterMode) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectSortMode: (IdeaSortMode) -> Unit,
    onCaptureInProject: (String) -> Unit,
    onToggleComplete: (IdeaItem) -> Unit,
    onToggleFocusTimer: (IdeaItem) -> Unit,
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
    var inspectedIdea by remember { mutableStateOf<IdeaItem?>(null) }
    var voiceUnavailable by remember { mutableStateOf(false) }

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

    val filteredIdeas by remember(projectIdeas, filterMode, searchQuery, sortMode, endOfTodayMillis) {
        derivedStateOf {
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

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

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
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Dicta una tarea para ${project.name}")
            }
            voiceLauncher.launch(intent)
        } catch (_: ActivityNotFoundException) {
            voiceUnavailable = true
        }
    }

    val submitCapture = {
        if (captureText.isNotBlank() && !isCapturing) {
            if (autoScheduleReminders && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            onCaptureInProject(captureText)
            captureText = ""
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("project_workspace_${project.id}"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Project Workspace Header
        item(key = "workspace_header") {
            FluidCard(
                modifier = Modifier.fillMaxWidth(),
                accentBorderColor = swatch.copy(alpha = 0.55f)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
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
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.testTag("workspace_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                    contentDescription = "Volver a proyectos"
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(swatch.copy(alpha = if (tokens.isDark) 0.18f else 0.12f), CircleShape)
                                    .border(1.dp, swatch.copy(alpha = 0.65f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = projectIconForKey(project.iconKey),
                                    contentDescription = null,
                                    tint = swatch,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = project.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (projectItem.daysSinceActivity == 0L) "Activo hoy" else "Hace ${projectItem.daysSinceActivity}d",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (projectItem.isAbandoned) tokens.warningColor else tokens.successColor
                                )
                            }
                        }

                        Row {
                            IconButton(onClick = onEditProject) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Editar proyecto",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(onClick = onDeleteProject) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Eliminar proyecto",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    if (project.description.isNotBlank()) {
                        Text(
                            text = project.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        WorkspaceStat("Pendientes", "${projectItem.pendingIdeas}")
                        WorkspaceStat("Hechas", "${projectItem.completedIdeas}")
                        WorkspaceStat("Foco", "${projectItem.totalMinutes}m")
                    }
                }
            }
        }

        // Quick Add Inside This Project
        item(key = "workspace_capture") {
            FluidCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = captureText,
                        onValueChange = { captureText = it },
                        placeholder = {
                            Text(
                                text = "Nueva tarea en ${project.name}…",
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        trailingIcon = {
                            IconButton(onClick = launchVoiceCapture) {
                                Icon(
                                    imageVector = Icons.Outlined.Mic,
                                    contentDescription = "Dictar tarea",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        },
                        singleLine = true,
                        shape = tokens.buttonShape,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { submitCapture() }),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("workspace_capture_input")
                    )

                    Button(
                        onClick = submitCapture,
                        enabled = captureText.isNotBlank() && !isCapturing,
                        shape = tokens.buttonShape,
                        contentPadding = PaddingValues(horizontal = 14.dp),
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
                                contentDescription = "Añadir tarea",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
            if (voiceUnavailable) {
                Text(
                    text = "El dictado por voz no está disponible en este dispositivo.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                )
            }
        }

        // Workspace Search, Status & Sort Controls
        item(key = "workspace_filters") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = {
                        Text(
                            text = "Buscar en ${project.name}…",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = "Buscar",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Limpiar búsqueda"
                                )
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IdeaFilterMode.entries.forEach { mode ->
                        FilterChip(
                            selected = filterMode == mode,
                            onClick = { onSelectFilterMode(mode) },
                            label = { Text(mode.label, style = MaterialTheme.typography.labelMedium) },
                            shape = tokens.chipShape,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }

                if (filterMode == IdeaFilterMode.TODAY && filteredIdeas.isNotEmpty()) {
                    val totalTodayMins = filteredIdeas.sumOf { it.estimatedMinutes }
                    Surface(
                        shape = tokens.chipShape,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (tokens.isAmoled) 0.35f else 0.7f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Hoy: ${filteredIdeas.size} ${if (filteredIdeas.size == 1) "tarea" else "tareas"} · ~$totalTodayMins min estimados",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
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
                        text = "Ordenar:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(end = 2.dp)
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

        // Tasks inside this project
        if (filteredIdeas.isEmpty()) {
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
                            modifier = Modifier.size(38.dp)
                        )
                        Text(
                            text = if (projectIdeas.isEmpty()) "Este proyecto aún no tiene tareas" else "No hay resultados con este filtro",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (projectIdeas.isEmpty()) {
                                "Añade una tarea arriba o mueve ideas desde tu bandeja editándolas."
                            } else {
                                "Cambia el filtro o la búsqueda para ver otras tareas del proyecto."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            itemsIndexed(items = filteredIdeas, key = { _, item -> item.id }) { _, idea ->
                val isFocusActive = activeFocus?.ideaId == idea.id
                ProjectIdeaCard(
                    idea = idea,
                    projectColorIndex = project.colorIndex.toInt(),
                    isFocusActive = isFocusActive,
                    focusElapsedSeconds = if (isFocusActive) activeFocus.elapsedSeconds else 0L,
                    isReclassifying = reclassifyingIdeaId == idea.id,
                    onToggleComplete = { onToggleComplete(idea) },
                    onToggleFocus = { onToggleFocusTimer(idea) },
                    onReclassify = { onReclassifyIdea(idea) },
                    onClick = { inspectedIdea = idea },
                    modifier = Modifier.animateItem()
                )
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
            }
        )
    }
}

@Composable
private fun WorkspaceStat(label: String, value: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 1.dp)
        )
    }
}
