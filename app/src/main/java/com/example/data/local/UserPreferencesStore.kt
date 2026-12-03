package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.audio.audio_settings.AudioSettingsState
import com.example.data.linguistic.SasakLinguisticCatalog
import com.example.data.model.StreakInfo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.salingoDataStore: DataStore<Preferences> by preferencesDataStore(name = "salingo_prefs")

data class UserPrefsSnapshot(
    val hasCompletedOnboarding: Boolean = false,
    val hasSelectedPathway: Boolean = false,
    val displayName: String = "Pembelajar Sasak",
    val localEmail: String = "",
    val dailyGoalMinutes: Int = 10,
    val isGuestMode: Boolean = true,
    val isSignedOutSession: Boolean = false,
    val activePathwayId: String = SasakLinguisticCatalog.PATHWAY_NGENO_NGENE,
    val selectedPathwayIds: Set<String> = emptySet(),
    val streak: StreakInfo = StreakInfo(),
    val darkModeEnabled: Boolean = false,
    val soundEffectsEnabled: Boolean = true,
    val learningAudioEnabled: Boolean = true,
    val vibrationFeedbackEnabled: Boolean = true
) {
    val audioSettings: AudioSettingsState
        get() = AudioSettingsState(
            soundEffectsEnabled = soundEffectsEnabled,
            learningAudioEnabled = learningAudioEnabled,
            vibrationFeedbackEnabled = vibrationFeedbackEnabled
        )
}

class UserPreferencesStore(private val context: Context) {

    private object Keys {
        val HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
        val HAS_SELECTED_PATHWAY = booleanPreferencesKey("has_selected_pathway")
        val DISPLAY_NAME = stringPreferencesKey("display_name")
        val LOCAL_EMAIL = stringPreferencesKey("local_email")
        val DAILY_GOAL_MINUTES = intPreferencesKey("daily_goal_minutes")
        val IS_GUEST_MODE = booleanPreferencesKey("is_guest_mode")
        val IS_SIGNED_OUT_SESSION = booleanPreferencesKey("is_signed_out_session")
        val ACTIVE_PATHWAY_ID = stringPreferencesKey("active_pathway_id")
        val SELECTED_PATHWAY_IDS = stringSetPreferencesKey("selected_pathway_ids")
        val CURRENT_STREAK = intPreferencesKey("current_streak")
        val LONGEST_STREAK = intPreferencesKey("longest_streak")
        val LAST_ACTIVITY_DATE = stringPreferencesKey("last_activity_date")
        val DARK_MODE_ENABLED = booleanPreferencesKey("dark_mode_enabled")
        val SOUND_EFFECTS_ENABLED = booleanPreferencesKey("sound_feedback_enabled")
        val LEARNING_AUDIO_ENABLED = booleanPreferencesKey("learning_audio_enabled")
        val VIBRATION_FEEDBACK_ENABLED = booleanPreferencesKey("vibration_feedback_enabled")
    }

    val prefsFlow: Flow<UserPrefsSnapshot> = context.salingoDataStore.data.map { prefs ->
        UserPrefsSnapshot(
            hasCompletedOnboarding = prefs[Keys.HAS_COMPLETED_ONBOARDING] ?: false,
            hasSelectedPathway = prefs[Keys.HAS_SELECTED_PATHWAY] ?: false,
            displayName = prefs[Keys.DISPLAY_NAME] ?: "Pembelajar Sasak",
            localEmail = prefs[Keys.LOCAL_EMAIL] ?: "",
            dailyGoalMinutes = (prefs[Keys.DAILY_GOAL_MINUTES] ?: 10).coerceIn(5, 60),
            isGuestMode = prefs[Keys.IS_GUEST_MODE] ?: true,
            isSignedOutSession = prefs[Keys.IS_SIGNED_OUT_SESSION] ?: false,
            activePathwayId = prefs[Keys.ACTIVE_PATHWAY_ID] ?: SasakLinguisticCatalog.PATHWAY_NGENO_NGENE,
            selectedPathwayIds = prefs[Keys.SELECTED_PATHWAY_IDS] ?: emptySet(),
            streak = StreakInfo(
                currentStreak = prefs[Keys.CURRENT_STREAK] ?: 0,
                longestStreak = prefs[Keys.LONGEST_STREAK] ?: 0,
                lastActivityDate = prefs[Keys.LAST_ACTIVITY_DATE] ?: ""
            ),
            darkModeEnabled = prefs[Keys.DARK_MODE_ENABLED] ?: false,
            soundEffectsEnabled = prefs[Keys.SOUND_EFFECTS_ENABLED] ?: true,
            learningAudioEnabled = prefs[Keys.LEARNING_AUDIO_ENABLED] ?: true,
            vibrationFeedbackEnabled = prefs[Keys.VIBRATION_FEEDBACK_ENABLED] ?: true
        )
    }

