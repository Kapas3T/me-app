package dev.me.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import dev.me.app.ui.journal.JournalScreen
import dev.me.app.ui.projects.ProjectDetailScreen
import dev.me.app.ui.projects.ProjectsScreen
import dev.me.app.ui.settings.SettingsScreen
import dev.me.app.ui.stats.RingsIcon
import dev.me.app.ui.stats.StatsScreen
import dev.me.app.ui.tasks.TasksScreen
import dev.me.app.ui.theme.Duo
import dev.me.app.ui.today.TodayScreen
import kotlin.math.abs
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/** Onglets, dans l'ordre de la barre du bas et des pages qu'on fait glisser. */
private enum class Tab(val label: String, val icon: ImageVector, val color: Color) {
    Tasks("Tâches", Icons.AutoMirrored.Filled.List, Duo.Green),
    Projects("Projets", Icons.Filled.Star, Duo.Purple),
    Today("Aujourd'hui", Icons.Filled.Home, Duo.Orange),
    Journal("Journal", Icons.Filled.Create, Duo.Red),
    Stats("Stats", RingsIcon, Duo.Teal),
    Settings("Réglages", Icons.Filled.Settings, Duo.Blue),
}

/** Destination des onglets (pager) ; le détail d'un projet s'ouvre par-dessus. */
private const val HOME = "home"
private const val PROJECT = "project/{id}"

/** Onglet visé par un appui sur la barre ; l'identité distingue deux appuis successifs sur le même onglet. */
private class PendingTab(val tab: Tab)

/** Même ressort que le glissement du pager, pour que la page projet arrive comme un onglet voisin. */
private val pageSlide = spring(stiffness = Spring.StiffnessMediumLow, visibilityThreshold = IntOffset.VisibilityThreshold)

/** [openTodayRequests] augmente à chaque appui sur un rappel du journal : on affiche alors Aujourd'hui. */
@Composable
fun MeNavHost(openTodayRequests: Int = 0) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val onProject = backStack?.destination?.route == PROJECT
    // Hissé au-dessus du NavHost : la page courante survit à l'aller-retour vers le détail d'un projet.
    val pagerState = rememberPagerState { Tab.entries.size }
    val scope = rememberCoroutineScope()
    var pending by remember { mutableStateOf<PendingTab?>(null) }
    // Après un appui, la barre montre tout de suite l'onglet visé plutôt que les pages traversées.
    val currentTab = when {
        onProject -> Tab.Projects
        else -> pending?.tab ?: Tab.entries[pagerState.currentPage]
    }

    // Une page dont un champ a le focus reste composée hors de l'écran, clavier ouvert : on le lâche en changeant d'onglet.
    val focusManager = LocalFocusManager.current
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.drop(1).collect { focusManager.clearFocus() }
    }

    // Appui sur un rappel du journal : Aujourd'hui, même depuis le détail d'un projet.
    LaunchedEffect(openTodayRequests) {
        if (openTodayRequests == 0) return@LaunchedEffect
        if (navController.currentBackStackEntry?.destination?.route == PROJECT) navController.popBackStack(HOME, inclusive = false)
        pending = null
        pagerState.requestScrollToPage(Tab.Today.ordinal)
    }

    fun select(tab: Tab) {
        val mine = PendingTab(tab)
        pending = mine
        scope.launch {
            try {
                pagerState.slideTo(tab.ordinal)
            } finally {
                // Un glisser du doigt interrompt l'animation : la barre suit alors à nouveau le pager.
                if (pending === mine) pending = null
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            BottomBar(currentTab) { tab ->
                when {
                    onProject -> {
                        // Retour aux onglets, directement sur celui choisi (Projets = la liste).
                        pagerState.requestScrollToPage(tab.ordinal)
                        navController.popBackStack(HOME, inclusive = false)
                    }
                    tab != currentTab -> select(tab)
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = HOME,
            // consumeWindowInsets : imePadding() d'un écran ne compte pas deux fois la barre d'onglets.
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
            enterTransition = { slideIntoContainer(SlideDirection.Start, pageSlide) },
            exitTransition = { slideOutOfContainer(SlideDirection.Start, pageSlide) },
            popEnterTransition = { slideIntoContainer(SlideDirection.End, pageSlide) },
            popExitTransition = { slideOutOfContainer(SlideDirection.End, pageSlide) },
        ) {
            composable(HOME) {
                // Comme avant le pager : le retour ramène d'abord à la pile avant de quitter l'app.
                BackHandler(enabled = !onProject && pagerState.currentPage != Tab.Tasks.ordinal) { select(Tab.Tasks) }
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.Top,
                ) { page ->
                    when (Tab.entries[page]) {
                        Tab.Tasks -> TasksScreen()
                        Tab.Projects -> ProjectsScreen(onOpen = { navController.navigate("project/$it") })
                        Tab.Today -> TodayScreen()
                        Tab.Journal -> JournalScreen()
                        Tab.Stats -> StatsScreen()
                        Tab.Settings -> SettingsScreen()
                    }
                }
            }
            composable(PROJECT, arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
                ProjectDetailScreen(projectId = entry.arguments!!.getLong("id"), onBack = { navController.popBackStack() })
            }
        }
    }
}

/**
 * Glisse jusqu'à [page]. Une page lointaine n'est pas atteinte en faisant défiler les pages intermédiaires :
 * on saute sur sa voisine, puis on glisse d'une seule page, dans le sens de la barre.
 */
private suspend fun PagerState.slideTo(page: Int) {
    val from = currentPage
    if (abs(page - from) > 1) scrollToPage(if (page > from) page - 1 else page + 1)
    animateScrollToPage(page)
}

/** Barre plate à icônes seules ; l'onglet actif est encadré dans sa couleur. */
@Composable
private fun BottomBar(currentTab: Tab, onSelect: (Tab) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.background(colors.surface).navigationBarsPadding()) {
        Box(Modifier.fillMaxWidth().height(2.dp).background(colors.outlineVariant))
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Tab.entries.forEach { tab ->
                val selected = currentTab == tab
                val shape = RoundedCornerShape(14.dp)
                Box(
                    Modifier
                        .size(width = 60.dp, height = 52.dp)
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
