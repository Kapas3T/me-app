package dev.me.app.ui.tasks

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.me.app.MeApp
import dev.me.app.data.AppPrefs
import dev.me.app.data.DEFAULT_POP_LABEL
import dev.me.app.data.PointsEstimator
import dev.me.app.data.Project
import dev.me.app.data.ProjectDao
import dev.me.app.data.ProjectSummary
import dev.me.app.data.SettingsRepository
import dev.me.app.data.Task
import dev.me.app.data.TaskDao
import dev.me.app.domain.MAX_POINTS
import dev.me.app.domain.MIN_POINTS
import dev.me.app.domain.randomTasks
import dev.me.app.ui.components.DuoButton
import dev.me.app.ui.components.DuoButtonStyle
import dev.me.app.ui.components.DuoCard
import dev.me.app.ui.components.DuoPressable
import dev.me.app.ui.components.DuoShape
import dev.me.app.ui.components.DuoTextField
import dev.me.app.ui.components.DuoToggle
import dev.me.app.ui.components.DuoToggleLabel
import dev.me.app.ui.components.PointsPill
import dev.me.app.ui.components.SectionLabel
import dev.me.app.ui.components.SwipeBackground
import dev.me.app.ui.projects.ProjectPickerDialog
import dev.me.app.ui.theme.Duo
import dev.me.app.ui.theme.onColor
import dev.me.app.ui.theme.shade
import kotlinx.coroutines.delay
import sh.calvin.reorderable.ReorderableCollectionItemScope
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

/** Tâche terminée affichée sous la pile ; [project] est renseigné pendant l'animation d'archivage. */
data class DoneRow(val task: Task, val project: Project?)

class TasksViewModel(
    private val dao: TaskDao,
    private val projectDao: ProjectDao,
    private val estimator: PointsEstimator,
    private val settings: SettingsRepository,
) : ViewModel() {
    val prefs: StateFlow<AppPrefs> = settings.prefs
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppPrefs())

    private val startOfToday = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    val stack: StateFlow<List<Task>> = dao.observeStack()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val projects: StateFlow<List<ProjectSummary>> = projectDao.observeSummaries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Tâches tout juste archivées : encore visibles, aux couleurs du projet, le temps de l'animation. */
    private val archiving = MutableStateFlow<Set<Long>>(emptySet())

    val done: StateFlow<List<DoneRow>> = combine(dao.observeDone(), projects, archiving) { tasks, projects, archiving ->
        val byId = projects.associate { it.project.id to it.project }
        tasks.filter { it.projectId == null || it.id in archiving }
            .map { DoneRow(it, it.projectId?.let(byId::get)) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    /** Somme réelle des points dépilés, sans l'ajustement du mode développeur. */
    private val rawTotal: StateFlow<Int> = dao.observeTotalPoints()
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)
    val totalPoints: StateFlow<Int> = combine(rawTotal, prefs) { sum, prefs -> sum + prefs.scoreAdjustment }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)
    val todayPoints: StateFlow<Int> = dao.observePointsSince(startOfToday)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** Tâches dont l'estimation automatique est en cours. */
    private val _estimating = MutableStateFlow<Set<Long>>(emptySet())
    val estimating: StateFlow<Set<Long>> = _estimating

    private val _errors = Channel<String>(Channel.BUFFERED)
    val errors = _errors.receiveAsFlow()

    fun push(title: String, manualPoints: Int?) = viewModelScope.launch {
        // Une nouvelle tâche se pose toujours au sommet, même après un réordonnancement.
        val id = dao.insert(
            Task(title = title, points = manualPoints, autoPoints = manualPoints == null, stackOrder = dao.maxStackOrder() + 1),
        )
        if (manualPoints == null) estimate(id, title)
    }

    fun estimate(id: Long, title: String) = viewModelScope.launch {
        _estimating.update { it + id }
        estimator.estimate(title)
            .onSuccess { dao.setPoints(id, it, auto = true) }
            .onFailure { _errors.send("Estimation impossible : ${it.message}") }
        _estimating.update { it - id }
    }

    fun edit(task: Task, title: String, points: Int?) = viewModelScope.launch {
        if (title != task.title) dao.setTitle(task.id, title)
        if (points != null && points != task.points) dao.setPoints(task.id, points, auto = false)
    }

    fun pop(task: Task) = viewModelScope.launch { dao.markDone(task.id) }

    /** Mode développeur : empile des tâches aléatoires aux points fixés (sans appel au LLM). */
    fun pushRandom(count: Int) = viewModelScope.launch {
        var order = dao.maxStackOrder()
        randomTasks(count).forEach { (title, points) ->
            dao.insert(Task(title = title, points = points, stackOrder = ++order))
        }
    }

    fun reorder(idsTopFirst: List<Long>) = viewModelScope.launch { dao.reorderStack(idsTopFirst) }

    fun delete(task: Task) = viewModelScope.launch { dao.delete(task.id) }

    /** Mode développeur : fixe le score affiché en stockant l'écart avec la somme réelle. */
    fun setScore(score: Int) = viewModelScope.launch { settings.setScoreAdjustment(score - rawTotal.value) }

    fun archive(task: Task, project: Project) = viewModelScope.launch {
        archiving.update { it + task.id }
        dao.setProject(task.id, project.id)
        delay(900)
        archiving.update { it - task.id }
    }

    fun createProjectAndArchive(task: Task, name: String, color: Int) = viewModelScope.launch {
        val id = projectDao.insert(Project(name = name, color = color))
        archive(task, Project(id = id, name = name, color = color))
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as MeApp
                TasksViewModel(app.database.taskDao(), app.database.projectDao(), app.pointsEstimator, app.settings)
            }
        }
    }
}

