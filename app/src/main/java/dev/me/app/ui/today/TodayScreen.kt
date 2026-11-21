package dev.me.app.ui.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import dev.me.app.data.DailyEntry
import dev.me.app.data.DailyEntryDao
import dev.me.app.ui.components.DuoButton
import dev.me.app.ui.components.DuoButtonStyle
import dev.me.app.ui.components.DuoTextField
import dev.me.app.ui.components.DuoToggle
import dev.me.app.ui.habits.HabitsSection
import dev.me.app.ui.moodEmojis
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class TodayViewModel(private val dao: DailyEntryDao) : ViewModel() {
    private val today = LocalDate.now().toEpochDay()

    val entry: StateFlow<DailyEntry?> = dao.observe(today)
        .map { it ?: DailyEntry(epochDay = today) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun save(transform: (DailyEntry) -> DailyEntry) = viewModelScope.launch {
        val current = dao.get(today) ?: DailyEntry(epochDay = today)
        dao.upsert(transform(current))
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as MeApp
                TodayViewModel(app.database.dailyEntryDao())
            }
        }
    }
}

private val dateFormatter = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.FRENCH)

@Composable
fun TodayScreen(onOpenSettings: () -> Unit, viewModel: TodayViewModel = viewModel(factory = TodayViewModel.Factory)) {
    val entry by viewModel.entry.collectAsStateWithLifecycle()
    val loaded = entry ?: return

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                LocalDate.now().format(dateFormatter).replaceFirstChar { it.uppercase() },
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f),
            )
            Icon(
                Icons.Filled.Settings,
                contentDescription = "Réglages",
                tint = MaterialTheme.colorScheme.outline,
                modifier = Modifier
                    .size(28.dp)
                    .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onOpenSettings),
            )
        }

        Text("Comment te sens-tu ?", style = MaterialTheme.typography.titleLarge)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            moodEmojis.forEachIndexed { index, emoji ->
                val value = index + 1
                DuoToggle(
                    selected = loaded.mood == value,
                    onClick = { viewModel.save { it.copy(mood = value) } },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 12.dp),
                ) {
                    Text(emoji, fontSize = 28.sp, textAlign = TextAlign.Center)
                }
            }
        }

        HabitsSection()

        SavedTextField(
            label = "Mon intention du jour",
            initial = loaded.intention,
            onSave = { text -> viewModel.save { it.copy(intention = text) } },
        )
        SavedTextField(
            label = "Je suis reconnaissant·e pour…",
            initial = loaded.gratitude,
            onSave = { text -> viewModel.save { it.copy(gratitude = text) } },
        )
    }
}

/** Champ texte local, enregistré explicitement pour éviter une écriture en base à chaque frappe. */
@Composable
private fun SavedTextField(label: String, initial: String, onSave: (String) -> Unit) {
    var text by rememberSaveable(initial) { mutableStateOf(initial) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(label, style = MaterialTheme.typography.titleMedium)
        DuoTextField(
            value = text,
            onValueChange = { text = it },
            placeholder = "Écris ici…",
            modifier = Modifier.fillMaxWidth(),
            singleLine = false,
            minLines = 2,
        )
        DuoButton(
            "Enregistrer",
            onClick = { onSave(text.trim()) },
            enabled = text.trim() != initial,
            style = DuoButtonStyle.Secondary,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
