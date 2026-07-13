package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AppTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore by preferencesDataStore(name = "milo_preferences")

class PreferencesManager(private val context: Context) {
    companion object {
        val THEME_KEY = stringPreferencesKey("selected_theme")
        val ONBOARDING_KEY = booleanPreferencesKey("has_completed_onboarding")
        val FOLLOW_UP_KEY = booleanPreferencesKey("follow_up_enabled")
        val TEMPERATURE_KEY = floatPreferencesKey("temperature")
        val TONE_KEY = stringPreferencesKey("tone")
        val SYSTEM_INSTRUCTIONS_KEY = stringPreferencesKey("system_instructions")
        val MEMORY_BANK_KEY = stringPreferencesKey("memory_bank")
        val NOTIFICATIONS_KEY = booleanPreferencesKey("notifications_enabled")
    }

    val selectedTheme: Flow<AppTheme> = context.dataStore.data.map { prefs ->
        val name = prefs[THEME_KEY] ?: AppTheme.MIDNIGHT.name
        try { AppTheme.valueOf(name) } catch (e: Exception) { AppTheme.MIDNIGHT }
    }

    suspend fun setTheme(theme: AppTheme) {
        context.dataStore.edit { prefs -> prefs[THEME_KEY] = theme.name }
    }

    val hasCompletedOnboarding: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[ONBOARDING_KEY] ?: false
    }

    suspend fun setCompletedOnboarding(completed: Boolean) {
        context.dataStore.edit { prefs -> prefs[ONBOARDING_KEY] = completed }
    }

    val followUpEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[FOLLOW_UP_KEY] ?: true
    }

    suspend fun setFollowUpEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[FOLLOW_UP_KEY] = enabled }
    }

    val temperature: Flow<Float> = context.dataStore.data.map { prefs ->
        prefs[TEMPERATURE_KEY] ?: 0.7f
    }

    suspend fun setTemperature(temp: Float) {
        context.dataStore.edit { prefs -> prefs[TEMPERATURE_KEY] = temp }
    }

    val tone: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[TONE_KEY] ?: "Balanced"
    }

    suspend fun setTone(tone: String) {
        context.dataStore.edit { prefs -> prefs[TONE_KEY] = tone }
    }

    val systemInstructions: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[SYSTEM_INSTRUCTIONS_KEY] ?: ""
    }

    suspend fun setSystemInstructions(instructions: String) {
        context.dataStore.edit { prefs -> prefs[SYSTEM_INSTRUCTIONS_KEY] = instructions }
    }

    val memoryBank: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[MEMORY_BANK_KEY] ?: ""
    }

    suspend fun setMemoryBank(memory: String) {
        context.dataStore.edit { prefs -> prefs[MEMORY_BANK_KEY] = memory }
    }

    val notificationsEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[NOTIFICATIONS_KEY] ?: true
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[NOTIFICATIONS_KEY] = enabled }
    }
}
