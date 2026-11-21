package dev.me.app.ui.projects

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import dev.me.app.data.Project
import dev.me.app.data.ProjectSummary
import dev.me.app.ui.components.DuoButton
import dev.me.app.ui.components.DuoButtonStyle
import dev.me.app.ui.components.DuoCard
import dev.me.app.ui.components.DuoPressable
import dev.me.app.ui.components.DuoTextField
import dev.me.app.ui.components.SectionLabel
import dev.me.app.ui.theme.Duo
import dev.me.app.ui.theme.onColor
import dev.me.app.ui.theme.shade

/** Création ou modification d'un projet : nom + couleur. [onDelete] null = pas de bouton supprimer. */
@Composable
fun ProjectFormDialog(
    initial: Project?,
    onDismiss: () -> Unit,
    onSave: (name: String, color: Int) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var color by remember { mutableIntStateOf(initial?.color ?: Duo.ProjectColors.first().toArgb()) }

    Dialog(onDismissRequest = onDismiss) {
        DuoCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(20.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(if (initial == null) "Nouveau projet" else "Modifier le projet", style = MaterialTheme.typography.titleLarge)
                DuoTextField(value = name, onValueChange = { name = it }, placeholder = "Nom du projet", modifier = Modifier.fillMaxWidth())
                SectionLabel("Couleur")
                ColorPicker(selected = color, onSelect = { color = it })
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (onDelete != null) {
                        DuoButton("Supprimer", onClick = onDelete, style = DuoButtonStyle.Danger, modifier = Modifier.weight(1f))
                    }
                    DuoButton(
                        if (initial == null) "Créer" else "OK",
                        onClick = { onSave(name.trim(), color) },
                        enabled = name.isNotBlank(),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun ColorPicker(selected: Int, onSelect: (Int) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Duo.ProjectColors.forEach { c ->
            val argb = c.toArgb()
            val isSelected = argb == selected
            Box(
                Modifier
                    .size(44.dp)
                    .background(c, CircleShape)
                    .border(3.dp, if (isSelected) c.shade() else Color.Transparent, CircleShape)
                    .clickable(remember { MutableInteractionSource() }, indication = null) { onSelect(argb) },
                contentAlignment = Alignment.Center,
            ) {
                if (isSelected) Icon(Icons.Filled.Check, contentDescription = "Sélectionnée", tint = c.onColor())
            }
        }
    }
}

/** Choix du projet où archiver une tâche dépilée, avec création à la volée. */
@Composable
fun ProjectPickerDialog(
    projects: List<ProjectSummary>,
    onDismiss: () -> Unit,
    onPick: (Project) -> Unit,
    onCreate: (name: String, color: Int) -> Unit,
) {
    var creating by remember { mutableStateOf(projects.isEmpty()) }
    if (creating) {
        ProjectFormDialog(initial = null, onDismiss = onDismiss, onSave = onCreate)
        return
    }
    Dialog(onDismissRequest = onDismiss) {
        DuoCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(20.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Archiver dans…", style = MaterialTheme.typography.titleLarge)
                LazyColumn(Modifier.heightIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(projects, key = { it.project.id }) { summary ->
                        ProjectChip(summary.project, onClick = { onPick(summary.project) })
                    }
                }
                DuoButton("Nouveau projet", onClick = { creating = true }, style = DuoButtonStyle.Outline, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun ProjectChip(project: Project, onClick: () -> Unit) {
    val color = Color(project.color)
    DuoPressable(
        face = color,
        shadow = color.shade(),
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Text(project.name, style = MaterialTheme.typography.titleMedium, color = color.onColor())
    }
}
