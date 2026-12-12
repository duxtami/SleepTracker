package com.sleeptracker.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector

enum class Destination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    SLEEP("sleep", "Sleep", Icons.Filled.Bedtime, Icons.Filled.Bedtime),
    TIMELINE("timeline", "Timeline", Icons.Filled.CalendarMonth, Icons.Filled.CalendarMonth),
    INSIGHTS("insights", "Insights", Icons.Filled.Insights, Icons.Filled.Insights),
    SETTINGS("settings", "Settings", Icons.Filled.Settings, Icons.Filled.Settings)
}