/** Nombre de tâches empilées par le bouton 🎲 du mode développeur. */
private const val RANDOM_BATCH = 5

@Composable
fun TasksScreen(
    viewModel: TasksViewModel = viewModel(factory = TasksViewModel.Factory),
) {
    val stack by viewModel.stack.collectAsStateWithLifecycle()
    val done by viewModel.done.collectAsStateWithLifecycle()
    val total by viewModel.totalPoints.collectAsStateWithLifecycle()
    val today by viewModel.todayPoints.collectAsStateWithLifecycle()
    val estimating by viewModel.estimating.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val haptics = LocalHapticFeedback.current
    var editing by remember { mutableStateOf<Task?>(null) }
    var archivingTask by remember { mutableStateOf<Task?>(null) }
    var editingScore by remember { mutableStateOf(false) }
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()

    // Ordre provisoire pendant un glisser-déposer ; effacé dès que la base renvoie la pile réordonnée.
    var dragOrder by remember { mutableStateOf<List<Task>?>(null) }
    LaunchedEffect(stack) { dragOrder = null }
    val shownStack = dragOrder ?: stack
    val listState = rememberLazyListState()
    val reorderState = rememberReorderableLazyListState(listState) { from, to ->
        val current = dragOrder ?: stack
        val fromIndex = current.indexOfFirst { it.id == from.key }
        val toIndex = current.indexOfFirst { it.id == to.key }
        // Seules les tâches de la pile s'échangent entre elles (pas les terminées ni les en-têtes).
        if (fromIndex >= 0 && toIndex >= 0) {
            dragOrder = current.toMutableList().apply { add(toIndex, removeAt(fromIndex)) }
        }
    }
    val dragHandle: @Composable ReorderableCollectionItemScope.() -> Modifier = {
        Modifier.longPressDraggableHandle(
            onDragStarted = { if (prefs.haptics) haptics.performHapticFeedback(HapticFeedbackType.LongPress) },
            onDragStopped = { dragOrder?.let { order -> viewModel.reorder(order.map { it.id }) } },
        )
    }

    // LazyColumn suit la première carte visible par sa clé : si c'est la tâche dépilée, la liste défilerait
    // jusqu'aux « Terminées » avec elle. On garde la position, et la carte descend seule.
    var popped by remember { mutableStateOf<Long?>(null) }
    SideEffect {
        val id = popped ?: return@SideEffect
        if (stack.any { it.id == id }) return@SideEffect
        popped = null
        if (listState.layoutInfo.visibleItemsInfo.firstOrNull()?.key == id) {
            listState.requestScrollToItem(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.errors.collect { snackbar.showSnackbar(it) }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Header(
            total = total,
            today = today,
            onEditScore = if (prefs.devMode) ({ editingScore = true }) else null,
            onPushRandom = if (prefs.devMode) ({ viewModel.pushRandom(RANDOM_BATCH) }) else null,
        )
        Spacer(Modifier.size(4.dp))
        PushBar(
            defaultAuto = prefs.autoPointsByDefault,
            uncapped = prefs.devMode,
            onPush = viewModel::push,
        )
        Spacer(Modifier.size(16.dp))

        LazyColumn(
            Modifier.weight(1f),
            state = listState,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 20.dp),
        ) {
            if (shownStack.isEmpty()) {
                item(key = "empty") {
                    Text(
                        "Pile vide 🎉. Bien joué! Ajoute une nouvelle tâche et elle se posera au sommet.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.animateItem().padding(vertical = 8.dp),
                    )
                }
            }
            // Mêmes clés que dans la section « terminées » : la carte glisse de la pile vers le bas en se dépilant.
            // Appui long puis glisser pour réordonner (ReorderableItem gère aussi l'animation des éléments).
            itemsIndexed(shownStack, key = { _, task -> task.id }) { index, task ->
                ReorderableItem(reorderState, key = task.id) { isDragging ->
                    val dragModifier = dragHandle().graphicsLayer {
                        val scale = if (isDragging) 1.03f else 1f
                        scaleX = scale
                        scaleY = scale
                    }
                    if (index == 0) {
                        TopTaskCard(
                            task = task,
                            popLabel = prefs.popLabel.ifBlank { DEFAULT_POP_LABEL },
                            estimating = task.id in estimating,
                            onPop = {
                                if (prefs.haptics) haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                                popped = task.id
                                viewModel.pop(task)
                            },
                            onEdit = { editing = task },
                            onRetry = { viewModel.estimate(task.id, task.title) },
                            modifier = dragModifier,
                        )
                    } else {
                        StackedTaskCard(
                            task = task,
                            depth = if (isDragging) 0 else index,
                            estimating = task.id in estimating,
                            onEdit = { editing = task },
                            onRetry = { viewModel.estimate(task.id, task.title) },
                            modifier = dragModifier,
                        )
                    }
                }
            }
            if (done.isNotEmpty()) {
                item(key = "done-header") {
                    SectionLabel("Terminées", Modifier.animateItem().padding(top = 16.dp, bottom = 2.dp))
                }
                item(key = "done-hint") {
                    Text(
                        "← supprimer · archiver dans un projet →",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.animateItem(),
                    )
                }
                items(done, key = { it.task.id }) { row ->
                    SwipeableDoneTask(
                        row = row,
                        onDelete = { viewModel.delete(row.task) },
                        onArchive = { archivingTask = row.task },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }

        SnackbarHost(snackbar)
    }

    archivingTask?.let { task ->
        ProjectPickerDialog(
            projects = projects,
            onDismiss = { archivingTask = null },
            onPick = { project ->
                viewModel.archive(task, project)
                archivingTask = null
            },
            onCreate = { name, color ->
                viewModel.createProjectAndArchive(task, name, color)
                archivingTask = null
            },
        )
    }

    if (editingScore) {
        ScoreDialog(
            initial = total,
            onDismiss = { editingScore = false },
            onSave = {
                viewModel.setScore(it)
                editingScore = false
            },
        )
    }

    editing?.let { task ->
        EditTaskDialog(
            task = task,
            uncapped = prefs.devMode,
            onDismiss = { editing = null },
            onSave = { title, points ->
                viewModel.edit(task, title, points)
                editing = null
            },
            onDelete = {
                viewModel.delete(task)
                editing = null
            },
        )
    }
}

@Composable
private fun Header(total: Int, today: Int, onEditScore: (() -> Unit)?, onPushRandom: (() -> Unit)?) {
    Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Ma pile", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
        // Mode développeur : remplit la pile de tâches aléatoires.
        if (onPushRandom != null) {
            DuoToggle(selected = false, onClick = onPushRandom) { DuoToggleLabel("🎲 +$RANDOM_BATCH", false) }
            Spacer(Modifier.width(12.dp))
        }
        // Le score n'est modifiable qu'en mode développeur.
        Column(
            horizontalAlignment = Alignment.End,
            modifier = if (onEditScore != null) {
                Modifier.clickable(remember { MutableInteractionSource() }, indication = null, onClick = onEditScore)
            } else {
                Modifier
            },
        ) {
            Text("⚡ $total", style = MaterialTheme.typography.titleLarge, color = Duo.Orange)
            Text(
                "+$today aujourd'hui",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PushBar(
    defaultAuto: Boolean,
    uncapped: Boolean,
    onPush: (title: String, manualPoints: Int?) -> Unit,
) {
    var title by rememberSaveable { mutableStateOf("") }
    var auto by rememberSaveable(defaultAuto) { mutableStateOf(defaultAuto) }
    var points by rememberSaveable { mutableIntStateOf(3) }
    val submit = {
        onPush(title.trim(), if (auto) null else points)
        title = ""
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DuoTextField(
                value = title,
                onValueChange = { title = it },
                placeholder = "Nouvelle tâche",
                modifier = Modifier.weight(1f),
            )
            DuoPressable(
                face = if (title.isNotBlank()) Duo.Green else MaterialTheme.colorScheme.outlineVariant,
                shadow = if (title.isNotBlank()) Duo.GreenShadow else MaterialTheme.colorScheme.outlineVariant,
                enabled = title.isNotBlank(),
                onClick = submit,
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(50.dp), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Add, contentDescription = "Empiler", tint = Color.White, modifier = Modifier.size(30.dp))
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DuoToggle(selected = auto, onClick = { auto = true }) { DuoToggleLabel("Auto ✨", auto) }
            DuoToggle(selected = !auto, onClick = { auto = false }) { DuoToggleLabel("Manuel", !auto) }
            if (!auto) PointsStepper(points, uncapped = uncapped, onChange = { points = it })
        }
    }
}

/** Réglage des points ; [uncapped] (mode développeur) retire le plafond et permet de saisir le nombre. */
@Composable
private fun PointsStepper(points: Int, onChange: (Int) -> Unit, uncapped: Boolean = false) {
    val max = if (uncapped) Int.MAX_VALUE else MAX_POINTS
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        DuoToggle(selected = false, onClick = { if (points > MIN_POINTS) onChange(points - 1) }) { DuoToggleLabel("−", false) }
        if (uncapped) {
            // Texte local : le champ peut rester vide le temps de retaper un nombre.
            var text by remember(points) { mutableStateOf(points.toString()) }
            DuoTextField(
                value = text,
                onValueChange = { input ->
                    text = input.filter(Char::isDigit).take(6)
                    text.toIntOrNull()?.let { onChange(it.coerceAtLeast(MIN_POINTS)) }
                },
                placeholder = "",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.width(84.dp),
            )
        } else {
            Text("⚡$points", style = MaterialTheme.typography.titleMedium, color = Duo.Orange)
        }
        DuoToggle(selected = false, onClick = { if (points < max) onChange(points + 1) }) { DuoToggleLabel("+", false) }
    }
}

@Composable
private fun PointsSlot(task: Task, estimating: Boolean, onRetry: () -> Unit) {
    when {
        estimating -> CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 3.dp, color = Duo.Orange)
        task.points == null -> Icon(
            Icons.Filled.Refresh,
            contentDescription = "Relancer l'estimation",
            tint = Duo.Orange,
            modifier = Modifier.size(28.dp).clickable(onClick = onRetry),
        )
        else -> PointsPill(task.points, task.autoPoints)
    }
}

@Composable
private fun TopTaskCard(
    task: Task,
    popLabel: String,
    estimating: Boolean,
    onPop: () -> Unit,
    onEdit: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DuoCard(modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    task.title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(10.dp))
                PointsSlot(task, estimating, onRetry)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                DuoButton(popLabel, onClick = onPop, enabled = task.points != null, modifier = Modifier.weight(1f))
                DuoPressable(
                    face = MaterialTheme.colorScheme.surface,
                    shadow = MaterialTheme.colorScheme.outlineVariant,
                    border = MaterialTheme.colorScheme.outlineVariant,
                    onClick = onEdit,
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Edit, contentDescription = "Éditer", tint = Duo.Blue)
                    }
                }
            }
        }
    }
}

