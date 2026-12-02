package com.example.audio.audio_settings

/**
 * Separate, explicit audio & interaction preferences for SALINGO.
 * Learning pronunciation audio and interface sound effects are controlled independently.
 */
data class AudioSettingsState(
    val soundEffectsEnabled: Boolean = true,
    val learningAudioEnabled: Boolean = true,
    val vibrationFeedbackEnabled: Boolean = true
)
