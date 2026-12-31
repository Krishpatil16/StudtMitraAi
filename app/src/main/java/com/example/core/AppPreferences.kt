package com.example.core

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.campusDataStore by preferencesDataStore(name = "campusmind_settings")

data class AiEngineConfig(
    val darkMode: Boolean = false,
    val activeProvider: String = "cloudflare", // "cloudflare" | "gemini" | "openrouter"
    val primaryGeminiModel: String = "gemini-4-hydrogen",
    val fallbackGeminiModel: String = "gemini-3.5-flash-lite",
    val openRouterModel: String = "meta-llama/llama-3.3-70b-instruct:free",
    val openRouterApiKey: String = "",
    val temperature: Float = 0.5f,
    val maxOutputTokens: Int = 2048,
    val autoFallback: Boolean = true,
    val autoMemory: Boolean = true,
    val summaryThreshold: Int = 12,
    val voiceLocale: String = "en-IN",
    val ttsRate: Float = 0.96f,
    val ttsPitch: Float = 0.98f,
    val aiNeuralVoice: Boolean = true,
    val ttsAutoSpeak: Boolean = false,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 19,
    val reminderMinute: Int = 0,
    val focusMinutesByDay: Map<String, Int> = emptyMap(),
    val cloudflareModel: String = "@cf/google/gemma-4-26b-a4b-it",
    val cloudflareSessionToken: String = "",
)

class AppPreferences(private val context: Context) {
    private object Keys {
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val ACTIVE_PROVIDER = stringPreferencesKey("active_provider")
        val PRIMARY_GEMINI = stringPreferencesKey("primary_gemini_model")
        val FALLBACK_GEMINI = stringPreferencesKey("fallback_gemini_model")
        val OPENROUTER_MODEL = stringPreferencesKey("openrouter_model")
        val OPENROUTER_KEY = stringPreferencesKey("openrouter_api_key")
        val TEMPERATURE = floatPreferencesKey("temperature")
        val MAX_TOKENS = intPreferencesKey("max_output_tokens")
        val AUTO_FALLBACK = booleanPreferencesKey("auto_fallback")
        val AUTO_MEMORY = booleanPreferencesKey("auto_memory")
        val SUMMARY_THRESHOLD = intPreferencesKey("summary_threshold")
        val VOICE_LOCALE = stringPreferencesKey("voice_locale")
        val TTS_RATE = floatPreferencesKey("tts_rate")
        val TTS_PITCH = floatPreferencesKey("tts_pitch")
        val AI_NEURAL_VOICE = booleanPreferencesKey("ai_neural_voice")
        val TTS_AUTO_SPEAK = booleanPreferencesKey("tts_auto_speak")
        val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val FOCUS_MINUTES_JSON = stringPreferencesKey("focus_minutes_json")
        val SUBJECT_PENDING_MINUTES_JSON = stringPreferencesKey("subject_pending_minutes_json")
        val CLOUDFLARE_MODEL = stringPreferencesKey("cloudflare_model")
    }

