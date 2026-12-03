package com.example.audio.audio_repository

import android.net.Uri
import com.example.audio.audio_assets.AudioFileStorageManager
import com.example.audio.audio_metadata.AudioAsset
import com.example.audio.audio_metadata.AudioValidationStatus
import com.example.data.local.AudioAssetDao
import com.example.data.local.AudioAssetEntity
import com.example.data.local.DictionaryDao
import com.example.data.model.SpeechRegister
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

/**
 * Centralized repository managing persistent audio files in app storage
 * and their structured metadata in Room, keeping dictionary audio links in sync.
 */
class AudioRepository(
    private val audioDao: AudioAssetDao,
    private val dictionaryDao: DictionaryDao,
    private val storageManager: AudioFileStorageManager
) {

    val allAudioAssets: Flow<List<AudioAsset>> =
        audioDao.observeAllAudioAssets().map { list ->
            list.map { it.toDomain() }
        }

    fun isAudioFilePlayable(asset: AudioAsset): Boolean {
        return storageManager.isFileAvailable(asset.storedFilePath)
    }

    suspend fun saveNewAudio(
        sourceUri: Uri,
        originalFileName: String,
        mimeType: String,
        title: String,
        vocabularyEntryId: String,
        lessonId: String,
        pathwayId: String,
        dialectLabel: String,
        speechRegister: SpeechRegister,
        speakerName: String,
        description: String,
        sourceInfo: String,
        validationStatus: AudioValidationStatus
    ): Result<AudioAsset> {
        val copyResult = storageManager.copyToPersistentStorage(
            sourceUri = sourceUri,
            originalFileName = originalFileName,
            mimeType = mimeType
        )
        val stored = copyResult.getOrElse { return Result.failure(it) }

        val now = System.currentTimeMillis()
        val asset = AudioAsset(
            id = "aud_${UUID.randomUUID().toString().replace("-", "").take(14)}",
            title = title.trim().ifBlank { originalFileName.substringBeforeLast('.') },
            fileName = stored.fileName,
            storedFilePath = stored.storedFilePath,
            mimeType = stored.mimeType,
            durationMs = stored.durationMs,
            vocabularyEntryId = vocabularyEntryId.trim(),
            lessonId = lessonId.trim(),
            pathwayId = pathwayId.trim(),
            dialectLabel = dialectLabel.trim(),
            speechRegister = speechRegister,
            speakerName = speakerName.trim(),
            description = description.trim(),
            sourceInfo = sourceInfo.trim(),
            validationStatus = validationStatus,
            createdAtMillis = now,
            updatedAtMillis = now
        )

        audioDao.upsertAudioAsset(asset.toEntity())
        syncDictionaryAudioLink(asset)
        return Result.success(asset)
    }

    suspend fun updateExistingAudio(
        existing: AudioAsset,
        replacementUri: Uri?,
        replacementFileName: String?,
        replacementMimeType: String?,
        title: String,
        vocabularyEntryId: String,
        lessonId: String,
        pathwayId: String,
        dialectLabel: String,
        speechRegister: SpeechRegister,
        speakerName: String,
        description: String,
        sourceInfo: String,
        validationStatus: AudioValidationStatus
    ): Result<AudioAsset> {
        var finalPath = existing.storedFilePath
        var finalFileName = existing.fileName
        var finalMime = existing.mimeType
        var finalDuration = existing.durationMs

        if (replacementUri != null && !replacementFileName.isNullOrBlank()) {
            val copied = storageManager.copyToPersistentStorage(
                sourceUri = replacementUri,
                originalFileName = replacementFileName,
                mimeType = replacementMimeType.orEmpty(),
                replaceExistingPath = existing.storedFilePath
            ).getOrElse { return Result.failure(it) }

            finalPath = copied.storedFilePath
            finalFileName = copied.fileName
            finalMime = copied.mimeType
            finalDuration = copied.durationMs
        }

        // If vocabulary link changed, clear old dictionary entry link
        if (existing.vocabularyEntryId.isNotBlank() && existing.vocabularyEntryId != vocabularyEntryId.trim()) {
            dictionaryDao.updateVerifiedAudioPath(existing.vocabularyEntryId, null)
        }

        val updated = existing.copy(
            title = title.trim().ifBlank { finalFileName.substringBeforeLast('.') },
            fileName = finalFileName,
            storedFilePath = finalPath,
            mimeType = finalMime,
            durationMs = finalDuration,
            vocabularyEntryId = vocabularyEntryId.trim(),
            lessonId = lessonId.trim(),
            pathwayId = pathwayId.trim(),
            dialectLabel = dialectLabel.trim(),
            speechRegister = speechRegister,
            speakerName = speakerName.trim(),
            description = description.trim(),
            sourceInfo = sourceInfo.trim(),
            validationStatus = validationStatus,
            updatedAtMillis = System.currentTimeMillis()
        )

        audioDao.upsertAudioAsset(updated.toEntity())
        syncDictionaryAudioLink(updated)
        return Result.success(updated)
    }

    suspend fun deleteAudio(asset: AudioAsset) {
        audioDao.deleteById(asset.id)
        storageManager.deleteStoredFile(asset.storedFilePath)
        if (asset.vocabularyEntryId.isNotBlank()) {
            val fallback = audioDao.getAudioAssetsForVocabulary(asset.vocabularyEntryId)
                .firstOrNull { storageManager.isFileAvailable(it.storedFilePath) }
            dictionaryDao.updateVerifiedAudioPath(
                entryId = asset.vocabularyEntryId,
                audioPath = fallback?.storedFilePath
            )
        }
    }

    private suspend fun syncDictionaryAudioLink(asset: AudioAsset) {
        if (asset.vocabularyEntryId.isNotBlank()) {
            dictionaryDao.updateVerifiedAudioPath(
                entryId = asset.vocabularyEntryId,
                audioPath = asset.storedFilePath
            )
        }
    }

    companion object {
        /**
         * Resolves the best playable audio asset for a dictionary entry,
         * strictly preventing audio tagged to a different dialect/pathway from leaking across dialects.
         */
        fun resolveForVocabulary(
            assets: List<AudioAsset>,
            entryId: String,
            vocabDisplayForm: String = "",
            activePathwayId: String? = null,
            isFilePlayable: (AudioAsset) -> Boolean
        ): AudioAsset? {
            val playable = assets.filter { asset ->
                isFilePlayable(asset) && isPathwayCompatible(asset, activePathwayId)
            }
            val byId = playable.filter { it.vocabularyEntryId.equals(entryId, ignoreCase = true) }
            if (byId.isNotEmpty()) {
                return byId.sortedWith(
                    compareByDescending<AudioAsset> {
                        !activePathwayId.isNullOrBlank() && it.pathwayId.equals(activePathwayId, ignoreCase = true)
                    }.thenByDescending { it.isVerifiedNative }
                ).firstOrNull()
            }
            if (vocabDisplayForm.isBlank()) return null
            return playable.filter { it.title.equals(vocabDisplayForm, ignoreCase = true) }
                .sortedWith(
                    compareByDescending<AudioAsset> {
                        !activePathwayId.isNullOrBlank() && it.pathwayId.equals(activePathwayId, ignoreCase = true)
                    }.thenByDescending { it.isVerifiedNative }
                )
                .firstOrNull()
        }

        /**
         * Resolves the best playable audio asset for an exercise question, prioritizing
         * direct vocabularyEntryId + activePathwayId matching and never crossing dialects.
         */
        fun resolveForExercise(
            assets: List<AudioAsset>,
            lessonId: String,
            highlightText: String,
            correctAnswer: String,
            vocabularyEntryId: String = "",
            activePathwayId: String? = null,
            isFilePlayable: (AudioAsset) -> Boolean
        ): AudioAsset? {
            val playable = assets.filter { asset ->
                isFilePlayable(asset) && isPathwayCompatible(asset, activePathwayId)
            }
            if (playable.isEmpty()) return null

            // 1. Strict match on vocabularyEntryId + activePathwayId
            if (vocabularyEntryId.isNotBlank()) {
                val entryMatch = playable
                    .filter { it.vocabularyEntryId.equals(vocabularyEntryId, ignoreCase = true) }
                    .sortedWith(
                        compareByDescending<AudioAsset> {
                            !activePathwayId.isNullOrBlank() && it.pathwayId.equals(activePathwayId, ignoreCase = true)
                        }.thenByDescending { it.isVerifiedNative }
                    )
                    .firstOrNull()
                if (entryMatch != null) return entryMatch
            }

            // 2. Direct match on lessonId within compatible pathway
            if (lessonId.isNotBlank()) {
                val lessonMatch = playable
                    .filter { it.lessonId.equals(lessonId, ignoreCase = true) }
                    .sortedWith(
                        compareByDescending<AudioAsset> {
                            !activePathwayId.isNullOrBlank() && it.pathwayId.equals(activePathwayId, ignoreCase = true)
                        }.thenByDescending { it.isVerifiedNative }
                    )
                    .firstOrNull()
                if (lessonMatch != null) return lessonMatch
            }

            // 3. Exact title/phrase match within compatible pathway
            val normalizedHighlight = highlightText.trim().lowercase().replace("\"", "")
            val normalizedAnswer = correctAnswer.trim().lowercase()
            return playable.filter { asset ->
                val titleNorm = asset.title.trim().lowercase()
                titleNorm.isNotBlank() && (
                    normalizedHighlight == titleNorm ||
                        (normalizedAnswer.isNotBlank() && normalizedAnswer == titleNorm)
                    )
            }.sortedWith(
                compareByDescending<AudioAsset> {
                    !activePathwayId.isNullOrBlank() && it.pathwayId.equals(activePathwayId, ignoreCase = true)
                }.thenByDescending { it.isVerifiedNative }
            ).firstOrNull()
        }

        /**
         * Resolves a verified (or best available) preview audio asset for a learning pathway.
         */
        fun resolveForPathway(
            assets: List<AudioAsset>,
            pathwayId: String,
            isFilePlayable: (AudioAsset) -> Boolean
        ): AudioAsset? {
            return assets
                .filter { it.pathwayId.equals(pathwayId, ignoreCase = true) && isFilePlayable(it) }
                .sortedByDescending { it.isVerifiedNative }
                .firstOrNull()
        }

        private fun isPathwayCompatible(asset: AudioAsset, activePathwayId: String?): Boolean {
            if (activePathwayId.isNullOrBlank()) return true
            if (asset.pathwayId.isBlank()) return true
            return asset.pathwayId.equals(activePathwayId, ignoreCase = true)
        }
    }
}

