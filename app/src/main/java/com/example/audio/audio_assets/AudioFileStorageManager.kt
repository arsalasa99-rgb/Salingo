package com.example.audio.audio_assets

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.example.audio.audio_metadata.SupportedAudioFormats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class PickedAudioInspection(
    val uri: Uri,
    val displayName: String,
    val mimeType: String,
    val extension: String,
    val durationMs: Long,
    val sizeBytes: Long
)

data class StoredAudioCopyResult(
    val storedFilePath: String,
    val fileName: String,
    val mimeType: String,
    val durationMs: Long
)

/**
 * Handles zero-permission Storage Access Framework audio inspection,
 * permanent copying into app-private persistent storage (filesDir/salingo_audio),
 * safe file replacement, and cleanup.
 */
class AudioFileStorageManager(private val context: Context) {

    private val audioDir: File
        get() = File(context.filesDir, "salingo_audio").apply {
            if (!exists()) mkdirs()
        }

    suspend fun inspectPickedUri(uri: Uri): Result<PickedAudioInspection> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(uri).orEmpty()
            var displayName = "rekaman_sasak.mp3"
            var sizeBytes = 0L

            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) {
                        val rawName = cursor.getString(nameIdx)
                        if (!rawName.isNullOrBlank()) displayName = rawName
                    }
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        sizeBytes = cursor.getLong(sizeIdx)
                    }
                }
            }

            if (!SupportedAudioFormats.isSupported(displayName, mimeType)) {
                throw IllegalArgumentException(
                    "Format audio tidak didukung ($displayName). Gunakan file MP3, WAV, M4A, atau OGG."
                )
            }

            val ext = SupportedAudioFormats.extractExtension(displayName)
                .ifBlank { SupportedAudioFormats.inferExtensionFromMime(mimeType) }
                .ifBlank { "mp3" }

            val durationMs = extractDurationFromUri(uri)

            PickedAudioInspection(
                uri = uri,
                displayName = displayName,
                mimeType = mimeType.ifBlank { "audio/$ext" },
                extension = ext,
                durationMs = durationMs,
                sizeBytes = sizeBytes
            )
        }
    }

    /**
     * Copies a picked audio document permanently into persistent application storage
     * so it survives closing/reopening the app and never relies on expiring content URIs.
     */
    suspend fun copyToPersistentStorage(
        sourceUri: Uri,
        originalFileName: String,
        mimeType: String,
        replaceExistingPath: String? = null
    ): Result<StoredAudioCopyResult> = withContext(Dispatchers.IO) {
        runCatching {
            if (!SupportedAudioFormats.isSupported(originalFileName, mimeType)) {
                throw IllegalArgumentException("Format audio harus MP3, WAV, M4A, atau OGG.")
            }

            val ext = SupportedAudioFormats.extractExtension(originalFileName)
                .ifBlank { SupportedAudioFormats.inferExtensionFromMime(mimeType) }
                .ifBlank { "mp3" }

            val sanitizedBase = originalFileName
                .substringBeforeLast('.')
                .replace(Regex("[^a-zA-Z0-9_-]"), "_")
                .take(40)
                .ifBlank { "sasak_audio" }

            val uniqueName = "${sanitizedBase}_${UUID.randomUUID().toString().take(8)}.$ext"
            val destFile = File(audioDir, uniqueName)

            val input = context.contentResolver.openInputStream(sourceUri)
                ?: throw IllegalStateException("Tidak dapat membuka file audio dari penyimpanan perangkat.")

            input.use { inStream ->
                FileOutputStream(destFile).use { outStream ->
                    inStream.copyTo(outStream, bufferSize = 16 * 1024)
                    outStream.flush()
                }
            }

            if (!destFile.exists() || destFile.length() == 0L) {
                destFile.delete()
                throw IllegalStateException("File audio kosong atau gagal disalin ke penyimpanan aplikasi.")
            }

            // Clean up old file when replacing an existing audio asset
            if (!replaceExistingPath.isNullOrBlank() && replaceExistingPath != destFile.absolutePath) {
                deleteStoredFile(replaceExistingPath)
            }

            val durationMs = extractDurationFromFile(destFile.absolutePath)

            StoredAudioCopyResult(
                storedFilePath = destFile.absolutePath,
                fileName = originalFileName,
                mimeType = mimeType.ifBlank { "audio/$ext" },
                durationMs = durationMs
            )
        }
    }

    fun isFileAvailable(path: String?): Boolean {
        if (path.isNullOrBlank()) return false
        val file = File(path)
        return file.exists() && file.isFile && file.length() > 0L
    }

    fun deleteStoredFile(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching {
            val file = File(path)
            if (file.exists() && file.canonicalPath.startsWith(audioDir.canonicalPath)) {
                file.delete()
            }
        }
    }

    private fun extractDurationFromUri(uri: Uri): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } catch (_: Exception) {
            0L
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun extractDurationFromFile(path: String): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(path)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } catch (_: Exception) {
            0L
        } finally {
            runCatching { retriever.release() }
        }
    }
}
