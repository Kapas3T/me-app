package dev.me.app.ui.today

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.me.app.data.DailyEntry
import dev.me.app.data.countedDays
import dev.me.app.domain.JournalField
import dev.me.app.domain.currentStreak
import dev.me.app.domain.streakAtStake
import dev.me.app.ui.MoodPicker
import dev.me.app.ui.components.AutoSavedTextField
import dev.me.app.ui.components.DuoCard
import dev.me.app.ui.habits.HabitsSection
import dev.me.app.ui.journal.DayEditor
import dev.me.app.ui.journal.JournalViewModel
import dev.me.app.ui.theme.Duo
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateFormatter = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.FRENCH)

/**
 * La journée en cours : série 🔥, rattrapage d'hier s'il sauve la série, humeur, habitudes, puis les mêmes champs
 * que dans le Journal (ceux choisis avec ⚙️).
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
    val counted = remember(entries) { entries.countedDays() }
    val stake = streakAtStake(counted, today)
    // Série sauvée par le rattrapage : la carte reste (avec ses champs) au lieu de disparaître sous les doigts dès
    // que l'autosauvegarde rend hier complet.
    var rescued by rememberSaveable(today) { mutableIntStateOf(0) }
    LaunchedEffect(stake) { if (stake > 0) rescued = stake }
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    LocalDate.ofEpochDay(today).format(dateFormatter).replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.weight(1f).padding(end = 12.dp),
                )
                StreakBadge(currentStreak(counted, today), lit = today in counted)
            }

            if (stake > 0 || rescued > 0) {
                CatchUpCard(
                    entry = entries.find { it.epochDay == today - 1 } ?: DailyEntry(epochDay = today - 1),
                    streak = maxOf(stake, rescued),
                    saved = today - 1 in counted,
                    onSave = { transform -> viewModel.save(today - 1, transform) },
                )
            }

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

private fun days(count: Int) = if (count > 1) "$count jours" else "$count jour"

/** Série 🔥 du journal ; pâle tant qu'aujourd'hui ne compte pas encore. */
@Composable
private fun StreakBadge(streak: Int, lit: Boolean) {
    Text(
        "🔥 $streak",
        style = MaterialTheme.typography.titleLarge,
        color = if (lit) Duo.Orange else MaterialTheme.colorScheme.outline,
        modifier = Modifier
            .alpha(if (lit) 1f else 0.45f)
            .semantics { contentDescription = "Série du journal : ${days(streak)}" + if (lit) "" else ", aujourd'hui pas encore rempli" },
    )
}

/**
 * Rattrapage d'hier : la série à sauver ([streak] jours, jusqu'à avant-hier) tient jusqu'à minuit si on remplit
 * l'humeur et la journée d'hier. Une fois hier complet ([saved]), la carte le dit et garde ses champs.
 */
@Composable
private fun CatchUpCard(entry: DailyEntry, streak: Int, saved: Boolean, onSave: ((DailyEntry) -> DailyEntry) -> Unit) {
    DuoCard(Modifier.fillMaxWidth(), border = if (saved) Duo.Green else Duo.Orange) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (saved) {
                Text("✅ Série sauvée !", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Hier est rempli : ta série continue 🔥",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text("⏳ Hier — rattrape ta série", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Ta série de ${days(streak)} 🔥 s'éteint à minuit. Remplis ton humeur et ta journée d'hier pour la sauver.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            MoodPicker(entry.mood, onSelect = { mood -> onSave { it.copy(mood = mood) } })
            Text("📝 Comment s'est passée ma journée ?", style = MaterialTheme.typography.titleSmall)
            AutoSavedTextField(entry.note, onSave = { text -> onSave { it.copy(note = text) } }, modifier = Modifier.fillMaxWidth())
        }
    }
}
