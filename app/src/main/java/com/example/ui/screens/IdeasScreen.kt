package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.IdeaFilterMode
import com.example.data.model.IdeaItem
import com.example.data.model.PriorityLevel
import com.example.data.model.ProjectCategory
import com.example.data.model.UiState
import com.example.ui.components.FluidCard
import com.example.ui.components.FluidSectionDivider
import com.example.ui.components.PriorityBadge
import com.example.ui.components.ProjectPill
import com.example.ui.components.ThemeAccentBar
import com.example.ui.theme.FluidThemeStyle
import com.example.ui.theme.LocalFluidTokens
import com.example.ui.theme.ProjectAccentColors
import com.example.viewmodel.ActiveFocusSession
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun IdeasScreen(
    ideasState: UiState<List<IdeaItem>>,
    projectsState: UiState<List<ProjectCategory>>,
    selectedProjectFilterId: String?,
    filterMode: IdeaFilterMode,
    isCapturing: Boolean,
    reclassifyingIdeaId: String?,
    isOnline: Boolean,
    autoScheduleReminders: Boolean,
    activeFocus: ActiveFocusSession?,
    onSelectProjectFilter: (String?) -> Unit,
    onSelectFilterMode: (IdeaFilterMode) -> Unit,
    onCaptureIdea: (String, String?) -> Unit,
    onToggleComplete: (IdeaItem) -> Unit,
    onToggleFocusTimer: (IdeaItem) -> Unit,
    onReclassifyIdea: (IdeaItem) -> Unit,
    onSyncPendingOffline: () -> Unit,
    onUpdateIdeaManual: (IdeaItem, String, String, String, ProjectCategory?, PriorityLevel, Int, Int) -> Unit,
    onScheduleReminder: (IdeaItem, Int, String) -> Unit,
    onCancelReminder: (IdeaItem) -> Unit,
    onAddManualMinutes: (IdeaItem, Long) -> Unit,
    onDeleteIdea: (IdeaItem) -> Unit,
    onNavigateToProjects: () -> Unit
) {
    val tokens = LocalFluidTokens.current
    var captureText by remember { mutableStateOf("") }
    var manualCaptureProjectId by remember { mutableStateOf<String?>(null) }
    var inspectedIdea by remember { mutableStateOf<IdeaItem?>(null) }

    val projects = (projectsState as? UiState.Success)?.data ?: emptyList()
    val allIdeas = (ideasState as? UiState.Success)?.data ?: emptyList()
    val pendingOfflineCount by remember(allIdeas) {
        derivedStateOf { allIdeas.count { it.aiPending && !it.completed } }
    }

    val filteredIdeas by remember(allIdeas, selectedProjectFilterId, filterMode) {
        derivedStateOf {
            allIdeas.filter { idea ->
                val projectMatch = selectedProjectFilterId == null || idea.projectId == selectedProjectFilterId
                val statusMatch = when (filterMode) {
                    IdeaFilterMode.PENDING -> !idea.completed
                    IdeaFilterMode.COMPLETED -> idea.completed
                    IdeaFilterMode.ALL -> true
                }
                projectMatch && statusMatch
            }
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    val submitCapture = {
        if (captureText.isNotBlank() && !isCapturing) {
            if (autoScheduleReminders && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            onCaptureIdea(captureText, manualCaptureProjectId)
            captureText = ""
            manualCaptureProjectId = null
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(if (tokens.style == FluidThemeStyle.MINIMALIST) 16.dp else 14.dp)
    ) {
        // Quick Capture Composer
        item(key = "quick_capture") {
            FluidCard(
                modifier = Modifier.fillMaxWidth(),
                accentBorderColor = if (tokens.style == FluidThemeStyle.CYBERPUNK) MaterialTheme.colorScheme.primary else null
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = when (tokens.style) {
                                    FluidThemeStyle.BRUTALIST -> "> TERMINAL_CAPTURA // IA"
                                    FluidThemeStyle.MINIMALIST -> "Captura inteligente"
                                    FluidThemeStyle.CYBERPUNK -> "INPUT_NODE // GEMINI_AI"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (pendingOfflineCount > 0 && isOnline) {
                            TextButton(
                                onClick = onSyncPendingOffline,
                                modifier = Modifier.testTag("sync_pending_ai_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = "Sincronizar con Gemini",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Clasificar $pendingOfflineCount offline")
                            }
                        }
                    }

                    if (tokens.style != FluidThemeStyle.MINIMALIST) {
                        FluidSectionDivider()
                    }

                    OutlinedTextField(
                        value = captureText,
                        onValueChange = { captureText = it },
                        placeholder = {
                            Text(
                                text = when (tokens.style) {
                                    FluidThemeStyle.BRUTALIST -> "INGRESAR_IDEA // GEMINI CLASIFICA Y PRIORIZA..."
                                    FluidThemeStyle.MINIMALIST -> stringResource(R.string.capture_placeholder)
                                    FluidThemeStyle.CYBERPUNK -> ">> TRANSMITIR IDEA AL NÚCLEO NEURAL..."
                                },
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        maxLines = 4,
                        shape = tokens.buttonShape,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { submitCapture() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("capture_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = manualCaptureProjectId == null,
                                onClick = { manualCaptureProjectId = null },
                                label = {
                                    Text(
                                        text = when (tokens.style) {
                                            FluidThemeStyle.BRUTALIST -> "AUTO:IA"
                                            FluidThemeStyle.MINIMALIST -> "Auto Gemini"
                                            FluidThemeStyle.CYBERPUNK -> "AUTO_NET"
                                        },
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                shape = tokens.chipShape
                            )
                            projects.take(4).forEach { project ->
                                FilterChip(
                                    selected = manualCaptureProjectId == project.id,
                                    onClick = {
                                        manualCaptureProjectId =
                                            if (manualCaptureProjectId == project.id) null else project.id
                                    },
                                    label = {
                                        Text(
                                            text = if (tokens.uppercaseHeaders) project.name.uppercase() else project.name,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    shape = tokens.chipShape
                                )
                            }
                        }

                        Spacer(Modifier.width(8.dp))

                        Button(
                            onClick = submitCapture,
                            enabled = captureText.isNotBlank() && !isCapturing,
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
                                    imageVector = Icons.Rounded.Send,
                                    contentDescription = stringResource(R.string.capture_button),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = when (tokens.style) {
                                        FluidThemeStyle.BRUTALIST -> "EJECUTAR"
                                        FluidThemeStyle.MINIMALIST -> stringResource(R.string.capture_button)
                                        FluidThemeStyle.CYBERPUNK -> "ENVIAR >>"
                                    },
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }

                    if (projects.isEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(tokens.chipShape)
                                .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f))
                                .clickable(onClick = onNavigateToProjects)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Tip: Crea proyectos y describe de qué trata cada uno para que Gemini clasifique con precisión.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (tokens.uppercaseHeaders) "CREAR ->" else "Crear →",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        // Status & Project Filter Bar
        item(key = "filters") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IdeaFilterMode.entries.forEach { mode ->
                        val selected = filterMode == mode
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectFilterMode(mode) },
                            label = {
                                Text(
                                    text = if (tokens.uppercaseHeaders) mode.label.uppercase() else mode.label,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            shape = tokens.chipShape,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }

                if (projects.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedProjectFilterId == null,
                            onClick = { onSelectProjectFilter(null) },
                            label = {
                                Text(
                                    text = if (tokens.uppercaseHeaders) "TODOS [${allIdeas.size}]" else "Todos (${allIdeas.size})",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            shape = tokens.chipShape
                        )
                        projects.forEach { project ->
                            val count = allIdeas.count { it.projectId == project.id && !it.completed }
                            val swatch = ProjectAccentColors[project.colorIndex.toInt().coerceIn(0, ProjectAccentColors.lastIndex)]
                            FilterChip(
                                selected = selectedProjectFilterId == project.id,
                                onClick = {
                                    onSelectProjectFilter(
                                        if (selectedProjectFilterId == project.id) null else project.id
                                    )
                                },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .background(
                                                swatch,
                                                if (tokens.style == FluidThemeStyle.MINIMALIST) CircleShape else tokens.chipShape
                                            )
                                    )
                                },
                                label = {
                                    Text(
                                        text = if (tokens.uppercaseHeaders) "${project.name.uppercase()} [$count]" else "${project.name} ($count)",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                shape = tokens.chipShape
                            )
                        }
                    }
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
                if (filteredIdeas.isEmpty()) {
                    item(key = "empty") {
                        FluidCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Lightbulb,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(40.dp)
                                )
                                Text(
                                    text = stringResource(R.string.empty_ideas_title),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.empty_ideas_subtitle),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    itemsIndexed(items = filteredIdeas, key = { _, item -> item.id }) { index, idea ->
                        val projectColorIndex = projects.firstOrNull { it.id == idea.projectId }
                            ?.colorIndex?.toInt() ?: 0
                        val isFocusActive = activeFocus?.ideaId == idea.id
                        IdeaCard(
                            index = index,
                            idea = idea,
                            projectColorIndex = projectColorIndex,
                            isFocusActive = isFocusActive,
                            focusElapsedSeconds = if (isFocusActive) activeFocus?.elapsedSeconds ?: 0L else 0L,
                            isReclassifying = reclassifyingIdeaId == idea.id,
                            onToggleComplete = { onToggleComplete(idea) },
                            onToggleFocus = { onToggleFocusTimer(idea) },
                            onReclassify = { onReclassifyIdea(idea) },
                            onClick = { inspectedIdea = idea }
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
        IdeaDetailBottomSheet(
            idea = currentInspected,
            projects = projects,
            onDismiss = { inspectedIdea = null },
            onSaveManual = { title, raw, summary, project, priority, score, estMins ->
                onUpdateIdeaManual(currentInspected, title, raw, summary, project, priority, score, estMins)
                inspectedIdea = null
            },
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IdeaCard(
    index: Int,
    idea: IdeaItem,
    projectColorIndex: Int,
    isFocusActive: Boolean,
    focusElapsedSeconds: Long,
    isReclassifying: Boolean,
    onToggleComplete: () -> Unit,
    onToggleFocus: () -> Unit,
    onReclassify: () -> Unit,
    onClick: () -> Unit
) {
    val tokens = LocalFluidTokens.current
    val swatch = ProjectAccentColors[projectColorIndex.coerceIn(0, ProjectAccentColors.lastIndex)]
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
        label = "ideaCardBg"
    )

    FluidCard(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (idea.completed) 0.72f else 1f)
            .testTag("idea_card_${idea.id}"),
        containerColor = cardBg,
        accentBorderColor = if (isFocusActive) MaterialTheme.colorScheme.primary else null,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Metadata Row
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
                    if (tokens.style == FluidThemeStyle.BRUTALIST) {
                        Text(
                            text = "#${(index + 1).toString().padStart(2, '0')}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else if (tokens.style == FluidThemeStyle.CYBERPUNK) {
                        Text(
                            text = "ID_${(index + 1).toString().padStart(2, '0')}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    PriorityBadge(
                        priority = idea.priority,
                        score = idea.priorityScore.toInt()
                    )
                    ProjectPill(
                        name = idea.projectName.ifBlank { "General" },
                        colorIndex = projectColorIndex
                    )
                    if (idea.aiPending) {
                        Box(
                            modifier = Modifier
                                .background(
                                    MaterialTheme.colorScheme.tertiaryContainer,
                                    tokens.chipShape
                                )
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CloudOff,
                                contentDescription = "Pendiente de sincronizar con Gemini",
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }

                // Completion Toggle Button (48.dp touch target, themed indicator)
                IconButton(
                    onClick = onToggleComplete,
                    modifier = Modifier.testTag("complete_idea_${idea.id}")
                ) {
                    when (tokens.style) {
                        FluidThemeStyle.BRUTALIST -> {
                            Icon(
                                imageVector = if (idea.completed) Icons.Outlined.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                                contentDescription = if (idea.completed) "Marcar pendiente" else "Completar idea",
                                tint = if (idea.completed) tokens.successColor else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        FluidThemeStyle.MINIMALIST -> {
                            Icon(
                                imageVector = if (idea.completed) Icons.Rounded.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                contentDescription = if (idea.completed) "Marcar pendiente" else "Completar idea",
                                tint = if (idea.completed) tokens.successColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        FluidThemeStyle.CYBERPUNK -> {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .background(
                                        color = if (idea.completed) tokens.successColor else Color.Transparent,
                                        shape = CutCornerShape(6.dp)
                                    )
                                    .border(
                                        width = 1.8.dp,
                                        color = if (idea.completed) tokens.successColor else MaterialTheme.colorScheme.primary,
                                        shape = CutCornerShape(6.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (idea.completed) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Completada",
                                        tint = Color.Black,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Title & AI Summary with ThemeAccentBar
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                ThemeAccentBar(color = swatch)
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = if (tokens.style == FluidThemeStyle.BRUTALIST) idea.title.uppercase() else idea.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textDecoration = if (idea.completed) TextDecoration.LineThrough else TextDecoration.None
                    )
                    if (idea.aiSummary.isNotBlank()) {
                        Text(
                            text = idea.aiSummary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Cyberpunk segmented power telemetry bar for priority
            if (tokens.style == FluidThemeStyle.CYBERPUNK) {
                val activeSegments = ((idea.priorityScore / 100f) * 10f).roundToInt().coerceIn(1, 10)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    for (seg in 1..10) {
                        val lit = seg <= activeSegments
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .background(
                                    if (lit) {
                                        Brush.horizontalGradient(
                                            listOf(
                                                MaterialTheme.colorScheme.primary,
                                                MaterialTheme.colorScheme.secondary
                                            )
                                        )
                                    } else {
                                        Brush.horizontalGradient(
                                            listOf(
                                                MaterialTheme.colorScheme.surfaceContainerHighest,
                                                MaterialTheme.colorScheme.surfaceContainerHighest
                                            )
                                        )
                                    }
                                )
                        )
                    }
                }
            }

            // Tags + Smart Reminder Indicator
            if (idea.tags.isNotEmpty() || idea.reminderEnabled) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (idea.reminderEnabled && idea.reminderAtMillis > 0L) {
                        val fmt = remember { SimpleDateFormat("dd MMM · HH:mm", Locale("es", "ES")) }
                        Row(
                            modifier = Modifier
                                .background(
                                    MaterialTheme.colorScheme.secondaryContainer,
                                    tokens.chipShape
                                )
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.NotificationsActive,
                                contentDescription = "Recordatorio activo",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = fmt.format(Date(idea.reminderAtMillis)),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }

                    idea.tags.forEach { tag ->
                        Text(
                            text = if (tokens.uppercaseHeaders) "#${tag.uppercase()}" else "#$tag",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .border(
                                    width = if (tokens.style == FluidThemeStyle.BRUTALIST) 1.5.dp else 1.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                    shape = tokens.chipShape
                                )
                                .padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            if (tokens.style != FluidThemeStyle.MINIMALIST) {
                FluidSectionDivider()
            }

            // Footer Actions: Time Stats + Focus Timer + Reclassify
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (tokens.style == FluidThemeStyle.CYBERPUNK) {
                            "T:${idea.focusMinutesLogged}/${idea.estimatedMinutes}M"
                        } else {
                            "${idea.focusMinutesLogged}/${idea.estimatedMinutes} min"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!idea.completed) {
                        Surface(
                            onClick = onToggleFocus,
                            shape = tokens.chipShape,
                            color = if (isFocusActive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(
                                width = if (tokens.style == FluidThemeStyle.BRUTALIST) 1.8.dp else 1.dp,
                                color = if (tokens.style == FluidThemeStyle.BRUTALIST) tokens.borderColor else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isFocusActive) Icons.Outlined.Stop else Icons.Outlined.PlayArrow,
                                    contentDescription = if (isFocusActive) "Detener foco" else "Iniciar foco",
                                    tint = if (isFocusActive) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = when {
                                        isFocusActive -> formatTimer(focusElapsedSeconds)
                                        tokens.style == FluidThemeStyle.BRUTALIST -> "FOCO"
                                        tokens.style == FluidThemeStyle.CYBERPUNK -> "RUN_FOCO"
                                        else -> "Foco"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isFocusActive) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onReclassify,
                        enabled = !isReclassifying
                    ) {
                        if (isReclassifying) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = "Reclasificar con Gemini",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun IdeaDetailBottomSheet(
    idea: IdeaItem,
    projects: List<ProjectCategory>,
    onDismiss: () -> Unit,
    onSaveManual: (String, String, String, ProjectCategory?, PriorityLevel, Int, Int) -> Unit,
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
    var score by remember(idea.id, idea.priorityScore) { mutableIntStateOf(idea.priorityScore.toInt()) }
    var estMinutes by remember(idea.id, idea.estimatedMinutes) { mutableIntStateOf(idea.estimatedMinutes.toInt()) }
    var reminderMsg by remember(idea.id, idea.reminderText) { mutableStateOf(idea.reminderText) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = if (tokens.style == FluidThemeStyle.MINIMALIST) RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp) else tokens.cardShape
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
                        text = if (tokens.uppercaseHeaders) "DETALLE DE IDEA" else "Detalle de idea",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row {
                        IconButton(onClick = onReclassify) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = "Reanalizar con Gemini",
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
                    modifier = Modifier.fillMaxWidth()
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
                OutlinedTextField(
                    value = aiSummary,
                    onValueChange = { aiSummary = it },
                    label = { Text("Siguiente paso / Contexto IA") },
                    maxLines = 3,
                    shape = tokens.buttonShape,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Proyecto asignado", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = selectedProjectId.isBlank(),
                            onClick = { selectedProjectId = "" },
                            label = { Text("General") },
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
                }
            }

            item {
                val derivedLevel = PriorityLevel.fromScore(score)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Prioridad: ${derivedLevel.labelEs} ($score/100)", style = MaterialTheme.typography.labelLarge)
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
                            estMinutes
                        )
                    },
                    shape = tokens.buttonShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Text("Guardar cambios", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

fun formatTimer(totalSeconds: Long): String {
    val mins = totalSeconds / 60
    val secs = totalSeconds % 60
    return "%02d:%02d".format(mins, secs)
}
