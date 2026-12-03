package com.example.data.linguistic

import com.example.audio.audio_metadata.AudioAsset
import com.example.data.model.CurriculumSection
import com.example.data.model.DictionaryEntry
import com.example.data.model.SpeechRegister
import com.example.data.model.ValidationStatus
import com.example.data.model.VocabularyMasteryRecord

/**
 * Facade for SALINGO's 3-Section (TUNAS, BEBALE, KRAMA), 12-Unit, 48-Level curriculum.
 *
 * Delegates directly to [DialectAwareLearningEngine] using database-supplied entries for the
 * selected pathway, falling back to pathway-filtered verified catalog entries only before
 * async DB hydration completes.
 */
object CurriculumCatalog {

    fun buildCurriculumForPathway(
        pathwayId: String,
        databaseEntries: List<DictionaryEntry>? = null,
        masteryRecords: List<VocabularyMasteryRecord> = emptyList(),
        audioAssets: List<AudioAsset> = emptyList(),
        isAudioPlayable: (AudioAsset) -> Boolean = { false }
    ): List<CurriculumSection> {
        val resolvedEntries = if (databaseEntries != null) {
            databaseEntries
        } else {
            val isAlus = pathwayId == SasakLinguisticCatalog.PATHWAY_BASA_ALUS
            SasakLinguisticCatalog.dictionaryEntries
                .filter { entry ->
                    val registerOk = if (isAlus) {
                        entry.speechRegister == SpeechRegister.ALUS
                    } else {
                        entry.speechRegister != SpeechRegister.ALUS && entry.speechRegister != SpeechRegister.KASAR
                    }
                    entry.validationStatus == ValidationStatus.VERIFIED &&
                        pathwayId in entry.pathwayIds &&
                        registerOk
                }
                .map { entry ->
                    entry.copy(
                        posCode = inferPosCode(entry.wordClass),
                        themeTag = inferThemeTag(entry.entryId),
                        isDialectSpecific = entry.pathwayIds.size <= 2
                    )
                }
        }
        return DialectAwareLearningEngine.buildCurriculum(
            pathwayId = pathwayId,
            pathwayEntries = resolvedEntries,
            masteryRecords = masteryRecords,
            audioAssets = audioAssets,
            isAudioPlayable = isAudioPlayable
        )
    }

    private fun inferPosCode(wordClass: String): String {
        val w = wordClass.lowercase()
        return when {
            "(pron)" in w -> "pron"
            "(num)" in w -> "num"
            "(adv)" in w -> "adv"
            "(v)" in w -> "v"
            "(a)" in w -> "a"
            "(n)" in w -> "n"
            else -> "p"
        }
    }

    private fun inferThemeTag(entryId: String): String {
        val num = entryId.removePrefix("ss_").toIntOrNull() ?: return "aktivitas_harian"
        return when {
            num <= 15 -> "sapaan_perkenalan"
            num <= 24 -> "keluarga_rumah"
            num <= 35 -> "angka_hidangan"
            num <= 41 -> "aktivitas_harian"
            num <= 46 -> "peken_transaksi"
            num <= 53 -> "arah_alam"
            num <= 60 -> "basa_alus"
            num <= 62 -> "wisata_budaya"
            else -> "basa_alus"
        }
    }
}
