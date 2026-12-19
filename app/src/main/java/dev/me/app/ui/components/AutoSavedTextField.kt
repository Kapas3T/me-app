package dev.me.app.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import kotlinx.coroutines.delay

/** Délai entre la dernière frappe et l'enregistrement. */
private const val SAVE_DELAY_MS = 500L

/**
 * Champ texte multiligne enregistré tout seul quand on arrête de taper ([onSave] reçoit le texte sans espaces
 * autour) : pas de bouton, et rien ne se perd si on change d'onglet ou quitte l'app. Le texte reste local
 * pendant la saisie : la base ne réécrit pas le champ sous les doigts. S'il disparaît juste après une frappe
 * (journée repliée, Terminé), il enregistre aussitôt.
 */
@Composable
fun AutoSavedTextField(value: String, onSave: (String) -> Unit, modifier: Modifier = Modifier, placeholder: String = "Écris ici…") {
    var text by rememberSaveable { mutableStateOf(value) }
    val latestText by rememberUpdatedState(text)
    val latestValue by rememberUpdatedState(value)
    val latestSave by rememberUpdatedState(onSave)
    LaunchedEffect(text) {
        if (text.trim() == latestValue) return@LaunchedEffect
        delay(SAVE_DELAY_MS)
        latestSave(text.trim())
    }
    DisposableEffect(Unit) {
        onDispose { if (latestText.trim() != latestValue) latestSave(latestText.trim()) }
    }
    DuoTextField(
        value = text,
        onValueChange = { text = it },
        placeholder = placeholder,
        modifier = modifier,
        singleLine = false,
        minLines = 2,
    )
}
