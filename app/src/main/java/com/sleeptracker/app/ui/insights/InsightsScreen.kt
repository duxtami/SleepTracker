@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalFoundationApi::class)

package com.sleeptracker.app.ui.insights

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sleeptracker.app.ui.components.BarChart
import com.sleeptracker.app.ui.components.BarData
import com.sleeptracker.app.ui.components.ChartStyle
import com.sleeptracker.app.ui.components.CookieBadgeShape
import com.sleeptracker.app.ui.components.ExpressiveCard
import com.sleeptracker.app.ui.components.ExpressiveIconBadge
import com.sleeptracker.app.ui.components.HeatmapGrid
import com.sleeptracker.app.ui.components.SectionHeader
import com.sleeptracker.app.ui.components.StatCard
import com.sleeptracker.app.ui.navigation.LocalBottomBarSpace
import com.sleeptracker.app.ui.theme.GroupedItemShapes
import com.sleeptracker.app.util.TimeUtils
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

@Composable
fun InsightsScreen(
    viewModel: InsightsViewModel,
    onOpenSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val bottomBarSpace = LocalBottomBarSpace.current
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text("Insights", fontWeight = FontWeight.Bold) },
                subtitle = { Text("Trends, rhythm & sleep consistency") },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Filled.Settings, contentDescription = "Settings")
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
            LazyColumn(
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = bottomBarSpace + 28.dp
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
            ) {
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        InsightsRange.entries.forEach { range ->
                            val selected = state.range == range
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.selectRange(range) },
                                leadingIcon = if (selected) {
                                    { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null,
                                label = { Text(range.label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                                shape = CircleShape,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }
                }

                if (!state.hasEnoughData) {
                    item { EmptyState() }
                } else {
                    item {
                        AnimatedContent(
                            targetState = state,
                            transitionSpec = {
                                fadeIn(animationSpec = spring(stiffness = Spring.StiffnessLow)) togetherWith
                                    fadeOut(animationSpec = spring(stiffness = Spring.StiffnessLow))
                            },
                            label = "insights_content"
                        ) { targetState ->
                            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                HeroStat(targetState)
                                TrendsSection(targetState)
                                WeeklyRhythmSection(targetState)
                                SleepBreakdownSection(targetState)
                                ConsistencyScoreCard(targetState)
                                CalendarView(targetState)
                                RecordsSection(targetState)
                                RhythmChart(targetState)
                                HeatmapSection(targetState)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HeroStat(state: InsightsUiState) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Icon(
                imageVector = Icons.Filled.NightsStay,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.08f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(144.dp)
                    .offset(x = 24.dp, y = 26.dp)
                    .rotate(-14f)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "AVERAGE SLEEP",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f)
                    )
                    Text(
                        text = TimeUtils.formatDurationShort(state.insights.averageDurationMillis),
                        style = MaterialTheme.typography.displayLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "Over ${state.insights.sessionCount} sessions",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                ExpressiveIconBadge(
                    icon = Icons.Filled.Bedtime,
                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    shape = CookieBadgeShape,
                    size = 64.dp,
                    iconSize = 30.dp
                )
            }
        }
    }
}

@Composable
fun TrendsSection(state: InsightsUiState) {
    ExpressiveCard {
        SectionHeader(title = "Trends")
        Spacer(modifier = Modifier.height(16.dp))

        val formatter = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())
        val recentSessions = state.chronologicalData.takeLast(14)

        val chartData = recentSessions.map { session ->
            val date = session.startInstant.atZone(session.zone).toLocalDate()
            val dateStr = date.format(formatter)
            val hours = session.durationMillis / 3600000f
            BarData(
                value = hours,
                label = date.dayOfMonth.toString(),
                tooltipText = dateStr + "\n" + TimeUtils.formatDurationShort(session.durationMillis)
            )
        }

        if (chartData.isNotEmpty()) {
            BarChart(
                data = chartData,
                chartStyle = ChartStyle.Area,
                yAxisLabelFormatter = { "${it.toInt()}h" }
            )
        } else {
            Text("Not enough data to show trends", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun SleepBreakdownSection(state: InsightsUiState) {
    if (state.chronologicalData.isEmpty()) return

    val goodCount = state.chronologicalData.count { it.durationMillis >= 7 * 3600000L }
    val fairCount = state.chronologicalData.count { it.durationMillis in (5 * 3600000L)..(7 * 3600000L - 1) }
    val poorCount = state.chronologicalData.count { it.durationMillis < 5 * 3600000L }
    val total = (goodCount + fairCount + poorCount).coerceAtLeast(1)

    val goodPct = (goodCount.toFloat() / total * 100).toInt()
    val fairPct = (fairCount.toFloat() / total * 100).toInt()
    val poorPct = (poorCount.toFloat() / total * 100).toInt()

    val goodColor = MaterialTheme.colorScheme.primary
    val fairColor = MaterialTheme.colorScheme.tertiary
    val poorColor = MaterialTheme.colorScheme.error

    ExpressiveCard {
        SectionHeader(title = "Sleep Breakdown")
        Spacer(modifier = Modifier.height(22.dp))

        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.size(120.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.size(120.dp)) {
                    val strokeWidth = 22.dp.toPx()
                    var currentStartAngle = -90f

                    val drawArcSegment = { count: Int, color: Color ->
                        if (count > 0) {
                            val sweepAngle = (count.toFloat() / total) * 360f
                            drawArc(
                                color = color,
                                startAngle = currentStartAngle,
                                sweepAngle = (sweepAngle - 3f).coerceAtLeast(1f),
                                useCenter = false,
                                style = Stroke(strokeWidth, cap = StrokeCap.Round)
                            )
                            currentStartAngle += sweepAngle
                        }
                    }

                    drawArcSegment(goodCount, goodColor)
                    drawArcSegment(fairCount, fairColor)
                    drawArcSegment(poorCount, poorColor)
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$total", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text("nights", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Spacer(modifier = Modifier.width(28.dp))

            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                val drawLegendRow = @Composable { label: String, count: Int, pct: Int, color: Color ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(color))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Text("$pct% ($count nights)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                if (goodCount > 0) drawLegendRow("Good (7h+)", goodCount, goodPct, goodColor)
                if (fairCount > 0) drawLegendRow("Fair (5-7h)", fairCount, fairPct, fairColor)
                if (poorCount > 0) drawLegendRow("Poor (<5h)", poorCount, poorPct, poorColor)
            }
        }
    }
}

@Composable
fun WeeklyRhythmSection(state: InsightsUiState) {
    var selectedChart by remember { mutableIntStateOf(0) }
    val options = listOf("Duration", "Consist.", "Debt")

    ExpressiveCard {
        SectionHeader(title = "Weekly Rhythm")
        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
        ) {
            options.forEachIndexed { index, label ->
                val shapes = when (index) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                }
                ToggleButton(
                    checked = index == selectedChart,
                    onCheckedChange = { selectedChart = index },
                    shapes = shapes,
                    colors = ToggleButtonDefaults.toggleButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        checkedContainerColor = MaterialTheme.colorScheme.primary,
                        checkedContentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(24.dp))

        val days = listOf("M", "T", "W", "T", "F", "S", "S")
        val todayDayOfWeek = LocalDate.now().dayOfWeek.value
        val chartData = (1..7).map { dayOfWeek ->
            val stat = state.weekdayStats[dayOfWeek] ?: WeekdayStats(0L, 100, 0)
            val value = when (selectedChart) {
                0 -> stat.durationMillis / 3_600_000f
                1 -> stat.consistencyPercent.toFloat()
                else -> stat.debtMinutes.toFloat() / 60f
            }
            val isEmpty = dayOfWeek > todayDayOfWeek
            BarData(
                value = if (isEmpty) 0f else value,
                label = days[dayOfWeek - 1],
                isToday = dayOfWeek == todayDayOfWeek,
                isEmpty = isEmpty
            )
        }

        val targetIndex = if (selectedChart == 2) {
            chartData.indices.filter { !chartData[it].isEmpty }.minByOrNull { chartData[it].value } ?: 0
        } else {
            chartData.indices.maxByOrNull { chartData[it].value } ?: 0
        }
        val finalData = chartData.mapIndexed { index, data ->
            val shouldHighlight = index == targetIndex && !data.isEmpty && (selectedChart == 2 || data.value > 0)
            data.copy(isHighlight = shouldHighlight)
        }

        val calloutText = if (finalData.any { it.isHighlight }) {
            val idx = finalData.indexOfFirst { it.isHighlight }
            val dayName = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")[idx]
            val valueStr = when (selectedChart) {
                0 -> TimeUtils.formatDurationShort((finalData[idx].value * 3_600_000f).toLong())
                1 -> "${finalData[idx].value.toInt()}%"
                else -> if (finalData[idx].value >= 1f) "${finalData[idx].value.toInt()}h ${(finalData[idx].value % 1 * 60).toInt()}m" else "${(finalData[idx].value % 1 * 60).toInt()}m"
            }
            val prefix = when (selectedChart) {
                0 -> "Best night:"
                1 -> "Most consistent:"
                else -> "Lowest debt:"
            }
            "$prefix $dayName, $valueStr"
        } else null

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.large
                )
                .padding(16.dp)
        ) {
            BarChart(
                data = finalData,
                calloutText = calloutText,
                yAxisLabelFormatter = {
                    when (selectedChart) {
                        0 -> "${it.toInt()}h"
                        1 -> "${it.toInt()}%"
                        else -> if (it >= 1f) "${it.toInt()}h ${(it % 1 * 60).toInt()}m" else "${(it % 1 * 60).toInt()}m"
                    }
                }
            )
        }
    }
}

@Composable
fun ConsistencyScoreCard(state: InsightsUiState) {
    ExpressiveCard {
        SectionHeader(title = "Consistency Score")
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { state.insights.consistencyPercent / 100f },
                    modifier = Modifier.size(120.dp),
                    color = MaterialTheme.colorScheme.secondary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    strokeWidth = 12.dp,
                    strokeCap = StrokeCap.Round
                )
                Text(
                    text = "${state.insights.consistencyPercent}%",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxWidth()) {
                StatCard(
                    label = "Avg Bedtime",
                    value = state.insights.averageBedtimeMinutesOfDay?.let { minutesToClock(it) } ?: "—",
                    shape = GroupedItemShapes.Top,
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    label = "Avg Wake Time",
                    value = state.insights.averageWakeMinutesOfDay?.let { minutesToClock(it) } ?: "—",
                    shape = GroupedItemShapes.Top,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxWidth()) {
                StatCard(
                    label = "Current Streak",
                    value = "${state.insights.currentStreakDays} days",
                    shape = GroupedItemShapes.Bottom,
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    label = "Total Sessions",
                    value = "${state.insights.sessionCount}",
                    shape = GroupedItemShapes.Bottom,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun CalendarView(state: InsightsUiState) {
    ExpressiveCard {
        SectionHeader(title = "Sleep History")
        Spacer(modifier = Modifier.height(16.dp))

        val today = LocalDate.now()
        val pageCount = 12
        val pagerState = rememberPagerState(
            initialPage = pageCount - 1,
            pageCount = { pageCount }
        )

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            val monthOffset = page - (pageCount - 1)
            val targetDate = today.plusMonths(monthOffset.toLong())
            val daysInMonth = targetDate.lengthOfMonth()
            val firstDayOfMonth = targetDate.withDayOfMonth(1)
            val startOffset = firstDayOfMonth.dayOfWeek.value % 7

            val formatter = DateTimeFormatter.ISO_LOCAL_DATE

            Column {
                Text(
                    text = "${targetDate.month.name.lowercase().replaceFirstChar { it.uppercase() }} ${targetDate.year}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    listOf("S", "M", "T", "W", "T", "F", "S").forEach {
                        Text(text = it, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))

                var day = 1
                while (day <= daysInMonth) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                        for (col in 0..6) {
                            if ((day == 1 && col < startOffset) || day > daysInMonth) {
                                Spacer(modifier = Modifier.size(32.dp))
                            } else {
                                val date = firstDayOfMonth.withDayOfMonth(day)
                                val key = date.format(formatter)
                                val totalMillis = state.dailyTotals[key] ?: 0L
                                val fraction = (totalMillis.toFloat() / (state.sleepGoalMinutes * 60_000f)).coerceIn(0f, 1f)

                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (totalMillis > 0) heatColor(fraction) else MaterialTheme.colorScheme.surfaceContainerHighest
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = day.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (totalMillis > 0) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                day++
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
fun RecordsSection(state: InsightsUiState) {
    ExpressiveCard {
        SectionHeader(title = "Records")
        Spacer(modifier = Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxWidth()) {
            StatCard(
                label = "Longest Sleep",
                value = TimeUtils.formatDurationShort(state.insights.longestDurationMillis),
                shape = GroupedItemShapes.Single,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                label = "Shortest Sleep",
                value = TimeUtils.formatDurationShort(state.insights.shortestDurationMillis),
                shape = GroupedItemShapes.Single,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun RhythmChart(state: InsightsUiState) {
    ExpressiveCard {
        SectionHeader(title = "Hourly Sleep Rhythm")
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            "Sleep frequency by hour across all recorded sessions.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(20.dp))

        val hourlyCounts = FloatArray(24)
        var totalValid = 0
        state.chronologicalData.forEach { session ->
            val endMillis = session.endEpochMillis ?: return@forEach
            val zone = session.zone
            val startInstant = Instant.ofEpochMilli(session.startEpochMillis).atZone(zone)
            val endInstant = Instant.ofEpochMilli(endMillis).atZone(zone)

            var current = startInstant
            while (current.isBefore(endInstant)) {
                hourlyCounts[current.hour] += 1f
                current = current.truncatedTo(ChronoUnit.HOURS).plusHours(1)
            }
            totalValid++
        }

        val chartData = (12..35).map { h ->
            val hour = h % 24
            val label = if (hour % 6 == 0) {
                val ampm = if (hour < 12) "AM" else "PM"
                val h12 = if (hour % 12 == 0) 12 else hour % 12
                "$h12$ampm"
            } else ""
            BarData(
                value = if (totalValid > 0) (hourlyCounts[hour] / totalValid) * 100f else 0f,
                label = label,
                tooltipText = "${if (hour % 12 == 0) 12 else hour % 12}${if (hour < 12) "AM" else "PM"}: ${(if (totalValid > 0) (hourlyCounts[hour] / totalValid) * 100f else 0f).toInt()}%"
            )
        }

        BarChart(
            data = chartData,
            chartStyle = ChartStyle.Area,
            yAxisLabelFormatter = { "${it.toInt()}%" }
        )
    }
}

@Composable
fun HeatmapSection(state: InsightsUiState) {
    ExpressiveCard {
        SectionHeader(title = "Last 12 weeks")
        Spacer(modifier = Modifier.height(16.dp))
        HeatmapGrid(
            dailyTotalsMillis = state.dailyTotals,
            goalMillis = state.sleepGoalMinutes * 60_000L,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Less", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.width(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                listOf(0f, 0.3f, 0.6f, 1f).forEach { fraction ->
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (fraction == 0f) MaterialTheme.colorScheme.surfaceContainerHighest else heatColor(fraction))
                    )
                }
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text("Goal", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun EmptyState() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 64.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ExpressiveIconBadge(
            icon = Icons.Default.NightsStay,
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            shape = CookieBadgeShape,
            size = 84.dp,
            iconSize = 38.dp
        )
        Text(
            text = "Not enough data yet",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Track your sleep for a few days to unlock detailed insights and trends.",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 32.dp)
        )
    }
}

@Composable
private fun heatColor(fraction: Float): Color {
    val base = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    return lerp(track, base, (0.15f + fraction * 0.85f).coerceIn(0f, 1f))
}

private fun minutesToClock(minutesOfDay: Int): String {
    val h24 = minutesOfDay / 60
    val m = minutesOfDay % 60
    val amPm = if (h24 < 12) "AM" else "PM"
    val h12 = when {
        h24 == 0 -> 12
        h24 > 12 -> h24 - 12
        else -> h24
    }
    return String.format(Locale.getDefault(), "%d:%02d %s", h12, m, amPm)
}
