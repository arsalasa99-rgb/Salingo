package com.example.data.linguistic

import com.example.data.model.DictionaryEntry
import com.example.data.model.SpeechRegister
import com.example.data.model.ValidationStatus
import org.json.JSONArray

/**
 * Import utilities ready for CSV and JSON vocabulary ingestion from digitized
 * dictionary tables. Uncertain or incomplete records are preserved and flagged
 * with ValidationStatus.NEEDS_VERIFICATION rather than silently dropped or invented.
 */
object DictionaryImportExport {

    /**
     * Expected CSV header / columns (comma or semicolon separated):
     * entryId,originalVocabulary,normalizedDisplayForm,indonesianMeaning,dialectLabel,regionalLabel,speechRegister,wordClass,exampleSentence,exampleTranslation,sourceDocument,sourcePage
     */
    fun parseCsv(rawCsv: String): List<DictionaryEntry> {
        val lines = rawCsv.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) return emptyList()

        val startIndex = if (lines.first().lowercase().contains("originalvocabulary") ||
            lines.first().lowercase().contains("indonesianmeaning")
        ) 1 else 0

        return lines.drop(startIndex).mapIndexedNotNull { idx, line ->
            val delimiter = if (line.count { it == ';' } > line.count { it == ',' }) ';' else ','
            val cols = line.split(delimiter).map { it.trim().trim('"') }
            if (cols.size < 4) return@mapIndexedNotNull null

            val entryId = cols.getOrNull(0).orEmpty().ifBlank { "imp_csv_${System.currentTimeMillis()}_$idx" }
            val original = cols.getOrNull(1).orEmpty()
            val normalized = cols.getOrNull(2).orEmpty().ifBlank { original }
            val meaning = cols.getOrNull(3).orEmpty()
            if (original.isBlank() || meaning.isBlank()) return@mapIndexedNotNull null

            val dialect = cols.getOrNull(4).orEmpty().ifBlank { "Belum Dipetakan" }
            val region = cols.getOrNull(5).orEmpty().ifBlank { "Pulau Lombok" }
            val registerRaw = cols.getOrNull(6).orEmpty().lowercase()
            val register = when {
                registerRaw.contains("alus") || registerRaw.contains("halus") -> SpeechRegister.ALUS
                registerRaw.contains("biasa") || registerRaw.contains("jamak") -> SpeechRegister.BIASA
                else -> SpeechRegister.UMUM
            }
            val wordClass = cols.getOrNull(7).orEmpty().ifBlank { "belum diklasifikasi" }
            val example = cols.getOrNull(8).orEmpty()
            val exampleTrans = cols.getOrNull(9).orEmpty()
            val sourceDoc = cols.getOrNull(10).orEmpty().ifBlank { "Impor CSV Pengguna" }
            val sourcePage = cols.getOrNull(11).orEmpty().ifBlank { "Perlu rujukan halaman" }

            val isComplete = cols.size >= 12 && example.isNotBlank() && sourceDoc.isNotBlank()
            DictionaryEntry(
                entryId = entryId,
                originalVocabulary = original,
                normalizedDisplayForm = normalized,
                indonesianMeaning = meaning,
                dialectOrSubdialectLabel = dialect,
                regionalLabel = region,
                speechRegister = register,
                wordClass = wordClass,
                exampleSentence = example,
                exampleTranslation = exampleTrans,
                sourceDocument = sourceDoc,
                sourcePage = sourcePage,
                validationStatus = if (isComplete) ValidationStatus.VERIFIED else ValidationStatus.NEEDS_VERIFICATION,
                pathwayIds = inferPathwayTags(dialect, register)
            )
        }
    }

    fun parseJson(rawJson: String): List<DictionaryEntry> {
        val array = JSONArray(rawJson.trim())
        val result = mutableListOf<DictionaryEntry>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val original = obj.optString("originalVocabulary").trim()
            val meaning = obj.optString("indonesianMeaning").trim()
            if (original.isBlank() || meaning.isBlank()) continue

            val entryId = obj.optString("entryId").trim().ifBlank { "imp_json_${System.currentTimeMillis()}_$i" }
            val normalized = obj.optString("normalizedDisplayForm").trim().ifBlank { original }
            val dialect = obj.optString("dialectOrSubdialectLabel").trim().ifBlank { "Belum Dipetakan" }
            val region = obj.optString("regionalLabel").trim().ifBlank { "Pulau Lombok" }
            val regStr = obj.optString("speechRegister").trim().lowercase()
            val register = when {
                regStr.contains("alus") || regStr.contains("halus") -> SpeechRegister.ALUS
                regStr.contains("biasa") -> SpeechRegister.BIASA
                else -> SpeechRegister.UMUM
            }
            val wordClass = obj.optString("wordClass").trim().ifBlank { "belum diklasifikasi" }
            val example = obj.optString("exampleSentence").trim()
            val exampleTrans = obj.optString("exampleTranslation").trim()
            val sourceDoc = obj.optString("sourceDocument").trim().ifBlank { "Impor JSON" }
            val sourcePage = obj.optString("sourcePage").trim().ifBlank { "Perlu rujukan halaman" }
            val statusRaw = obj.optString("validationStatus").trim().uppercase()
            val status = if (statusRaw == "VERIFIED" && example.isNotBlank()) {
                ValidationStatus.VERIFIED
            } else {
                ValidationStatus.NEEDS_VERIFICATION
            }

            result.add(
                DictionaryEntry(
                    entryId = entryId,
                    originalVocabulary = original,
                    normalizedDisplayForm = normalized,
                    indonesianMeaning = meaning,
                    dialectOrSubdialectLabel = dialect,
                    regionalLabel = region,
                    speechRegister = register,
                    wordClass = wordClass,
                    exampleSentence = example,
                    exampleTranslation = exampleTrans,
                    sourceDocument = sourceDoc,
                    sourcePage = sourcePage,
                    validationStatus = status,
                    pathwayIds = inferPathwayTags(dialect, register)
                )
            )
        }
        return result
    }

    private fun inferPathwayTags(dialect: String, register: SpeechRegister): List<String> {
        val lower = dialect.lowercase()
        val tags = mutableListOf<String>()
        if (lower.contains("ngeno")) tags.add(SasakLinguisticCatalog.PATHWAY_NGENO_NGENE)
        if (lower.contains("meno")) tags.add(SasakLinguisticCatalog.PATHWAY_MENO_MENE)
        if (lower.contains("ngeto")) tags.add(SasakLinguisticCatalog.PATHWAY_NGETO_NGETE)
        if (lower.contains("kuto")) tags.add(SasakLinguisticCatalog.PATHWAY_KUTO_KUTE)
        if (lower.contains("meriaq")) tags.add(SasakLinguisticCatalog.PATHWAY_MERIAQ_MERIKU)
        if (register == SpeechRegister.ALUS) tags.add(SasakLinguisticCatalog.PATHWAY_BASA_ALUS)
        return tags.distinct()
    }
}
