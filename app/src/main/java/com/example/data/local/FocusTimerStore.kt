package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.prontiqTimerDataStore by preferencesDataStore(name = "prontiq_timer_store")

data class PersistedFocusTimer(
    val isActive: Boolean = false,
    val isRunning: Boolean = false,
    val isBreak: Boolean = false,
    val endTimeEpochMs: Long = 0L,
    val remainingMsWhenPaused: Long = 25 * 60_000L,
    val totalDurationMs: Long = 25 * 60_000L,
    val level: String = "BEGINNER",
    val activityType: String = "STUDY"
)

data class PersistedPhoneFreeTimer(
    val isRunning: Boolean = false,
    val endTimeEpochMs: Long = 0L,
    val totalDurationMinutes: Int = 30
)

class FocusTimerStore(private val context: Context) {

    private object Keys {
        val ACTIVE = booleanPreferencesKey("focus_active")
        val RUNNING = booleanPreferencesKey("focus_running")
        val IS_BREAK = booleanPreferencesKey("focus_is_break")
        val END_EPOCH = longPreferencesKey("focus_end_epoch")
        val REMAINING_PAUSED = longPreferencesKey("focus_remaining_paused")
        val TOTAL_MS = longPreferencesKey("focus_total_ms")
        val LEVEL = stringPreferencesKey("focus_level")
        val ACTIVITY = stringPreferencesKey("focus_activity")

        val PF_RUNNING = booleanPreferencesKey("pf_running")
        val PF_END_EPOCH = longPreferencesKey("pf_end_epoch")
        val PF_MINUTES = longPreferencesKey("pf_minutes")
    }

    suspend fun loadFocusTimer(): PersistedFocusTimer =
        context.prontiqTimerDataStore.data.map { prefs ->
            PersistedFocusTimer(
                isActive = prefs[Keys.ACTIVE] ?: false,
                isRunning = prefs[Keys.RUNNING] ?: false,
                isBreak = prefs[Keys.IS_BREAK] ?: false,
                endTimeEpochMs = prefs[Keys.END_EPOCH] ?: 0L,
                remainingMsWhenPaused = prefs[Keys.REMAINING_PAUSED] ?: 25 * 60_000L,
                totalDurationMs = prefs[Keys.TOTAL_MS] ?: 25 * 60_000L,
                level = prefs[Keys.LEVEL] ?: "BEGINNER",
                activityType = prefs[Keys.ACTIVITY] ?: "STUDY"
            )
        }.first()

    suspend fun saveFocusTimer(state: PersistedFocusTimer) {
        context.prontiqTimerDataStore.edit { prefs ->
            prefs[Keys.ACTIVE] = state.isActive
            prefs[Keys.RUNNING] = state.isRunning
            prefs[Keys.IS_BREAK] = state.isBreak
            prefs[Keys.END_EPOCH] = state.endTimeEpochMs
            prefs[Keys.REMAINING_PAUSED] = state.remainingMsWhenPaused
            prefs[Keys.TOTAL_MS] = state.totalDurationMs
            prefs[Keys.LEVEL] = state.level
            prefs[Keys.ACTIVITY] = state.activityType
        }
    }

    suspend fun loadPhoneFreeTimer(): PersistedPhoneFreeTimer =
        context.prontiqTimerDataStore.data.map { prefs ->
            PersistedPhoneFreeTimer(
                isRunning = prefs[Keys.PF_RUNNING] ?: false,
                endTimeEpochMs = prefs[Keys.PF_END_EPOCH] ?: 0L,
                totalDurationMinutes = (prefs[Keys.PF_MINUTES] ?: 30L).toInt()
            )
        }.first()

    suspend fun savePhoneFreeTimer(state: PersistedPhoneFreeTimer) {
        context.prontiqTimerDataStore.edit { prefs ->
            prefs[Keys.PF_RUNNING] = state.isRunning
            prefs[Keys.PF_END_EPOCH] = state.endTimeEpochMs
            prefs[Keys.PF_MINUTES] = state.totalDurationMinutes.toLong()
        }
    }
}
