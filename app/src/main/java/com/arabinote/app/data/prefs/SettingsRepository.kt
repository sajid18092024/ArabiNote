package com.arabinote.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "arabinote_settings")

data class NoteLanguage(
    val code: String,
    val nativeName: String,
    val englishName: String,
    val isRtl: Boolean = false
) {
    companion object {
        val ALL = listOf(
            NoteLanguage("bn", "বাংলা", "Bengali"),
            NoteLanguage("en", "English", "English"),
            NoteLanguage("ar", "العربية", "Arabic", isRtl = true),
            NoteLanguage("hi", "हिन्दी", "Hindi"),
            NoteLanguage("ur", "اردو", "Urdu", isRtl = true),
            NoteLanguage("es", "Español", "Spanish"),
            NoteLanguage("fr", "Français", "French"),
            NoteLanguage("de", "Deutsch", "German"),
            NoteLanguage("zh", "中文", "Chinese"),
            NoteLanguage("ja", "日本語", "Japanese")
        )

        fun fromCode(code: String?): NoteLanguage =
            ALL.firstOrNull { it.code.equals(code?.trim(), ignoreCase = true) } ?: ALL.first()
    }
}

enum class SessionMode(val id: String, val label: String, val shortLabel: String) {
    CLASS("CLASS", "Class / Lecture", "Class"),
    CONFERENCE("CONFERENCE", "Conference / Meeting", "Conference"),
    LANGUAGE("LANGUAGE", "Language Class", "Language"),
    GENERAL("GENERAL", "General Talk", "General");

    companion object {
        fun fromId(id: String?): SessionMode =
            entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: CLASS
    }
}

data class AppSettings(
    val apiKey: String = "",
    val modelName: String = DEFAULT_MODEL,
    val outputLanguageCode: String = "bn",
    val sessionModeId: String = SessionMode.CLASS.id,
    val includeHarakat: Boolean = true,
    val includeTransliteration: Boolean = true,
    val teacherName: String = ""
) {
    val outputLanguage: NoteLanguage
        get() = NoteLanguage.fromCode(outputLanguageCode)

    val sessionMode: SessionMode
        get() = SessionMode.fromId(sessionModeId)

    companion object {
        const val DEFAULT_MODEL = "gemini-3.5-flash-lite"
        val AVAILABLE_MODELS = listOf(
            "gemini-3.5-flash-lite" to "Gemini 3.5 Flash-Lite (Fast & Best for Free Tier)",
            "gemini-3.8-flash" to "Gemini 3.8 Flash (Deeper Analysis)",
            "gemini-3.1-flash-lite" to "Gemini 3.1 Flash-Lite (Lightweight Alternative)"
        )

        fun normalizeModel(rawModel: String?): String {
            val trimmed = rawModel?.trim().orEmpty()
            return if (
                trimmed.isEmpty() ||
                trimmed.startsWith("gemini-2.5") ||
                trimmed.startsWith("gemini-2.0") ||
                trimmed.startsWith("gemini-1.5")
            ) {
                DEFAULT_MODEL
            } else {
                trimmed
            }
        }
    }
}

class SettingsRepository(private val context: Context) {
    private object Keys {
        val API_KEY = stringPreferencesKey("gemini_api_key")
        val MODEL_NAME = stringPreferencesKey("gemini_model_name")
        val OUTPUT_LANGUAGE = stringPreferencesKey("output_language_code")
        val SESSION_MODE = stringPreferencesKey("session_mode_id")
        val INCLUDE_HARAKAT = booleanPreferencesKey("include_harakat")
        val INCLUDE_TRANSLITERATION = booleanPreferencesKey("include_transliteration")
        val TEACHER_NAME = stringPreferencesKey("teacher_name")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            apiKey = prefs[Keys.API_KEY] ?: "",
            modelName = AppSettings.normalizeModel(prefs[Keys.MODEL_NAME]),
            outputLanguageCode = prefs[Keys.OUTPUT_LANGUAGE] ?: "bn",
            sessionModeId = prefs[Keys.SESSION_MODE] ?: SessionMode.CLASS.id,
            includeHarakat = prefs[Keys.INCLUDE_HARAKAT] ?: true,
            includeTransliteration = prefs[Keys.INCLUDE_TRANSLITERATION] ?: true,
            teacherName = prefs[Keys.TEACHER_NAME] ?: ""
        )
    }

    suspend fun saveSettings(settings: AppSettings) {
        context.dataStore.edit { prefs ->
            prefs[Keys.API_KEY] = settings.apiKey.trim()
            prefs[Keys.MODEL_NAME] = AppSettings.normalizeModel(settings.modelName)
            prefs[Keys.OUTPUT_LANGUAGE] = NoteLanguage.fromCode(settings.outputLanguageCode).code
            prefs[Keys.SESSION_MODE] = SessionMode.fromId(settings.sessionModeId).id
            prefs[Keys.INCLUDE_HARAKAT] = settings.includeHarakat
            prefs[Keys.INCLUDE_TRANSLITERATION] = settings.includeTransliteration
            prefs[Keys.TEACHER_NAME] = settings.teacherName.trim()
        }
    }

    suspend fun updateOutputLanguage(code: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.OUTPUT_LANGUAGE] = NoteLanguage.fromCode(code).code
        }
    }

    suspend fun updateSessionMode(modeId: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SESSION_MODE] = SessionMode.fromId(modeId).id
        }
    }
}
