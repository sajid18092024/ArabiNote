package com.arabinote.app

import android.app.Application
import com.arabinote.app.data.local.ArabiNoteDatabase
import com.arabinote.app.data.prefs.SettingsRepository
import com.arabinote.app.data.remote.GeminiApiClient

class ArabiNoteApp : Application() {
    val database: ArabiNoteDatabase by lazy { ArabiNoteDatabase.getInstance(this) }
    val settingsRepository: SettingsRepository by lazy { SettingsRepository(this) }
    val geminiClient: GeminiApiClient by lazy { GeminiApiClient() }
}
