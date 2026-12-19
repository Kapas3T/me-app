package dev.me.app.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.me.app.MeApp
import dev.me.app.data.DailyEntryDao
import dev.me.app.data.HabitDao
import dev.me.app.data.Project
import dev.me.app.data.ProjectDao
import dev.me.app.data.SettingsRepository
import dev.me.app.data.TaskDao
import dev.me.app.domain.HabitFact
import dev.me.app.domain.PeriodStats
import dev.me.app.domain.StatsPeriod
import dev.me.app.domain.TaskFact
import dev.me.app.domain.periodRange
import dev.me.app.domain.periodStats
import dev.me.app.ui.components.DuoCard
import dev.me.app.ui.components.DuoToggle
import dev.me.app.ui.components.DuoToggleLabel
import dev.me.app.ui.moodEmoji
import dev.me.app.ui.theme.Duo
import dev.me.app.ui.theme.onColor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/** Ce qu'affiche la page : la période choisie, son décalage (0 = en cours) et ses chiffres. */
data class StatsUi(
    val period: StatsPeriod,
    val offset: Int,
    val range: LongRange,
    val stats: PeriodStats,
    val projects: Map<Long, Project>,
)

private data class Facts(
    val moods: List<Pair<Long, Int>>,
    val habits: List<HabitFact>,
    val checks: List<Pair<Long, Long>>,
    val tasks: List<TaskFact>,
    val projects: Map<Long, Project>,
)

class StatsViewModel(
    entryDao: DailyEntryDao,
    habitDao: HabitDao,
    taskDao: TaskDao,
    projectDao: ProjectDao,
    private val settings: SettingsRepository,
) : ViewModel() {
    /** Décalage depuis la période en cours (-1 = la précédente) ; jamais dans le futur. */
    private val offset = MutableStateFlow(0)

    private val zone = ZoneId.systemDefault()

    private fun dayOf(millis: Long): Long = Instant.ofEpochMilli(millis).atZone(zone).toLocalDate().toEpochDay()

    private val facts = combine(
        entryDao.observeAll(),
        habitDao.observeActive(),
        habitDao.observeChecks(),
        taskDao.observeAll(),
        projectDao.observeSummaries(),
    ) { entries, habits, checks, tasks, projects ->
        Facts(
            moods = entries.mapNotNull { entry -> entry.mood?.let { entry.epochDay to it } },
            habits = habits.map { HabitFact(it.id, dayOf(it.createdAt)) },
            checks = checks.map { it.habitId to it.epochDay },
            tasks = tasks.map { TaskFact(dayOf(it.createdAt), it.doneAt?.let(::dayOf), it.points ?: 0, it.projectId) },
            projects = projects.associate { it.project.id to it.project },
        )
    }

    /** null tant que la période choisie n'est pas lue : pas d'éclair sur la mauvaise période. */
    val ui: StateFlow<StatsUi?> = combine(settings.prefs.map { it.statsPeriod }.distinctUntilChanged(), offset, facts) { period, offset, facts ->
        val today = LocalDate.now().toEpochDay()
        val range = periodRange(period, today, offset)
        StatsUi(period, offset, range, periodStats(range, today, facts.moods, facts.habits, facts.checks, facts.tasks), facts.projects)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** La période choisie est gardée d'une ouverture de l'app à l'autre ; on revient à celle en cours. */
    fun setPeriod(period: StatsPeriod) {
        offset.value = 0
        viewModelScope.launch { settings.setStatsPeriod(period) }
    }

    fun shift(delta: Int) = offset.update { (it + delta).coerceAtMost(0) }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as MeApp
                val db = app.database
                StatsViewModel(db.dailyEntryDao(), db.habitDao(), db.taskDao(), db.projectDao(), app.settings)
            }
        }
    }
}

