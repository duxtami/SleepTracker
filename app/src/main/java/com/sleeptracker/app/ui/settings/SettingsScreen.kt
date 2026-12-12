@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)

package com.sleeptracker.app.ui.settings

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sleeptracker.app.BuildConfig
import com.sleeptracker.app.data.datastore.START_DELAY_OPTIONS_MINUTES
import com.sleeptracker.app.data.model.ColorStyle
import com.sleeptracker.app.data.model.ThemeMode
import com.sleeptracker.app.ui.components.AppTextField
import com.sleeptracker.app.ui.components.ExpressiveIconBadge
import com.sleeptracker.app.ui.components.ExpressiveSnackbarHost
import com.sleeptracker.app.ui.components.PageHeader
import com.sleeptracker.app.ui.components.SleepTrackerLogoBadge
import com.sleeptracker.app.ui.components.TimeFieldButton
import com.sleeptracker.app.ui.theme.GoogleSansFlexAxes
import com.sleeptracker.app.ui.theme.GroupedItemShapes
import com.sleeptracker.app.ui.theme.SeedAmber
import com.sleeptracker.app.ui.theme.SeedForest
import com.sleeptracker.app.ui.theme.SeedLavender
import com.sleeptracker.app.ui.theme.SeedOcean
import com.sleeptracker.app.ui.theme.SeedRose
import com.sleeptracker.app.ui.theme.SeedSunset
import com.sleeptracker.app.ui.theme.SeedTeal
import com.sleeptracker.app.util.TimeUtils
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val settings by viewModel.settings.collectAsState()
    val backupEvent by viewModel.backupEvent.collectAsState()
    val clearedAllData by viewModel.clearedAllData.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showClearDataConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(backupEvent) {
        val event = backupEvent ?: return@LaunchedEffect
        val message = when (event) {
            is BackupEvent.Success -> event.message
            is BackupEvent.Failure -> event.message
        }
        snackbarHostState.showSnackbar(message)
        viewModel.clearBackupEvent()
    }

    LaunchedEffect(clearedAllData) {
        if (clearedAllData) {
            snackbarHostState.showSnackbar("All sleep data cleared")
            viewModel.clearClearedAllDataFlag()
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        uri?.let { viewModel.exportCsv(context, it) }
    }
    val exportJsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let { viewModel.exportJson(context, it) }
    }
    val importCsvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { viewModel.importCsv(context, it) }
    }
    val importJsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { viewModel.importJson(context, it) }
    }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            PageHeader(
                title = { Text("Settings", fontWeight = FontWeight.Bold) },
                subtitle = { Text("Personalize theme, sleep goal & tracking") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                scrollBehavior = scrollBehavior
            )
        },
        snackbarHost = {
            ExpressiveSnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = 16.dp)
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
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = 32.dp
                ),
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
            ) {
                // =============================================================
                // 1. Appearance & Expressive Theme
                // =============================================================
                item { SectionLabel("Appearance", topPadding = 4.dp) }

                item {
                    Surface(
                        shape = GroupedItemShapes.Top,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ExpressiveIconBadge(
                                    icon = Icons.Filled.DarkMode,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Column {
                                    Text("App Theme", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        "System, Light, Dark or AMOLED Black",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                            ) {
                                val modes = ThemeMode.entries
                                modes.forEachIndexed { index, mode ->
                                    val checked = settings.themeMode == mode
                                    val shapes = when (index) {
                                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                        modes.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                                    }
                                    ToggleButton(
                                        checked = checked,
                                        onCheckedChange = { viewModel.setThemeMode(mode) },
                                        shapes = shapes,
                                        colors = ToggleButtonDefaults.colors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            contentColor = MaterialTheme.colorScheme.onSurface,
                                            checkedContainerColor = MaterialTheme.colorScheme.primary,
                                            checkedContentColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = when (mode) {
                                                ThemeMode.SYSTEM -> Icons.Filled.BrightnessAuto
                                                ThemeMode.LIGHT -> Icons.Filled.LightMode
                                                ThemeMode.DARK -> Icons.Filled.DarkMode
                                                ThemeMode.AMOLED -> Icons.Filled.Contrast
                                            },
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(Modifier.size(4.dp))
                                        Text(
                                            text = when (mode) {
                                                ThemeMode.SYSTEM -> "Auto"
                                                ThemeMode.LIGHT -> "Light"
                                                ThemeMode.DARK -> "Dark"
                                                ThemeMode.AMOLED -> "OLED"
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    item {
                        Surface(
                            shape = GroupedItemShapes.Middle,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                ExpressiveSwitchContent(
                                    icon = Icons.Filled.Palette,
                                    title = "Dynamic color",
                                    subtitle = "Match your wallpaper's accent color",
                                    checked = settings.dynamicColor,
                                    onCheckedChange = viewModel::setDynamicColor
                                )
                                AnimatedVisibility(visible = !settings.dynamicColor) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
                                    ) {
                                        ColorStyle.entries.filter { it != ColorStyle.DYNAMIC }.forEach { style ->
                                            val seedColor = when (style) {
                                                ColorStyle.TEAL -> SeedTeal
                                                ColorStyle.SUNSET -> SeedSunset
                                                ColorStyle.FOREST -> SeedForest
                                                ColorStyle.ROSE -> SeedRose
                                                ColorStyle.OCEAN -> SeedOcean
                                                ColorStyle.AMBER -> SeedAmber
                                                else -> SeedLavender
                                            }
                                            FilterChip(
                                                selected = settings.colorStyle == style,
                                                onClick = { viewModel.setColorStyle(style) },
                                                shape = CircleShape,
                                                border = null,
                                                colors = FilterChipDefaults.filterChipColors(
                                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer
                                                ),
                                                label = { Text(style.name.lowercase().replaceFirstChar { it.uppercase() }) },
                                                leadingIcon = {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(14.dp)
                                                            .clip(CircleShape)
                                                            .background(seedColor)
                                                    )
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Surface(
                        shape = if (settings.useApplicationFont) GroupedItemShapes.Middle else GroupedItemShapes.Bottom,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ExpressiveSwitchContent(
                            icon = Icons.Filled.FontDownload,
                            title = "Google Sans Flex",
                            subtitle = "Expressive rounded variable typeface",
                            checked = settings.useApplicationFont,
                            onCheckedChange = viewModel::setUseApplicationFont
                        )
                    }
                }

                item {
                    AnimatedVisibility(
                        visible = settings.useApplicationFont,
                        enter = fadeIn(spring(stiffness = Spring.StiffnessMedium)) + expandVertically(),
                        exit = fadeOut(tween(150)) + shrinkVertically()
                    ) {
                        GoogleSansFlexCustomizationCard(
                            shape = GroupedItemShapes.Bottom,
                            weightAxis = settings.fontWeightAxis,
                            widthAxis = settings.fontWidthAxis,
                            roundnessAxis = settings.fontRoundnessAxis,
                            onWeightChange = viewModel::setFontWeightAxis,
                            onWidthChange = viewModel::setFontWidthAxis,
                            onRoundnessChange = viewModel::setFontRoundnessAxis,
                            onReset = {
                                viewModel.setFontWeightAxis(GoogleSansFlexAxes.WEIGHT_DEFAULT)
                                viewModel.setFontWidthAxis(GoogleSansFlexAxes.WIDTH_DEFAULT)
                                viewModel.setFontRoundnessAxis(GoogleSansFlexAxes.ROUNDNESS_DEFAULT)
                            }
                        )
                    }
                }

                // =============================================================
                // 2. Sleep Schedule
                // =============================================================
                item { SectionLabel("Sleep Schedule") }

                item {
                    Surface(
                        shape = GroupedItemShapes.Top,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ExpressiveIconBadge(
                                    icon = Icons.Filled.Bedtime,
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Column {
                                    Text("Schedule", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        "Sets your nightly sleep goal",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                                TimeFieldButton(
                                    label = "Bedtime",
                                    hour = settings.scheduleBedtimeHour,
                                    minute = settings.scheduleBedtimeMinute,
                                    onChange = viewModel::setScheduleBedtime,
                                    modifier = Modifier.weight(1f)
                                )
                                TimeFieldButton(
                                    label = "Wake-up time",
                                    hour = settings.scheduleWakeHour,
                                    minute = settings.scheduleWakeMinute,
                                    onChange = viewModel::setScheduleWakeTime,
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.End
                                )
                            }
                        }
                    }
                }

                item {
                    Surface(
                        shape = GroupedItemShapes.Bottom,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Derived Sleep Goal", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            Text(
                                TimeUtils.formatMinutesAsHoursMinutes(settings.sleepGoalMinutes),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // =============================================================
                // 3. Tracking & Reminders
                // =============================================================
                item { SectionLabel("Tracking & Reminders") }

                item {
                    Surface(
                        shape = GroupedItemShapes.Top,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            SettingsDropdownPicker(
                                icon = Icons.Filled.Schedule,
                                label = "Start Time Delay",
                                caption = "Wait before tracking",
                                selectedMinutes = settings.startDelayMinutes,
                                onSelect = viewModel::setStartDelayMinutes
                            )
                        }
                    }
                }

                item {
                    Surface(
                        shape = GroupedItemShapes.Middle,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            SettingsDropdownPicker(
                                icon = Icons.Filled.Bedtime,
                                label = "Smart Analyze Threshold",
                                caption = "Ignore short wake-ups",
                                selectedMinutes = settings.smartAnalyzeThresholdMinutes,
                                onSelect = viewModel::setSmartAnalyzeThresholdMinutes
                            )
                        }
                    }
                }

                item {
                    Surface(
                        shape = GroupedItemShapes.Middle,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            ExpressiveSwitchContent(
                                icon = Icons.Filled.Alarm,
                                title = "Bedtime reminder",
                                subtitle = "Nudge before winding down",
                                checked = settings.bedtimeReminderEnabled,
                                onCheckedChange = { enabled -> viewModel.setBedtimeReminderEnabled(context, enabled) }
                            )
                            AnimatedVisibility(visible = settings.bedtimeReminderEnabled) {
                                Box(modifier = Modifier.padding(start = 18.dp, end = 18.dp, bottom = 14.dp)) {
                                    TimeFieldButton(
                                        label = "Bedtime reminder time",
                                        hour = settings.bedtimeReminderHour,
                                        minute = settings.bedtimeReminderMinute,
                                        onChange = { hour, minute -> viewModel.setBedtimeReminderTime(context, hour, minute) }
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    ExpressiveSwitchRow(
                        icon = Icons.Filled.Visibility,
                        title = "Show time awake on Home",
                        subtitle = "Displays awake duration since wake-up",
                        checked = settings.showAwakeDuration,
                        shape = GroupedItemShapes.Bottom,
                        onCheckedChange = viewModel::setShowAwakeDuration
                    )
                }

                // =============================================================
                // 4. Backup & Storage
                // =============================================================
                item { SectionLabel("Backup & Restore") }

                item {
                    Surface(
                        shape = GroupedItemShapes.Top,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ExpressiveIconBadge(
                                    icon = Icons.Filled.Backup,
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Column {
                                    Text("Export Data", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("Save your sleep history locally", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(onClick = { exportCsvLauncher.launch("sleep_tracker_backup.csv") }, modifier = Modifier.weight(1f)) {
                                    Text("Export CSV")
                                }
                                Button(onClick = { exportJsonLauncher.launch("sleep_tracker_backup.json") }, modifier = Modifier.weight(1f)) {
                                    Text("Export JSON")
                                }
                            }
                        }
                    }
                }

                item {
                    Surface(
                        shape = GroupedItemShapes.Bottom,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Import Backup", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                FilledTonalButton(onClick = { importCsvLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/*")) }, modifier = Modifier.weight(1f)) {
                                    Text("Import CSV")
                                }
                                FilledTonalButton(onClick = { importJsonLauncher.launch(arrayOf("application/json")) }, modifier = Modifier.weight(1f)) {
                                    Text("Import JSON")
                                }
                            }
                        }
                    }
                }

                // =============================================================
                // 5. About SleepTracker Brand Hero Card (LastTrack pattern)
                // =============================================================
                item { SectionLabel("About") }

                item {
                    Surface(
                        shape = GroupedItemShapes.Top,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            SleepTrackerLogoBadge(size = 56.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text("SleepTracker", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(
                                    "Material 3 Expressive · Data stays on device",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.tertiaryContainer
                            ) {
                                Text(
                                    text = "v${BuildConfig.VERSION_NAME}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                item {
                    Surface(
                        shape = GroupedItemShapes.Bottom,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Button) {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/duxtami/SleepTracker"))
                                runCatching { context.startActivity(intent) }
                            }
                    ) {
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            leadingContent = { Icon(Icons.Filled.Code, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                            headlineContent = { Text("Source Code", fontWeight = FontWeight.Medium) },
                            supportingContent = { Text("github.com/duxtami/SleepTracker") },
                            trailingContent = { Icon(Icons.Filled.ChevronRight, contentDescription = null) }
                        )
                    }
                }

                // =============================================================
                // 6. Advanced
                // =============================================================
                item { SectionLabel("Advanced") }

                item {
                    Surface(
                        shape = GroupedItemShapes.Single,
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                ExpressiveIconBadge(
                                    icon = Icons.Filled.DeleteForever,
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Column {
                                    Text("Clear all data", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        "Delete all sleep sessions permanently",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Button(
                                onClick = { showClearDataConfirm = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error,
                                    contentColor = MaterialTheme.colorScheme.onError
                                )
                            ) {
                                Text("Clear")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showClearDataConfirm) {
        AlertDialog(
            onDismissRequest = { showClearDataConfirm = false },
            title = { Text("Clear all sleep data?") },
            text = { Text("Every recorded sleep session will be permanently deleted.") },
            confirmButton = {
                TextButton(onClick = {
                    showClearDataConfirm = false
                    viewModel.clearAllData()
                }) { Text("Clear everything", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showClearDataConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SectionLabel(title: String, topPadding: androidx.compose.ui.unit.Dp = 18.dp) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 12.dp, top = topPadding, bottom = 6.dp)
    )
}

@Composable
private fun ExpressiveSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    checked: Boolean,
    shape: Shape,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
    ) {
        ExpressiveSwitchContent(
            icon = icon,
            title = title,
            subtitle = subtitle,
            checked = checked,
            onCheckedChange = null
        )
    }
}

@Composable
private fun ExpressiveSwitchContent(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?
) {
    ListItem(
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = if (onCheckedChange != null) {
            Modifier.toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
        } else Modifier,
        leadingContent = { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        headlineContent = { Text(title, fontWeight = FontWeight.Medium) },
        supportingContent = subtitle?.let { { Text(it) } },
        trailingContent = {
            Switch(
                checked = checked,
                onCheckedChange = null,
                colors = SwitchDefaults.colors(
                    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    uncheckedBorderColor = Color.Transparent,
                    disabledUncheckedBorderColor = Color.Transparent
                ),
                thumbContent = {
                    Icon(
                        imageVector = if (checked) Icons.Filled.Check else Icons.Filled.Close,
                        contentDescription = null,
                        modifier = Modifier.size(SwitchDefaults.IconSize)
                    )
                }
            )
        }
    )
}

@Composable
private fun SettingsDropdownPicker(
    icon: ImageVector,
    label: String,
    caption: String,
    selectedMinutes: Int,
    onSelect: (Int) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var showCustomDialog by remember { mutableStateOf(false) }
    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = true },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                    Text(label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    Text(caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Text(
                    if (selectedMinutes == 0) "Off" else "${selectedMinutes}m",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            START_DELAY_OPTIONS_MINUTES.forEach { minutes ->
                DropdownMenuItem(
                    text = { Text(if (minutes == 0) "Off" else "$minutes minutes") },
                    onClick = { onSelect(minutes); expanded = false }
                )
            }
            DropdownMenuItem(
                text = { Text("Custom...") },
                onClick = { showCustomDialog = true; expanded = false }
            )
        }
    }

    if (showCustomDialog) {
        var customValue by remember { mutableStateOf(if (selectedMinutes == 0) "" else selectedMinutes.toString()) }
        AlertDialog(
            onDismissRequest = { showCustomDialog = false },
            title = { Text("Custom value") },
            text = {
                AppTextField(
                    value = customValue,
                    onValueChange = { customValue = it.filter { char -> char.isDigit() } },
                    label = { Text("Minutes") },
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                    ),
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    customValue.toIntOrNull()?.let { onSelect(it) }
                    showCustomDialog = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showCustomDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun GoogleSansFlexCustomizationCard(
    shape: Shape,
    weightAxis: Float,
    widthAxis: Float,
    roundnessAxis: Float,
    onWeightChange: (Float) -> Unit,
    onWidthChange: (Float) -> Unit,
    onRoundnessChange: (Float) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "flexCardChevronRotation"
    )

    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .clickable(onClickLabel = if (expanded) "Collapse" else "Expand") { expanded = !expanded }
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
                    Text("Typography Axes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Adjust font weight, width, and roundness",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = Icons.Filled.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.graphicsLayer { rotationZ = rotation }
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn(spring(stiffness = Spring.StiffnessMedium)) + expandVertically(),
                exit = fadeOut(tween(150)) + shrinkVertically()
            ) {
                Column(modifier = Modifier.padding(top = 16.dp)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = onReset) { Text("Reset to default") }
                    }
                    AxisSliderRow(
                        label = "Weight",
                        value = weightAxis,
                        range = GoogleSansFlexAxes.WEIGHT_RANGE,
                        valueLabel = weightAxis.roundToInt().toString(),
                        onValueChange = onWeightChange
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    AxisSliderRow(
                        label = "Width",
                        value = widthAxis,
                        range = GoogleSansFlexAxes.WIDTH_RANGE,
                        valueLabel = "${widthAxis.roundToInt()}%",
                        onValueChange = onWidthChange
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    AxisSliderRow(
                        label = "Roundness",
                        value = roundnessAxis,
                        range = GoogleSansFlexAxes.ROUNDNESS_RANGE,
                        valueLabel = "${roundnessAxis.roundToInt()}%",
                        onValueChange = onRoundnessChange
                    )
                }
            }
        }
    }
}

@Composable
private fun AxisSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueLabel: String,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(valueLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            modifier = Modifier.semantics { contentDescription = "$label: $valueLabel" }
        )
    }
}
