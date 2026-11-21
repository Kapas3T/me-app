package dev.me.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val Sage = Color(0xFF3E7A5A)
private val SageLight = Color(0xFFA8D5BA)
private val Sand = Color(0xFFF6F3EC)
private val Night = Color(0xFF151A17)

private val LightColors = lightColorScheme(
    primary = Sage,
    primaryContainer = Color(0xFFCDE8D6),
    onPrimaryContainer = Color(0xFF0F2E1D),
    secondary = Color(0xFF7A6A3E),
    secondaryContainer = Color(0xFFDDEBDF),
    onSecondaryContainer = Color(0xFF1B2E22),
    background = Sand,
    surface = Sand,
)

private val DarkColors = darkColorScheme(
    primary = SageLight,
    primaryContainer = Color(0xFF24513A),
    onPrimaryContainer = Color(0xFFCDE8D6),
    secondary = Color(0xFFD5C7A8),
    secondaryContainer = Color(0xFF2C3D32),
    onSecondaryContainer = Color(0xFFDDEBDF),
    background = Night,
    surface = Night,
)

@Composable
fun MeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Couleurs du fond d'écran (Android 12+). Mettre à false pour imposer la palette « sauge ».
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }
    MaterialTheme(colorScheme = colorScheme, content = content)
}