    suspend fun completeOnboarding(
        displayName: String,
        localEmail: String = "",
        isGuest: Boolean
    ) {
        context.salingoDataStore.edit { prefs ->
            prefs[Keys.HAS_COMPLETED_ONBOARDING] = true
            prefs[Keys.IS_SIGNED_OUT_SESSION] = false
            prefs[Keys.DISPLAY_NAME] = displayName.trim().ifBlank { "Pembelajar Sasak" }.take(80)
            if (localEmail.isNotBlank() || !isGuest) {
                prefs[Keys.LOCAL_EMAIL] = localEmail.trim().take(120)
            }
            prefs[Keys.IS_GUEST_MODE] = isGuest
        }
    }

    suspend fun selectPathway(pathwayId: String) {
        context.salingoDataStore.edit { prefs ->
            val existing = prefs[Keys.SELECTED_PATHWAY_IDS] ?: emptySet()
            prefs[Keys.HAS_SELECTED_PATHWAY] = true
            prefs[Keys.ACTIVE_PATHWAY_ID] = pathwayId
            prefs[Keys.SELECTED_PATHWAY_IDS] = existing + pathwayId
        }
    }

    suspend fun updateDisplayName(name: String) {
        context.salingoDataStore.edit { prefs ->
            prefs[Keys.DISPLAY_NAME] = name.trim().ifBlank { "Pembelajar Sasak" }.take(80)
        }
    }

    suspend fun updateProfile(
        displayName: String,
        localEmail: String,
        dailyGoalMinutes: Int
    ) {
        context.salingoDataStore.edit { prefs ->
            prefs[Keys.DISPLAY_NAME] = displayName.trim().take(80)
            prefs[Keys.LOCAL_EMAIL] = localEmail.trim().take(120)
            prefs[Keys.DAILY_GOAL_MINUTES] = dailyGoalMinutes.coerceIn(5, 60)
        }
    }

    suspend fun updateStreak(currentStreak: Int, longestStreak: Int, lastActivityDate: String) {
        context.salingoDataStore.edit { prefs ->
            prefs[Keys.CURRENT_STREAK] = currentStreak
            prefs[Keys.LONGEST_STREAK] = longestStreak
            prefs[Keys.LAST_ACTIVITY_DATE] = lastActivityDate
        }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.salingoDataStore.edit { prefs ->
            prefs[Keys.DARK_MODE_ENABLED] = enabled
        }
    }

    suspend fun setSoundEffectsEnabled(enabled: Boolean) {
        context.salingoDataStore.edit { prefs ->
            prefs[Keys.SOUND_EFFECTS_ENABLED] = enabled
        }
    }

    suspend fun setLearningAudioEnabled(enabled: Boolean) {
        context.salingoDataStore.edit { prefs ->
            prefs[Keys.LEARNING_AUDIO_ENABLED] = enabled
        }
    }

    suspend fun setVibrationFeedbackEnabled(enabled: Boolean) {
        context.salingoDataStore.edit { prefs ->
            prefs[Keys.VIBRATION_FEEDBACK_ENABLED] = enabled
        }
    }

    suspend fun markSignedOutToGuest() {
        context.salingoDataStore.edit { prefs ->
            prefs[Keys.IS_GUEST_MODE] = true
        }
    }

    /**
     * Ends the current active login session so the app returns cleanly to the welcome/login flow
     * without deleting ANY user account metadata, learning history, streak, or pathway progress.
     */
    suspend fun markSessionLoggedOut() {
        context.salingoDataStore.edit { prefs ->
            prefs[Keys.IS_SIGNED_OUT_SESSION] = true
            prefs[Keys.IS_GUEST_MODE] = true
        }
    }
}
