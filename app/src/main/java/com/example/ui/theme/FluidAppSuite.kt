package com.example.ui.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CurrencyBitcoin
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CurrencyBitcoin
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Loop
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Top-level mini-apps inside the Fluid OS ecosystem.
 * Ideas remains untouched and uses the Material You primary accent directly.
 * Fit, DCA, and Hábitos add a subtle secondary tint while keeping Material You surfaces.
 */
enum class FluidMiniApp(
    val id: String,
    val displayName: String,
    val shortDescription: String,
    val icon: ImageVector,
    val unselectedIcon: ImageVector,
    val lightTint: Color?,
    val darkTint: Color?,
    val hasMultiTabBar: Boolean
) {
    IDEAS(
        id = "ideas",
        displayName = "Ideas",
        shortDescription = "Tareas, proyectos y foco",
        icon = Icons.Filled.Lightbulb,
        unselectedIcon = Icons.Outlined.Lightbulb,
        lightTint = null, // Keeps original dynamic Material You accent
        darkTint = null,
        hasMultiTabBar = true
    ),
    FIT(
        id = "fit",
        displayName = "Fit",
        shortDescription = "Rutina, ayuno y agua",
        icon = Icons.Filled.FitnessCenter,
        unselectedIcon = Icons.Outlined.FitnessCenter,
        lightTint = Color(0xFF1F9D55),
        darkTint = Color(0xFF30D158),
        hasMultiTabBar = true
    ),
    DCA(
        id = "dca",
        displayName = "DCA",
        shortDescription = "Spot BTC, ETH y metas",
        icon = Icons.Filled.CurrencyBitcoin,
        unselectedIcon = Icons.Outlined.CurrencyBitcoin,
        lightTint = Color(0xFF6D4AFF),
        darkTint = Color(0xFFA78BFA),
        hasMultiTabBar = false // Single focused crypto portfolio screen
    ),
    HABITS(
        id = "habits",
        displayName = "Hábitos",
        shortDescription = "Rachas y calendario",
        icon = Icons.Filled.Loop,
        unselectedIcon = Icons.Outlined.Loop,
        lightTint = Color(0xFF5856D6),
        darkTint = Color(0xFF8E8CFF),
        hasMultiTabBar = true
    );

    @Composable
    fun resolvedAccent(): Color {
        val tokens = LocalFluidTokens.current
        return if (tokens.isDark) {
            darkTint ?: tokens.accentSolid
        } else {
            lightTint ?: tokens.accentSolid
        }
    }

    fun accentForTheme(isDark: Boolean, fallback: Color): Color =
        if (isDark) (darkTint ?: fallback) else (lightTint ?: fallback)

    companion object {
        fun fromId(id: String?): FluidMiniApp =
            entries.firstOrNull { it.id == id } ?: IDEAS
    }
}

enum class FitTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    WORKOUT("Rutina", Icons.Filled.FitnessCenter, Icons.Outlined.FitnessCenter),
    FASTING("Ayuno", Icons.Filled.Timer, Icons.Outlined.Timer),
    WATER("Agua", Icons.Filled.WaterDrop, Icons.Outlined.WaterDrop),
    PROGRESS("Progreso", Icons.Filled.BarChart, Icons.Outlined.BarChart)
}

enum class HabitsTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    TODAY("Hoy", Icons.Filled.CheckCircle, Icons.Outlined.CheckCircle),
    CALENDAR("Calendario", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
    STATS("Stats", Icons.Filled.BarChart, Icons.Outlined.BarChart)
}

val LocalActiveMiniApp = compositionLocalOf { FluidMiniApp.IDEAS }
