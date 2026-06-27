package com.example.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.ListeningMode
import com.example.domain.model.UserPreferences
import com.example.domain.repository.PreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_prefs")

class PreferencesRepositoryImpl (
    private val context: Context
) : PreferencesRepository {

    private val dataStore = context.dataStore

    private object Keys {
        val IS_DARK_MODE = booleanPreferencesKey("is_dark_mode")
        val TTS_ENABLED = booleanPreferencesKey("tts_enabled")
        val TTS_SPEECH_RATE = floatPreferencesKey("tts_speech_rate")
        val HAPTIC_ENABLED = booleanPreferencesKey("haptic_enabled")
        val LISTENING_MODE = stringPreferencesKey("listening_mode")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val NOTIFICATION_ACTIONS = booleanPreferencesKey("notification_actions")
        val FINISH_SOUND = booleanPreferencesKey("finish_sound")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    }

    override fun getPreferences(): Flow<UserPreferences> {
        return dataStore.data.map { prefs ->
            UserPreferences(
                isDarkMode = prefs[Keys.IS_DARK_MODE] ?: true,
                ttsEnabled = prefs[Keys.TTS_ENABLED] ?: true,
                ttsSpeechRate = prefs[Keys.TTS_SPEECH_RATE] ?: 1.0f,
                hapticEnabled = prefs[Keys.HAPTIC_ENABLED] ?: true,
                listeningMode = ListeningMode.valueOf(prefs[Keys.LISTENING_MODE] ?: ListeningMode.AUTO_RESUME.name),
                keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
                notificationActionsEnabled = prefs[Keys.NOTIFICATION_ACTIONS] ?: true,
                finishSoundEnabled = prefs[Keys.FINISH_SOUND] ?: true,
                onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false
            )
        }
    }

    override suspend fun updatePreferences(preferences: UserPreferences) {
        dataStore.edit { prefs ->
            prefs[Keys.IS_DARK_MODE] = preferences.isDarkMode
            prefs[Keys.TTS_ENABLED] = preferences.ttsEnabled
            prefs[Keys.TTS_SPEECH_RATE] = preferences.ttsSpeechRate
            prefs[Keys.HAPTIC_ENABLED] = preferences.hapticEnabled
            prefs[Keys.LISTENING_MODE] = preferences.listeningMode.name
            prefs[Keys.KEEP_SCREEN_ON] = preferences.keepScreenOn
            prefs[Keys.NOTIFICATION_ACTIONS] = preferences.notificationActionsEnabled
            prefs[Keys.FINISH_SOUND] = preferences.finishSoundEnabled
            prefs[Keys.ONBOARDING_COMPLETED] = preferences.onboardingCompleted
        }
    }
}
