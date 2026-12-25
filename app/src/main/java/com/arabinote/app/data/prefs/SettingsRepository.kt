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

data class AppSettings(
    val apiKey: String = "",
    val modelName: String = DEFAULT_MODEL,
    val includeHarakat: Boolean = true,
    val includeTransliteration: Boolean = true,
    val teacherName: String = ""
) {
    companion object {
        const val DEFAULT_MODEL = "gemini-3.5-flash-lite"
        val AVAILABLE_MODELS = listOf(
            "gemini-3.5-flash-lite" to "Gemini 3.5 Flash-Lite (ফ্রি টিয়ারের জন্য সেরা ও দ্রুত)",
            "gemini-3.8-flash" to "Gemini 3.8 Flash (আরও গভীর গ্রামার বিশ্লেষণ)",
            "gemini-3.1-flash-lite" to "Gemini 3.1 Flash-Lite (বিকল্প হালকা মডেল)"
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
        val INCLUDE_HARAKAT = booleanPreferencesKey("include_harakat")
        val INCLUDE_TRANSLITERATION = booleanPreferencesKey("include_transliteration")
        val TEACHER_NAME = stringPreferencesKey("teacher_name")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            apiKey = prefs[Keys.API_KEY] ?: "",
            modelName = AppSettings.normalizeModel(prefs[Keys.MODEL_NAME]),
            includeHarakat = prefs[Keys.INCLUDE_HARAKAT] ?: true,
            includeTransliteration = prefs[Keys.INCLUDE_TRANSLITERATION] ?: true,
            teacherName = prefs[Keys.TEACHER_NAME] ?: ""
        )
    }

    suspend fun saveSettings(settings: AppSettings) {
        context.dataStore.edit { prefs ->
            prefs[Keys.API_KEY] = settings.apiKey.trim()
            prefs[Keys.MODEL_NAME] = settings.modelName.ifBlank { AppSettings.DEFAULT_MODEL }
            prefs[Keys.INCLUDE_HARAKAT] = settings.includeHarakat
            prefs[Keys.INCLUDE_TRANSLITERATION] = settings.includeTransliteration
            prefs[Keys.TEACHER_NAME] = settings.teacherName.trim()
        }
    }
}
