package com.sleeptracker.app.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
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
    val wide = LocalConfiguration.current.screenWidthDp >= 600

    val mainDestinations = remember { listOf(Destination.SLEEP, Destination.TIMELINE, Destination.INSIGHTS) }
    val showNav = currentRoute == null || mainDestinations.any { it.route == currentRoute }
    val openSettings = {
        navController.navigate(Destination.SETTINGS.route) { launchSingleTop = true }
    }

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
            }
        }

        Scaffold(
            modifier = Modifier.weight(1f).fillMaxSize(),
            contentWindowInsets = WindowInsets(0),
            bottomBar = {
                if (showNav && !wide) {
                    Box(
                        modifier = Modifier
                            .navigationBarsPadding()
                            .padding(top = 8.dp, bottom = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        FloatingNavBar(
                            destinations = mainDestinations,
                            selected = currentDestination,
                            onSelect = { navController.navigateTopLevel(it.route) }
                        )
                    }
                }
            }
        ) { contentPadding ->
            NavHost(
                navController = navController,
                startDestination = Destination.SLEEP.route,
                // Reserve the navigation area before measuring screens and transitions.
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = contentPadding.calculateBottomPadding())
                    .consumeWindowInsets(PaddingValues(bottom = contentPadding.calculateBottomPadding()))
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
                        onOpenSettings = openSettings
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
    }
}
