@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.sleeptracker.app.ui.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sleeptracker.app.ui.theme.PillShape

enum class NavTrailingAction {
    SETTINGS,
    ADD_ENTRY
}

/** Material expressive navigation with a shared tonal surface and contextual action. */
@Composable
fun FloatingNavBar(
    destinations: List<Destination>,
    selected: Destination?,
    onSelect: (Destination) -> Unit,
    trailingAction: NavTrailingAction,
    onTrailingClick: () -> Unit,
    isSettingsActive: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .widthIn(max = 560.dp)
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ShortNavigationBar(
            modifier = Modifier.weight(1f).clip(PillShape),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            windowInsets = WindowInsets(0)
        ) {
            if (isSettingsActive) {
                ShortNavigationBarItem(
                    selected = false,
                    onClick = onBack,
                    icon = { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null) },
                    label = { Text("Back") }
                )
                ShortNavigationBarItem(
                    selected = true,
                    onClick = {},
                    icon = { Icon(Destination.SETTINGS.selectedIcon, contentDescription = null) },
                    label = { Text("Settings") }
                )
            } else {
                destinations.forEach { destination ->
                    ShortNavigationBarItem(
                        selected = destination == selected,
                        onClick = { onSelect(destination) },
                        icon = { Icon(destination.selectedIcon, contentDescription = null) },
                        label = {
                            Text(destination.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    )
                }
            }
        }

        if (!isSettingsActive) {
            FilledTonalIconButton(
                onClick = onTrailingClick,
                shapes = IconButtonDefaults.shapes(),
                modifier = Modifier.size(56.dp)
            ) {
                Icon(
                    imageVector = when (trailingAction) {
                        NavTrailingAction.SETTINGS -> Destination.SETTINGS.selectedIcon
                        NavTrailingAction.ADD_ENTRY -> Icons.Filled.Add
                    },
                    contentDescription = when (trailingAction) {
                        NavTrailingAction.SETTINGS -> "Settings"
                        NavTrailingAction.ADD_ENTRY -> "Add sleep entry"
                    },
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}
