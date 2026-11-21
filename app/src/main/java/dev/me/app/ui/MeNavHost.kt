package dev.me.app.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import dev.me.app.ui.breathe.BreatheScreen
import dev.me.app.ui.habits.HabitsScreen
import dev.me.app.ui.journal.JournalScreen
import dev.me.app.ui.settings.SettingsScreen
import dev.me.app.ui.tasks.TasksScreen
import dev.me.app.ui.today.TodayScreen

private enum class Tab(val route: String, val label: String, val icon: ImageVector) {
    Tasks("tasks", "Tâches", Icons.AutoMirrored.Filled.List),
    Today("today", "Aujourd'hui", Icons.Filled.Home),
    Habits("habits", "Habitudes", Icons.Filled.CheckCircle),
    Breathe("breathe", "Respirer", Icons.Filled.Favorite),
    Journal("journal", "Journal", Icons.Filled.Create),
}

private const val SETTINGS_ROUTE = "settings"

@Composable
fun MeNavHost() {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    Scaffold(
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = currentRoute == tab.route,
                        onClick = {
                            navController.navigate(tab.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(tab.icon, contentDescription = null) },
                        label = { Text(tab.label) },
                    )
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Tab.Tasks.route,
            modifier = Modifier.padding(padding),
        ) {
            composable(Tab.Tasks.route) { TasksScreen(onOpenSettings = { navController.navigate(SETTINGS_ROUTE) }) }
            composable(SETTINGS_ROUTE) { SettingsScreen(onBack = { navController.popBackStack() }) }
            composable(Tab.Today.route) { TodayScreen() }
            composable(Tab.Habits.route) { HabitsScreen() }
            composable(Tab.Breathe.route) { BreatheScreen() }
            composable(Tab.Journal.route) { JournalScreen() }
        }
    }
}