private fun AudioAsset.toEntity(): AudioAssetEntity = AudioAssetEntity(
    id = id,
    title = title,
    fileName = fileName,
    storedFilePath = storedFilePath,
    mimeType = mimeType,
    durationMs = durationMs,
    vocabularyEntryId = vocabularyEntryId,
    lessonId = lessonId,
    pathwayId = pathwayId,
    dialectLabel = dialectLabel,
    speechRegister = speechRegister.name,
    speakerName = speakerName,
    description = description,
    sourceInfo = sourceInfo,
    validationStatus = validationStatus.name,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)

private fun AudioAssetEntity.toDomain(): AudioAsset = AudioAsset(
    id = id,
    title = title,
    fileName = fileName,
    storedFilePath = storedFilePath,
    mimeType = mimeType,
    durationMs = durationMs,
    vocabularyEntryId = vocabularyEntryId,
    lessonId = lessonId,
    pathwayId = pathwayId,
    dialectLabel = dialectLabel,
    speechRegister = SpeechRegister.entries.firstOrNull { it.name == speechRegister } ?: SpeechRegister.UMUM,
    speakerName = speakerName,
    description = description,
    sourceInfo = sourceInfo,
    validationStatus = AudioValidationStatus.entries.firstOrNull { it.name == validationStatus }
        ?: AudioValidationStatus.TEMPORARY_UNVERIFIED,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)
