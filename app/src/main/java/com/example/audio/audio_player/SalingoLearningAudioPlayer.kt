package com.example.audio.audio_player

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.net.Uri
import android.os.Build
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.audio.audio_metadata.AudioPlaybackSpeed
import com.example.audio.audio_settings.AudioSettingsState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

data class LearningAudioPlaybackState(
    val activeKey: String? = null,
    val isPlaying: Boolean = false,
    val isPrepared: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val speed: AudioPlaybackSpeed = AudioPlaybackSpeed.NORMAL_1_0,
    val errorMessage: String? = null
) {
    val progressFraction: Float
        get() = if (durationMs <= 0L) 0f else (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
}

/**
 * Centralized native MediaPlayer engine for Sasak pronunciation recordings and admin audio previews.
 * Features:
 * - Supports persistent local files AND temporary SAF preview URIs
 * - Playback speed control (0.75x, 1x, 1.25x) via PlaybackParams
 * - Live progress tracking, seekTo, pause, resume, replay
 * - Proper Android AudioFocus management and clean lifecycle stopping/release
 * - Respects Learning Audio On/Off setting without unexpected autoplay
 */
class SalingoLearningAudioPlayer(context: Context) {

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null
    private var focusRequest: AudioFocusRequest? = null
    private var currentSpeed: AudioPlaybackSpeed = AudioPlaybackSpeed.NORMAL_1_0

    @Volatile
    private var settings: AudioSettingsState = AudioSettingsState()

    private val _playbackState = MutableStateFlow(LearningAudioPlaybackState())
    val playbackState: StateFlow<LearningAudioPlaybackState> = _playbackState.asStateFlow()

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS -> stop()
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> pause()
        }
    }

    fun updateSettings(newSettings: AudioSettingsState) {
        val wasEnabled = settings.learningAudioEnabled
        settings = newSettings
        if (wasEnabled && !newSettings.learningAudioEnabled && _playbackState.value.isPlaying) {
            stop()
        }
    }

    fun togglePlayFile(
        key: String,
        filePath: String,
        bypassLearningAudioToggle: Boolean = false
    ) {
        val current = _playbackState.value
        if (current.activeKey == key && current.isPrepared && mediaPlayer != null) {
            if (current.isPlaying) pause() else resume(bypassLearningAudioToggle)
            return
        }
        playFile(key, filePath, bypassLearningAudioToggle)
    }

    fun togglePlayUri(
        key: String,
        uri: Uri,
        bypassLearningAudioToggle: Boolean = true
    ) {
        val current = _playbackState.value
        if (current.activeKey == key && current.isPrepared && mediaPlayer != null) {
            if (current.isPlaying) pause() else resume(bypassLearningAudioToggle)
            return
        }
        playUri(key, uri, bypassLearningAudioToggle)
    }

    fun playFile(
        key: String,
        filePath: String,
        bypassLearningAudioToggle: Boolean = false
    ) {
        if (!bypassLearningAudioToggle && !settings.learningAudioEnabled) {
            _playbackState.update {
                it.copy(errorMessage = "Audio Pelafalan sedang dimatikan di Pengaturan.")
            }
            return
        }
        val file = File(filePath)
        if (!file.exists() || file.length() == 0L) {
            stop()
            _playbackState.update {
                it.copy(errorMessage = "File audio tidak ditemukan di penyimpanan aplikasi.")
            }
            return
        }
        prepareAndStart(key) { player ->
            player.setDataSource(file.absolutePath)
        }
    }

    fun playUri(
        key: String,
        uri: Uri,
        bypassLearningAudioToggle: Boolean = true
    ) {
        if (!bypassLearningAudioToggle && !settings.learningAudioEnabled) {
            _playbackState.update {
                it.copy(errorMessage = "Audio Pelafalan sedang dimatikan di Pengaturan.")
            }
            return
        }
        prepareAndStart(key) { player ->
            player.setDataSource(appContext, uri)
        }
    }

    private fun prepareAndStart(
        key: String,
        configureDataSource: (MediaPlayer) -> Unit
    ) {
        stopInternal(clearError = true)

        if (!requestAudioFocus()) {
            _playbackState.update {
                it.copy(errorMessage = "Audio sedang digunakan aplikasi lain.")
            }
            return
        }

        val player = MediaPlayer()
        mediaPlayer = player
        _playbackState.value = LearningAudioPlaybackState(
            activeKey = key,
            isPlaying = false,
            isPrepared = false,
            positionMs = 0L,
            durationMs = 0L,
            speed = currentSpeed,
            errorMessage = null
        )

        try {
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            configureDataSource(player)
            player.setOnPreparedListener { mp ->
                applySpeedToPlayer(mp, currentSpeed)
                val dur = runCatching { mp.duration.toLong().coerceAtLeast(0L) }.getOrDefault(0L)
                mp.start()
                _playbackState.update {
                    it.copy(
                        activeKey = key,
                        isPrepared = true,
                        isPlaying = true,
                        positionMs = 0L,
                        durationMs = dur,
                        speed = currentSpeed,
                        errorMessage = null
                    )
                }
                startProgressLoop()
            }
            player.setOnCompletionListener { mp ->
                progressJob?.cancel()
                abandonAudioFocus()
                val dur = runCatching { mp.duration.toLong().coerceAtLeast(0L) }.getOrDefault(_playbackState.value.durationMs)
                _playbackState.update {
                    it.copy(
                        isPlaying = false,
                        positionMs = dur,
                        durationMs = dur
                    )
                }
            }
            player.setOnErrorListener { _, _, _ ->
                stopInternal(clearError = false)
                _playbackState.update {
                    it.copy(errorMessage = "Gagal memutar file audio. Pastikan format file valid (MP3/WAV/M4A/OGG).")
                }
                true
            }
            player.prepareAsync()
        } catch (e: Exception) {
            stopInternal(clearError = false)
            _playbackState.update {
                it.copy(errorMessage = "Tidak dapat memuat audio: ${e.localizedMessage ?: "format tidak didukung"}")
            }
        }
    }

    fun pause() {
        val mp = mediaPlayer ?: return
        runCatching {
            if (mp.isPlaying) {
                mp.pause()
            }
        }
        progressJob?.cancel()
        _playbackState.update { it.copy(isPlaying = false) }
    }

    fun resume(bypassLearningAudioToggle: Boolean = false) {
        if (!bypassLearningAudioToggle && !settings.learningAudioEnabled) {
            _playbackState.update {
                it.copy(errorMessage = "Audio Pelafalan sedang dimatikan di Pengaturan.")
            }
            return
        }
        val mp = mediaPlayer ?: return
        if (!_playbackState.value.isPrepared) return
        if (!requestAudioFocus()) return
        runCatching {
            if (mp.currentPosition >= mp.duration - 60 && mp.duration > 0) {
                mp.seekTo(0)
            }
            applySpeedToPlayer(mp, currentSpeed)
            mp.start()
            _playbackState.update { it.copy(isPlaying = true, errorMessage = null) }
            startProgressLoop()
        }
    }

    fun replay(bypassLearningAudioToggle: Boolean = true) {
        val mp = mediaPlayer ?: return
        if (!_playbackState.value.isPrepared) return
        if (!bypassLearningAudioToggle && !settings.learningAudioEnabled) return
        if (!requestAudioFocus()) return
        runCatching {
            mp.seekTo(0)
            applySpeedToPlayer(mp, currentSpeed)
            mp.start()
            _playbackState.update { it.copy(isPlaying = true, positionMs = 0L, errorMessage = null) }
            startProgressLoop()
        }
    }

    fun seekTo(positionMs: Long) {
        val mp = mediaPlayer ?: return
        if (!_playbackState.value.isPrepared) return
        val clamped = positionMs.coerceIn(0L, _playbackState.value.durationMs.coerceAtLeast(0L))
        runCatching {
            mp.seekTo(clamped.toInt())
            _playbackState.update { it.copy(positionMs = clamped) }
        }
    }

    fun setSpeed(speed: AudioPlaybackSpeed) {
        currentSpeed = speed
        _playbackState.update { it.copy(speed = speed) }
        val mp = mediaPlayer ?: return
        if (_playbackState.value.isPrepared) {
            val wasPlaying = _playbackState.value.isPlaying
            applySpeedToPlayer(mp, speed)
            if (!wasPlaying) {
                runCatching { if (mp.isPlaying) mp.pause() }
            }
        }
    }

    fun clearError() {
        _playbackState.update { it.copy(errorMessage = null) }
    }

    fun stop() {
        stopInternal(clearError = true)
    }

    private fun stopInternal(clearError: Boolean) {
        progressJob?.cancel()
        progressJob = null
        mediaPlayer?.let { mp ->
            runCatching {
                if (mp.isPlaying) mp.stop()
            }
            runCatching { mp.reset() }
            runCatching { mp.release() }
        }
        mediaPlayer = null
        abandonAudioFocus()
        val prevErr = if (clearError) null else _playbackState.value.errorMessage
        _playbackState.value = LearningAudioPlaybackState(
            speed = currentSpeed,
            errorMessage = prevErr
        )
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val mp = mediaPlayer ?: break
                val playing = runCatching { mp.isPlaying }.getOrDefault(false)
                val pos = runCatching { mp.currentPosition.toLong().coerceAtLeast(0L) }.getOrDefault(0L)
                val dur = runCatching { mp.duration.toLong().coerceAtLeast(0L) }.getOrDefault(_playbackState.value.durationMs)
                _playbackState.update {
                    it.copy(
                        isPlaying = playing,
                        positionMs = pos,
                        durationMs = dur
                    )
                }
                if (!playing) break
                delay(100L)
            }
        }
    }

    private fun applySpeedToPlayer(mp: MediaPlayer, speed: AudioPlaybackSpeed) {
        runCatching {
            val params: PlaybackParams = mp.playbackParams
            params.speed = speed.factor
            mp.playbackParams = params
        }
    }

    private fun requestAudioFocus(): Boolean {
        val manager = audioManager ?: return true
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setOnAudioFocusChangeListener(focusChangeListener)
                .build()
            focusRequest = req
            manager.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        } else {
            @Suppress("DEPRECATION")
            manager.requestAudioFocus(
                focusChangeListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT
            ) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }
    }

    private fun abandonAudioFocus() {
        val manager = audioManager ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { manager.abandonAudioFocusRequest(it) }
                focusRequest = null
            } else {
                @Suppress("DEPRECATION")
                manager.abandonAudioFocus(focusChangeListener)
            }
        }
    }

    fun release() {
        stopInternal(clearError = true)
        scope.cancel()
    }
}

val LocalLearningAudio = staticCompositionLocalOf<SalingoLearningAudioPlayer?> { null }
