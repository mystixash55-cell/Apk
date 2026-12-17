package com.example.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.narhDataStore: DataStore<Preferences> by preferencesDataStore(name = "narh_prefs")

class PreferencesRepository(private val context: Context) {
    private val activeProfileKey = stringPreferencesKey("active_profile_id")
    private val autoSkipIntroKey = booleanPreferencesKey("auto_skip_intro")
    private val playbackSpeedKey = floatPreferencesKey("default_playback_speed")

    val activeProfileId: Flow<String?> = context.narhDataStore.data.map { prefs ->
        prefs[activeProfileKey]
    }

    val autoSkipIntro: Flow<Boolean> = context.narhDataStore.data.map { prefs ->
        prefs[autoSkipIntroKey] ?: false
    }

    val defaultPlaybackSpeed: Flow<Float> = context.narhDataStore.data.map { prefs ->
        prefs[playbackSpeedKey] ?: 1.0f
    }

    suspend fun setActiveProfileId(profileId: String) {
        context.narhDataStore.edit { prefs ->
            prefs[activeProfileKey] = profileId
        }
    }

    suspend fun setAutoSkipIntro(enabled: Boolean) {
        context.narhDataStore.edit { prefs ->
            prefs[autoSkipIntroKey] = enabled
        }
    }

    suspend fun setDefaultPlaybackSpeed(speed: Float) {
        context.narhDataStore.edit { prefs ->
            prefs[playbackSpeedKey] = speed
        }
    }
}
