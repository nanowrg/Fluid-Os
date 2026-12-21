package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BioEnergyLevel
import com.example.data.model.IdeaItem
import com.example.data.model.PriorityLevel
import com.example.ui.theme.LocalFluidTokens

fun recommendIdeasForEnergy(
    ideas: List<IdeaItem>,
    level: BioEnergyLevel,
    limit: Int = 3
): List<IdeaItem> {
    val pending = ideas.filter { !it.completed }
    if (pending.isEmpty()) return emptyList()

    val primary = when (level) {
        BioEnergyLevel.HIGH -> pending
            .filter {
                it.priority == PriorityLevel.URGENT ||
                    it.priority == PriorityLevel.HIGH ||
                    it.estimatedMinutes >= 25L
            }
            .sortedWith(
                compareByDescending<IdeaItem> { it.priorityScore }
                    .thenByDescending { it.estimatedMinutes }
            )
        BioEnergyLevel.BALANCED -> pending
            .filter { it.estimatedMinutes <= 45L }
            .sortedWith(
                compareByDescending<IdeaItem> { it.priorityScore }
                    .thenBy { kotlin.math.abs(it.estimatedMinutes - 25L) }
            )
        BioEnergyLevel.LOW -> pending
            .filter { it.estimatedMinutes <= 20L }
            .sortedWith(
                compareBy<IdeaItem> { it.estimatedMinutes }
                    .thenByDescending { it.priorityScore }
            )
    }

    val combined = (primary + pending.sortedByDescending { it.priorityScore }).distinctBy { it.id }
    return combined.take(limit)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EnergyCheckInSheet(
    currentLevel: BioEnergyLevel,
    allIdeas: List<IdeaItem>,
    onSelectEnergy: (BioEnergyLevel) -> Unit,
    onStartFocus: (IdeaItem) -> Unit,
    onOpenIdea: (IdeaItem) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalFluidTokens.current
    val haptic = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedLevel by remember { mutableStateOf<BioEnergyLevel?>(null) }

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
            targetState = selectedLevel,
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
            label = "energyCheckInSteps"
        ) { picked ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (picked == null) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "¿Cómo está tu energía ahora?",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Te recomendaré tareas que encajen con tu ritmo actual.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    EnergyChoiceCard(
                        icon = Icons.Outlined.Bolt,
                        accent = Color(0xFFFFB74D),
                        level = BioEnergyLevel.HIGH,
                        isPrevious = currentLevel == BioEnergyLevel.HIGH,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectEnergy(BioEnergyLevel.HIGH)
                            selectedLevel = BioEnergyLevel.HIGH
                        }
                    )

                    EnergyChoiceCard(
                        icon = Icons.Outlined.Balance,
                        accent = MaterialTheme.colorScheme.primary,
                        level = BioEnergyLevel.BALANCED,
                        isPrevious = currentLevel == BioEnergyLevel.BALANCED,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectEnergy(BioEnergyLevel.BALANCED)
                            selectedLevel = BioEnergyLevel.BALANCED
                        }
                    )

                    EnergyChoiceCard(
                        icon = Icons.Outlined.Spa,
                        accent = tokens.successColor,
                        level = BioEnergyLevel.LOW,
                        isPrevious = currentLevel == BioEnergyLevel.LOW,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectEnergy(BioEnergyLevel.LOW)
                            selectedLevel = BioEnergyLevel.LOW
                        }
                    )

                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .testTag("energy_checkin_skip")
                    ) {
                        Text("Ahora no")
                    }
                } else {
                    val recommended = remember(allIdeas, picked) {
                        recommendIdeasForEnergy(allIdeas, picked, limit = 3)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Energía ${picked.labelEs.lowercase()}",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (recommended.isNotEmpty()) {
                                    "Estas tareas encajan mejor con tu momento:"
                                } else {
                                    "No tienes tareas pendientes ahora. ¡Buen momento para capturar una!"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = { selectedLevel = null }) {
                            Text("Cambiar")
                        }
                    }

                    if (recommended.isNotEmpty()) {
                        recommended.forEach { idea ->
                            Surface(
                                onClick = {
                                    onDismiss()
                                    onOpenIdea(idea)
                                },
                                shape = tokens.cardShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (tokens.isAmoled) 0.6f else 0.78f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("energy_rec_idea_${idea.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = idea.title.ifBlank { idea.rawText },
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val projLabel = idea.projectName.ifBlank { "Bandeja" }
                                        Text(
                                            text = "$projLabel · ~${idea.estimatedMinutes} min · ${idea.priority.labelEs}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            onDismiss()
                                            onOpenIdea(idea)
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Visibility,
                                            contentDescription = "Ver vista previa",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onDismiss()
                                            onStartFocus(idea)
                                        },
                                        modifier = Modifier.testTag("energy_rec_focus_${idea.id}")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.PlayArrow,
                                                contentDescription = "Iniciar foco",
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Button(
                        onClick = onDismiss,
                        shape = tokens.buttonShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("energy_checkin_done")
                    ) {
                        Text("Empezar mi día", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun EnergyChoiceCard(
    icon: ImageVector,
    accent: Color,
    level: BioEnergyLevel,
    isPrevious: Boolean,
    onClick: () -> Unit
) {
    val tokens = LocalFluidTokens.current
    Surface(
        onClick = onClick,
        shape = tokens.cardShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (tokens.isAmoled) 0.58f else 0.72f),
        border = BorderStroke(
            width = if (isPrevious) 1.3.dp else 1.dp,
            color = if (isPrevious) accent.copy(alpha = 0.8f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("energy_choice_${level.raw.lowercase()}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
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
                        text = level.labelEs,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (isPrevious) {
                        Text(
                            text = "Última",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent
                        )
                    }
                }
                Text(
                    text = level.hintEs,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(4.dp))
            Text(
                text = "≤${level.idealMaxMinutes}m",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
