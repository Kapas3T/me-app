package dev.me.app.ui.tasks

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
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
import dev.me.app.data.PointsEstimator
import dev.me.app.data.Task
import dev.me.app.data.TaskDao
import dev.me.app.domain.MAX_POINTS
import dev.me.app.domain.MIN_POINTS
import dev.me.app.ui.components.DuoButton
import dev.me.app.ui.components.DuoButtonStyle
import dev.me.app.ui.components.DuoCard
import dev.me.app.ui.components.DuoPressable
import dev.me.app.ui.components.DuoTextField
import dev.me.app.ui.components.DuoToggle
import dev.me.app.ui.components.DuoToggleLabel
import dev.me.app.ui.components.PointsPill
import dev.me.app.ui.components.SectionLabel
import dev.me.app.ui.theme.Duo
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

class TasksViewModel(private val dao: TaskDao, private val estimator: PointsEstimator) : ViewModel() {
    private val startOfToday = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    val stack: StateFlow<List<Task>> = dao.observeStack()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val done: StateFlow<List<Task>> = dao.observeDone()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val totalPoints: StateFlow<Int> = dao.observeTotalPoints()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)
    val todayPoints: StateFlow<Int> = dao.observePointsSince(startOfToday)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** Tâches dont l'estimation automatique est en cours. */
    private val _estimating = MutableStateFlow<Set<Long>>(emptySet())
    val estimating: StateFlow<Set<Long>> = _estimating

    private val _errors = Channel<String>(Channel.BUFFERED)
    val errors = _errors.receiveAsFlow()

    fun push(title: String, manualPoints: Int?) = viewModelScope.launch {
        val id = dao.insert(Task(title = title, points = manualPoints, autoPoints = manualPoints == null))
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

    fun delete(task: Task) = viewModelScope.launch { dao.delete(task.id) }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as MeApp
                TasksViewModel(app.database.taskDao(), app.pointsEstimator)
            }
        }
    }
}

@Composable
fun TasksScreen(
    onOpenSettings: () -> Unit,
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

    LaunchedEffect(Unit) {
        viewModel.errors.collect { snackbar.showSnackbar(it) }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Header(total = total, today = today, onOpenSettings = onOpenSettings)
        PushBar(onPush = viewModel::push)
        Spacer(Modifier.size(16.dp))

        LazyColumn(
            Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 20.dp),
        ) {
            if (stack.isEmpty()) {
                item(key = "empty") {
                    Text(
                        "Pile vide 🎉 Ajoute une tâche : elle se pose au sommet.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.animateItem().padding(vertical = 8.dp),
                    )
                }
            }
            // Mêmes clés que dans la section « terminées » : la carte glisse de la pile vers le bas en se dépilant.
            itemsIndexed(stack, key = { _, task -> task.id }) { index, task ->
                if (index == 0) {
                    TopTaskCard(
                        task = task,
                        estimating = task.id in estimating,
                        onPop = {
                            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                            viewModel.pop(task)
                        },
                        onEdit = { editing = task },
                        onRetry = { viewModel.estimate(task.id, task.title) },
                        modifier = Modifier.animateItem(),
                    )
                } else {
                    StackedTaskCard(
                        task = task,
                        depth = index,
                        estimating = task.id in estimating,
                        onEdit = { editing = task },
                        onRetry = { viewModel.estimate(task.id, task.title) },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
            if (done.isNotEmpty()) {
                item(key = "done-header") {
                    SectionLabel("Terminées", Modifier.animateItem().padding(top = 16.dp, bottom = 2.dp))
                }
                items(done, key = { it.id }) { task ->
                    DoneTaskCard(task, Modifier.animateItem())
                }
            }
        }

        SnackbarHost(snackbar)
    }

    editing?.let { task ->
        EditTaskDialog(
            task = task,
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
private fun Header(total: Int, today: Int, onOpenSettings: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Ma pile", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
        Column(horizontalAlignment = Alignment.End) {
            Text("⚡ $total", style = MaterialTheme.typography.titleLarge, color = Duo.Orange)
            Text(
                "+$today aujourd'hui",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(12.dp))
        Icon(
            Icons.Filled.Settings,
            contentDescription = "Réglages",
            tint = MaterialTheme.colorScheme.outline,
            modifier = Modifier
                .size(28.dp)
                .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onOpenSettings),
        )
    }
}

@Composable
private fun PushBar(onPush: (title: String, manualPoints: Int?) -> Unit) {
    var title by rememberSaveable { mutableStateOf("") }
    var auto by rememberSaveable { mutableStateOf(true) }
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
            if (!auto) PointsStepper(points, onChange = { points = it })
        }
    }
}

@Composable
private fun PointsStepper(points: Int, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        DuoToggle(selected = false, onClick = { if (points > MIN_POINTS) onChange(points - 1) }) { DuoToggleLabel("−", false) }
        Text("⚡$points", style = MaterialTheme.typography.titleMedium, color = Duo.Orange)
        DuoToggle(selected = false, onClick = { if (points < MAX_POINTS) onChange(points + 1) }) { DuoToggleLabel("+", false) }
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
                DuoButton("Dépiler", onClick = onPop, enabled = task.points != null, modifier = Modifier.weight(1f))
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

@Composable
private fun DoneTaskCard(task: Task, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    DuoCard(
        modifier.fillMaxWidth(),
        face = colors.surfaceVariant,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Check, contentDescription = null, tint = colors.outline, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text(
                task.title,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.outline,
                textDecoration = TextDecoration.LineThrough,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            task.points?.let { PointsPill(it, auto = false, muted = true) }
        }
    }
}

@Composable
private fun EditTaskDialog(
    task: Task,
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
                    PointsStepper(points ?: 3, onChange = { points = it })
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
