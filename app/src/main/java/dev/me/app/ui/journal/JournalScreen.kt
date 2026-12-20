package dev.me.app.ui.journal

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
import dev.me.app.data.JournalPhoto
import dev.me.app.data.JournalPhotoDao
import dev.me.app.data.JournalPhotos
import dev.me.app.data.SettingsRepository
import dev.me.app.data.decodePhoto
import dev.me.app.data.isComplete
import dev.me.app.domain.JournalField
import dev.me.app.domain.JournalMonth
import dev.me.app.domain.JournalWeek
import dev.me.app.domain.PHOTO_MAX_SIDE
import dev.me.app.domain.REQUIRED_JOURNAL_FIELDS
import dev.me.app.domain.completionStamp
import dev.me.app.domain.dayKey
import dev.me.app.domain.journalTree
import dev.me.app.domain.sectionsAround
import dev.me.app.reminders.JournalReminders
import dev.me.app.ui.components.DuoButton
import dev.me.app.ui.components.DuoCard
import dev.me.app.ui.components.DuoSwitch
import dev.me.app.ui.components.DuoToggle
import dev.me.app.ui.components.DuoToggleLabel
import dev.me.app.ui.moodEmoji
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.Month
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

class JournalViewModel(
    private val dao: DailyEntryDao,
    private val photoDao: JournalPhotoDao,
    private val photos: JournalPhotos,
    private val settings: SettingsRepository,
    private val reminders: JournalReminders,
) : ViewModel() {
    /** null tant que la base n'a pas répondu : les champs autosauvegardés ne doivent pas naître vides. */
    val entries: StateFlow<List<DailyEntry>?> = dao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Photos de chaque jour, dans l'ordre d'ajout. */
    val photosByDay: StateFlow<Map<Long, List<JournalPhoto>>> = photoDao.observeAll()
        .map { all -> all.groupBy { it.epochDay } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** Champs proposés à la saisie. */
    val fields: StateFlow<Set<JournalField>> = settings.prefs.map { it.journalFields }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), JournalField.entries.toSet())

    private val _errors = Channel<String>(Channel.BUFFERED)
    val errors = _errors.receiveAsFlow()

    /** Une écriture à la fois : plusieurs champs enregistrés ensemble ne s'écrasent pas. */
    private val writes = Mutex()

    fun save(epochDay: Long, transform: (DailyEntry) -> DailyEntry) = viewModelScope.launch {
        writes.withLock {
            val before = dao.get(epochDay) ?: DailyEntry(epochDay = epochDay)
            val after = transform(before)
            // Le jour où la journée devient complète pour la première fois décide si elle compte pour la série 🔥.
            val completedOn = completionStamp(before.completedOn, after.isComplete, LocalDate.now().toEpochDay())
            dao.upsert(after.copy(completedOn = completedOn))
        }
        reminders.journalChanged()
    }

    fun addPhotos(epochDay: Long, uris: List<Uri>) = viewModelScope.launch {
        if (uris.isEmpty()) return@launch
        // Le journal liste les jours qui ont une entrée : on la crée pour y voir les photos.
        writes.withLock { if (dao.get(epochDay) == null) dao.upsert(DailyEntry(epochDay = epochDay)) }
        uris.forEach { uri ->
            photos.import(uri)
                .onSuccess { photoDao.insert(JournalPhoto(epochDay = epochDay, fileName = it)) }
                .onFailure { _errors.send("Photo impossible à ajouter : ${it.message}") }
        }
    }

    fun deletePhoto(photo: JournalPhoto) = viewModelScope.launch {
        photoDao.delete(photo.id)
        photos.delete(photo.fileName)
    }

    fun photoFile(photo: JournalPhoto): File = photos.file(photo.fileName)

    fun setField(field: JournalField, enabled: Boolean) = viewModelScope.launch { settings.setJournalField(field, enabled) }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as MeApp
                JournalViewModel(app.database.dailyEntryDao(), app.database.journalPhotoDao(), app.journalPhotos, app.settings, app.reminders)
            }
        }
    }
}

