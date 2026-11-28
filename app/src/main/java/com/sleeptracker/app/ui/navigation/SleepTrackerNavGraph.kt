package com.sleeptracker.app.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.sleeptracker.app.di.AppContainer
import com.sleeptracker.app.ui.insights.InsightsScreen
import com.sleeptracker.app.ui.insights.InsightsViewModel
import com.sleeptracker.app.ui.settings.SettingsScreen
import com.sleeptracker.app.ui.settings.SettingsViewModel
import com.sleeptracker.app.ui.sleep.SleepScreen
import com.sleeptracker.app.ui.sleep.SleepViewModel
import com.sleeptracker.app.ui.timeline.SessionDetailsScreen
import com.sleeptracker.app.ui.timeline.SessionDetailsViewModel
import com.sleeptracker.app.ui.timeline.TimelineScreen
import com.sleeptracker.app.ui.timeline.TimelineViewModel
import com.sleeptracker.app.util.ViewModelFactory

private const val SESSION_DETAILS_ROUTE = "session_details/{sessionId}"

private val NavBarBottomOffset = 28.dp

private fun NavHostController.navigateTopLevel(route: String) {
    if (currentDestination?.route == route) return
    navigate(route) {
        popUpTo(graph.startDestinationId) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
fun SleepTrackerNavGraph(container: AppContainer) {
    val navController: NavHostController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val currentDestination = Destination.entries.firstOrNull { it.route == currentRoute } ?: Destination.SLEEP
    val showNav = currentRoute == null || Destination.entries.any { it.route == currentRoute }
    val wide = LocalConfiguration.current.screenWidthDp >= 600

    val mainDestinations = remember { listOf(Destination.SLEEP, Destination.TIMELINE, Destination.INSIGHTS) }
    val mainSelected = if (currentDestination in mainDestinations) currentDestination else null
    val trailingAction = if (currentDestination == Destination.TIMELINE) {
        NavTrailingAction.ADD_ENTRY
    } else {
        NavTrailingAction.SETTINGS
    }

    var timelineAddTrigger by remember { mutableStateOf(0) }

    val density = LocalDensity.current
    var navBarHeight by remember { mutableStateOf(0.dp) }
    var navBarWidth by remember { mutableStateOf(0.dp) }
    val reservedBottomSpace: Dp = if (showNav && !wide) navBarHeight + NavBarBottomOffset else 0.dp

    val openSettings = { navController.navigateTopLevel(Destination.SETTINGS.route) }

    Row(modifier = Modifier.fillMaxSize()) {
        if (wide && showNav) {
            NavigationRail {
                Spacer(Modifier.size(12.dp))
                mainDestinations.forEach { dest ->
                    val selected = currentDestination == dest
                    NavigationRailItem(
                        selected = selected,
                        onClick = { navController.navigateTopLevel(dest.route) },
                        icon = { Icon(if (selected) dest.selectedIcon else dest.unselectedIcon, contentDescription = dest.label) },
                        label = { Text(dest.label) }
                    )
                }
                Spacer(Modifier.weight(1f))
                NavigationRailItem(
                    selected = currentDestination == Destination.SETTINGS,
                    onClick = openSettings,
                    icon = {
                        Icon(
                            if (currentDestination == Destination.SETTINGS) Destination.SETTINGS.selectedIcon else Destination.SETTINGS.unselectedIcon,
                            contentDescription = Destination.SETTINGS.label
                        )
                    },
                    label = { Text(Destination.SETTINGS.label) }
                )
                Spacer(Modifier.size(12.dp))
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
            CompositionLocalProvider(
                LocalBottomBarSpace provides reservedBottomSpace,
                LocalNavBarWidth provides navBarWidth
            ) {
                NavHost(
                    navController = navController,
                    startDestination = Destination.SLEEP.route,
                    modifier = Modifier.fillMaxSize()
                ) {
                    composable(Destination.SLEEP.route) {
                        val vm: SleepViewModel = viewModel(
                            factory = ViewModelFactory {
                                SleepViewModel(container.sleepRepository, container.settingsRepository, container.trackingPrefsRepository, container.appContext)
                            }
                        )
                        SleepScreen(
                            viewModel = vm,
                            onOpenSettings = openSettings
                        )
                    }
                    composable(Destination.TIMELINE.route) {
                        val vm: TimelineViewModel = viewModel(
                            factory = ViewModelFactory { TimelineViewModel(container.sleepRepository, container.settingsRepository) }
                        )
                        TimelineScreen(
                            viewModel = vm,
                            onOpenDetails = { id -> navController.navigate("session_details/$id") },
                            onOpenSettings = openSettings,
                            addRequestTrigger = timelineAddTrigger
                        )
                    }
                    composable(Destination.INSIGHTS.route) {
                        val vm: InsightsViewModel = viewModel(
                            factory = ViewModelFactory { InsightsViewModel(container.sleepRepository, container.settingsRepository) }
                        )
                        InsightsScreen(
                            viewModel = vm,
                            onOpenSettings = openSettings
                        )
                    }
                    composable(Destination.SETTINGS.route) {
                        val vm: SettingsViewModel = viewModel(
                            factory = ViewModelFactory { SettingsViewModel(container.settingsRepository, container.sleepRepository) }
                        )
                        SettingsScreen(
                            viewModel = vm,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable(
                        route = SESSION_DETAILS_ROUTE,
                        arguments = listOf(navArgument("sessionId") { type = NavType.LongType })
                    ) { backStackEntry ->
                        val sessionId = backStackEntry.arguments?.getLong("sessionId") ?: return@composable
                        val vm: SessionDetailsViewModel = viewModel(
                            factory = ViewModelFactory { SessionDetailsViewModel(container.sleepRepository, container.settingsRepository, sessionId) }
                        )
                        SessionDetailsScreen(viewModel = vm, onBack = { navController.popBackStack() })
                    }
                }
            }

            if (showNav && !wide) {
                FloatingNavBar(
                    destinations = mainDestinations,
                    selected = mainSelected,
                    onSelect = { destination -> navController.navigateTopLevel(destination.route) },
                    trailingAction = trailingAction,
                    onTrailingClick = {
                        when (trailingAction) {
                            NavTrailingAction.ADD_ENTRY -> timelineAddTrigger++
                            NavTrailingAction.SETTINGS -> openSettings()
                        }
                    },
                    isSettingsActive = currentDestination == Destination.SETTINGS,
                    onBack = { navController.popBackStack() },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = NavBarBottomOffset)
                        .onGloballyPositioned { coordinates ->
                            with(density) {
                                navBarHeight = coordinates.size.height.toDp()
                                navBarWidth = coordinates.size.width.toDp()
                            }
                        }
                )
            }
        }
    }
}
