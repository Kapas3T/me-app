package dev.me.app.ui.breathe

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.unit.dp

private data class Phase(val label: String, val seconds: Int, val targetScale: Float)

private enum class Pattern(val title: String, val phases: List<Phase>) {
    Box(
        "Carrée 4-4-4-4",
        listOf(Phase("Inspire", 4, 1f), Phase("Retiens", 4, 1f), Phase("Expire", 4, 0.5f), Phase("Retiens", 4, 0.5f)),
    ),
    Relax(
        "Détente 4-7-8",
        listOf(Phase("Inspire", 4, 1f), Phase("Retiens", 7, 1f), Phase("Expire", 8, 0.5f)),
    ),
    Coherence(
        "Cohérence 5-5",
        listOf(Phase("Inspire", 5, 1f), Phase("Expire", 5, 0.5f)),
    ),
}

@Composable
fun BreatheScreen() {
    var pattern by rememberSaveable { mutableStateOf(Pattern.Coherence) }
    var running by rememberSaveable { mutableStateOf(false) }
    var phaseLabel by remember { mutableStateOf("Prêt·e ?") }
    var cycles by remember { mutableIntStateOf(0) }
    val scale = remember { Animatable(0.5f) }

    LaunchedEffect(running, pattern) {
        if (!running) {
            scale.animateTo(0.5f)
            phaseLabel = "Prêt·e ?"
            return@LaunchedEffect
        }
        cycles = 0
        while (true) {
            for (phase in pattern.phases) {
                phaseLabel = phase.label
                scale.animateTo(phase.targetScale, tween(phase.seconds * 1000, easing = LinearEasing))
            }
            cycles++
        }
    }

    Column(
        Modifier.fillMaxSize().padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Text("Respiration guidée", style = MaterialTheme.typography.headlineMedium)

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
            Pattern.entries.forEach { p ->
                FilterChip(
                    selected = pattern == p,
                    onClick = { pattern = p },
                    label = { Text(p.title) },
                )
            }
        }

        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .size(260.dp)
                    .scale(scale.value)
                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            )
            Text(phaseLabel, style = MaterialTheme.typography.headlineSmall)
        }

        if (running) Text("Cycles : $cycles", style = MaterialTheme.typography.bodyLarge)

        Button(onClick = { running = !running }) {
            Text(if (running) "Arrêter" else "Commencer")
        }
    }
}
