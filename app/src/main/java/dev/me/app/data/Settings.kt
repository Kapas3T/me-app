package dev.me.app.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dev.me.app.domain.DEFAULT_EVENING_REMINDER
import dev.me.app.domain.DEFAULT_MORNING_REMINDER
import dev.me.app.domain.JournalField
import dev.me.app.domain.REQUIRED_JOURNAL_FIELDS
import dev.me.app.domain.StatsPeriod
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
    /** Période affichée par les stats, gardée d'une ouverture de l'app à l'autre. */
    val statsPeriod: StatsPeriod = StatsPeriod.Week,
    /** Champs du journal proposés à la saisie ; ce qui est déjà écrit reste affiché. Humeur et note y sont toujours. */
    val journalFields: Set<JournalField> = JournalField.entries.toSet(),
    /** Rappels du journal (notifications), désactivés tant qu'on ne les active pas dans les réglages. */
    val remindersEnabled: Boolean = false,
    /** Heure du premier rappel du soir, en minutes depuis minuit ; les suivants s'ajoutent jusqu'à 23:45. */
    val eveningReminder: Int = DEFAULT_EVENING_REMINDER,
    /** Heure du rappel du matin (journée d'hier oubliée), en minutes depuis minuit. */
    val morningReminder: Int = DEFAULT_MORNING_REMINDER,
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
    private val statsPeriodKey = stringPreferencesKey("stats_period")
    private val journalFieldsKey = stringSetPreferencesKey("journal_fields")
    private val remindersEnabledKey = booleanPreferencesKey("reminders_enabled")
    private val eveningReminderKey = intPreferencesKey("reminder_evening")
    private val morningReminderKey = intPreferencesKey("reminder_morning")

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
            statsPeriod = prefs[statsPeriodKey]?.let { name -> StatsPeriod.entries.find { it.name == name } } ?: defaults.statsPeriod,
            journalFields = (
                prefs[journalFieldsKey]?.mapNotNull { name -> JournalField.entries.find { it.name == name } }?.toSet()
                    ?: defaults.journalFields
                ) + REQUIRED_JOURNAL_FIELDS,
            remindersEnabled = prefs[remindersEnabledKey] ?: defaults.remindersEnabled,
            eveningReminder = prefs[eveningReminderKey] ?: defaults.eveningReminder,
            morningReminder = prefs[morningReminderKey] ?: defaults.morningReminder,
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

    suspend fun setStatsPeriod(period: StatsPeriod) = set(statsPeriodKey, period.name)

    suspend fun setJournalField(field: JournalField, enabled: Boolean) {
        context.dataStore.edit { prefs ->
            val current = prefs[journalFieldsKey] ?: JournalField.entries.map { it.name }.toSet()
            prefs[journalFieldsKey] = if (enabled) current + field.name else current - field.name
        }
    }

    suspend fun setRemindersEnabled(enabled: Boolean) = set(remindersEnabledKey, enabled)

    suspend fun setEveningReminder(minuteOfDay: Int) = set(eveningReminderKey, minuteOfDay)

    suspend fun setMorningReminder(minuteOfDay: Int) = set(morningReminderKey, minuteOfDay)

    private suspend fun <T> set(key: Preferences.Key<T>, value: T) {
        context.dataStore.edit { it[key] = value }
    }
}
