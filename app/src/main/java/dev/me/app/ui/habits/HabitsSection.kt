package dev.me.app.ui.habits

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.me.app.MeApp
import dev.me.app.data.Habit
import dev.me.app.data.HabitCheck
import dev.me.app.data.HabitDao
import dev.me.app.domain.currentStreak
import dev.me.app.ui.components.DuoButton
import dev.me.app.ui.components.DuoButtonStyle
import dev.me.app.ui.components.DuoCard
import dev.me.app.ui.components.DuoCheck
import dev.me.app.ui.components.DuoTextField
import dev.me.app.ui.theme.Duo
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class HabitRow(val habit: Habit, val doneToday: Boolean, val streak: Int)

class HabitsViewModel(private val dao: HabitDao) : ViewModel() {
    private val today = LocalDate.now().toEpochDay()

    val rows: StateFlow<List<HabitRow>> = combine(dao.observeActive(), dao.observeChecks()) { habits, checks ->
        val daysByHabit = checks.groupBy({ it.habitId }, { it.epochDay }).mapValues { it.value.toSet() }
        habits.map { habit ->
            val days = daysByHabit[habit.id].orEmpty()
            HabitRow(habit, doneToday = today in days, streak = currentStreak(days, today))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun add(name: String) = viewModelScope.launch { dao.insert(Habit(name = name)) }

    fun delete(habit: Habit) = viewModelScope.launch { dao.delete(habit.id) }

    fun toggle(row: HabitRow) = viewModelScope.launch {
        if (row.doneToday) dao.uncheck(row.habit.id, today) else dao.check(HabitCheck(row.habit.id, today))
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as MeApp
                HabitsViewModel(app.database.habitDao())
            }
        }
    }
}

/** Section « habitudes du jour » affichée sur la page d'accueil. */
@Composable
fun HabitsSection(viewModel: HabitsViewModel = viewModel(factory = HabitsViewModel.Factory)) {
    val rows by viewModel.rows.collectAsStateWithLifecycle()
    var newHabit by rememberSaveable { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Mes habitudes", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            if (rows.isNotEmpty()) {
                Text(
                    "${rows.count { it.doneToday }}/${rows.size}",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (rows.all { it.doneToday }) Duo.Green else MaterialTheme.colorScheme.outline,
                )
            }
        }

        if (rows.isEmpty()) {
            Text(
                "Commence petit : boire un verre d'eau au réveil, 5 minutes de marche, lire 2 pages…",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        rows.forEach { row ->
            key(row.habit.id) {
                DuoCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        DuoCheck(checked = row.doneToday, onToggle = { viewModel.toggle(row) })
                        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                            Text(row.habit.name, style = MaterialTheme.typography.titleMedium)
                            if (row.streak > 0) {
                                Text(
                                    "🔥 ${row.streak} jour${if (row.streak > 1) "s" else ""} d'affilée",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Duo.Orange,
                                )
                            }
                        }
                        IconButton(onClick = { viewModel.delete(row.habit) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Supprimer", tint = MaterialTheme.colorScheme.outline)
                        }
                    }
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DuoTextField(
                value = newHabit,
                onValueChange = { newHabit = it },
                placeholder = "Nouvelle habitude",
                modifier = Modifier.weight(1f),
            )
            DuoButton(
                "Ajouter",
                onClick = {
                    viewModel.add(newHabit.trim())
                    newHabit = ""
                },
                enabled = newHabit.isNotBlank(),
                style = DuoButtonStyle.Secondary,
            )
        }
    }
}