@Composable
fun StatsScreen(viewModel: StatsViewModel = viewModel(factory = StatsViewModel.Factory)) {
    val state by viewModel.ui.collectAsStateWithLifecycle()
    val ui = state ?: return
    val stats = ui.stats
    // Points de chaque projet, du plus gros au plus petit, à la suite sur l'anneau intérieur.
    val projectRows = stats.projectPoints.entries.sortedByDescending { it.value }
        .mapNotNull { (id, points) -> ui.projects[id]?.let { it to points } }
    val rings = listOf(
        Ring(Duo.Orange, listOf(stats.moodProgress to Duo.Orange), Icons.Filled.Face),
        Ring(Duo.Green, listOf(stats.completionProgress to Duo.Green), Icons.Filled.Check),
        Ring(Duo.Purple, projectRows.map { (project, _) -> stats.projectShare(project.id) to Color(project.color) }, Icons.Filled.Star),
    )

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Text("Stats", style = MaterialTheme.typography.headlineMedium)

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatsPeriod.entries.forEach { period ->
                val selected = period == ui.period
                DuoToggle(selected = selected, onClick = { viewModel.setPeriod(period) }, modifier = Modifier.weight(1f)) {
                    DuoToggleLabel(period.label, selected)
                }
            }
        }

        PeriodNavigator(ui, onShift = viewModel::shift)

        ActivityRings(rings, Modifier.size(260.dp).align(Alignment.CenterHorizontally)) {
            stats.moodAverage?.let { Text(moodEmoji(it.roundToInt()), fontSize = 30.sp) }
        }

        DuoCard(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                LegendRow(
                    icon = Icons.Filled.Face,
                    color = Duo.Orange,
                    title = "Humeur",
                    value = stats.moodAverage?.let { String.format(Locale.FRENCH, "%.1f / 5", it) } ?: "—",
                    detail = if (stats.moodDays > 0) "Moyenne de ${count(stats.moodDays, "jour noté", "jours notés")}" else "Aucune humeur notée",
                )
                val todo = stats.tasksDone + stats.tasksPending + stats.habitExpected
                LegendRow(
                    icon = Icons.Filled.Check,
                    color = Duo.Green,
                    title = "Tâches et habitudes",
                    value = if (todo == 0) "—" else "${(stats.completionProgress * 100).roundToInt()} %",
                    detail = buildList {
                        add("${count(stats.tasksDone, "tâche dépilée", "tâches dépilées")} · ${stats.habitChecks}/${stats.habitExpected} habitudes cochées")
                        if (stats.tasksPending > 0) add("${count(stats.tasksPending, "tâche ajoutée", "tâches ajoutées")} encore dans la pile")
                    }.joinToString("\n"),
                )
                val projectTotal = stats.projectPoints.values.sum()
                LegendRow(
                    icon = Icons.Filled.Star,
                    color = Duo.Purple,
                    title = "Projets",
                    value = if (stats.pointsEarned == 0) "—" else "$projectTotal / ${stats.pointsEarned} pts",
                    detail = when {
                        stats.pointsEarned == 0 -> "Aucun point gagné sur la période"
                        projectTotal == 0 -> "Aucun point archivé dans un projet"
                        else -> "Points gagnés qui vont à tes projets"
                    },
                ) {
                    projectRows.forEach { (project, points) ->
                        Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(10.dp).background(Color(project.color), CircleShape))
                            Spacer(Modifier.width(8.dp))
                            Text(project.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            Text("+$points pts", style = MaterialTheme.typography.labelLarge, color = Color(project.color))
                        }
                    }
                }
            }
        }
    }
}

private val StatsPeriod.label: String
    get() = when (this) {
        StatsPeriod.Week -> "Semaine"
        StatsPeriod.Month -> "Mois"
        StatsPeriod.Year -> "Année"
    }

/** « 1 jour noté », « 3 jours notés » (0 reste au singulier, comme en français). */
private fun count(n: Int, singular: String, plural: String) = if (n > 1) "$n $plural" else "$n $singular"

private val dayMonth = DateTimeFormatter.ofPattern("d MMM", Locale.FRENCH)
private val dayMonthYear = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.FRENCH)
private val monthYear = DateTimeFormatter.ofPattern("LLLL yyyy", Locale.FRENCH)

private fun periodTitle(period: StatsPeriod, range: LongRange): String {
    val start = LocalDate.ofEpochDay(range.first)
    val end = LocalDate.ofEpochDay(range.last)
    return when (period) {
        StatsPeriod.Week -> when {
            start.year != end.year -> "${start.format(dayMonthYear)} – ${end.format(dayMonthYear)}"
            start.month != end.month -> "${start.format(dayMonth)} – ${end.format(dayMonthYear)}"
            else -> "${start.dayOfMonth} – ${end.format(dayMonthYear)}"
        }
        StatsPeriod.Month -> start.format(monthYear).replaceFirstChar { it.uppercase() }
        StatsPeriod.Year -> "${start.year}"
    }
}

private fun periodSubtitle(period: StatsPeriod, offset: Int): String = when (offset) {
    0 -> when (period) {
        StatsPeriod.Week -> "Cette semaine"
        StatsPeriod.Month -> "Ce mois-ci"
        StatsPeriod.Year -> "Cette année"
    }
    -1 -> when (period) {
        StatsPeriod.Week -> "La semaine dernière"
        StatsPeriod.Month -> "Le mois dernier"
        StatsPeriod.Year -> "L'année dernière"
    }
    else -> "Il y a ${-offset} " + when (period) {
        StatsPeriod.Week -> "semaines"
        StatsPeriod.Month -> "mois"
        StatsPeriod.Year -> "ans"
    }
}

/** ‹ période › : on remonte dans le passé, et on revient jusqu'à la période en cours. */
@Composable
private fun PeriodNavigator(ui: StatsUi, onShift: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        ArrowButton(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Période précédente", enabled = true) { onShift(-1) }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(periodTitle(ui.period, ui.range), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            Text(periodSubtitle(ui.period, ui.offset), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
        }
        ArrowButton(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Période suivante", enabled = ui.offset < 0) { onShift(1) }
    }
}

@Composable
private fun ArrowButton(icon: ImageVector, description: String, enabled: Boolean, onClick: () -> Unit) {
    DuoToggle(selected = false, onClick = onClick, enabled = enabled, contentPadding = PaddingValues(8.dp)) {
        Icon(
            icon,
            contentDescription = description,
            tint = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.outlineVariant,
            modifier = Modifier.size(28.dp),
        )
    }
}

/** Ligne de légende : la pastille reprend la couleur et l'icône de l'anneau. */
@Composable
private fun LegendRow(
    icon: ImageVector,
    color: Color,
    title: String,
    value: String,
    detail: String,
    extra: @Composable ColumnScope.() -> Unit = {},
) {
    Row(verticalAlignment = Alignment.Top) {
        Box(Modifier.size(36.dp).background(color, CircleShape), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = color.onColor(), modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text(value, style = MaterialTheme.typography.titleMedium, color = color)
            }
            Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            extra()
        }
    }
}
