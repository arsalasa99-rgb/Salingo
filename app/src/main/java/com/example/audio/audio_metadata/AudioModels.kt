package com.example.audio.audio_metadata

import com.example.data.model.SpeechRegister

enum class AudioValidationStatus(val displayLabel: String, val shortBadge: String) {
    VERIFIED_NATIVE("Rekaman Penutur Asli Terverifikasi", "Penutur Asli"),
    TEMPORARY_UNVERIFIED("Rekaman Sementara / Belum Terverifikasi", "Sementara"),
    NEEDS_REVIEW("Perlu Tinjauan Linguistik", "Perlu Tinjauan");

    val isVerifiedNative: Boolean
        get() = this == VERIFIED_NATIVE
}

enum class AudioPlaybackSpeed(val factor: Float, val label: String) {
    SLOW_0_75(0.75f, "0.75x"),
    NORMAL_1_0(1.0f, "1x"),
    FAST_1_25(1.25f, "1.25x")
}

data class AudioAsset(
    val id: String,
    val title: String,
    val fileName: String,
    val storedFilePath: String,
    val mimeType: String,
    val durationMs: Long = 0L,
    val vocabularyEntryId: String = "",
    val lessonId: String = "",
    val pathwayId: String = "",
    val dialectLabel: String = "",
    val speechRegister: SpeechRegister = SpeechRegister.UMUM,
    val speakerName: String = "",
    val description: String = "",
    val sourceInfo: String = "",
    val validationStatus: AudioValidationStatus = AudioValidationStatus.TEMPORARY_UNVERIFIED,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val isVerifiedNative: Boolean
        get() = validationStatus.isVerifiedNative
}

object SupportedAudioFormats {
    val allowedExtensions: Set<String> = setOf("mp3", "wav", "m4a", "ogg")

    val pickerMimeTypes: Array<String> = arrayOf(
        "audio/mpeg",
        "audio/mp3",
        "audio/wav",
        "audio/x-wav",
        "audio/vnd.wave",
        "audio/mp4",
        "audio/m4a",
        "audio/x-m4a",
        "audio/ogg",
        "application/ogg",
        "audio/*"
    )

    fun extractExtension(fileName: String?): String {
        if (fileName.isNullOrBlank()) return ""
        val dot = fileName.lastIndexOf('.')
        if (dot < 0 || dot == fileName.lastIndex) return ""
        return fileName.substring(dot + 1).lowercase().trim()
    }

    fun inferExtensionFromMime(mimeType: String?): String {
        val m = mimeType?.lowercase().orEmpty()
        return when {
            m.contains("mpeg") || m.contains("mp3") -> "mp3"
            m.contains("wav") || m.contains("wave") -> "wav"
            m.contains("mp4") || m.contains("m4a") || m.contains("aac") -> "m4a"
            m.contains("ogg") || m.contains("vorbis") || m.contains("opus") -> "ogg"
            else -> ""
        }
    }

    fun isSupported(fileName: String?, mimeType: String?): Boolean {
        val ext = extractExtension(fileName)
        if (ext in allowedExtensions) return true
        val inferred = inferExtensionFromMime(mimeType)
        return inferred in allowedExtensions
    }

    fun formatDuration(durationMs: Long): String {
        val safeSec = (durationMs.coerceAtLeast(0L) / 1000L)
        val mins = safeSec / 60L
        val secs = safeSec % 60L
        return "%d:%02d".format(mins, secs)
    }
}