@Composable
private fun StackedTaskCard(
    task: Task,
    depth: Int,
    estimating: Boolean,
    onEdit: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Les tâches s'estompent en descendant dans la pile ; un appui ouvre l'édition.
    DuoCard(
        modifier.fillMaxWidth().alpha((1f - depth * 0.1f).coerceAtLeast(0.55f)),
        onClick = onEdit,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                task.title,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(10.dp))
            PointsSlot(task, estimating, onRetry)
        }
    }
}

/** Glisser à gauche : supprimer. Glisser à droite : choisir un projet où archiver. */
@Composable
private fun SwipeableDoneTask(row: DoneRow, onDelete: () -> Unit, onArchive: () -> Unit, modifier: Modifier = Modifier) {
    val state = rememberSwipeToDismissBoxState()
    val scope = rememberCoroutineScope()
    SwipeToDismissBox(
        state = state,
        modifier = modifier,
        gesturesEnabled = row.project == null,
        backgroundContent = { SwipeBackground(state.dismissDirection) },
        onDismiss = { direction ->
            when (direction) {
                SwipeToDismissBoxValue.EndToStart -> onDelete()
                SwipeToDismissBoxValue.StartToEnd -> {
                    // La carte revient en place ; elle partira une fois le projet choisi.
                    scope.launch { state.reset() }
                    onArchive()
                }
                SwipeToDismissBoxValue.Settled -> Unit
            }
        },
    ) {
        DoneTaskCard(row)
    }
}

