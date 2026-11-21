package dev.me.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import dev.me.app.data.LlmConfig
import dev.me.app.data.SettingsRepository
import dev.me.app.ui.components.DuoButton
import dev.me.app.ui.components.DuoTextField
import dev.me.app.ui.components.SectionLabel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(private val repository: SettingsRepository) : ViewModel() {
    val llm: StateFlow<LlmConfig?> = repository.llm
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun save(config: LlmConfig) = viewModelScope.launch { repository.saveLlm(config) }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as MeApp
                SettingsViewModel(app.settings)
            }
        }
    }
}

@Composable
fun SettingsScreen(onBack: () -> Unit, viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory)) {
    val loaded by viewModel.llm.collectAsStateWithLifecycle()
    val config = loaded ?: return
    var baseUrl by rememberSaveable(config) { mutableStateOf(config.baseUrl) }
    var model by rememberSaveable(config) { mutableStateOf(config.model) }
    var apiKey by rememberSaveable(config) { mutableStateOf(config.apiKey) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour") }
            Text("Réglages", style = MaterialTheme.typography.headlineMedium)
        }

        Text("Estimation automatique des points", style = MaterialTheme.typography.titleLarge)
        Text(
            "N'importe quel fournisseur compatible OpenAI. Par défaut : Groq (gratuit), clé à créer sur console.groq.com/keys.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SectionLabel("Clé API")
        DuoTextField(
            value = apiKey,
            onValueChange = { apiKey = it },
            placeholder = "gsk_…",
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
        )
        SectionLabel("Modèle")
        DuoTextField(value = model, onValueChange = { model = it }, placeholder = "Modèle", modifier = Modifier.fillMaxWidth())
        SectionLabel("URL de l'API")
        DuoTextField(value = baseUrl, onValueChange = { baseUrl = it }, placeholder = "https://…", modifier = Modifier.fillMaxWidth())
        DuoButton(
            "Enregistrer",
            onClick = {
                viewModel.save(LlmConfig(baseUrl = baseUrl, model = model, apiKey = apiKey))
                onBack()
            },
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        )
    }
}
