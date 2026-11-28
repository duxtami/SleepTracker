package com.sleeptracker.app.ui.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sleeptracker.app.ui.theme.PillShape

enum class NavTrailingAction {
    SETTINGS,
    ADD_ENTRY
}

/**
 * Floating M3 Expressive pill navigation bar paired with a contextual trailing action button.
 */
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
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = PillShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 3.dp,
            shadowElevation = 6.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        ) {
            AnimatedContent(targetState = isSettingsActive, label = "navBarMainContent") { settingsActive ->
                if (settingsActive) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GenericNavPill(
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            label = "Back",
                            contentDescription = "Back to app",
                            isSelected = false,
                            onClick = onBack
                        )
                        GenericNavPill(
                            icon = Destination.SETTINGS.selectedIcon,
                            label = "Settings",
                            contentDescription = "Settings",
                            isSelected = true,
                            onClick = {}
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        destinations.forEach { destination ->
                            NavPill(
                                destination = destination,
                                isSelected = destination == selected,
                                onClick = { onSelect(destination) }
                            )
                        }
                    }
                }
            }
        }

        if (!isSettingsActive) {
            TrailingActionButton(action = trailingAction, onClick = onTrailingClick)
        }
    }
}

@Composable
private fun GenericNavPill(
    icon: ImageVector,
    label: String,
    contentDescription: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val targetBackground = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
    val targetContentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
    val background by animateColorAsState(targetBackground, spring(stiffness = Spring.StiffnessMedium), label = "genericNavPillBg")
    val contentColor by animateColorAsState(targetContentColor, spring(stiffness = Spring.StiffnessMedium), label = "genericNavPillFg")

    val interactionSource = remember { MutableInteractionSource() }
    var pressed by remember { mutableStateOf(false) }
    LaunchedEffect(interactionSource) {
        interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> pressed = true
                is PressInteraction.Release, is PressInteraction.Cancel -> pressed = false
            }
        }
    }
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 550f),
        label = "genericNavPillPressScale"
    )

    Row(
        modifier = Modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(CircleShape)
            .background(background)
            .clickable(interactionSource = interactionSource, indication = LocalIndication.current, onClick = onClick)
            .heightIn(min = 46.dp)
            .padding(horizontal = if (isSelected) 18.dp else 12.dp, vertical = 10.dp)
            .animateContentSize(animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMedium)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(imageVector = icon, contentDescription = if (isSelected) null else contentDescription, tint = contentColor, modifier = Modifier.size(22.dp))
        AnimatedVisibility(
            visible = isSelected,
            enter = fadeIn(tween(180)) + expandHorizontally(spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMedium), expandFrom = Alignment.Start) + scaleIn(initialScale = 0.85f),
            exit = fadeOut(tween(120)) + shrinkHorizontally(tween(140), shrinkTowards = Alignment.Start) + scaleOut(targetScale = 0.85f)
        ) {
            Text(text = label, color = contentColor, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun TrailingActionButton(action: NavTrailingAction, onClick: () -> Unit) {
    val icon = when (action) {
        NavTrailingAction.SETTINGS -> Destination.SETTINGS.selectedIcon
        NavTrailingAction.ADD_ENTRY -> Icons.Filled.Add
    }
    val contentDescription = when (action) {
        NavTrailingAction.SETTINGS -> "Settings"
        NavTrailingAction.ADD_ENTRY -> "Add sleep entry"
    }

    val interactionSource = remember { MutableInteractionSource() }
    var pressed by remember { mutableStateOf(false) }
    LaunchedEffect(interactionSource) {
        interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> pressed = true
                is PressInteraction.Release, is PressInteraction.Cancel -> pressed = false
            }
        }
    }
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 600f),
        label = "trailingActionPressScale"
    )

    Surface(
        onClick = onClick,
        modifier = Modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .size(56.dp),
        shape = PillShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
        interactionSource = interactionSource
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            AnimatedContent(targetState = icon, label = "trailingActionIcon") { targetIcon ->
                Icon(imageVector = targetIcon, contentDescription = contentDescription, modifier = Modifier.size(24.dp))
            }
        }
    }
}

@Composable
private fun NavPill(destination: Destination, isSelected: Boolean, onClick: () -> Unit) {
    val targetBackground = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
    val targetContentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant

    val background by animateColorAsState(targetBackground, spring(stiffness = Spring.StiffnessMedium), label = "navPillBg")
    val contentColor by animateColorAsState(targetContentColor, spring(stiffness = Spring.StiffnessMedium), label = "navPillFg")

    val interactionSource = remember { MutableInteractionSource() }
    var pressed by remember { mutableStateOf(false) }
    LaunchedEffect(interactionSource) {
        interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> pressed = true
                is PressInteraction.Release, is PressInteraction.Cancel -> pressed = false
            }
        }
    }
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 550f),
        label = "navPillPressScale"
    )

    Row(
        modifier = Modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(CircleShape)
            .background(background)
            .clickable(interactionSource = interactionSource, indication = LocalIndication.current, onClick = onClick)
            .heightIn(min = 46.dp)
            .padding(horizontal = if (isSelected) 18.dp else 12.dp, vertical = 10.dp)
            .animateContentSize(animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMedium)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        AnimatedContent(
            targetState = isSelected,
            transitionSpec = {
                (fadeIn(tween(150)) + scaleIn(initialScale = 0.72f, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)))
                    .togetherWith(fadeOut(tween(100)) + scaleOut(targetScale = 0.72f))
            },
            label = "navPillIcon"
        ) { isSelectedState ->
            Icon(
                imageVector = if (isSelectedState) destination.selectedIcon else destination.unselectedIcon,
                contentDescription = if (isSelectedState) null else destination.label,
                tint = contentColor,
                modifier = Modifier.size(22.dp)
            )
        }
        AnimatedVisibility(
            visible = isSelected,
            enter = fadeIn(tween(180)) + expandHorizontally(spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMedium), expandFrom = Alignment.Start) + scaleIn(initialScale = 0.85f),
            exit = fadeOut(tween(120)) + shrinkHorizontally(tween(140), shrinkTowards = Alignment.Start) + scaleOut(targetScale = 0.85f)
        ) {
            Text(
                text = destination.label,
                color = contentColor,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}