/** Sections ouvertes, par clé (voir [journalTree]) ; gardées le temps de la session. */
private val OpenSectionsSaver = Saver<Set<String>, ArrayList<String>>(save = { ArrayList(it) }, restore = { it.toSet() })

@Composable
fun JournalScreen(viewModel: JournalViewModel = viewModel(factory = JournalViewModel.Factory)) {
    val entries = viewModel.entries.collectAsStateWithLifecycle().value.orEmpty()
    val photos by viewModel.photosByDay.collectAsStateWithLifecycle()
    val fields by viewModel.fields.collectAsStateWithLifecycle()
    var editing by rememberSaveable { mutableStateOf(false) }
    var choosingFields by remember { mutableStateOf(false) }
    var viewing by remember { mutableStateOf<JournalPhoto?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val today = LocalDate.now().toEpochDay()
    // À l'ouverture de l'app, seules l'année, le mois et la semaine en cours sont ouverts.
    var open by rememberSaveable(stateSaver = OpenSectionsSaver) { mutableStateOf(sectionsAround(today)) }
    fun toggle(key: String) {
        open = if (key in open) open - key else open + key
    }

    LaunchedEffect(Unit) {
        viewModel.errors.collect { snackbar.showSnackbar(it) }
    }

    // En édition, aujourd'hui est toujours là, même si rien n'est encore écrit.
    val shown = if (editing && entries.none { it.epochDay == today }) listOf(DailyEntry(epochDay = today)) + entries else entries
    val byDay = shown.associateBy { it.epochDay }
    val tree = journalTree(byDay.keys)

    // Jour qui recevra les photos : le sélecteur répond plus tard.
    var photoDay by rememberSaveable { mutableStateOf<Long?>(null) }
    val pickPhotos = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia()) { uris ->
        photoDay?.let { viewModel.addPhotos(it, uris) }
        photoDay = null
    }

    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Journal", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            DuoToggle(selected = false, onClick = { choosingFields = true }, contentPadding = PaddingValues(10.dp)) {
                Icon(
                    Icons.Filled.Settings,
                    contentDescription = "Champs à remplir",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            DuoToggle(
                selected = editing,
                onClick = {
                    // En haut de la liste, on y reste : la journée d'aujourd'hui, ajoutée en édition, reste visible.
                    if (listState.firstVisibleItemIndex == 0) listState.requestScrollToItem(0, listState.firstVisibleItemScrollOffset)
                    if (!editing) open = open + sectionsAround(today) + dayKey(today)
                    editing = !editing
                },
            ) {
                DuoToggleLabel(if (editing) "✓ Terminé" else "✏️ Modifier", editing)
            }
        }

        if (tree.isEmpty()) {
            Text(
                "Tes check-ins quotidiens apparaîtront ici. Appuie sur Modifier pour écrire ta journée.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        LazyColumn(Modifier.weight(1f).imePadding(), state = listState, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            tree.forEach { year ->
                item(key = year.key) {
                    SectionHeader(Level.Year, "${year.year}", year.dayCount, year.key in open, { toggle(year.key) }, Modifier.animateItem())
                }
                if (year.key !in open) return@forEach
                year.months.forEach { month ->
                    item(key = month.key) {
                        SectionHeader(Level.Month, monthTitle(month), month.dayCount, month.key in open, { toggle(month.key) }, Modifier.animateItem())
                    }
                    if (month.key !in open) return@forEach
                    month.weeks.forEach { week ->
                        item(key = week.key) {
                            SectionHeader(Level.Week, weekTitle(week), week.days.size, week.key in open, { toggle(week.key) }, Modifier.animateItem())
                        }
                        if (week.key !in open) return@forEach
                        items(week.days, key = ::dayKey) { day ->
                            DayCard(
                                entry = byDay.getValue(day),
                                photos = photos[day].orEmpty(),
                                open = dayKey(day) in open,
                                editing = editing,
                                fields = fields,
                                photoFile = viewModel::photoFile,
                                onToggle = { toggle(dayKey(day)) },
                                onOpenPhoto = { viewing = it },
                                onSave = { transform -> viewModel.save(day, transform) },
                                onAddPhotos = {
                                    photoDay = day
                                    pickPhotos.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                onDeletePhoto = viewModel::deletePhoto,
                                modifier = Modifier.animateItem().padding(start = DAY_INDENT),
                            )
                        }
                    }
                }
            }
        }

        SnackbarHost(snackbar)
    }

    if (choosingFields) {
        FieldsDialog(fields, onToggle = viewModel::setField, onDismiss = { choosingFields = false })
    }
    viewing?.let { photo -> PhotoViewer(viewModel.photoFile(photo), onDismiss = { viewing = null }) }
}

