package dev.me.app.ui.projects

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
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
import dev.me.app.data.Project
import dev.me.app.data.ProjectDao
import dev.me.app.data.Task
import dev.me.app.data.TaskDao
import dev.me.app.domain.ProgressPoint
import dev.me.app.domain.cumulativeByDay
import dev.me.app.ui.components.DuoCard
import dev.me.app.ui.components.PointsPill
import dev.me.app.ui.components.SectionLabel
import dev.me.app.ui.components.SwipeToDelete
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class ProjectDetailViewModel(
    private val projectId: Long,
    private val projectDao: ProjectDao,
    private val taskDao: TaskDao,
) : ViewModel() {
    val project: StateFlow<Project?> = projectDao.observe(projectId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val tasks: StateFlow<List<Task>> = taskDao.observeArchived(projectId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val progress: StateFlow<List<ProgressPoint>> = taskDao.observeArchived(projectId)
        .map { tasks ->
            val zone = ZoneId.systemDefault()
            val gains = tasks.mapNotNull { task ->
                val doneAt = task.doneAt ?: return@mapNotNull null
                Instant.ofEpochMilli(doneAt).atZone(zone).toLocalDate().toEpochDay() to (task.points ?: 0)
            }
            cumulativeByDay(gains, LocalDate.now().toEpochDay())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun update(name: String, color: Int) = viewModelScope.launch {
        project.value?.let { projectDao.update(it.copy(name = name, color = color)) }
    }

    /** Supprime définitivement une tâche archivée : ses points quittent le projet et le score. */
    fun deleteTask(task: Task) = viewModelScope.launch { taskDao.delete(task.id) }

    /** Les tâches archivées repassent « non classées » (clé étrangère SET NULL). */
    fun delete() = viewModelScope.launch { projectDao.delete(projectId) }

    companion object {
        fun factory(projectId: Long) = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as MeApp
                ProjectDetailViewModel(projectId, app.database.projectDao(), app.database.taskDao())
            }
        }
    }
}

@Composable
fun ProjectDetailScreen(
    projectId: Long,
    onBack: () -> Unit,
    viewModel: ProjectDetailViewModel = viewModel(key = "project-$projectId", factory = ProjectDetailViewModel.factory(projectId)),
) {
    val project by viewModel.project.collectAsStateWithLifecycle()
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf(false) }
    val current = project ?: return
    val color = Color(current.color)
    val colors = MaterialTheme.colorScheme
    val noRipple = remember { MutableInteractionSource() }

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 20.dp),
    ) {
        item(key = "header") {
            Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Retour",
                    tint = colors.outline,
                    modifier = Modifier.size(28.dp).clickable(noRipple, indication = null, onClick = onBack),
                )
                Spacer(Modifier.width(12.dp))
                Box(Modifier.size(16.dp).background(color, CircleShape))
                Spacer(Modifier.width(10.dp))
                Text(
                    current.name,
                    style = MaterialTheme.typography.headlineMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    Icons.Filled.Edit,
                    contentDescription = "Modifier le projet",
                    tint = colors.outline,
                    modifier = Modifier.size(26.dp).clickable(noRipple, indication = null) { editing = true },
                )
            }
        }
        item(key = "chart") {
            DuoCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SectionLabel("Points validés")
                    ProgressChart(progress, color)
                }
            }
        }
        if (tasks.isNotEmpty()) {
            item(key = "tasks-header") {
                Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SectionLabel("Tâches archivées")
                    Text(
                        "← glisser pour supprimer (retire ses points)",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.outline,
                    )
                }
            }
        }
        items(tasks, key = { it.id }) { task ->
            SwipeToDelete(onDelete = { viewModel.deleteTask(task) }, modifier = Modifier.animateItem()) {
                DuoCard(
                    Modifier.fillMaxWidth(),
                    face = color.copy(alpha = 0.12f).compositeOver(colors.surface),
                    border = color.copy(alpha = 0.45f).compositeOver(colors.surface),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            task.title,
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        task.points?.let { PointsPill(it, auto = false) }
                    }
                }
            }
        }
    }

    if (editing) {
        ProjectFormDialog(
            initial = current,
            onDismiss = { editing = false },
            onSave = { name, c ->
                viewModel.update(name, c)
                editing = false
            },
            onDelete = {
                editing = false
                viewModel.delete()
                onBack()
            },
        )
    }
}
