package dev.me.app.ui.projects

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import dev.me.app.domain.ProgressPoint
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private val dayFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.FRENCH)

private fun formatDay(epochDay: Long) = LocalDate.ofEpochDay(epochDay).format(dayFormatter)

/**
 * Courbe du cumul des points d'un projet. Une seule série : pas de légende, le titre la nomme.
 * Un appui ou un glissement sélectionne un jour ; sa valeur s'affiche au-dessus du graphique.
 */
@Composable
fun ProgressChart(points: List<ProgressPoint>, color: Color, modifier: Modifier = Modifier) {
    var selected by remember(points) { mutableStateOf<Int?>(null) }
    val shown = points.getOrNull(selected ?: points.lastIndex)
    val colors = MaterialTheme.colorScheme
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = colors.outline)
    val measurer = rememberTextMeasurer()

    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("⚡ ${shown?.cumulative ?: 0}", style = MaterialTheme.typography.titleLarge)
            Text(
                shown?.let { if (selected == null) "au total" else "au ${formatDay(it.epochDay)}" } ?: "",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
        }

        if (points.isEmpty()) {
            Text(
                "Archive des tâches dépilées dans ce projet pour voir ta courbe grandir.",
                color = colors.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
            return@Column
        }

        val maxValue = (points.maxOf { it.cumulative }).coerceAtLeast(1)
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(200.dp)
                .pointerInput(points) {
                    fun indexAt(x: Float): Int {
                        val left = 32.dp.toPx()
                        val ratio = ((x - left) / (size.width - left)).coerceIn(0f, 1f)
                        return (ratio * (points.size - 1)).roundToInt()
                    }
                    detectTapGestures { selected = indexAt(it.x) }
                }
                .pointerInput(points) {
                    fun indexAt(x: Float): Int {
                        val left = 32.dp.toPx()
                        val ratio = ((x - left) / (size.width - left)).coerceIn(0f, 1f)
                        return (ratio * (points.size - 1)).roundToInt()
                    }
                    detectDragGestures(
                        onDragStart = { selected = indexAt(it.x) },
                        onDrag = { change, _ -> selected = indexAt(change.position.x) },
                    )
                },
        ) {
            val left = 32.dp.toPx()
            val top = 8.dp.toPx()
            val bottom = size.height - 22.dp.toPx()
            val width = size.width - left
            fun x(i: Int) = if (points.size == 1) left + width / 2 else left + width * i / (points.size - 1)
            fun y(v: Int) = bottom - (bottom - top) * v / maxValue

            // Grille discrète : 0, moitié, max.
            listOf(0, maxValue / 2, maxValue).distinct().forEach { v ->
                drawLine(colors.outlineVariant, Offset(left, y(v)), Offset(size.width, y(v)), strokeWidth = 1.dp.toPx())
                val label = measurer.measure("$v", labelStyle)
                drawText(label, topLeft = Offset(0f, y(v) - label.size.height / 2))
            }
            val first = measurer.measure(formatDay(points.first().epochDay), labelStyle)
            drawText(first, topLeft = Offset(left, bottom + 4.dp.toPx()))
            if (points.size > 1) {
                val last = measurer.measure(formatDay(points.last().epochDay), labelStyle)
                drawText(last, topLeft = Offset(size.width - last.size.width, bottom + 4.dp.toPx()))
            }

            val line = Path().apply {
                points.forEachIndexed { i, p -> if (i == 0) moveTo(x(i), y(p.cumulative)) else lineTo(x(i), y(p.cumulative)) }
            }
            val area = Path().apply {
                addPath(line)
                lineTo(x(points.lastIndex), bottom)
                lineTo(x(0), bottom)
                close()
            }
            drawPath(area, color.copy(alpha = 0.15f))
            drawPath(line, color, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

            val focus = selected ?: points.lastIndex
            val fx = x(focus)
            val fy = y(points[focus].cumulative)
            if (selected != null) {
                drawLine(colors.outline, Offset(fx, top), Offset(fx, bottom), strokeWidth = 1.dp.toPx())
            }
            drawCircle(colors.surface, radius = 7.dp.toPx(), center = Offset(fx, fy))
            drawCircle(color, radius = 5.dp.toPx(), center = Offset(fx, fy))
        }
    }
}
