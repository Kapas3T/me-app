package dev.me.app.ui.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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

    fun setPoints(task: Task, points: Int) = viewModelScope.launch { dao.setPoints(task.id, points, auto = false) }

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
    val total by viewModel.totalPoints.collectAsStateWithLifecycle()
    val today by viewModel.todayPoints.collectAsStateWithLifecycle()
    val estimating by viewModel.estimating.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var editing by remember { mutableStateOf<Task?>(null) }

    LaunchedEffect(Unit) {
        viewModel.errors.collect { snackbar.showSnackbar(it) }
    }

    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Ma pile", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "⭐ $total pts au total · +$today aujourd'hui",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Filled.Settings, contentDescription = "Réglages")
            }
        }

        PushBar(onPush = viewModel::push)

        if (stack.isEmpty()) {
            Text(
                "Pile vide 🎉 Ajoute une tâche : elle se pose au sommet.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(stack, key = { _, task -> task.id }) { index, task ->
                TaskCard(
                    task = task,
                    isTop = index == 0,
                    depth = index,
                    estimating = task.id in estimating,
                    onPop = { viewModel.pop(task) },
                    onDelete = { viewModel.delete(task) },
                    onRetry = { viewModel.estimate(task.id, task.title) },
                    onEditPoints = { editing = task },
                    modifier = Modifier.animateItem(),
                )
            }
        }

        SnackbarHost(snackbar)
    }

    editing?.let { task ->
        PointsDialog(
            initial = task.points ?: 3,
            onDismiss = { editing = null },
            onConfirm = {
                viewModel.setPoints(task, it)
                editing = null
            },
        )
    }
}

@Composable
private fun PushBar(onPush: (title: String, manualPoints: Int?) -> Unit) {
    var title by rememberSaveable { mutableStateOf("") }
    var auto by rememberSaveable { mutableStateOf(true) }
    var points by rememberSaveable { mutableIntStateOf(3) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Nouvelle tâche") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = {
                    onPush(title.trim(), if (auto) null else points)
                    title = ""
                },
                enabled = title.isNotBlank(),
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Empiler")
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = auto, onClick = { auto = true }, label = { Text("Points auto") })
            FilterChip(selected = !auto, onClick = { auto = false }, label = { Text("Manuel") })
            if (!auto) {
                TextButton(onClick = { if (points > MIN_POINTS) points-- }) { Text("−") }
                Text("$points", style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = { if (points < MAX_POINTS) points++ }) { Text("+") }
            }
        }
    }
}

@Composable
private fun TaskCard(
    task: Task,
    isTop: Boolean,
    depth: Int,
    estimating: Boolean,
    onPop: () -> Unit,
    onDelete: () -> Unit,
    onRetry: () -> Unit,
    onEditPoints: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = if (isTop) {
        CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    } else {
        CardDefaults.cardColors()
    }
    Card(
        colors = colors,
        elevation = CardDefaults.cardElevation(defaultElevation = if (isTop) 6.dp else 1.dp),
        // Les tâches s'estompent en descendant dans la pile.
        modifier = modifier
            .fillMaxWidth()
            .alpha((1f - depth * 0.12f).coerceAtLeast(0.45f)),
    ) {
        Column(Modifier.padding(if (isTop) 20.dp else 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    task.title,
                    style = if (isTop) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyLarge,
                    maxLines = if (isTop) 3 else 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                when {
                    estimating -> CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    task.points == null -> IconButton(onClick = onRetry) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Relancer l'estimation")
                    }
                    else -> AssistChip(
                        onClick = onEditPoints,
                        label = { Text("${task.points} pts${if (task.autoPoints) " ✨" else ""}") },
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.Close, contentDescription = "Supprimer")
                }
            }
            if (isTop) {
                Button(onClick = onPop, enabled = task.points != null, modifier = Modifier.fillMaxWidth()) {
                    Text("Dépiler ✓")
                }
            }
        }
    }
}

@Composable
private fun PointsDialog(initial: Int, onDismiss: () -> Unit, onConfirm: (Int) -> Unit) {
    var value by remember { mutableIntStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Points : $value") },
        text = {
            Slider(
                value = value.toFloat(),
                onValueChange = { value = it.toInt() },
                valueRange = MIN_POINTS.toFloat()..MAX_POINTS.toFloat(),
                steps = MAX_POINTS - MIN_POINTS - 1,
            )
        },
        confirmButton = { TextButton(onClick = { onConfirm(value) }) { Text("OK") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } },
    )
}
