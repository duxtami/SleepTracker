@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalFoundationApi::class)

package com.sleeptracker.app.ui.timeline

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.sleeptracker.app.data.datastore.START_DELAY_OPTIONS_MINUTES
import com.sleeptracker.app.data.model.Mood
import com.sleeptracker.app.data.model.SleepSession
import com.sleeptracker.app.ui.components.AppTextField
import com.sleeptracker.app.ui.components.CookieBadgeShape
import com.sleeptracker.app.ui.components.DateTimeFieldRow
import com.sleeptracker.app.ui.components.ExpressiveIconBadge
import com.sleeptracker.app.ui.components.ExpressiveSnackbarHost
import com.sleeptracker.app.ui.navigation.LocalBottomBarSpace
import com.sleeptracker.app.ui.navigation.LocalNavBarWidth
import com.sleeptracker.app.ui.theme.GroupedItemShapes
import com.sleeptracker.app.util.BedtimeDetector
import com.sleeptracker.app.util.TimeUtils
import kotlinx.coroutines.launch
import java.time.ZoneId

@Composable
fun TimelineScreen(
    viewModel: TimelineViewModel,
    onOpenDetails: (Long) -> Unit,
    onOpenSettings: () -> Unit = {},
    modifier: Modifier = Modifier,
    addRequestTrigger: Int = 0
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showAddSheet by remember { mutableStateOf(false) }
    var editingSession by remember { mutableStateOf<SleepSession?>(null) }
    val expandedMonths = remember { mutableStateOf(setOf(TimeUtils.monthKey(System.currentTimeMillis()))) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<Long>()) }
    var searchExpanded by remember { mutableStateOf(false) }

    var lastHandledAddTrigger by remember { mutableStateOf(addRequestTrigger) }
    LaunchedEffect(addRequestTrigger) {
        if (addRequestTrigger != lastHandledAddTrigger) {
            lastHandledAddTrigger = addRequestTrigger
            showAddSheet = true
        }
    }

    fun exitSelectionMode() {
        selectionMode = false
        selectedIds = emptySet()
    }

    fun deleteWithUndo(sessions: List<SleepSession>) {
        sessions.forEach { viewModel.deleteSession(it) }
        scope.launch {
            val label = if (sessions.size == 1) "Sleep deleted" else "${sessions.size} entries deleted"
            val result = snackbarHostState.showSnackbar(
                message = label,
                actionLabel = "UNDO",
                duration = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) {
                sessions.forEach { viewModel.restoreSession(it) }
            } else {
                sessions.forEach { viewModel.confirmPermanentDelete(it.id) }
            }
        }
    }

    val bottomBarSpace = LocalBottomBarSpace.current
    val navBarWidth = LocalNavBarWidth.current
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val totalCount = state.groups.sumOf { it.sessions.size }

    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            contentWindowInsets = WindowInsets(0),
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                LargeFlexibleTopAppBar(
                    title = {
                        Text(
                            if (selectionMode) "${selectedIds.size} selected" else "History",
                            fontWeight = FontWeight.Bold
                        )
                    },
                    subtitle = {
                        Text(
                            if (selectionMode) "Tap entries to select" else "$totalCount recorded nights"
                        )
                    },
                    navigationIcon = {
                        if (selectionMode) {
                            IconButton(onClick = { exitSelectionMode() }) {
                                Icon(Icons.Filled.Close, contentDescription = "Cancel selection")
                            }
                        }
                    },
                    actions = {
                        if (selectionMode) {
                            IconButton(onClick = {
                                val toDelete = state.groups.flatMap { it.sessions }.filter { selectedIds.contains(it.id) }
                                deleteWithUndo(toDelete)
                                exitSelectionMode()
                            }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete selected")
                            }
                        } else {
                            IconButton(onClick = { searchExpanded = !searchExpanded }) {
                                Icon(
                                    if (searchExpanded) Icons.Filled.Close else Icons.Filled.Search,
                                    contentDescription = "Search"
                                )
                            }
                            IconButton(onClick = onOpenSettings) {
                                Icon(Icons.Filled.Settings, contentDescription = "Settings")
                            }
                        }
                    },
                    scrollBehavior = scrollBehavior
                )
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxSize()
                ) {
                    val focusManager = LocalFocusManager.current
                    val focusRequester = remember { FocusRequester() }

                    AnimatedVisibility(visible = searchExpanded && !selectionMode) {
                        LaunchedEffect(searchExpanded) {
                            if (searchExpanded) focusRequester.requestFocus()
                        }
                        AppTextField(
                            value = state.searchQuery,
                            onValueChange = { viewModel.updateSearch(it) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                                .focusRequester(focusRequester)
                                .onFocusChanged { focusState ->
                                    if (!focusState.isFocused && state.searchQuery.isEmpty()) {
                                        searchExpanded = false
                                    }
                                },
                            placeholder = { Text("Search notes, mood, tags") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            trailingIcon = {
                                IconButton(onClick = {
                                    if (state.searchQuery.isNotEmpty()) {
                                        viewModel.updateSearch("")
                                    } else {
                                        focusManager.clearFocus()
                                        searchExpanded = false
                                    }
                                }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Clear search")
                                }
                            },
                            singleLine = true,
                            shape = CircleShape
                        )
                    }

                    if (state.groups.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(bottom = bottomBarSpace),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(32.dp)
                            ) {
                                ExpressiveIconBadge(
                                    icon = Icons.Filled.Bedtime,
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    shape = CookieBadgeShape,
                                    size = 76.dp,
                                    iconSize = 36.dp
                                )
                                Text(
                                    text = if (state.searchQuery.isBlank()) "No sleep sessions yet" else "No matching sessions",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (state.searchQuery.isBlank()) "Tap + to log your first night." else "No results for \"${state.searchQuery}\"",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 8.dp,
                                bottom = bottomBarSpace + 28.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            state.groups.forEach { group ->
                                val isExpanded = state.searchQuery.isNotBlank() || expandedMonths.value.contains(group.monthKey) || state.groups.size == 1
                                item(key = "header_${group.monthKey}") {
                                    val rotation by animateFloatAsState(
                                        targetValue = if (isExpanded) 180f else 0f,
                                        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
                                        label = "monthChevronRotation"
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 12.dp, bottom = 4.dp)
                                            .clip(MaterialTheme.shapes.large)
                                            .clickable(
                                                onClickLabel = if (isExpanded) "Collapse ${group.label}" else "Expand ${group.label}"
                                            ) {
                                                expandedMonths.value = if (isExpanded) expandedMonths.value - group.monthKey else expandedMonths.value + group.monthKey
                                            }
                                            .heightIn(min = 44.dp)
                                            .padding(horizontal = 8.dp, vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                group.label,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.secondaryContainer
                                            ) {
                                                Text(
                                                    text = "${group.sessions.size}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Icon(
                                            Icons.Filled.ExpandMore,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.graphicsLayer { rotationZ = rotation }
                                        )
                                    }
                                }
                                if (isExpanded) {
                                    itemsIndexed(group.sessions, key = { _, it -> it.id }) { idx, session ->
                                        val itemShape = GroupedItemShapes.forIndex(idx, group.sessions.size)
                                        SessionCard(
                                            session = session,
                                            shape = itemShape,
                                            selectionMode = selectionMode,
                                            isSelected = selectedIds.contains(session.id),
                                            modifier = Modifier.animateItem(
                                                placementSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
                                            ),
                                            onTap = {
                                                if (selectionMode) {
                                                    selectedIds = if (selectedIds.contains(session.id)) selectedIds - session.id else selectedIds + session.id
                                                    if (selectedIds.isEmpty()) selectionMode = false
                                                } else {
                                                    onOpenDetails(session.id)
                                                }
                                            },
                                            onLongPress = {
                                                if (!selectionMode) {
                                                    selectionMode = true
                                                    selectedIds = setOf(session.id)
                                                }
                                            },
                                            onDelete = { deleteWithUndo(listOf(session)) },
                                            onEdit = { editingSession = session }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        ExpressiveSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = bottomBarSpace + 8.dp)
                .width(navBarWidth.coerceAtLeast(280.dp))
        )
    }

    if (showAddSheet) {
        SessionEditorSheet(
            initial = null,
            settings = state.settings,
            onDismiss = { showAddSheet = false },
            onSave = { start, end, mood, quality, notes, tags, delayUsed, totalPausedMillis ->
                viewModel.addManualSession(start, end ?: start, mood, quality, notes, tags, delayUsed, totalPausedMillis)
                showAddSheet = false
            }
        )
    }

    editingSession?.let { session ->
        SessionEditorSheet(
            initial = session,
            settings = state.settings,
            onDismiss = { editingSession = null },
            onSave = { start, end, mood, quality, notes, tags, delayUsed, totalPausedMillis ->
                viewModel.updateSession(session, start, end, mood, quality, notes, tags, delayUsed, totalPausedMillis)
                editingSession = null
            }
        )
    }
}

@Composable
private fun SessionCard(
    session: SleepSession,
    shape: Shape,
    selectionMode: Boolean,
    isSelected: Boolean,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    onDelete: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (selectionMode) {
        Surface(
            shape = shape,
            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
            contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
            modifier = modifier
                .fillMaxWidth()
                .clip(shape)
                .combinedClickable(onClick = onTap, onLongClick = onLongPress)
        ) {
            SessionCardContent(session = session, leadingSelectionIcon = isSelected)
        }
        return
    }

    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.EndToStart -> {
                    onDelete()
                    true
                }
                SwipeToDismissBoxValue.StartToEnd -> {
                    onEdit()
                    false
                }
                SwipeToDismissBoxValue.Settled -> false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier,
        backgroundContent = {
            val isEditSide = dismissState.dismissDirection == SwipeToDismissBoxValue.StartToEnd
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (isEditSide) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer,
                        shape
                    )
                    .padding(horizontal = 24.dp),
                contentAlignment = if (isEditSide) Alignment.CenterStart else Alignment.CenterEnd
            ) {
                Icon(
                    if (isEditSide) Icons.Filled.Edit else Icons.Filled.Delete,
                    contentDescription = if (isEditSide) "Edit" else "Delete",
                    tint = if (isEditSide) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }
    ) {
        Surface(
            shape = shape,
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .combinedClickable(onClick = onTap, onLongClick = onLongPress)
        ) {
            SessionCardContent(session = session, leadingSelectionIcon = null)
        }
    }
}

@Composable
private fun SessionCardContent(session: SleepSession, leadingSelectionIcon: Boolean?) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.Top
    ) {
        // Scalloped badge inspired by LastTrack's FormatBadge
        Surface(
            shape = CookieBadgeShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(50.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (leadingSelectionIcon != null) {
                    Icon(
                        if (leadingSelectionIcon) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (leadingSelectionIcon) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp)
                    )
                } else if (session.mood != null) {
                    Text(session.mood.emoji, style = MaterialTheme.typography.titleLarge)
                } else {
                    Icon(Icons.Filled.Bedtime, contentDescription = null, modifier = Modifier.size(22.dp))
                }
            }
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = TimeUtils.formatDurationShort(session.durationMillis),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = TimeUtils.formatDate(session.startEpochMillis),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Text(
                text = "${TimeUtils.formatTime(session.startEpochMillis)} → ${session.endEpochMillis?.let { TimeUtils.formatTime(it) } ?: "—"}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (session.totalPausedMillis > 0) {
                Text(
                    text = "Includes ${TimeUtils.formatDurationShort(session.totalPausedMillis)} awake",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            session.qualityRating?.let { quality ->
                Row(
                    modifier = Modifier.padding(top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    repeat(5) { i ->
                        Icon(
                            if (i < quality) Icons.Filled.Star else Icons.Outlined.Star,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            if (session.notes.isNotBlank()) {
                Text(
                    text = session.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            if (session.tags.isNotEmpty()) {
                Row(
                    modifier = Modifier.padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    session.tags.forEach { tag ->
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            Text(
                                tag,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetectionCaption(detection: BedtimeDetector.Result?, zone: ZoneId) {
    when (detection) {
        is BedtimeDetector.Result.Detected -> {
            val durationLabel = TimeUtils.formatDurationShort(detection.endEpochMillis - detection.startEpochMillis)
            val sourceLabel = when (detection.source) {
                BedtimeDetector.Source.SCREEN_EVENTS -> "your screen's longest continuous off period"
                BedtimeDetector.Source.APP_INACTIVITY_GAP -> "your longest recent stretch without phone activity"
            }
            Text(
                "Set Start to ${TimeUtils.formatTime(detection.startEpochMillis, zone.id)} and End to " +
                    "${TimeUtils.formatTime(detection.endEpochMillis, zone.id)} ($durationLabel), based on $sourceLabel",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        BedtimeDetector.Result.Unavailable -> {
            Text(
                "Couldn't detect a sleep period automatically this time - set Start and End manually instead",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        BedtimeDetector.Result.PermissionRequired, null -> Unit
    }
}

@Composable
internal fun SessionEditorSheet(
    initial: SleepSession?,
    settings: com.sleeptracker.app.data.datastore.AppSettings,
    onDismiss: () -> Unit,
    onSave: (start: Long, end: Long?, mood: Mood?, quality: Int?, notes: String, tags: List<String>, delayUsed: Int, totalPausedMillis: Long) -> Unit
) {
    val sheetState = rememberModalBottomSheetState()
    val now = System.currentTimeMillis()
    val zone = remember(initial) { initial?.zone ?: ZoneId.systemDefault() }
    var startMillis by remember(initial) { mutableStateOf(initial?.startEpochMillis ?: (now - 8 * 60 * 60 * 1000)) }
    var endMillis by remember(initial) { mutableStateOf(initial?.endEpochMillis ?: now) }
    var notes by remember(initial) { mutableStateOf(initial?.notes ?: "") }
    var tagsText by remember(initial) { mutableStateOf(initial?.tags?.joinToString(", ") ?: "") }
    var selectedMood by remember(initial) { mutableStateOf(initial?.mood) }
    var quality by remember(initial) { mutableStateOf(initial?.qualityRating) }
    var delayUsed by remember(initial) { mutableStateOf(initial?.startDelayMinutesUsed ?: 0) }
    var totalPausedMillis by remember(initial) { mutableStateOf(initial?.totalPausedMillis ?: 0L) }
    var delayMenuExpanded by remember { mutableStateOf(false) }
    var showCustomDelayDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current
    var sleepDetection by remember(initial) { mutableStateOf<BedtimeDetector.Result?>(null) }
    var showUsageAccessDialog by remember { mutableStateOf(false) }
    var showRecentPeriodsDialog by remember { mutableStateOf(false) }
    var smartAnalyzeEnabled by remember { mutableStateOf(true) }
    var recentPeriods by remember(initial) { mutableStateOf<List<BedtimeDetector.ScreenOffPeriod>>(emptyList()) }
    var awaitingUsageAccessGrant by remember { mutableStateOf(false) }

    fun runSleepDetection() {
        val result = BedtimeDetector.detectLongestScreenOffPeriod(context, settings, smartAnalyzeEnabled)
        sleepDetection = result
        when (result) {
            is BedtimeDetector.Result.Detected -> {
                startMillis = result.startEpochMillis
                endMillis = result.endEpochMillis
                totalPausedMillis = result.totalPausedMillis
            }
            BedtimeDetector.Result.PermissionRequired -> {
                awaitingUsageAccessGrant = true
                showUsageAccessDialog = true
            }
            BedtimeDetector.Result.Unavailable -> Unit
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && awaitingUsageAccessGrant) {
                awaitingUsageAccessGrant = false
                if (BedtimeDetector.hasUsageAccess(context)) {
                    runSleepDetection()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(modifier = Modifier.padding(24.dp).padding(bottom = 24.dp)) {
            Text(
                text = if (initial == null) "Add sleep entry" else "Edit sleep entry",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(16.dp))

            DateTimeFieldRow(
                label = "Start",
                epochMillis = startMillis,
                zoneId = zone,
                onChange = { startMillis = it }
            )
            Spacer(modifier = Modifier.height(12.dp))
            DateTimeFieldRow(
                label = "End",
                epochMillis = endMillis,
                zoneId = zone,
                onChange = { endMillis = it }
            )

            if (initial == null) {
                Spacer(modifier = Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    FilledTonalButton(
                        onClick = {
                            if (BedtimeDetector.hasUsageAccess(context)) {
                                runSleepDetection()
                            } else {
                                awaitingUsageAccessGrant = true
                                showUsageAccessDialog = true
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Bedtime, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Detect longest screen-off time")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(
                        onClick = {
                            if (BedtimeDetector.hasUsageAccess(context)) {
                                recentPeriods = BedtimeDetector.findRecentScreenOffPeriods(context, settings, smartAnalyzeEnabled)
                                showRecentPeriodsDialog = true
                            } else {
                                awaitingUsageAccessGrant = true
                                showUsageAccessDialog = true
                            }
                        }
                    ) {
                        Text("View recent")
                    }
                }
                DetectionCaption(detection = sleepDetection, zone = zone)
            }

            Spacer(modifier = Modifier.height(20.dp))
            Text("Mood", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Mood.entries.forEach { mood ->
                    val selected = mood == selectedMood
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(MaterialTheme.shapes.medium)
                            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable { selectedMood = mood }
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(mood.emoji, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            Text("Sleep quality", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (i in 1..5) {
                    val filled = (quality ?: 0) >= i
                    Icon(
                        imageVector = if (filled) Icons.Filled.Star else Icons.Outlined.Star,
                        contentDescription = "Quality $i",
                        tint = if (filled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.clickable { quality = i }.padding(4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Box {
                Column(modifier = Modifier.fillMaxWidth().clickable { delayMenuExpanded = true }) {
                    Text("Start delay used", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        if (delayUsed == 0) "Off" else "$delayUsed minutes",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                DropdownMenu(expanded = delayMenuExpanded, onDismissRequest = { delayMenuExpanded = false }) {
                    START_DELAY_OPTIONS_MINUTES.forEach { minutes ->
                        DropdownMenuItem(
                            text = { Text(if (minutes == 0) "Off" else "$minutes minutes") },
                            onClick = { delayUsed = minutes; delayMenuExpanded = false }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Custom...") },
                        onClick = { showCustomDelayDialog = true; delayMenuExpanded = false }
                    )
                }
            }

            if (showCustomDelayDialog) {
                var customValue by remember { mutableStateOf(if (delayUsed == 0) "" else delayUsed.toString()) }
                AlertDialog(
                    onDismissRequest = { showCustomDelayDialog = false },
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
                            customValue.toIntOrNull()?.let { delayUsed = it }
                            showCustomDelayDialog = false
                        }) { Text("OK") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showCustomDelayDialog = false }) { Text("Cancel") }
                    }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            AppTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            AppTextField(
                value = tagsText,
                onValueChange = { tagsText = it },
                label = { Text("Tags (comma separated)") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = {
                    val tags = tagsText.split(",").map { it.trim() }.filter { it.isNotBlank() }
                    onSave(startMillis, endMillis, selectedMood, quality, notes, tags, delayUsed, totalPausedMillis)
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = endMillis > startMillis
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showUsageAccessDialog) {
        AlertDialog(
            onDismissRequest = {
                showUsageAccessDialog = false
                awaitingUsageAccessGrant = false
            },
            icon = { Icon(Icons.Filled.Bedtime, contentDescription = null) },
            title = { Text("Allow usage access?") },
            text = {
                Text(
                    "SleepTracker can estimate your sleep period from the longest stretch your " +
                        "screen stayed off. That needs Usage Access, which Android only lets " +
                        "you grant from Settings - SleepTracker only reads the timing of that, " +
                        "never which apps you used, and nothing leaves your device."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showUsageAccessDialog = false
                    BedtimeDetector.openUsageAccessSettings(context)
                }) { Text("Open Settings") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showUsageAccessDialog = false
                    awaitingUsageAccessGrant = false
                }) { Text("Not now") }
            }
        )
    }

    if (showRecentPeriodsDialog) {
        AlertDialog(
            onDismissRequest = { showRecentPeriodsDialog = false },
            icon = { Icon(Icons.Filled.Bedtime, contentDescription = null) },
            title = { Text("Recent screen-off periods") },
            text = {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth().clickable {
                            smartAnalyzeEnabled = !smartAnalyzeEnabled
                            recentPeriods = BedtimeDetector.findRecentScreenOffPeriods(context, settings, smartAnalyzeEnabled)
                        }.padding(vertical = 8.dp)
                    ) {
                        Text("Smart Analyze (merge short wake-ups)", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f).padding(end = 16.dp))
                        androidx.compose.material3.Switch(
                            checked = smartAnalyzeEnabled,
                            colors = androidx.compose.material3.SwitchDefaults.colors(
                                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                uncheckedBorderColor = androidx.compose.ui.graphics.Color.Transparent,
                                disabledUncheckedBorderColor = androidx.compose.ui.graphics.Color.Transparent
                            ),
                            onCheckedChange = {
                                smartAnalyzeEnabled = it
                                recentPeriods = BedtimeDetector.findRecentScreenOffPeriods(context, settings, smartAnalyzeEnabled)
                            }
                        )
                    }
                    if (recentPeriods.isEmpty()) {
                        Text(
                            "No screen-off stretches of an hour or longer were found in the last 24 hours.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    } else {
                        LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                            items(recentPeriods) { period ->
                                val durationLabel = TimeUtils.formatDurationShort(period.endEpochMillis - period.startEpochMillis - period.totalPausedMillis)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(MaterialTheme.shapes.small)
                                        .clickable {
                                            startMillis = period.startEpochMillis
                                            endMillis = period.endEpochMillis
                                            totalPausedMillis = period.totalPausedMillis
                                            sleepDetection = null
                                            showRecentPeriodsDialog = false
                                        }
                                        .padding(vertical = 10.dp, horizontal = 4.dp)
                                ) {
                                    Text(
                                        TimeUtils.formatDate(period.startEpochMillis, zone.id),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        "${TimeUtils.formatTime(period.startEpochMillis, zone.id)} → " +
                                            TimeUtils.formatTime(period.endEpochMillis, zone.id),
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        durationLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (period.totalPausedMillis > 0) {
                                        Text(
                                            "Merged ${TimeUtils.formatDurationShort(period.totalPausedMillis)} awake",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showRecentPeriodsDialog = false }) { Text("Close") }
            }
        )
    }
}
