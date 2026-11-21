package dev.me.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.me.app.data.ThemeMode
import dev.me.app.ui.MeNavHost
import dev.me.app.ui.theme.MeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val settings = (application as MeApp).settings
        setContent {
            // null tant que les réglages ne sont pas lus : évite un flash du mauvais thème.
            val prefs by settings.prefs.collectAsStateWithLifecycle(initialValue = null)
            val loaded = prefs ?: return@setContent
            val dark = when (loaded.theme) {
                ThemeMode.System -> isSystemInDarkTheme()
                ThemeMode.Light -> false
                ThemeMode.Dark -> true
            }
            // Icônes de la barre d'état assorties au thème choisi, même s'il diffère de celui du système.
            DisposableEffect(dark) {
                val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose {}
            }
            MeTheme(darkTheme = dark) {
                MeNavHost()
            }
        }
    }
}