private enum class Level { Year, Month, Week }

private val DAY_INDENT = 24.dp

private val dayFormatter = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.FRENCH)
private val dayMonthFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.FRENCH)

private fun formatDay(epochDay: Long): String =
    LocalDate.ofEpochDay(epochDay).format(dayFormatter).replaceFirstChar { it.uppercase() }

private fun monthTitle(month: JournalMonth): String =
    Month.of(month.month).getDisplayName(TextStyle.FULL_STANDALONE, Locale.FRENCH).replaceFirstChar { it.uppercase() }

/** « Semaine 51 · 14 – 20 déc. » : la semaine entière, même si elle déborde sur le mois voisin. */
private fun weekTitle(week: JournalWeek): String {
    val monday = LocalDate.ofEpochDay(week.monday)
    val sunday = monday.plusDays(6)
    val start = if (monday.month == sunday.month) "${monday.dayOfMonth}" else monday.format(dayMonthFormatter)
    return "Semaine ${week.weekNumber} · $start – ${sunday.format(dayMonthFormatter)}"
}

/** Chevron vers le bas quand c'est ouvert, vers la droite quand c'est replié. */
@Composable
private fun Chevron(open: Boolean, modifier: Modifier = Modifier) {
    val rotation by animateFloatAsState(if (open) 0f else -90f, label = "chevron")
    Icon(
        Icons.Filled.KeyboardArrowDown,
        contentDescription = if (open) "Replier" else "Déplier",
        tint = MaterialTheme.colorScheme.outline,
        modifier = modifier.size(24.dp).rotate(rotation),
    )
}

/** En-tête d'une année, d'un mois ou d'une semaine : un appui l'ouvre ou la replie. */
@Composable
private fun SectionHeader(level: Level, title: String, dayCount: Int, open: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val (style, indent) = when (level) {
        Level.Year -> typography.headlineSmall to 0.dp
        Level.Month -> typography.titleLarge to 12.dp
        Level.Week -> typography.titleSmall to DAY_INDENT
    }
    Row(
        modifier
            .fillMaxWidth()
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onToggle)
            .padding(start = indent, top = if (level == Level.Year) 8.dp else 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Chevron(open, Modifier.padding(end = 6.dp))
        Text(
            title,
            style = style,
            color = if (level == Level.Week) colors.onSurfaceVariant else colors.onSurface,
            modifier = Modifier.weight(1f),
        )
        Text(if (dayCount > 1) "$dayCount jours" else "1 jour", style = typography.labelMedium, color = colors.outline)
    }
}

@Composable
private fun DayCard(
    entry: DailyEntry,
    photos: List<JournalPhoto>,
    open: Boolean,
    editing: Boolean,
    fields: Set<JournalField>,
    photoFile: (JournalPhoto) -> File,
    onToggle: () -> Unit,
    onOpenPhoto: (JournalPhoto) -> Unit,
    onSave: ((DailyEntry) -> DailyEntry) -> Unit,
    onAddPhotos: () -> Unit,
    onDeletePhoto: (JournalPhoto) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Repliée, toute la carte s'ouvre ; ouverte, seul l'en-tête la replie (les champs restent utilisables).
    DuoCard(modifier.fillMaxWidth(), onClick = if (open) null else onToggle) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            DayHeader(entry, photos.size, open, onToggle = if (open) onToggle else null)
            if (open) {
                if (editing) {
                    DayEditor(entry, photos, fields, photoFile, onSave, onAddPhotos, onDeletePhoto)
                } else {
                    DayContent(entry, photos, photoFile, onOpenPhoto)
                }
            }
        }
    }
}

