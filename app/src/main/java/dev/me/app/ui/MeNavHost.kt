package dev.me.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import dev.me.app.ui.breathe.BreatheScreen
import dev.me.app.ui.habits.HabitsScreen
import dev.me.app.ui.journal.JournalScreen
import dev.me.app.ui.projects.ProjectDetailScreen
import dev.me.app.ui.projects.ProjectsScreen
import dev.me.app.ui.settings.SettingsScreen
import dev.me.app.ui.tasks.TasksScreen
import dev.me.app.ui.theme.Duo
import dev.me.app.ui.today.TodayScreen

private enum class Tab(val route: String, val label: String, val icon: ImageVector, val color: Color) {
    Tasks("tasks", "Tâches", Icons.AutoMirrored.Filled.List, Duo.Green),
    Projects("projects", "Projets", Icons.Filled.Star, Duo.Purple),
    Today("today", "Aujourd'hui", Icons.Filled.Home, Duo.Orange),
    Habits("habits", "Habitudes", Icons.Filled.CheckCircle, Duo.Blue),
    Breathe("breathe", "Respirer", Icons.Filled.Favorite, Duo.Teal),
    Journal("journal", "Journal", Icons.Filled.Create, Duo.Red),
}

private const val SETTINGS_ROUTE = "settings"

@Composable
fun MeNavHost() {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    // Le détail d'un projet garde l'onglet Projets actif.
    val currentRoute = backStack?.destination?.route?.let { if (it.startsWith("project/")) Tab.Projects.route else it }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            BottomBar(currentRoute) { tab ->
                navController.navigate(tab.route) {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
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
            composable(Tab.Projects.route) { ProjectsScreen(onOpen = { navController.navigate("project/$it") }) }
            composable(
                "project/{id}",
                arguments = listOf(navArgument("id") { type = NavType.LongType }),
            ) { entry ->
                ProjectDetailScreen(projectId = entry.arguments!!.getLong("id"), onBack = { navController.popBackStack() })
            }
            composable(Tab.Today.route) { TodayScreen() }
            composable(Tab.Habits.route) { HabitsScreen() }
            composable(Tab.Breathe.route) { BreatheScreen() }
            composable(Tab.Journal.route) { JournalScreen() }
        }
    }
}

/** Barre plate à icônes seules ; l'onglet actif est encadré dans sa couleur. */
@Composable
private fun BottomBar(currentRoute: String?, onSelect: (Tab) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.background(colors.surface).navigationBarsPadding()) {
        Box(Modifier.fillMaxWidth().height(2.dp).background(colors.outlineVariant))
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Tab.entries.forEach { tab ->
                val selected = currentRoute == tab.route
                val shape = RoundedCornerShape(14.dp)
                Box(
                    Modifier
                        .size(width = 54.dp, height = 50.dp)
                        .then(
                            if (selected) {
                                Modifier.background(tab.color.copy(alpha = 0.12f), shape).border(2.dp, tab.color.copy(alpha = 0.6f), shape)
                            } else {
                                Modifier
                            },
                        )
                        .clickable(remember { MutableInteractionSource() }, indication = null) { onSelect(tab) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        tab.icon,
                        contentDescription = tab.label,
                        tint = if (selected) tab.color else colors.outline,
                        modifier = Modifier.size(30.dp),
                    )
                }
            }
        }
    }
}
