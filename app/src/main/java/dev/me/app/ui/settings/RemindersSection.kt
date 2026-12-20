package dev.me.app.ui.settings

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import dev.me.app.data.AppPrefs
import dev.me.app.domain.eveningReminderMinutes
import dev.me.app.domain.formatMinuteOfDay
import dev.me.app.ui.components.DuoButton
import dev.me.app.ui.components.DuoButtonStyle
import dev.me.app.ui.components.DuoCard
import dev.me.app.ui.components.DuoSwitch
import dev.me.app.ui.components.DuoToggle
import dev.me.app.ui.components.DuoToggleLabel
import dev.me.app.ui.theme.Duo

/** Heure en cours de modification dans le sélecteur. */
private enum class ReminderTime { Evening, Morning }

/**
 * Rappels du journal : interrupteur (qui demande l'autorisation des notifications), heure du premier rappel du
 * soir, heure du rappel du matin, et bouton Tester en mode développeur.
 */
@Composable
internal fun RemindersSection(prefs: AppPrefs, viewModel: SettingsViewModel) {
    val context = LocalContext.current
    var allowed by remember { mutableStateOf(viewModel.canNotify()) }
    // L'autorisation a pu être retirée ou rendue dans les réglages d'Android pendant que l'app était cachée.
    LifecycleResumeEffect(Unit) {
        allowed = viewModel.canNotify()
        onPauseOrDispose {}
    }
    var refused by rememberSaveable { mutableStateOf(false) }
    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        allowed = viewModel.canNotify()
        refused = !granted
        if (granted) viewModel.setRemindersEnabled(true)
    }
    var picking by remember { mutableStateOf<ReminderTime?>(null) }

    SettingsCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Rappels", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Des notifications tant que l'humeur et ta journée ne sont pas remplies",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            DuoSwitch(
                checked = prefs.remindersEnabled,
                onCheckedChange = { on ->
                    when {
                        !on -> viewModel.setRemindersEnabled(false)
                        needsPermission(context) -> askPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        else -> {
                            refused = false
                            allowed = viewModel.canNotify()
                            viewModel.setRemindersEnabled(true)
                        }
                    }
                },
            )
        }

        if (!prefs.remindersEnabled && refused) {
            NotificationsBlocked("Sans l'autorisation d'envoyer des notifications, pas de rappels. Tu peux l'accorder dans les réglages d'Android.")
        }

        if (prefs.remindersEnabled) {
            if (!allowed) NotificationsBlocked("Les notifications de Me sont bloquées : aucun rappel ne s'affichera.")

            TimeRow("Le soir, à partir de", prefs.eveningReminder) { picking = ReminderTime.Evening }
            Text(
                "Rappels à ${frenchList(eveningReminderMinutes(prefs.eveningReminder).map(::formatMinuteOfDay))}, " +
                    "tant que ta journée n'est pas remplie.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TimeRow("Le matin, si hier est oublié", prefs.morningReminder) { picking = ReminderTime.Morning }
            Text(
                "Seulement si ta série 🔥 est en jeu : tu as jusqu'à minuit pour rattraper hier.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (prefs.devMode) {
                DuoButton(
                    "Tester",
                    onClick = { viewModel.testReminder { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() } },
                    style = DuoButtonStyle.Outline,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                )
            }
        }
    }

    when (picking) {
        ReminderTime.Evening -> ReminderTimeDialog(
            title = "Premier rappel du soir",
            initial = prefs.eveningReminder,
            onConfirm = {
                viewModel.setEveningReminder(it)
                picking = null
            },
            onDismiss = { picking = null },
        )
        ReminderTime.Morning -> ReminderTimeDialog(
            title = "Rappel du matin",
            initial = prefs.morningReminder,
            onConfirm = {
                viewModel.setMorningReminder(it)
                picking = null
            },
            onDismiss = { picking = null },
        )
        null -> Unit
    }
}

/** Android 13+ : l'autorisation d'envoyer des notifications se demande à l'exécution. */
private fun needsPermission(context: Context): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED

/** « a, b et c ». */
private fun frenchList(items: List<String>): String =
    if (items.size <= 1) items.joinToString() else items.dropLast(1).joinToString(", ") + " et " + items.last()

@Composable
private fun NotificationsBlocked(message: String) {
    val context = LocalContext.current
    Text(message, style = MaterialTheme.typography.bodyMedium, color = Duo.Red)
    DuoButton(
        "Ouvrir les réglages d'Android",
        onClick = {
            context.startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
            )
        },
        style = DuoButtonStyle.Outline,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun TimeRow(label: String, minuteOfDay: Int, onClick: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
        Text(label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f).padding(end = 12.dp))
        DuoToggle(selected = false, onClick = onClick) { DuoToggleLabel(formatMinuteOfDay(minuteOfDay), false) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderTimeDialog(title: String, initial: Int, onConfirm: (Int) -> Unit, onDismiss: () -> Unit) {
    val state = rememberTimePickerState(initialHour = initial / 60, initialMinute = initial % 60, is24Hour = true)
    Dialog(onDismissRequest = onDismiss) {
        DuoCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(20.dp)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.fillMaxWidth())
                TimePicker(state, colors = duoTimePickerColors())
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DuoButton("Annuler", onClick = onDismiss, style = DuoButtonStyle.Outline, modifier = Modifier.weight(1f))
                    DuoButton("OK", onClick = { onConfirm(state.hour * 60 + state.minute) }, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

/** Couleurs de l'app plutôt que celles de Material : heure en cours en bleu (comme `DuoToggle`), aiguille verte. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun duoTimePickerColors() = MaterialTheme.colorScheme.let { colors ->
    TimePickerDefaults.colors(
        clockDialColor = colors.surfaceVariant,
        selectorColor = Duo.Green,
        timeSelectorSelectedContainerColor = Duo.Blue.copy(alpha = 0.15f).compositeOver(colors.surface),
        timeSelectorSelectedContentColor = Duo.Blue,
        timeSelectorContainerColor = colors.surfaceVariant,
        timeSelectorContentColor = colors.onSurface,
    )
}
