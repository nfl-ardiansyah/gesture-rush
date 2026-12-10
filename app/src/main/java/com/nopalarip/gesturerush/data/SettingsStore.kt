package com.nopalarip.gesturerush.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.nopalarip.gesturerush.domain.model.Difficulty
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "tebak_gaya_settings")

data class PersistedSettings(
    val turnDurationSeconds: Int = 60,
    val roundsPerTeam: Int = 5,
    val difficulty: Difficulty = Difficulty.EASY,
    val isMuted: Boolean = false
)

class SettingsStore(private val context: Context) {

    private object Keys {
        val TURN_DURATION = intPreferencesKey("turn_duration_seconds")
        val ROUNDS_PER_TEAM = intPreferencesKey("rounds_per_team")
        val DIFFICULTY = stringPreferencesKey("difficulty")
        val IS_MUTED = booleanPreferencesKey("is_muted")
    }

    val settingsFlow: Flow<PersistedSettings> = context.settingsDataStore.data.map { prefs ->
        val diffName = prefs[Keys.DIFFICULTY]
        val difficulty = runCatching {
            if (diffName != null) Difficulty.valueOf(diffName) else Difficulty.EASY
        }.getOrDefault(Difficulty.EASY)

        PersistedSettings(
            turnDurationSeconds = prefs[Keys.TURN_DURATION] ?: 60,
            roundsPerTeam = prefs[Keys.ROUNDS_PER_TEAM] ?: 5,
            difficulty = difficulty,
            isMuted = prefs[Keys.IS_MUTED] ?: false
        )
    }

    suspend fun saveSetupDefaults(
        turnDurationSeconds: Int,
        roundsPerTeam: Int,
        difficulty: Difficulty
    ) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.TURN_DURATION] = turnDurationSeconds
            prefs[Keys.ROUNDS_PER_TEAM] = roundsPerTeam
            prefs[Keys.DIFFICULTY] = difficulty.name
        }
    }

    suspend fun setMuted(muted: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.IS_MUTED] = muted
        }
    }
}
