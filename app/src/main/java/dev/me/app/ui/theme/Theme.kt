package dev.me.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import dev.me.app.R

/** Couleurs vives et plates, chacune avec sa teinte « ombre » pour l'effet relief des boutons. */
object Duo {
    val Green = Color(0xFF58CC02)
    val GreenShadow = Color(0xFF58A700)
    val Blue = Color(0xFF1CB0F6)
    val BlueShadow = Color(0xFF1899D6)
    val BlueLight = Color(0xFFDDF4FF)
    val BlueBorder = Color(0xFF84D8FF)
    val Red = Color(0xFFFF4B4B)
    val RedShadow = Color(0xFFEA2B2B)
    val Orange = Color(0xFFFF9600)
    val Gold = Color(0xFFFFC800)
    val Purple = Color(0xFFCE82FF)
    val Pink = Color(0xFFFF86D0)
    val Teal = Color(0xFF00CD9C)

    /** Couleurs proposées pour les projets. */
    val ProjectColors = listOf(Green, Blue, Purple, Orange, Red, Teal, Pink, Gold)
}

/** Teinte « ombre » d'une couleur pour l'effet relief. */
fun Color.shade(): Color = lerp(this, Color.Black, 0.18f)

/** Texte lisible posé sur cette couleur : blanc sur les couleurs soutenues, gris foncé sur les claires (or, rose). */
fun Color.onColor(): Color = if (luminance() > 0.5f) Color(0xFF4B4B4B) else Color.White

private val LightColors = lightColorScheme(
    primary = Duo.Green,
    onPrimary = Color.White,
    secondary = Duo.Blue,
    error = Duo.Red,
    background = Color.White,
    surface = Color.White,
    onBackground = Color(0xFF4B4B4B),
    onSurface = Color(0xFF4B4B4B),
    onSurfaceVariant = Color(0xFF777777),
    surfaceVariant = Color(0xFFF7F7F7),
    outlineVariant = Color(0xFFE5E5E5),
    outline = Color(0xFFAFAFAF),
)

private val DarkColors = darkColorScheme(
    primary = Duo.Green,
    onPrimary = Color(0xFF131F24),
    secondary = Duo.Blue,
    error = Duo.Red,
    background = Color(0xFF131F24),
    surface = Color(0xFF131F24),
    onBackground = Color(0xFFF1F7FB),
    onSurface = Color(0xFFF1F7FB),
    onSurfaceVariant = Color(0xFF9AAAB2),
    surfaceVariant = Color(0xFF202F36),
    outlineVariant = Color(0xFF37464F),
    outline = Color(0xFF52656D),
)

@OptIn(ExperimentalTextApi::class)
private fun nunito(weight: Int) = Font(
    R.font.nunito,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

val Nunito = FontFamily(nunito(500), nunito(600), nunito(700), nunito(800), nunito(900))

private fun style(size: Int, weight: Int, lineHeight: Int = (size * 1.3).toInt()) =
    TextStyle(fontFamily = Nunito, fontSize = size.sp, fontWeight = FontWeight(weight), lineHeight = lineHeight.sp)

private val DuoTypography = Typography(
    displaySmall = style(36, 900),
    headlineLarge = style(32, 900),
    headlineMedium = style(28, 900),
    headlineSmall = style(24, 800),
    titleLarge = style(22, 800),
    titleMedium = style(18, 800),
    titleSmall = style(15, 800),
    bodyLarge = style(17, 700),
    bodyMedium = style(15, 700),
    bodySmall = style(13, 700),
    labelLarge = style(15, 800),
    labelMedium = style(13, 800),
    labelSmall = style(11, 800),
)

@Composable
fun MeTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = DuoTypography,
        content = content,
    )
}