@Composable
private fun DoneTaskCard(row: DoneRow) {
    val colors = MaterialTheme.colorScheme
    val task = row.task
    val projectColor = row.project?.let { Color(it.color) }
    // Pendant l'archivage, la carte prend la couleur du projet avant de rejoindre sa catégorie.
    val face by animateColorAsState(projectColor ?: colors.surfaceVariant, label = "face")
    val border by animateColorAsState(projectColor?.shade() ?: colors.outlineVariant, label = "border")
    val ink = projectColor?.onColor() ?: colors.outline
    DuoCard(
        Modifier.fillMaxWidth(),
        face = face,
        border = border,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Check, contentDescription = null, tint = ink, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text(
                if (row.project != null) "${task.title} → ${row.project.name}" else task.title,
                style = MaterialTheme.typography.bodyMedium,
                color = ink,
                textDecoration = if (row.project == null) TextDecoration.LineThrough else null,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            task.points?.let { PointsPill(it, auto = false, muted = true, tint = projectColor?.let { ink }) }
        }
    }
}

@Composable
private fun EditTaskDialog(
    task: Task,
    uncapped: Boolean,
    onDismiss: () -> Unit,
    onSave: (title: String, points: Int?) -> Unit,
    onDelete: () -> Unit,
) {
    var title by remember { mutableStateOf(task.title) }
    var points by remember { mutableStateOf(task.points) }

    Dialog(onDismissRequest = onDismiss) {
        DuoCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(20.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Modifier la tâche", style = MaterialTheme.typography.titleLarge)
                DuoTextField(value = title, onValueChange = { title = it }, placeholder = "Titre", modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Points", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    PointsStepper(points ?: 3, uncapped = uncapped, onChange = { points = it })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DuoButton("Supprimer", onClick = onDelete, style = DuoButtonStyle.Danger, modifier = Modifier.weight(1f))
                    DuoButton(
                        "OK",
                        onClick = { onSave(title.trim(), points) },
                        enabled = title.isNotBlank(),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

/** Mode développeur : saisie directe du score affiché. */
@Composable
private fun ScoreDialog(initial: Int, onDismiss: () -> Unit, onSave: (Int) -> Unit) {
    var text by remember { mutableStateOf(initial.toString()) }
    val value = text.toIntOrNull()
    Dialog(onDismissRequest = onDismiss) {
        DuoCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(20.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Modifier le score", style = MaterialTheme.typography.titleLarge)
                DuoTextField(
                    value = text,
                    onValueChange = { input -> text = input.filter { it.isDigit() || it == '-' }.take(9) },
                    placeholder = "Score",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DuoButton("Annuler", onClick = onDismiss, style = DuoButtonStyle.Outline, modifier = Modifier.weight(1f))
                    DuoButton("OK", onClick = { value?.let(onSave) }, enabled = value != null, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
