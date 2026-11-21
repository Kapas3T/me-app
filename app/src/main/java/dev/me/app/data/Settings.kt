package dev.me.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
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

private val Context.dataStore by preferencesDataStore("settings")

class SettingsRepository(private val context: Context) {
    private val baseUrlKey = stringPreferencesKey("llm_base_url")
    private val modelKey = stringPreferencesKey("llm_model")
    private val apiKeyKey = stringPreferencesKey("llm_api_key")

    val llm: Flow<LlmConfig> = context.dataStore.data.map { prefs ->
        val defaults = LlmConfig()
        LlmConfig(
            baseUrl = prefs[baseUrlKey] ?: defaults.baseUrl,
            model = prefs[modelKey] ?: defaults.model,
            apiKey = prefs[apiKeyKey] ?: defaults.apiKey,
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
}
