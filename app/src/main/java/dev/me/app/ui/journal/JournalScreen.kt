package dev.me.app.ui.journal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import dev.me.app.ui.moodEmoji
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class JournalViewModel(dao: DailyEntryDao) : ViewModel() {
    val entries: StateFlow<List<DailyEntry>> = dao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as MeApp
                JournalViewModel(app.database.dailyEntryDao())
            }
        }
    }
}

private val dateFormatter = DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.FRENCH)

@Composable
fun JournalScreen(viewModel: JournalViewModel = viewModel(factory = JournalViewModel.Factory)) {
    val entries by viewModel.entries.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Journal", style = MaterialTheme.typography.headlineMedium)

        if (entries.isEmpty()) {
            Text(
                "Tes check-ins quotidiens apparaîtront ici.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(entries, key = { it.epochDay }) { entry ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
                        Text(moodEmoji(entry.mood), fontSize = 32.sp, modifier = Modifier.padding(end = 16.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                LocalDate.ofEpochDay(entry.epochDay).format(dateFormatter),
                                style = MaterialTheme.typography.titleSmall,
                            )
                            if (entry.intention.isNotBlank()) Text("🎯 ${entry.intention}")
                            if (entry.gratitude.isNotBlank()) Text("🙏 ${entry.gratitude}")
                        }
                    }
                }
            }
        }
    }
}
