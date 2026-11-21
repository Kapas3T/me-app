package dev.me.app.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** Fournisseur LLM compatible OpenAI (`/chat/completions`). Par défaut : Groq, offre gratuite. */
data class LlmConfig(
    val baseUrl: String = "https://api.groq.com/openai/v1",
    val model: String = "openai/gpt-oss-20b",
    val apiKey: String = "",
)

enum class ThemeMode(val label: String) { System("Système"), Light("Clair"), Dark("Sombre") }

/** Réglages généraux, appliqués dès qu'ils changent. */
const val DEFAULT_POP_LABEL = "Dépiler"
const val POP_LABEL_MAX_LENGTH = 24

data class AppPrefs(
    val theme: ThemeMode = ThemeMode.System,
    val haptics: Boolean = true,
    /** Mode de points proposé par défaut quand on empile une tâche. */
    val autoPointsByDefault: Boolean = true,
    /** Texte du bouton qui dépile le sommet ; vide = texte par défaut. */
    val popLabel: String = "",
    /** Activé par 7 appuis sur la version : score modifiable, points des tâches sans plafond. */
    val devMode: Boolean = false,
    /** Ajustement manuel du score (mode développeur), ajouté à la somme des points dépilés. */
    val scoreAdjustment: Int = 0,
)

private val Context.dataStore by preferencesDataStore("settings")

class SettingsRepository(private val context: Context) {
    private val baseUrlKey = stringPreferencesKey("llm_base_url")
    private val modelKey = stringPreferencesKey("llm_model")
    private val apiKeyKey = stringPreferencesKey("llm_api_key")
    private val themeKey = stringPreferencesKey("theme")
    private val hapticsKey = booleanPreferencesKey("haptics")
    private val autoPointsKey = booleanPreferencesKey("auto_points_default")
    private val popLabelKey = stringPreferencesKey("pop_label")
    private val devModeKey = booleanPreferencesKey("dev_mode")
    private val scoreAdjustmentKey = intPreferencesKey("score_adjustment")

    val llm: Flow<LlmConfig> = context.dataStore.data.map { prefs ->
        val defaults = LlmConfig()
        LlmConfig(
            baseUrl = prefs[baseUrlKey] ?: defaults.baseUrl,
            model = prefs[modelKey] ?: defaults.model,
            apiKey = prefs[apiKeyKey] ?: defaults.apiKey,
        )
    }

    val prefs: Flow<AppPrefs> = context.dataStore.data.map { prefs ->
        val defaults = AppPrefs()
        AppPrefs(
            theme = prefs[themeKey]?.let { name -> ThemeMode.entries.find { it.name == name } } ?: defaults.theme,
            haptics = prefs[hapticsKey] ?: defaults.haptics,
            autoPointsByDefault = prefs[autoPointsKey] ?: defaults.autoPointsByDefault,
            popLabel = prefs[popLabelKey] ?: defaults.popLabel,
            devMode = prefs[devModeKey] ?: defaults.devMode,
            scoreAdjustment = prefs[scoreAdjustmentKey] ?: defaults.scoreAdjustment,
        )
    }

    suspend fun currentLlm(): LlmConfig = llm.first()

    suspend fun saveLlm(config: LlmConfig) {
        context.dataStore.edit { prefs ->
            prefs[baseUrlKey] = config.baseUrl.trim().trimEnd('/')
            prefs[modelKey] = config.model.trim()
            prefs[apiKeyKey] = config.apiKey.trim()
        }
    }

    suspend fun setTheme(theme: ThemeMode) = set(themeKey, theme.name)

    suspend fun setHaptics(enabled: Boolean) = set(hapticsKey, enabled)

    suspend fun setAutoPointsByDefault(auto: Boolean) = set(autoPointsKey, auto)

    suspend fun setPopLabel(label: String) = set(popLabelKey, label)

    suspend fun setDevMode(enabled: Boolean) = set(devModeKey, enabled)

    suspend fun setScoreAdjustment(adjustment: Int) = set(scoreAdjustmentKey, adjustment)

    private suspend fun <T> set(key: Preferences.Key<T>, value: T) {
        context.dataStore.edit { it[key] = value }
    }
}
