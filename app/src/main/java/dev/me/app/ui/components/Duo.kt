package dev.me.app.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.me.app.ui.theme.Duo

val DuoShape = RoundedCornerShape(16.dp)

/**
 * Brique de base du style : une face posée sur une « ombre » pleine de [depth] dp.
 * Quand on appuie, la face s'enfonce et recouvre l'ombre. Pas de ripple.
 */
@Composable
fun DuoPressable(
    face: Color,
    shadow: Color,
    modifier: Modifier = Modifier,
    border: Color? = null,
    shape: Shape = DuoShape,
    depth: Dp = 4.dp,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val offset by animateDpAsState(if (pressed && enabled) depth else 0.dp, tween(50), label = "press")
    val clickModifier = if (onClick != null) {
        Modifier.clickable(interaction, indication = null, enabled = enabled, onClick = onClick)
    } else {
        Modifier
    }

    // propagateMinConstraints : la face prend toute la largeur quand le composant est en fillMaxWidth.
    Box(modifier.then(clickModifier), propagateMinConstraints = true) {
        Box(Modifier.matchParentSize().padding(top = depth).background(shadow, shape))
        Box(
            Modifier
                .padding(bottom = depth)
                .offset(y = offset)
                .background(face, shape)
                .then(if (border != null) Modifier.border(2.dp, border, shape) else Modifier)
                .padding(contentPadding),
            contentAlignment = contentAlignment,
            content = content,
        )
    }
}

enum class DuoButtonStyle { Primary, Secondary, Danger, Outline }

@Composable
fun DuoButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: DuoButtonStyle = DuoButtonStyle.Primary,
    enabled: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    val (face, shadow, content) = when {
        !enabled -> Triple(colors.outlineVariant, colors.outlineVariant, colors.outline)
        style == DuoButtonStyle.Primary -> Triple(Duo.Green, Duo.GreenShadow, Color.White)
        style == DuoButtonStyle.Secondary -> Triple(Duo.Blue, Duo.BlueShadow, Color.White)
        style == DuoButtonStyle.Danger -> Triple(Duo.Red, Duo.RedShadow, Color.White)
        else -> Triple(colors.surface, colors.outlineVariant, Duo.Blue)
    }
    DuoPressable(
        face = face,
        shadow = shadow,
        border = if (style == DuoButtonStyle.Outline && enabled) colors.outlineVariant else null,
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text.uppercase(),
            color = content,
            style = MaterialTheme.typography.labelLarge,
            letterSpacing = 0.8.sp,
            modifier = Modifier.align(Alignment.Center),
        )
    }
}

/** Carte statique : bordure grise et léger socle en bas. */
@Composable
fun DuoCard(
    modifier: Modifier = Modifier,
    face: Color = MaterialTheme.colorScheme.surface,
    border: Color = MaterialTheme.colorScheme.outlineVariant,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    DuoPressable(
        face = face,
        shadow = border,
        border = border,
        onClick = onClick,
        modifier = modifier,
        contentPadding = contentPadding,
        content = content,
    )
}

/** Bascule façon « choix de réponse » : bleue quand sélectionnée. */
@Composable
fun DuoToggle(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    // Teintes calculées sur la surface : bleu pâle en clair, bleu nuit en sombre.
    val selectedFace = Duo.Blue.copy(alpha = 0.15f).compositeOver(colors.surface)
    val selectedBorder = Duo.Blue.copy(alpha = 0.55f).compositeOver(colors.surface)
    DuoPressable(
        face = if (selected) selectedFace else colors.surface,
        shadow = if (selected) selectedBorder else colors.outlineVariant,
        border = if (selected) selectedBorder else colors.outlineVariant,
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        depth = 3.dp,
        shape = RoundedCornerShape(12.dp),
        contentPadding = contentPadding,
        contentAlignment = Alignment.Center,
        content = content,
    )
}

@Composable
fun DuoToggleLabel(text: String, selected: Boolean) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        letterSpacing = 0.6.sp,
        color = if (selected) Duo.Blue else MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
fun DuoCheck(checked: Boolean, onToggle: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    DuoPressable(
        face = if (checked) Duo.Green else colors.surface,
        shadow = if (checked) Duo.GreenShadow else colors.outlineVariant,
        border = if (checked) null else colors.outlineVariant,
        shape = RoundedCornerShape(10.dp),
        depth = 3.dp,
        onClick = onToggle,
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) {
            if (checked) Icon(Icons.Filled.Check, contentDescription = "Fait", tint = Color.White)
        }
    }
}

@Composable
fun DuoTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = RoundedCornerShape(14.dp)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = singleLine,
        minLines = minLines,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
        cursorBrush = SolidColor(Duo.Blue),
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        interactionSource = interaction,
        modifier = modifier
            .background(colors.surfaceVariant, shape)
            .border(2.dp, if (focused) Duo.BlueBorder else colors.outlineVariant, shape)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        decorationBox = { inner ->
            Box {
                if (value.isEmpty()) {
                    Text(placeholder, style = MaterialTheme.typography.bodyLarge, color = colors.outline)
                }
                inner()
            }
        },
    )
}

/** Pastille de points dorée. */
@Composable
fun PointsPill(points: Int, auto: Boolean, modifier: Modifier = Modifier, muted: Boolean = false, tint: Color? = null) {
    val color = tint ?: if (muted) MaterialTheme.colorScheme.outline else Duo.Orange
    Box(
        modifier
            .background(color.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(
            "${if (muted) "+" else "⚡"}$points${if (auto && !muted) " ✨" else ""}",
            color = color,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        letterSpacing = 1.sp,
        color = MaterialTheme.colorScheme.outline,
        modifier = modifier.fillMaxWidth(),
    )
}

/** Interrupteur : piste verte quand activé, pastille blanche qui glisse. */
@Composable
fun DuoSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val knobOffset by animateDpAsState(if (checked) 22.dp else 0.dp, tween(120), label = "knob")
    val track = if (checked) Duo.Green else colors.outlineVariant
    Box(
        Modifier
            .size(width = 56.dp, height = 34.dp)
            .background(track, RoundedCornerShape(17.dp))
            .clickable(remember { MutableInteractionSource() }, indication = null) { onCheckedChange(!checked) }
            .padding(4.dp),
    ) {
        Box(
            Modifier
                .offset(x = knobOffset)
                .size(26.dp)
                .background(Color.White, RoundedCornerShape(13.dp)),
        )
    }
}
