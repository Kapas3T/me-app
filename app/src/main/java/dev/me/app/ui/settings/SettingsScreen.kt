package dev.me.app.ui.settings

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.me.app.MeApp
import dev.me.app.data.AppPrefs
import dev.me.app.data.DEFAULT_POP_LABEL
import dev.me.app.data.LlmConfig
import dev.me.app.data.POP_LABEL_MAX_LENGTH
import dev.me.app.data.PointsEstimator
import dev.me.app.data.SettingsRepository
import dev.me.app.data.ThemeMode
import dev.me.app.reminders.JournalReminders
import dev.me.app.ui.components.DuoButton
import dev.me.app.ui.components.DuoButtonStyle
import dev.me.app.ui.components.DuoCard
import dev.me.app.ui.components.DuoSwitch
import dev.me.app.ui.components.DuoTextField
import dev.me.app.ui.components.DuoToggle
import dev.me.app.ui.components.DuoToggleLabel
import dev.me.app.ui.components.SectionLabel
import dev.me.app.ui.theme.Duo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Résultat du bouton « Tester » de la section IA. */
sealed interface LlmTest {
    data object Running : LlmTest
    data class Success(val points: Int) : LlmTest
    data class Failure(val message: String) : LlmTest
}

private const val TEST_TASK = "Faire la vaisselle"
private const val DEV_MODE_TAPS = 7

class SettingsViewModel(
    private val repository: SettingsRepository,
    private val estimator: PointsEstimator,
    private val reminders: JournalReminders,
) : ViewModel() {
    val llm: StateFlow<LlmConfig?> = repository.llm
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val prefs: StateFlow<AppPrefs?> = repository.prefs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _test = MutableStateFlow<LlmTest?>(null)
    val test: StateFlow<LlmTest?> = _test

    fun saveLlm(config: LlmConfig) = viewModelScope.launch { repository.saveLlm(config) }

    fun testLlm(config: LlmConfig) = viewModelScope.launch {
        _test.value = LlmTest.Running
        _test.value = estimator.estimate(TEST_TASK, config).fold(
            onSuccess = { LlmTest.Success(it) },
            onFailure = { LlmTest.Failure(it.message ?: "Erreur inconnue") },
        )
    }

    fun setTheme(theme: ThemeMode) = viewModelScope.launch { repository.setTheme(theme) }
    fun setHaptics(enabled: Boolean) = viewModelScope.launch { repository.setHaptics(enabled) }
    fun setAutoPointsByDefault(auto: Boolean) = viewModelScope.launch { repository.setAutoPointsByDefault(auto) }
    fun setPopLabel(label: String) = viewModelScope.launch { repository.setPopLabel(label) }
    fun setDevMode(enabled: Boolean) = viewModelScope.launch { repository.setDevMode(enabled) }
    fun resetScoreAdjustment() = viewModelScope.launch { repository.setScoreAdjustment(0) }

    // Rappels : chaque changement replanifie aussitôt la prochaine alarme.
    fun setRemindersEnabled(enabled: Boolean) = viewModelScope.launch {
        repository.setRemindersEnabled(enabled)
        reminders.reschedule()
    }

    fun setEveningReminder(minuteOfDay: Int) = viewModelScope.launch {
        repository.setEveningReminder(minuteOfDay)
        reminders.reschedule()
    }

    fun setMorningReminder(minuteOfDay: Int) = viewModelScope.launch {
        repository.setMorningReminder(minuteOfDay)
        reminders.reschedule()
    }

    fun canNotify(): Boolean = reminders.canNotify()

    /** Nombre d'appuis sur Tester : chacun envoie le rappel suivant (tons du soir, puis matin). */
    private var testStep = 0

    fun testReminder(onSent: (String) -> Unit) = viewModelScope.launch { onSent(reminders.sendTest(testStep++)) }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as MeApp
                SettingsViewModel(app.settings, app.pointsEstimator, app.reminders)
            }
        }
    }
}

