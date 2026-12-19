package dev.me.app.ui.stats

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathData
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.me.app.ui.theme.onColor

/**
 * Un anneau : des arcs à la suite, chacun une fraction du tour, sur une piste pâle de couleur [color]. [icon]
 * est posée au départ de l'anneau (en haut), comme une étiquette.
 */
data class Ring(val color: Color, val arcs: List<Pair<Float, Color>>, val icon: ImageVector)

/** Anneaux concentriques façon « activité », du plus grand (premier de [rings]) au plus petit. */
@Composable
fun ActivityRings(
    rings: List<Ring>,
    modifier: Modifier = Modifier,
    stroke: Dp = 26.dp,
    gap: Dp = 6.dp,
    content: @Composable BoxScope.() -> Unit = {},
) {
    // Les anneaux se remplissent depuis zéro à chaque changement de chiffres (autre période, nouvelles données).
    val fill = remember { Animatable(0f) }
    LaunchedEffect(rings) {
        fill.snapTo(0f)
        fill.animateTo(1f, tween(durationMillis = 800, easing = FastOutSlowInEasing))
    }
    val painters = rings.map { rememberVectorPainter(it.icon) }

    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val strokePx = stroke.toPx()
            val iconPx = strokePx * 0.7f
            rings.forEachIndexed { index, ring ->
                val radius = size.minDimension / 2 - strokePx / 2 - index * (strokePx + gap.toPx())
                if (radius <= 0f) return@forEachIndexed
                val topLeft = Offset(center.x - radius, center.y - radius)
                val arcSize = Size(radius * 2, radius * 2)
                drawCircle(ring.color.copy(alpha = 0.22f), radius, style = Stroke(strokePx))
                var start = -90f
                ring.arcs.forEach { (fraction, color) ->
                    val sweep = 360f * fraction.coerceIn(0f, 1f) * fill.value
                    if (sweep > 0f) {
                        drawArc(color, start, sweep, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(strokePx, cap = StrokeCap.Round))
                    }
                    start += sweep
                }
                // Icône au départ : lisible sur l'arc s'il y en a un, sinon dans la couleur de l'anneau.
                val firstArc = ring.arcs.firstOrNull { it.first > 0f }?.second
                val tint = firstArc?.onColor() ?: ring.color
                translate(center.x - iconPx / 2, center.y - radius - iconPx / 2) {
                    with(painters[index]) { draw(Size(iconPx, iconPx), colorFilter = ColorFilter.tint(tint)) }
                }
            }
        }
        content()
    }
}

/** Icône de l'onglet Stats : trois anneaux concentriques. */
val RingsIcon: ImageVector = ImageVector.Builder("Rings", 24.dp, 24.dp, 24f, 24f).apply {
    listOf(10f, 6.4f, 2.8f).forEach { r ->
        addPath(
            pathData = PathData {
                moveTo(12f - r, 12f)
                arcToRelative(r, r, 0f, isMoreThanHalf = true, isPositiveArc = true, dx1 = 2 * r, dy1 = 0f)
                arcToRelative(r, r, 0f, isMoreThanHalf = true, isPositiveArc = true, dx1 = -2 * r, dy1 = 0f)
            },
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2.2f,
        )
    }
}.build()
