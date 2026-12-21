package com.example.ui.screens

import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DashboardStats
import com.example.data.model.IdeaAttachment
import com.example.data.model.IdeaFilterMode
import com.example.data.model.IdeaItem
import java.io.File
import com.example.data.model.IdeaSortMode
import com.example.data.model.PriorityLevel
import com.example.data.model.ProjectAnalyticsItem
import com.example.data.model.ProjectCategory
import com.example.data.model.SubtaskItem
import com.example.data.model.SuggestedProject
import com.example.ui.components.FluidCard
import com.example.ui.components.LocalFluidContentPadding
import com.example.ui.components.ProjectIconOptions
import com.example.ui.components.SageCircularProgressRing
import com.example.ui.components.projectIconForKey
import com.example.ui.theme.LocalFluidTokens
import com.example.ui.theme.ProjectAccentColors
import com.example.viewmodel.ActiveFocusSession
import com.example.viewmodel.AttachmentAnalysisUiState
import androidx.compose.ui.text.font.FontWeight

@Composable
fun ProjectsScreen(
    stats: DashboardStats,
    allProjects: List<ProjectCategory>,
    allIdeas: List<IdeaItem>,
    selectedProjectId: String?,
    onSelectProjectId: (String?) -> Unit,
    filterMode: IdeaFilterMode,
    searchQuery: String,
    sortMode: IdeaSortMode,
    isCapturing: Boolean,
    reclassifyingIdeaId: String?,
    breakingDownIdeaId: String?,
    autoScheduleReminders: Boolean,
    activeFocus: ActiveFocusSession?,
    unassignedGeneralCount: Int = 0,
    isReclassifyingUnassigned: Boolean = false,
    isSuggestingProject: Boolean = false,
    suggestedProject: SuggestedProject? = null,
    onConsumeSuggestedProject: () -> Unit = {},
    onReclassifyUnassigned: () -> Unit = {},
    onSuggestProject: () -> Unit = {},
    onCreateProject: (String, String, Int, String) -> Unit,
    onUpdateProject: (String, String, String, Int, String) -> Unit,
    onDeleteProject: (String) -> Unit,
    onSelectFilterMode: (IdeaFilterMode) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectSortMode: (IdeaSortMode) -> Unit,
    onCaptureInProject: (String, String, List<Uri>, Long, Long) -> Unit,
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
    getRelatedIdeas: (IdeaItem) -> List<Pair<IdeaItem, String>> = { emptyList() },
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
    onOpenSettings: () -> Unit = {}
) {
    val tokens = LocalFluidTokens.current
    var showCreateSheet by remember { mutableStateOf(false) }
    var editingProject by remember { mutableStateOf<ProjectCategory?>(null) }
    var projectToDelete by remember { mutableStateOf<ProjectAnalyticsItem?>(null) }

    val activeWorkspaceItem = remember(selectedProjectId, stats.projectBreakdown) {
        selectedProjectId?.let { id -> stats.projectBreakdown.firstOrNull { it.project.id == id } }
    }

    AnimatedContent(
        targetState = activeWorkspaceItem,
        transitionSpec = {
            fadeIn(tween(tokens.animationDurationMs)) togetherWith
                fadeOut(tween(tokens.animationDurationMs))
        },
        label = "projectsWorkspaceTransition"
    ) { workspaceItem ->
        if (workspaceItem != null) {
            ProjectWorkspaceScreen(
                projectItem = workspaceItem,
                allProjects = allProjects,
                allIdeas = allIdeas,
                filterMode = filterMode,
                searchQuery = searchQuery,
                sortMode = sortMode,
                isCapturing = isCapturing,
                reclassifyingIdeaId = reclassifyingIdeaId,
                breakingDownIdeaId = breakingDownIdeaId,
                autoScheduleReminders = autoScheduleReminders,
                activeFocus = activeFocus,
                attachmentsByIdea = attachmentsByIdea,
                inspectAttachmentName = inspectAttachmentName,
                onAttachFilesToIdea = onAttachFilesToIdea,
                onRemoveAttachment = onRemoveAttachment,
                resolveAttachmentFile = resolveAttachmentFile,
                isCleaningDraft = isCleaningDraft,
                onCleanDraft = onCleanDraft,
                attachmentAnalysisState = attachmentAnalysisState,
                onAnalyzeAttachment = onAnalyzeAttachment,
                onClearAttachmentAnalysis = onClearAttachmentAnalysis,
                onOpenSettings = onOpenSettings,
                onBack = { onSelectProjectId(null) },
                onEditProject = { editingProject = workspaceItem.project },
                onDeleteProject = { projectToDelete = workspaceItem },
                onSelectFilterMode = onSelectFilterMode,
                onSearchQueryChange = onSearchQueryChange,
                onSelectSortMode = onSelectSortMode,
                onCaptureInProject = { text, uris, dueAt, reminderAt ->
                    onCaptureInProject(text, workspaceItem.project.id, uris, dueAt, reminderAt)
                },
                onToggleComplete = onToggleComplete,
                onToggleFocusTimer = onToggleFocusTimer,
                onToggleProjectFocus = onToggleProjectFocus,
                onReclassifyIdea = onReclassifyIdea,
                onGenerateSubtasks = onGenerateSubtasks,
                onUpdateSubtasks = onUpdateSubtasks,
                onUpdateDueDate = onUpdateDueDate,
                onUpdateIdeaManual = onUpdateIdeaManual,
                onScheduleReminder = onScheduleReminder,
                onCancelReminder = onCancelReminder,
                onAddManualMinutes = onAddManualMinutes,
                onDeleteIdea = onDeleteIdea,
                getRelatedIdeas = getRelatedIdeas
            )
        } else {
            val shellPadding = LocalFluidContentPadding.current
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                floatingActionButton = {
                    FloatingActionButton(
                        onClick = { showCreateSheet = true },
                        shape = CircleShape,
                        containerColor = tokens.accentSolid,
                        contentColor = tokens.onAccentSolid,
                        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 8.dp),
                        modifier = Modifier
                            .padding(bottom = shellPadding.calculateBottomPadding() + 6.dp)
                            .testTag("new_project_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = stringResource(R.string.new_project)
                        )
                    }
                }
            ) { innerPadding ->
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = shellPadding.calculateTopPadding() + 4.dp,
                        bottom = shellPadding.calculateBottomPadding() + 88.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "header") {
                        Column(
                            modifier = Modifier.padding(horizontal = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Proyectos",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.heroTextColor
                            )
                            Text(
                                text = "Toca un proyecto para abrir su espacio de trabajo y foco.",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.heroSubTextColor
                            )
                        }
                    }

                    if (unassignedGeneralCount > 0) {
                        item(key = "unassigned_general_banner") {
                            FluidCard(
                                modifier = Modifier.fillMaxWidth(),
                                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                                accentBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "$unassignedGeneralCount ${if (unassignedGeneralCount == 1) "idea" else "ideas"} sin categoría en Ideas",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Text(
                                        text = "Reubícalas en tus proyectos existentes o pide a Gemini que te sugiera un nuevo proyecto.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (stats.projectBreakdown.isNotEmpty()) {
                                            Button(
                                                onClick = onReclassifyUnassigned,
                                                enabled = !isReclassifyingUnassigned,
                                                shape = tokens.buttonShape,
                                                modifier = Modifier
                                                    .height(48.dp)
                                                    .testTag("reclassify_unassigned_button")
                                            ) {
                                                if (isReclassifyingUnassigned) {
                                                    CircularProgressIndicator(
                                                        modifier = Modifier.size(16.dp),
                                                        strokeWidth = 2.dp,
                                                        color = MaterialTheme.colorScheme.onPrimary
                                                    )
                                                } else {
                                                    Text("Reclasificar")
                                                }
                                            }
                                        }
                                        if (unassignedGeneralCount >= 2) {
                                            OutlinedButton(
                                                onClick = onSuggestProject,
                                                enabled = !isSuggestingProject,
                                                shape = tokens.buttonShape,
                                                modifier = Modifier
                                                    .height(48.dp)
                                                    .testTag("suggest_project_button")
                                            ) {
                                                if (isSuggestingProject) {
                                                    CircularProgressIndicator(
                                                        modifier = Modifier.size(16.dp),
                                                        strokeWidth = 2.dp
                                                    )
                                                } else {
                                                    Text("Sugerir proyecto")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (stats.projectBreakdown.isEmpty()) {
                        item(key = "empty_projects") {
                            FluidCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.FolderOpen,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(42.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.empty_projects_title),
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                    Text(
                                        text = stringResource(R.string.empty_projects_subtitle),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Button(
                                        onClick = { showCreateSheet = true },
                                        shape = tokens.buttonShape,
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(Icons.Outlined.Add, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text(stringResource(R.string.new_project))
                                    }
                                }
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = stats.projectBreakdown,
                            key = { _, item -> item.project.id },
                            contentType = { _, _ -> "project_card" }
                        ) { _, item ->
                            ProjectItemCard(
                                item = item,
                                onOpen = {
                                    onSearchQueryChange("")
                                    onSelectProjectId(item.project.id)
                                },
                                onEdit = { editingProject = item.project },
                                onDelete = { projectToDelete = item },
                                modifier = Modifier.animateItem()
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateSheet) {
        ProjectEditorBottomSheet(
            initialProject = null,
            initialSuggestion = null,
            onDismiss = { showCreateSheet = false },
            onSave = { name, desc, colorIdx, iconKey ->
                onCreateProject(name, desc, colorIdx, iconKey)
                showCreateSheet = false
            }
        )
    }

    suggestedProject?.let { suggestion ->
        ProjectEditorBottomSheet(
            initialProject = null,
            initialSuggestion = suggestion,
            onDismiss = onConsumeSuggestedProject,
            onSave = { name, desc, colorIdx, iconKey ->
                onCreateProject(name, desc, colorIdx, iconKey)
                onConsumeSuggestedProject()
            }
        )
    }

    editingProject?.let { proj ->
        ProjectEditorBottomSheet(
            initialProject = proj,
            initialSuggestion = null,
            onDismiss = { editingProject = null },
            onSave = { name, desc, colorIdx, iconKey ->
                onUpdateProject(proj.id, name, desc, colorIdx, iconKey)
                editingProject = null
            }
        )
    }

    projectToDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { projectToDelete = null },
            title = { Text("¿Eliminar «${item.project.name}»?") },
            text = {
                Text(
                    if (item.totalIdeas > 0) {
                        "Sus ${item.totalIdeas} ideas no se borrarán: se moverán automáticamente a «General» para que puedas reclasificarlas después."
                    } else {
                        "Este proyecto no tiene ideas asociadas y se eliminará de forma permanente."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteProject(item.project.id)
                        projectToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { projectToDelete = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun ProjectItemCard(
    item: ProjectAnalyticsItem,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalFluidTokens.current
    val project = item.project
    val swatch = ProjectAccentColors[project.colorIndex.toInt().coerceIn(0, ProjectAccentColors.lastIndex)]

    FluidCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("project_card_${project.id}"),
        onClick = onOpen
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(swatch.copy(alpha = if (tokens.isDark) 0.18f else 0.12f), CircleShape)
                            .border(
                                width = 1.dp,
                                color = swatch.copy(alpha = 0.6f),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = projectIconForKey(project.iconKey),
                            contentDescription = null,
                            tint = swatch,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = project.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${item.pendingIdeas} pendientes · ${item.completedIdeas} hechas",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row {
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Editar proyecto",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onDelete) {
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
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val completionRatio = if (item.totalIdeas > 0) {
                    item.completedIdeas.toFloat() / item.totalIdeas.toFloat()
                } else 0f
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (tokens.isDark) Color.White.copy(alpha = 0.12f) else tokens.accentSolid)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = if (tokens.isDark) Color.White else tokens.onAccentSolid,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${item.totalMinutes} min",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (tokens.isDark) Color.White else tokens.onAccentSolid
                        )
                    }
                    SageCircularProgressRing(
                        progress = completionRatio,
                        size = 32.dp,
                        strokeWidth = 3.5.dp,
                        accentColor = swatch
                    ) {
                        Text(
                            text = "${(completionRatio * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                if (item.isAbandoned) {
                    Row(
                        modifier = Modifier
                            .background(tokens.warningColor.copy(alpha = 0.16f), tokens.chipShape)
                            .border(1.dp, tokens.warningColor.copy(alpha = 0.7f), tokens.chipShape)
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            tint = tokens.warningColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Inactivo ${item.daysSinceActivity}d",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                } else {
                    Text(
                        text = if (item.daysSinceActivity == 0L) "Activo hoy" else "Hace ${item.daysSinceActivity}d",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.successColor
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ProjectEditorBottomSheet(
    initialProject: ProjectCategory?,
    initialSuggestion: SuggestedProject? = null,
    onDismiss: () -> Unit,
    onSave: (String, String, Int, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val tokens = LocalFluidTokens.current

    var name by remember(initialProject, initialSuggestion) {
        mutableStateOf(initialProject?.name ?: initialSuggestion?.name.orEmpty())
    }
    var description by remember(initialProject, initialSuggestion) {
        mutableStateOf(initialProject?.description ?: initialSuggestion?.description.orEmpty())
    }
    var colorIndex by remember(initialProject, initialSuggestion) {
        mutableIntStateOf(initialProject?.colorIndex?.toInt() ?: initialSuggestion?.colorIndex ?: 0)
    }
    var iconKey by remember(initialProject) { mutableStateOf(initialProject?.iconKey ?: "spark") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (initialProject == null) "Nuevo proyecto" else "Editar proyecto",
                style = MaterialTheme.typography.headlineMedium
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nombre del proyecto") },
                placeholder = { Text("Ej. Startup SaaS, Salud, Hogar...") },
                singleLine = true,
                shape = tokens.buttonShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("project_name_input")
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("¿Sobre qué trata este proyecto? (Contexto para Gemini)") },
                placeholder = {
                    Text("Describe temas, palabras clave y objetivos para que Gemini asigne ideas aquí.")
                },
                minLines = 3,
                maxLines = 5,
                shape = tokens.buttonShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("project_description_input")
            )

            Text("Color identificador", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ProjectAccentColors.forEachIndexed { idx, color ->
                    val selected = colorIndex == idx
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(
                                width = if (selected) 3.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                shape = CircleShape
                            )
                            .clickable { colorIndex = idx }
                    )
                }
            }

            Text("Icono", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProjectIconOptions.forEach { option ->
                    val selected = iconKey == option.key
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                shape = CircleShape
                            )
                            .clickable { iconKey = option.key },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = option.icon,
                            contentDescription = option.label,
                            tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Button(
                onClick = { onSave(name, description, colorIndex, iconKey) },
                enabled = name.isNotBlank(),
                shape = tokens.buttonShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_project_button")
            ) {
                Text("Guardar proyecto", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
