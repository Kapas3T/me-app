package dev.me.app.ui.today

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.me.app.data.DailyEntry
import dev.me.app.domain.JournalField
import dev.me.app.ui.MoodPicker
import dev.me.app.ui.habits.HabitsSection
import dev.me.app.ui.journal.DayEditor
import dev.me.app.ui.journal.JournalViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateFormatter = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.FRENCH)

/**
 * La journée en cours : humeur, habitudes, puis les mêmes champs que dans le Journal (ceux choisis avec ⚙️).
 * Partage le [JournalViewModel] du Journal (même instance, rattachée aux onglets) : une seule source pour les
 * entrées, les photos et les champs choisis.
 */
@Composable
fun TodayScreen(viewModel: JournalViewModel = viewModel(factory = JournalViewModel.Factory)) {
    // Rien tant que la base n'a pas répondu : les champs autosauvegardés naîtraient vides.
    val entries = viewModel.entries.collectAsStateWithLifecycle().value ?: return
    val fields by viewModel.fields.collectAsStateWithLifecycle()
    val photos by viewModel.photosByDay.collectAsStateWithLifecycle()
    val today = LocalDate.now().toEpochDay()
    val entry = entries.find { it.epochDay == today } ?: DailyEntry(epochDay = today)
    val snackbar = remember { SnackbarHostState() }
    val pickPhotos = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia()) { uris ->
        viewModel.addPhotos(today, uris)
    }

    LaunchedEffect(Unit) {
        viewModel.errors.collect { snackbar.showSnackbar(it) }
    }

    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text(
                LocalDate.ofEpochDay(today).format(dateFormatter).replaceFirstChar { it.uppercase() },
                style = MaterialTheme.typography.headlineMedium,
            )

            if (JournalField.Mood in fields) {
                Text("Comment te sens-tu ?", style = MaterialTheme.typography.titleLarge)
                MoodPicker(entry.mood, onSelect = { mood -> viewModel.save(today) { it.copy(mood = mood) } })
            }

            HabitsSection()

            DayEditor(
                entry = entry,
                photos = photos[today].orEmpty(),
                fields = fields - JournalField.Mood,
                photoFile = viewModel::photoFile,
                onSave = { transform -> viewModel.save(today, transform) },
                onAddPhotos = { pickPhotos.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                onDeletePhoto = viewModel::deletePhoto,
                modifier = Modifier.fillMaxWidth(),
                spacing = 20.dp,
            )
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }
}
