package dev.me.app.data

import dev.me.app.domain.parsePoints
import dev.me.app.domain.pointsPrompt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Demande au LLM configuré combien de points vaut une tâche. */
class PointsEstimator(private val settings: SettingsRepository) {

    /** [config] permet de tester une configuration pas encore enregistrée (écran Réglages). */
    suspend fun estimate(taskTitle: String, config: LlmConfig? = null): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val llm = config ?: settings.currentLlm()
            require(llm.apiKey.isNotBlank()) { "Clé API manquante (Réglages)" }

            val body = JSONObject()
                .put("model", llm.model)
                .put("temperature", 0)
                // Large marge : les modèles « raisonnants » consomment des jetons avant de répondre.
                .put("max_completion_tokens", 512)
                .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", pointsPrompt(taskTitle))))

            val connection = URL("${llm.baseUrl.trimEnd('/')}/chat/completions").openConnection() as HttpURLConnection
            try {
                connection.requestMethod = "POST"
                connection.connectTimeout = 10_000
                connection.readTimeout = 30_000
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json")
                connection.setRequestProperty("Authorization", "Bearer ${llm.apiKey.trim()}")
                connection.outputStream.use { it.write(body.toString().toByteArray()) }

                val code = connection.responseCode
                if (code !in 200..299) {
                    val error = connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                    error("HTTP $code ${error.take(200)}")
                }
                val response = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
                val content = response.getJSONArray("choices").getJSONObject(0)
                    .getJSONObject("message").optString("content")
                parsePoints(content) ?: error("Réponse illisible : ${content.take(80)}")
            } finally {
                connection.disconnect()
            }
        }
    }
}
