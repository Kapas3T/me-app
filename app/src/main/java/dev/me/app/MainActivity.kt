package dev.me.app

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.me.app.data.ThemeMode
import dev.me.app.ui.MeNavHost
import dev.me.app.ui.theme.MeTheme

class MainActivity : ComponentActivity() {
    /** Augmente à chaque appui sur un rappel du journal : l'app s'ouvre alors sur Aujourd'hui. */
    private var openTodayRequests by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Après une rotation ou une recréation, l'intent de départ a déjà été traité.
        if (savedInstanceState == null) handleReminderTap(intent)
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
                MeNavHost(openTodayRequests)
            }
        }
    }

    /** singleTop : un rappel touché alors que l'app est déjà ouverte arrive ici. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleReminderTap(intent)
    }

    private fun handleReminderTap(intent: Intent) {
        // Relancée depuis les apps récentes, l'activité reçoit encore l'intent du rappel : on l'ignore.
        val fromRecents = (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) != 0
        if (intent.getBooleanExtra(EXTRA_OPEN_TODAY, false) && !fromRecents) openTodayRequests++
    }

    companion object {
        /** Extra des rappels du journal : ouvrir l'onglet Aujourd'hui. */
        const val EXTRA_OPEN_TODAY = "open_today"
    }
}
