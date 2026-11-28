@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.sleeptracker.app.ui.sleep

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sleeptracker.app.data.model.Mood
import com.sleeptracker.app.ui.components.CookieBadgeShape
import com.sleeptracker.app.ui.components.ExpressiveCard
import com.sleeptracker.app.ui.components.ExpressiveIconBadge
import com.sleeptracker.app.ui.components.ExpressiveSnackbarHost
import com.sleeptracker.app.ui.components.SleepOrb
import com.sleeptracker.app.ui.components.SleepTrackerLogoBadge
import com.sleeptracker.app.ui.components.StatCard
import com.sleeptracker.app.ui.components.expressivePress
import com.sleeptracker.app.ui.navigation.LocalBottomBarSpace
import com.sleeptracker.app.ui.theme.GroupedItemShapes
import com.sleeptracker.app.util.TimeUtils

@Composable
fun SleepScreen(
    viewModel: SleepViewModel,
    onOpenSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var showEndSheet by remember { mutableStateOf(false) }
    var showNoteSheet by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { /* proceed regardless */ }

    fun requestStart() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        viewModel.startSession()
    }

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    val bottomBarSpace = LocalBottomBarSpace.current

    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets(0),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SleepTrackerLogoBadge(size = 34.dp)
                        Text(
                            text = "SleepTracker",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Filled.Settings, contentDescription = "Settings")
                    }
                }
            )
        },
        snackbarHost = {
            ExpressiveSnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = bottomBarSpace + 16.dp)
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = bottomBarSpace + 28.dp
                ),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                // ── Expressive Hero Card (LastTrack & Gramly inspired) ──
                item {
                    SleepHeroCard(
                        greeting = state.greeting,
                        phase = state.phase,
                        onStart = { requestStart() },
                        onEndRequest = { showEndSheet = true },
                        onCancelWaiting = viewModel::cancelPendingDelay,
                        onPauseToggle = { isPaused ->
                            if (isPaused) viewModel.resumeSession() else viewModel.pauseSession()
                        },
                        onAddNote = { showNoteSheet = true }
                    )
                }

                // ── Daily Goal & Debt Section ──
                item {
                    Text(
                        text = "Daily Goal",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 12.dp, top = 20.dp, bottom = 6.dp)
                    )
                }

                val hasDebt = state.recentSleepDebtMinutes > 0
                item {
                    val goalPercent = (state.goalProgress * 100).toInt().coerceIn(0, 100)
                    ExpressiveCard(
                        shape = if (hasDebt) GroupedItemShapes.Top else GroupedItemShapes.Single,
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        contentPadding = PaddingValues(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ExpressiveIconBadge(
                                    icon = Icons.Filled.Flag,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    shape = CookieBadgeShape,
                                    size = 46.dp
                                )
                                Column {
                                    Text(
                                        text = "$goalPercent% reached",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Goal: ${TimeUtils.formatMinutesAsHoursMinutes(state.settings.sleepGoalMinutes)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = String.format("%02d:%02d → %02d:%02d",
                                        state.settings.scheduleBedtimeHour,
                                        state.settings.scheduleBedtimeMinute,
                                        state.settings.scheduleWakeHour,
                                        state.settings.scheduleWakeMinute
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        LinearProgressIndicator(
                            progress = { state.goalProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp),
                            strokeCap = StrokeCap.Round,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                        )
                    }
                }

                if (hasDebt) {
                    item {
                        val debt = state.recentSleepDebtMinutes
                        val isSignificant = debt >= 60
                        val containerColor = if (isSignificant) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.tertiaryContainer
                        val contentColor = if (isSignificant) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onTertiaryContainer

                        ExpressiveCard(
                            shape = GroupedItemShapes.Bottom,
                            containerColor = containerColor,
                            contentPadding = PaddingValues(18.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    ExpressiveIconBadge(
                                        icon = Icons.Filled.WarningAmber,
                                        containerColor = contentColor.copy(alpha = 0.14f),
                                        contentColor = contentColor,
                                        size = 42.dp
                                    )
                                    Column {
                                        Text(
                                            text = "Sleep debt",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = contentColor
                                        )
                                        Text(
                                            text = "Based on last night's sleep",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = contentColor.copy(alpha = 0.8f)
                                        )
                                    }
                                }
                                Text(
                                    text = TimeUtils.formatMinutesAsHoursMinutes(debt),
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Black,
                                    color = contentColor
                                )
                            }
                        }
                    }
                }

                // ── Last Sleep Section ──
                state.lastCompletedSession?.let { last ->
                    item {
                        Text(
                            text = "Last Sleep",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 12.dp, top = 20.dp, bottom = 6.dp)
                        )
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            StatCard(
                                label = "Bedtime",
                                value = TimeUtils.formatTime(last.startEpochMillis),
                                shape = GroupedItemShapes.Top,
                                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.weight(1f)
                            )
                            StatCard(
                                label = "Wake up",
                                value = last.endEpochMillis?.let { TimeUtils.formatTime(it) } ?: "—",
                                shape = GroupedItemShapes.Top,
                                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            StatCard(
                                label = "Duration",
                                value = TimeUtils.formatDurationShort(last.durationMillis),
                                shape = GroupedItemShapes.Bottom,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.weight(1f)
                            )
                            if (state.settings.showAwakeDuration) {
                                StatCard(
                                    label = "Awake for",
                                    value = state.awakeSinceWakeMillis?.let { TimeUtils.formatDurationShort(it) } ?: "—",
                                    shape = GroupedItemShapes.Bottom,
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEndSheet) {
        EndSessionSheet(
            onDismiss = { showEndSheet = false },
            onConfirm = { mood, notes, quality ->
                viewModel.endSession(mood, notes, quality)
                showEndSheet = false
            }
        )
    }

    if (showNoteSheet) {
        AddNoteSheet(
            onDismiss = { showNoteSheet = false },
            onConfirm = { text ->
                viewModel.addNoteToActiveSession(text)
                showNoteSheet = false
            }
        )
    }
}

@Composable
private fun SleepHeroCard(
    greeting: String,
    phase: TrackingPhase,
    onStart: () -> Unit,
    onEndRequest: () -> Unit,
    onCancelWaiting: () -> Unit,
    onPauseToggle: (Boolean) -> Unit,
    onAddNote: () -> Unit,
) {
    val isTracking = phase is TrackingPhase.Tracking
    val containerColor = if (isTracking) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val contentColor = if (isTracking) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = containerColor,
        contentColor = contentColor,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Icon(
                imageVector = Icons.Filled.NightsStay,
                contentDescription = null,
                tint = contentColor.copy(alpha = 0.06f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(176.dp)
                    .offset(x = 34.dp, y = (-18).dp)
                    .rotate(-14f)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = when (phase) {
                                    is TrackingPhase.Tracking -> if (phase.session.isPaused) "Paused" else "Tracking Active"
                                    is TrackingPhase.Waiting -> "Starting Soon"
                                    else -> "Ready to Rest"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isTracking) contentColor else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = greeting,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    ExpressiveIconBadge(
                        icon = Icons.Filled.Bedtime,
                        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        contentColor = if (isTracking) contentColor else MaterialTheme.colorScheme.primary,
                        shape = CookieBadgeShape,
                        size = 50.dp,
                        iconSize = 24.dp
                    )
                }

                when (phase) {
                    is TrackingPhase.Waiting -> {
                        WaitingCountdown(remainingMillis = phase.remainingMillis, onCancel = onCancelWaiting)
                    }
                    else -> {
                        SleepOrb(
                            isActive = isTracking,
                            size = 204.dp,
                            onClick = {
                                if (isTracking) onEndRequest() else onStart()
                            }
                        )
                        if (phase is TrackingPhase.Tracking) {
                            Text(
                                text = TimeUtils.formatDurationClock(phase.session.durationMillis),
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                val endSource = remember { MutableInteractionSource() }
                                Button(
                                    onClick = onEndRequest,
                                    interactionSource = endSource,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.errorContainer,
                                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .expressivePress(endSource)
                                ) {
                                    Icon(Icons.Filled.StopCircle, contentDescription = null, modifier = Modifier.padding(end = 6.dp).size(18.dp))
                                    Text("End Sleep", fontWeight = FontWeight.Bold)
                                }

                                val pauseSource = remember { MutableInteractionSource() }
                                FilledTonalButton(
                                    onClick = { onPauseToggle(phase.session.isPaused) },
                                    interactionSource = pauseSource,
                                    modifier = Modifier
                                        .weight(1f)
                                        .expressivePress(pauseSource)
                                ) {
                                    Icon(
                                        if (phase.session.isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                                        contentDescription = null,
                                        modifier = Modifier.padding(end = 6.dp).size(18.dp)
                                    )
                                    Text(if (phase.session.isPaused) "Resume" else "Pause", fontWeight = FontWeight.SemiBold)
                                }
                            }
                            OutlinedButton(onClick = onAddNote, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Filled.EditNote, contentDescription = null, modifier = Modifier.padding(end = 6.dp).size(18.dp))
                                Text("Add Note")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WaitingCountdown(remainingMillis: Long, onCancel: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 32.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(28.dp))
                Spacer(Modifier.height(8.dp))
                Text(
                    text = TimeUtils.formatDurationClock(remainingMillis).removePrefix("00:"),
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "until sleep tracking begins",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        OutlinedButton(onClick = onCancel) {
            Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
            Text("Cancel")
        }
    }
}

@Composable
private fun QualityStars(quality: Int?, onChange: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (i in 1..5) {
            val filled = (quality ?: 0) >= i
            Icon(
                imageVector = if (filled) Icons.Filled.Star else Icons.Outlined.Star,
                contentDescription = "Quality $i",
                tint = if (filled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .clickable { onChange(i) }
                    .padding(4.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EndSessionSheet(onDismiss: () -> Unit, onConfirm: (Mood?, String?, Int?) -> Unit) {
    val sheetState = rememberModalBottomSheetState()
    var selectedMood by remember { mutableStateOf<Mood?>(null) }
    var quality by remember { mutableStateOf<Int?>(null) }
    var notes by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(modifier = Modifier.padding(24.dp).padding(bottom = 24.dp)) {
            Text("How did you sleep?", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Mood.entries.forEach { mood ->
                    val selected = mood == selectedMood
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(MaterialTheme.shapes.medium)
                            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable { selectedMood = mood }
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(text = mood.emoji, style = MaterialTheme.typography.headlineSmall)
                        Text(
                            text = mood.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            Text("Sleep quality", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(8.dp))
            QualityStars(quality = quality, onChange = { quality = it })

            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (optional)") },
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = { onConfirm(selectedMood, notes.ifBlank { null }, quality) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("End Sleep Session", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddNoteSheet(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    val sheetState = rememberModalBottomSheetState()
    var text by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(modifier = Modifier.padding(24.dp).padding(bottom = 24.dp)) {
            Text("Add a note", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("What's on your mind?") },
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = { if (text.isNotBlank()) onConfirm(text) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Note", fontWeight = FontWeight.Bold)
            }
        }
    }
}
