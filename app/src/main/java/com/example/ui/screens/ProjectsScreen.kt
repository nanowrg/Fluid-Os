package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import com.example.data.model.ProjectAnalyticsItem
import com.example.data.model.ProjectCategory
import com.example.ui.components.FluidCard
import com.example.ui.components.FluidSectionDivider
import com.example.ui.components.ProjectIconOptions
import com.example.ui.components.projectIconForKey
import com.example.ui.theme.FluidThemeStyle
import com.example.ui.theme.LocalFluidTokens
import com.example.ui.theme.ProjectAccentColors

@Composable
fun ProjectsScreen(
    stats: DashboardStats,
    onCreateProject: (String, String, Int, String) -> Unit,
    onUpdateProject: (String, String, String, Int, String) -> Unit,
    onDeleteProject: (String) -> Unit,
    onOpenProjectIdeas: (String) -> Unit
) {
    val tokens = LocalFluidTokens.current
    var showCreateSheet by remember { mutableStateOf(false) }
    var editingProject by remember { mutableStateOf<ProjectCategory?>(null) }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateSheet = true },
                shape = tokens.buttonShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                elevation = if (tokens.style == FluidThemeStyle.MINIMALIST) {
                    FloatingActionButtonDefaults.elevation()
                } else {
                    FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp)
                },
                modifier = Modifier
                    .then(
                        if (tokens.style != FluidThemeStyle.MINIMALIST) {
                            Modifier.border(
                                width = if (tokens.style == FluidThemeStyle.BRUTALIST) 2.5.dp else 1.5.dp,
                                color = if (tokens.style == FluidThemeStyle.BRUTALIST) tokens.borderColor else MaterialTheme.colorScheme.secondary,
                                shape = tokens.buttonShape
                            )
                        } else {
                            Modifier
                        }
                    )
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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "header") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = when (tokens.style) {
                            FluidThemeStyle.BRUTALIST -> "PROYECTOS // CONTEXTO IA"
                            FluidThemeStyle.MINIMALIST -> "Proyectos y contexto IA"
                            FluidThemeStyle.CYBERPUNK -> "MODULES // CONTEXT_MATRIX"
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Define de qué trata cada proyecto. Gemini usa esa descripción para clasificar tus ideas automáticamente.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (tokens.style != FluidThemeStyle.MINIMALIST) {
                        FluidSectionDivider(modifier = Modifier.padding(top = 4.dp))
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
                itemsIndexed(items = stats.projectBreakdown, key = { _, item -> item.project.id }) { index, item ->
                    ProjectItemCard(
                        index = index,
                        item = item,
                        onOpen = { onOpenProjectIdeas(item.project.id) },
                        onEdit = { editingProject = item.project },
                        onDelete = { onDeleteProject(item.project.id) }
                    )
                }
            }
        }
    }

    if (showCreateSheet) {
        ProjectEditorBottomSheet(
            initialProject = null,
            onDismiss = { showCreateSheet = false },
            onSave = { name, desc, colorIdx, iconKey ->
                onCreateProject(name, desc, colorIdx, iconKey)
                showCreateSheet = false
            }
        )
    }

    editingProject?.let { proj ->
        ProjectEditorBottomSheet(
            initialProject = proj,
            onDismiss = { editingProject = null },
            onSave = { name, desc, colorIdx, iconKey ->
                onUpdateProject(proj.id, name, desc, colorIdx, iconKey)
                editingProject = null
            }
        )
    }
}

@Composable
private fun ProjectItemCard(
    index: Int,
    item: ProjectAnalyticsItem,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val tokens = LocalFluidTokens.current
    val project = item.project
    val swatch = ProjectAccentColors[project.colorIndex.toInt().coerceIn(0, ProjectAccentColors.lastIndex)]
    val numPrefix = (index + 1).toString().padStart(2, '0')

    FluidCard(
        modifier = Modifier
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
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    val iconShape = if (tokens.style == FluidThemeStyle.MINIMALIST) CircleShape else tokens.chipShape
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .background(swatch.copy(alpha = 0.16f), iconShape)
                            .border(
                                width = if (tokens.style == FluidThemeStyle.BRUTALIST) 2.dp else 1.5.dp,
                                color = if (tokens.style == FluidThemeStyle.BRUTALIST) tokens.borderColor else swatch,
                                shape = iconShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = projectIconForKey(project.iconKey),
                            contentDescription = null,
                            tint = swatch,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = when (tokens.style) {
                                FluidThemeStyle.BRUTALIST -> "$numPrefix // ${project.name.uppercase()}"
                                FluidThemeStyle.MINIMALIST -> project.name
                                FluidThemeStyle.CYBERPUNK -> "MOD_$numPrefix // ${project.name.uppercase()}"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when (tokens.style) {
                                FluidThemeStyle.BRUTALIST -> "${item.pendingIdeas} PEND // ${item.completedIdeas} OK"
                                FluidThemeStyle.MINIMALIST -> "${item.pendingIdeas} pendientes · ${item.completedIdeas} hechas"
                                FluidThemeStyle.CYBERPUNK -> "QUEUE:${item.pendingIdeas} // DONE:${item.completedIdeas}"
                            },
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

            if (tokens.style != FluidThemeStyle.MINIMALIST) {
                FluidSectionDivider()
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (tokens.style == FluidThemeStyle.CYBERPUNK) {
                            "TIME_LOG: ${item.totalMinutes}M"
                        } else {
                            "${item.totalMinutes} min dedicados"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (item.isAbandoned) {
                    Row(
                        modifier = Modifier
                            .background(tokens.warningColor.copy(alpha = 0.16f), tokens.chipShape)
                            .border(1.2.dp, tokens.warningColor, tokens.chipShape)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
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
                            text = if (tokens.uppercaseHeaders) "INACTIVO ${item.daysSinceActivity}D" else "Inactivo ${item.daysSinceActivity}d",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                } else {
                    Text(
                        text = when {
                            item.daysSinceActivity == 0L && tokens.uppercaseHeaders -> "[ACTIVO HOY]"
                            item.daysSinceActivity == 0L -> "Activo hoy"
                            tokens.uppercaseHeaders -> "HACE ${item.daysSinceActivity}D"
                            else -> "Hace ${item.daysSinceActivity}d"
                        },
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
    onDismiss: () -> Unit,
    onSave: (String, String, Int, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val tokens = LocalFluidTokens.current

    var name by remember(initialProject) { mutableStateOf(initialProject?.name.orEmpty()) }
    var description by remember(initialProject) { mutableStateOf(initialProject?.description.orEmpty()) }
    var colorIndex by remember(initialProject) { mutableIntStateOf(initialProject?.colorIndex?.toInt() ?: 0) }
    var iconKey by remember(initialProject) { mutableStateOf(initialProject?.iconKey ?: "spark") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = if (tokens.style == FluidThemeStyle.MINIMALIST) RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp) else tokens.cardShape
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (initialProject == null) {
                    if (tokens.uppercaseHeaders) "NUEVO PROYECTO" else "Nuevo proyecto"
                } else {
                    if (tokens.uppercaseHeaders) "EDITAR PROYECTO" else "Editar proyecto"
                },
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
                    val swatchShape = if (tokens.style == FluidThemeStyle.MINIMALIST) CircleShape else tokens.chipShape
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(34.dp)
                            .clip(swatchShape)
                            .background(color)
                            .border(
                                width = if (selected) 3.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                shape = swatchShape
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
                            .clip(tokens.chipShape)
                            .background(
                                if (selected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                shape = tokens.chipShape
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
