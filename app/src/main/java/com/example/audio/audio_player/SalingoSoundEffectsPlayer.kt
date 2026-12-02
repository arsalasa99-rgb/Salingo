package com.example.audio.audio_player

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.R
import com.example.audio.audio_settings.AudioSettingsState

/**
 * Low-latency SoundPool + subtle haptic manager for SALINGO interface micro-interactions
 * and lesson feedback sounds. Debounces rapid taps to avoid audio overlap during fast navigation.
 */
class SalingoSoundEffectsPlayer(context: Context) {

    private val appContext = context.applicationContext
    @Volatile
    private var settings: AudioSettingsState = AudioSettingsState()

    private val soundPool: SoundPool
    private val loadedIds = mutableSetOf<Int>()
    private var lastTriggerAtMs: Long = 0L

    private val idCorrect: Int
    private val idIncorrect: Int
    private val idLessonComplete: Int
    private val idUnitComplete: Int
    private val idButtonTap: Int
    private val idSelectOption: Int
    private val idNodeOpen: Int
    private val idSheetToggle: Int
    private val idAudioTap: Int

    private val vibrator: Vibrator? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (_: Exception) {
        null
    }

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        soundPool = SoundPool.Builder()
            .setMaxStreams(4)
            .setAudioAttributes(attrs)
            .build()

        soundPool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) {
                loadedIds.add(sampleId)
            }
        }

        idCorrect = soundPool.load(appContext, R.raw.sfx_correct, 1)
        idIncorrect = soundPool.load(appContext, R.raw.sfx_incorrect, 1)
        idLessonComplete = soundPool.load(appContext, R.raw.sfx_lesson_complete, 1)
        idUnitComplete = soundPool.load(appContext, R.raw.sfx_unit_complete, 1)
        idButtonTap = soundPool.load(appContext, R.raw.sfx_button_tap, 1)
        idSelectOption = soundPool.load(appContext, R.raw.sfx_select_option, 1)
        idNodeOpen = soundPool.load(appContext, R.raw.sfx_node_open, 1)
        idSheetToggle = soundPool.load(appContext, R.raw.sfx_sheet_toggle, 1)
        idAudioTap = soundPool.load(appContext, R.raw.sfx_audio_tap, 1)
    }

    fun updateSettings(newSettings: AudioSettingsState) {
        settings = newSettings
    }

    fun playCorrect() {
        playInternal(idCorrect, volume = 0.85f, minGapMs = 60L)
        vibratePulse(durationMs = 22L, amplitude = 90)
    }

    fun playIncorrect() {
        playInternal(idIncorrect, volume = 0.72f, minGapMs = 60L)
        vibratePulse(durationMs = 30L, amplitude = 65)
    }

    fun playLessonComplete() {
        playInternal(idLessonComplete, volume = 0.90f, minGapMs = 120L)
        vibratePulse(durationMs = 36L, amplitude = 120)
    }

    fun playUnitComplete() {
        playInternal(idUnitComplete, volume = 0.92f, minGapMs = 120L)
        vibratePulse(durationMs = 45L, amplitude = 140)
    }

    fun playButtonTap() {
        playInternal(idButtonTap, volume = 0.48f, minGapMs = 70L)
        vibratePulse(durationMs = 10L, amplitude = 45)
    }

    fun playOptionSelect() {
        playInternal(idSelectOption, volume = 0.56f, minGapMs = 55L)
        vibratePulse(durationMs = 12L, amplitude = 55)
    }

    fun playNodeOpen() {
        playInternal(idNodeOpen, volume = 0.64f, minGapMs = 90L)
        vibratePulse(durationMs = 16L, amplitude = 70)
    }

    fun playSheetToggle() {
        playInternal(idSheetToggle, volume = 0.45f, minGapMs = 90L)
    }

    fun playAudioCue() {
        playInternal(idAudioTap, volume = 0.50f, minGapMs = 70L)
        vibratePulse(durationMs = 10L, amplitude = 45)
    }

    private fun playInternal(soundId: Int, volume: Float, minGapMs: Long) {
        if (!settings.soundEffectsEnabled) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastTriggerAtMs < minGapMs) return
        lastTriggerAtMs = now
        if (soundId > 0 && soundId in loadedIds) {
            runCatching {
                soundPool.play(soundId, volume, volume, 1, 0, 1.0f)
            }
        }
    }

    private fun vibratePulse(durationMs: Long, amplitude: Int) {
        if (!settings.vibrationFeedbackEnabled) return
        val vib = vibrator ?: return
        runCatching {
            if (!vib.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(durationMs)
            }
        }
    }

    fun release() {
        runCatching { soundPool.release() }
    }
}

val LocalSalingoSfx = staticCompositionLocalOf<SalingoSoundEffectsPlayer?> { null }
