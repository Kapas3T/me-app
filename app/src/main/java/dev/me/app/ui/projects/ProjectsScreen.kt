package dev.me.app.ui.projects

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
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
import dev.me.app.data.ProjectSummary
import dev.me.app.ui.components.DuoPressable
import dev.me.app.ui.theme.Duo
import dev.me.app.ui.theme.onColor
import dev.me.app.ui.theme.shade
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ProjectsViewModel(private val dao: ProjectDao) : ViewModel() {
    val projects: StateFlow<List<ProjectSummary>> = dao.observeSummaries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun create(name: String, color: Int) = viewModelScope.launch { dao.insert(Project(name = name, color = color)) }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as MeApp
                ProjectsViewModel(app.database.projectDao())
            }
        }
    }
}

@Composable
fun ProjectsScreen(onOpen: (Long) -> Unit, viewModel: ProjectsViewModel = viewModel(factory = ProjectsViewModel.Factory)) {
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    var creating by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Mes projets", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            DuoPressable(face = Duo.Green, shadow = Duo.GreenShadow, onClick = { creating = true }) {
                Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Add, contentDescription = "Nouveau projet", tint = Color.White, modifier = Modifier.size(28.dp))
                }
            }
        }

        if (projects.isEmpty()) {
            Text(
                "Crée un projet, puis glisse vers la droite une tâche terminée pour l'y archiver.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
            items(projects, key = { it.project.id }) { summary ->
                ProjectCard(summary, onClick = { onOpen(summary.project.id) }, modifier = Modifier.animateItem())
            }
        }
    }

    if (creating) {
        ProjectFormDialog(
            initial = null,
            onDismiss = { creating = false },
            onSave = { name, color ->
                viewModel.create(name, color)
                creating = false
            },
        )
    }
}

@Composable
private fun ProjectCard(summary: ProjectSummary, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val color = Color(summary.project.color)
    val ink = color.onColor()
    DuoPressable(
        face = color,
        shadow = color.shade(),
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(20.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(summary.project.name, style = MaterialTheme.typography.titleLarge, color = ink)
            Text(
                "⚡ ${summary.points} pts · ${summary.taskCount} tâche${if (summary.taskCount > 1) "s" else ""}",
                style = MaterialTheme.typography.bodyMedium,
                color = ink.copy(alpha = 0.85f),
            )
        }
    }
}