@Composable
fun SettingsScreen(viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory)) {
    val llm by viewModel.llm.collectAsStateWithLifecycle()
    val loadedPrefs by viewModel.prefs.collectAsStateWithLifecycle()
    val config = llm ?: return
    val prefs = loadedPrefs ?: return

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Réglages", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(vertical = 16.dp))

        SectionLabel("Apparence")
        SettingsCard {
            Text("Thème", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    DuoToggle(
                        selected = prefs.theme == mode,
                        onClick = { viewModel.setTheme(mode) },
                        modifier = Modifier.weight(1f),
                    ) { DuoToggleLabel(mode.label, prefs.theme == mode) }
                }
            }
        }

        SectionLabel("Rappels du journal", Modifier.padding(top = 12.dp))
        RemindersSection(prefs, viewModel)

        SectionLabel("Tâches", Modifier.padding(top = 12.dp))
        SettingsCard {
            Text("Points par défaut", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DuoToggle(
                    selected = prefs.autoPointsByDefault,
                    onClick = { viewModel.setAutoPointsByDefault(true) },
                    modifier = Modifier.weight(1f),
                ) { DuoToggleLabel("Auto ✨", prefs.autoPointsByDefault) }
                DuoToggle(
                    selected = !prefs.autoPointsByDefault,
                    onClick = { viewModel.setAutoPointsByDefault(false) },
                    modifier = Modifier.weight(1f),
                ) { DuoToggleLabel("Manuel", !prefs.autoPointsByDefault) }
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("Vibrations", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Petit retour haptique quand on dépile",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                DuoSwitch(checked = prefs.haptics, onCheckedChange = viewModel::setHaptics)
            }
            Text("Texte du bouton « Dépiler »", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
            // État local : la frappe reste fluide, chaque modification est enregistrée aussitôt.
            var popLabel by rememberSaveable { mutableStateOf(prefs.popLabel) }
            DuoTextField(
                value = popLabel,
                onValueChange = {
                    popLabel = it.take(POP_LABEL_MAX_LENGTH)
                    viewModel.setPopLabel(popLabel.trim())
                },
                placeholder = DEFAULT_POP_LABEL,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        SectionLabel("Estimation IA des points", Modifier.padding(top = 12.dp))
        LlmSection(config, viewModel)

        if (prefs.devMode) {
            SectionLabel("Mode développeur", Modifier.padding(top = 12.dp))
            SettingsCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Activé", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Score modifiable (appui sur ⚡), points des tâches sans plafond",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    DuoSwitch(checked = true, onCheckedChange = { viewModel.setDevMode(false) })
                }
                if (prefs.scoreAdjustment != 0) {
                    Text(
                        "Ajustement du score : ${if (prefs.scoreAdjustment > 0) "+" else ""}${prefs.scoreAdjustment}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    DuoButton(
                        "Réinitialiser le score",
                        onClick = viewModel::resetScoreAdjustment,
                        style = DuoButtonStyle.Outline,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        SectionLabel("À propos", Modifier.padding(top = 12.dp))
        SettingsCard {
            val context = LocalContext.current
            val version = remember {
                context.packageManager.getPackageInfo(context.packageName, 0).versionName
            }
            var taps by remember { mutableIntStateOf(0) }
            Text(
                "Me · version $version",
                style = MaterialTheme.typography.titleMedium,
                // 7 appuis activent le mode développeur, comme le « numéro de build » d'Android.
                modifier = Modifier.clickable(remember { MutableInteractionSource() }, indication = null) {
                    if (prefs.devMode) {
                        Toast.makeText(context, "Le mode développeur est déjà activé", Toast.LENGTH_SHORT).show()
                        return@clickable
                    }
                    taps++
                    val remaining = DEV_MODE_TAPS - taps
                    when {
                        remaining <= 0 -> {
                            viewModel.setDevMode(true)
                            taps = 0
                            Toast.makeText(context, "Mode développeur activé 🛠️", Toast.LENGTH_SHORT).show()
                        }
                        remaining <= 3 -> Toast.makeText(
                            context,
                            "Plus que $remaining appui${if (remaining > 1) "s" else ""}…",
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                },
            )
            Text(
                "Tes données restent sur ce téléphone.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.size(12.dp))
    }
}

@Composable
internal fun SettingsCard(content: @Composable () -> Unit) {
    DuoCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { content() }
    }
}

@Composable
private fun LlmSection(config: LlmConfig, viewModel: SettingsViewModel) {
    val test by viewModel.test.collectAsStateWithLifecycle()
    var baseUrl by rememberSaveable(config) { mutableStateOf(config.baseUrl) }
    var model by rememberSaveable(config) { mutableStateOf(config.model) }
    var apiKey by rememberSaveable(config) { mutableStateOf(config.apiKey) }
    val edited = LlmConfig(baseUrl = baseUrl, model = model, apiKey = apiKey)
    val dirty = baseUrl.trim().trimEnd('/') != config.baseUrl || model.trim() != config.model || apiKey.trim() != config.apiKey

    SettingsCard {
        Text(
            "N'importe quel fournisseur compatible OpenAI. Par défaut : Groq (gratuit), clé à créer sur console.groq.com/keys.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text("Clé API", style = MaterialTheme.typography.titleSmall)
        DuoTextField(
            value = apiKey,
            onValueChange = { apiKey = it },
            placeholder = "gsk_…",
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
        )
        Text("Modèle", style = MaterialTheme.typography.titleSmall)
        DuoTextField(value = model, onValueChange = { model = it }, placeholder = "Modèle", modifier = Modifier.fillMaxWidth())
        Text("URL de l'API", style = MaterialTheme.typography.titleSmall)
        DuoTextField(value = baseUrl, onValueChange = { baseUrl = it }, placeholder = "https://…", modifier = Modifier.fillMaxWidth())

        when (val result = test) {
            LlmTest.Running -> Text("Test en cours…", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            is LlmTest.Success -> Text(
                "✓ Ça marche : « $TEST_TASK » = ${result.points} pts",
                style = MaterialTheme.typography.bodyMedium,
                color = Duo.GreenShadow,
            )
            is LlmTest.Failure -> Text("✗ ${result.message}", style = MaterialTheme.typography.bodyMedium, color = Duo.Red)
            null -> Unit
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 4.dp)) {
            DuoButton(
                "Tester",
                onClick = { viewModel.testLlm(edited) },
                enabled = apiKey.isNotBlank() && test != LlmTest.Running,
                style = DuoButtonStyle.Outline,
                modifier = Modifier.weight(1f),
            )
            DuoButton("Enregistrer", onClick = { viewModel.saveLlm(edited) }, enabled = dirty, modifier = Modifier.weight(1f))
        }
    }
}
