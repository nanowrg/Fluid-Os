package com.example.ui.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CurrencyBitcoin
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.SmokeFree
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CurrencyBitcoin
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Loop
import androidx.compose.material.icons.outlined.SmokeFree
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Top-level mini-apps inside the Fluid OS ecosystem.
 * Order is intentional: DCA sits LAST in the app switcher list.
 * Ideas remains untouched and uses the Material You primary accent directly.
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
        lightTint = null,
        darkTint = null,
        hasMultiTabBar = true
    ),
    FIT(
        id = "fit",
        displayName = "Fit",
        shortDescription = "Rutina, ayuno, agua y sin humo",
        icon = Icons.Filled.FitnessCenter,
        unselectedIcon = Icons.Outlined.FitnessCenter,
        lightTint = Color(0xFF1F9D55),
        darkTint = Color(0xFF30D158),
        hasMultiTabBar = true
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
    ),
    DCA(
        id = "dca",
        displayName = "DCA",
        shortDescription = "Ledger Spot en tiempo real",
        icon = Icons.Filled.CurrencyBitcoin,
        unselectedIcon = Icons.Outlined.CurrencyBitcoin,
        lightTint = Color(0xFF7C3AED),
        darkTint = Color(0xFFA78BFA),
        hasMultiTabBar = false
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

/**
 * Fit mini-app tabs. Every tab owns its own calendar heatmap and statistics.
 */
enum class FitTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    WORKOUT("Rutina", Icons.Filled.FitnessCenter, Icons.Outlined.FitnessCenter),
    FASTING("Ayuno", Icons.Filled.Timer, Icons.Outlined.Timer),
    WATER("Agua", Icons.Filled.WaterDrop, Icons.Outlined.WaterDrop),
    SMOKE_FREE("Sin humo", Icons.Filled.SmokeFree, Icons.Outlined.SmokeFree)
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