@Composable
private fun DayHeader(entry: DailyEntry, photoCount: Int, open: Boolean, onToggle: (() -> Unit)?) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onToggle != null) Modifier.clickable(remember { MutableInteractionSource() }, indication = null, onClick = onToggle) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(moodEmoji(entry.mood), fontSize = 28.sp, modifier = Modifier.padding(end = 12.dp))
        Column(Modifier.weight(1f)) {
            Text(formatDay(entry.epochDay), style = MaterialTheme.typography.titleMedium)
            if (!open) {
                // Aperçu de ce que contient la journée.
                val preview = listOfNotNull(
                    "🎯".takeIf { entry.intention.isNotBlank() },
                    "📝".takeIf { entry.note.isNotBlank() },
                    "🙏".takeIf { entry.gratitude.isNotBlank() },
                    "📷 $photoCount".takeIf { photoCount > 0 },
                )
                Text(
                    preview.joinToString("  ").ifEmpty { "Rien d'écrit" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline,
                )
            }
        }
        Chevron(open)
    }
}

/** Lecture d'une journée ouverte : tout ce qui est écrit, même pour un champ qu'on ne propose plus. */
@Composable
private fun DayContent(entry: DailyEntry, photos: List<JournalPhoto>, photoFile: (JournalPhoto) -> File, onOpenPhoto: (JournalPhoto) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (entry.intention.isNotBlank()) Text("🎯 ${entry.intention}")
        if (entry.note.isNotBlank()) Text("📝 ${entry.note}")
        if (entry.gratitude.isNotBlank()) Text("🙏 ${entry.gratitude}")
        if (photos.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                photos.forEach { photo ->
                    key(photo.id) { PhotoThumb(photoFile(photo), 72.dp, onClick = { onOpenPhoto(photo) }) }
                }
            }
        }
        if (entry.intention.isBlank() && entry.note.isBlank() && entry.gratitude.isBlank() && photos.isEmpty()) {
            Text("Pas de texte ce jour-là.", color = MaterialTheme.colorScheme.outline)
        }
    }
}

private val JournalField.label: String
    get() = when (this) {
        JournalField.Mood -> "🙂 Humeur (les 5 smileys)"
        JournalField.Intention -> "🎯 Intention du jour"
        JournalField.Note -> "📝 Comment s'est passée ma journée"
        JournalField.Gratitude -> "🙏 Gratitude"
        JournalField.Photos -> "📷 Photos"
    }

/** Choix des champs à remplir, appliqué au mode Modifier du journal et à la page Aujourd'hui. */
@Composable
private fun FieldsDialog(fields: Set<JournalField>, onToggle: (JournalField, Boolean) -> Unit, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        DuoCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(20.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Champs à remplir", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Ceux que tu décoches ne sont plus proposés, ici ni sur Aujourd'hui. Ce qui est déjà écrit reste dans le journal.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "L'humeur et « Comment s'est passée ma journée » sont toujours demandées : ce sont elles qui comptent pour ta série 🔥.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                (JournalField.entries - REQUIRED_JOURNAL_FIELDS).forEach { field ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(field.label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f).padding(end = 12.dp))
                        DuoSwitch(checked = field in fields, onCheckedChange = { onToggle(field, it) })
                    }
                }
                DuoButton("OK", onClick = onDismiss, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

/** Photo en plein écran ; un appui la ferme. */
@Composable
private fun PhotoViewer(file: File, onDismiss: () -> Unit) {
    val bitmap by produceState<ImageBitmap?>(null, file) {
        value = withContext(Dispatchers.IO) { decodePhoto(file, PHOTO_MAX_SIDE)?.asImageBitmap() }
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black)
                .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            bitmap?.let { Image(it, contentDescription = "Photo", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize()) }
        }
    }
}