    val configFlow: Flow<AiEngineConfig> = context.campusDataStore.data.map { prefs ->
        AiEngineConfig(
            darkMode = prefs[Keys.DARK_MODE] ?: false,
            activeProvider = prefs[Keys.ACTIVE_PROVIDER] ?: "cloudflare",
            primaryGeminiModel = prefs[Keys.PRIMARY_GEMINI] ?: "gemini-4-hydrogen",
            fallbackGeminiModel = prefs[Keys.FALLBACK_GEMINI] ?: "gemini-3.5-flash-lite",
            openRouterModel = prefs[Keys.OPENROUTER_MODEL] ?: "meta-llama/llama-3.3-70b-instruct:free",
            openRouterApiKey = prefs[Keys.OPENROUTER_KEY] ?: "",
            cloudflareModel = prefs[Keys.CLOUDFLARE_MODEL] ?: "@cf/google/gemma-4-26b-a4b-it",
            temperature = prefs[Keys.TEMPERATURE] ?: 0.5f,
            maxOutputTokens = prefs[Keys.MAX_TOKENS] ?: 2048,
            autoFallback = prefs[Keys.AUTO_FALLBACK] ?: true,
            autoMemory = prefs[Keys.AUTO_MEMORY] ?: true,
            summaryThreshold = prefs[Keys.SUMMARY_THRESHOLD] ?: 12,
            voiceLocale = prefs[Keys.VOICE_LOCALE] ?: "en-IN",
            ttsRate = prefs[Keys.TTS_RATE] ?: 0.96f,
            ttsPitch = prefs[Keys.TTS_PITCH] ?: 0.98f,
            aiNeuralVoice = prefs[Keys.AI_NEURAL_VOICE] ?: true,
            ttsAutoSpeak = prefs[Keys.TTS_AUTO_SPEAK] ?: false,
            reminderEnabled = prefs[Keys.REMINDER_ENABLED] ?: false,
            reminderHour = prefs[Keys.REMINDER_HOUR] ?: 19,
            reminderMinute = prefs[Keys.REMINDER_MINUTE] ?: 0,
            focusMinutesByDay = parseIntMap(prefs[Keys.FOCUS_MINUTES_JSON].orEmpty()),
        )
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.campusDataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun recordFocusMinutes(dateKey: String, minutes: Int, subjectId: String?): Long {
        var wholeHoursEarned = 0L
        context.campusDataStore.edit { prefs ->
            val daily = parseIntMap(prefs[Keys.FOCUS_MINUTES_JSON].orEmpty()).toMutableMap()
            daily[dateKey] = (daily[dateKey] ?: 0) + minutes.coerceAtLeast(1)
            // Keep only the most recent 14 days
            val trimmed = daily.entries.sortedByDescending { it.key }.take(14)
            val dailyJson = JSONObject()
            trimmed.forEach { (k, v) -> dailyJson.put(k, v) }
            prefs[Keys.FOCUS_MINUTES_JSON] = dailyJson.toString()

            if (!subjectId.isNullOrBlank()) {
                val pending = parseIntMap(prefs[Keys.SUBJECT_PENDING_MINUTES_JSON].orEmpty()).toMutableMap()
                val total = (pending[subjectId] ?: 0) + minutes.coerceAtLeast(1)
                wholeHoursEarned = (total / 60).toLong()
                pending[subjectId] = total % 60
                val pendingJson = JSONObject()
                pending.forEach { (k, v) -> pendingJson.put(k, v) }
                prefs[Keys.SUBJECT_PENDING_MINUTES_JSON] = pendingJson.toString()
            }
        }
        return wholeHoursEarned
    }

    suspend fun updateConfig(transform: (AiEngineConfig) -> AiEngineConfig) {
        context.campusDataStore.edit { prefs ->
            val current = AiEngineConfig(
                darkMode = prefs[Keys.DARK_MODE] ?: false,
                activeProvider = prefs[Keys.ACTIVE_PROVIDER] ?: "cloudflare",
                primaryGeminiModel = prefs[Keys.PRIMARY_GEMINI] ?: "gemini-4-hydrogen",
                fallbackGeminiModel = prefs[Keys.FALLBACK_GEMINI] ?: "gemini-3.5-flash-lite",
                openRouterModel = prefs[Keys.OPENROUTER_MODEL] ?: "meta-llama/llama-3.3-70b-instruct:free",
                openRouterApiKey = prefs[Keys.OPENROUTER_KEY] ?: "",
                cloudflareModel = prefs[Keys.CLOUDFLARE_MODEL] ?: "@cf/google/gemma-4-26b-a4b-it",
                temperature = prefs[Keys.TEMPERATURE] ?: 0.5f,
                maxOutputTokens = prefs[Keys.MAX_TOKENS] ?: 2048,
                autoFallback = prefs[Keys.AUTO_FALLBACK] ?: true,
                autoMemory = prefs[Keys.AUTO_MEMORY] ?: true,
                summaryThreshold = prefs[Keys.SUMMARY_THRESHOLD] ?: 12,
                voiceLocale = prefs[Keys.VOICE_LOCALE] ?: "en-IN",
                ttsRate = prefs[Keys.TTS_RATE] ?: 0.96f,
                ttsPitch = prefs[Keys.TTS_PITCH] ?: 0.98f,
                aiNeuralVoice = prefs[Keys.AI_NEURAL_VOICE] ?: true,
                ttsAutoSpeak = prefs[Keys.TTS_AUTO_SPEAK] ?: false,
                reminderEnabled = prefs[Keys.REMINDER_ENABLED] ?: false,
                reminderHour = prefs[Keys.REMINDER_HOUR] ?: 19,
                reminderMinute = prefs[Keys.REMINDER_MINUTE] ?: 0,
                focusMinutesByDay = parseIntMap(prefs[Keys.FOCUS_MINUTES_JSON].orEmpty()),
            )
            val updated = transform(current)
            prefs[Keys.DARK_MODE] = updated.darkMode
            prefs[Keys.ACTIVE_PROVIDER] = updated.activeProvider
            prefs[Keys.PRIMARY_GEMINI] = updated.primaryGeminiModel.ifBlank { "gemini-4-hydrogen" }
            prefs[Keys.FALLBACK_GEMINI] = updated.fallbackGeminiModel.ifBlank { "gemini-3.5-flash-lite" }
            prefs[Keys.OPENROUTER_MODEL] = updated.openRouterModel.ifBlank { "meta-llama/llama-3.3-70b-instruct:free" }
            prefs[Keys.OPENROUTER_KEY] = updated.openRouterApiKey.trim()
            prefs[Keys.CLOUDFLARE_MODEL] = updated.cloudflareModel.ifBlank { "@cf/google/gemma-4-26b-a4b-it" }
            prefs[Keys.TEMPERATURE] = updated.temperature.coerceIn(0f, 1.5f)
            prefs[Keys.MAX_TOKENS] = updated.maxOutputTokens.coerceIn(512, 8192)
            prefs[Keys.AUTO_FALLBACK] = updated.autoFallback
            prefs[Keys.AUTO_MEMORY] = updated.autoMemory
            prefs[Keys.SUMMARY_THRESHOLD] = updated.summaryThreshold.coerceIn(6, 40)
            prefs[Keys.VOICE_LOCALE] = updated.voiceLocale
            prefs[Keys.TTS_RATE] = updated.ttsRate.coerceIn(0.65f, 1.5f)
            prefs[Keys.TTS_PITCH] = updated.ttsPitch.coerceIn(0.75f, 1.25f)
            prefs[Keys.AI_NEURAL_VOICE] = updated.aiNeuralVoice
            prefs[Keys.TTS_AUTO_SPEAK] = updated.ttsAutoSpeak
            prefs[Keys.REMINDER_ENABLED] = updated.reminderEnabled
            prefs[Keys.REMINDER_HOUR] = updated.reminderHour.coerceIn(0, 23)
            prefs[Keys.REMINDER_MINUTE] = updated.reminderMinute.coerceIn(0, 59)
        }
    }

    internal fun parseIntMap(raw: String): Map<String, Int> {
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    put(key, obj.optInt(key, 0))
                }
            }
        }.getOrDefault(emptyMap())
    }
}
