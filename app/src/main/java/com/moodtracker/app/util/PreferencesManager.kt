package com.moodtracker.app.util

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "mood_settings")

class PreferencesManager(private val context: Context) {

    companion object {
        val WEBHOOK_URL = stringPreferencesKey("webhook_url")
        val PROMPT_INTERVAL_MINUTES = intPreferencesKey("prompt_interval_minutes")
        val QUIET_START_HOUR = intPreferencesKey("quiet_start_hour")
        val QUIET_END_HOUR = intPreferencesKey("quiet_end_hour")

        const val DEFAULT_WEBHOOK_URL = "http://192.168.1.225:8123/api/webhook/mood_tracker_entry"
        const val DEFAULT_INTERVAL = 30
        const val DEFAULT_QUIET_START = 22 // 10 PM
        const val DEFAULT_QUIET_END = 7    // 7 AM
    }

    val webhookUrl: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[WEBHOOK_URL] ?: DEFAULT_WEBHOOK_URL
    }

    val promptIntervalMinutes: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[PROMPT_INTERVAL_MINUTES] ?: DEFAULT_INTERVAL
    }

    val quietStartHour: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[QUIET_START_HOUR] ?: DEFAULT_QUIET_START
    }

    val quietEndHour: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[QUIET_END_HOUR] ?: DEFAULT_QUIET_END
    }

    suspend fun setWebhookUrl(url: String) {
        context.dataStore.edit { it[WEBHOOK_URL] = url }
    }

    suspend fun setPromptInterval(minutes: Int) {
        context.dataStore.edit { it[PROMPT_INTERVAL_MINUTES] = minutes }
    }

    suspend fun setQuietHours(startHour: Int, endHour: Int) {
        context.dataStore.edit {
            it[QUIET_START_HOUR] = startHour
            it[QUIET_END_HOUR] = endHour
        }
    }
}
