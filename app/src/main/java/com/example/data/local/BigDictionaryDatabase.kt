package com.example.data.local

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.example.data.linguistic.SasakLinguisticCatalog
import com.example.data.model.BigDictionaryStats
import com.example.data.model.DictionaryEntry
import com.example.data.model.DictionarySearchResult
import com.example.data.model.SearchDirection
import com.example.data.model.SpeechRegister
import com.example.data.model.ValidationStatus
import java.io.File
import java.io.FileOutputStream

/**
 * Offline-first, read-only SQLite data source wrapping the bundled SALINGO Big Dictionary
 * (`assets/databases/salingo_dictionary.sqlite`, 14,280 raw dictionary entries + curated verified
 * mappings). Performs indexed, parameterized SQL queries without ever loading all 14,000+ entries
 * into Compose memory.
 */
class BigDictionaryDatabase private constructor(
    private val dbFileProvider: () -> File
) {
    @Volatile
    private var sqliteDb: SQLiteDatabase? = null

    @Volatile
    private var cachedStats: BigDictionaryStats? = null

    private fun getReadableDb(): SQLiteDatabase {
        sqliteDb?.let { if (it.isOpen) return it }
        return synchronized(this) {
            sqliteDb?.let { if (it.isOpen) return it }
            val file = dbFileProvider()
            SQLiteDatabase.openDatabase(
                file.absolutePath,
                null,
                SQLiteDatabase.OPEN_READONLY
            ).also { sqliteDb = it }
        }
    }

    fun close() {
        synchronized(this) {
            sqliteDb?.close()
            sqliteDb = null
        }
    }

    /**
     * Returns corpus-wide statistics from the bundled Big Dictionary SQLite database.
     */
    fun getCorpusStats(): BigDictionaryStats {
        cachedStats?.let { return it }
        val db = getReadableDb()

        val totalIndexed = querySingleInt(db, "SELECT COUNT(*) FROM entry_search_index")
        val rawCount = querySingleInt(db, "SELECT COUNT(*) FROM dictionary_entries")
        val unmappedCount = querySingleInt(db, "SELECT COUNT(*) FROM entry_search_index WHERE is_unmapped = 1")

        val learningByPathway = mutableMapOf<String, Int>()
        val specificByPathway = mutableMapOf<String, Int>()
        db.rawQuery(
            """
            SELECT pathway_id,
                   SUM(CASE WHEN learning_eligible = 1 THEN 1 ELSE 0 END),
                   SUM(CASE WHEN learning_eligible = 1 AND is_dialect_specific = 1 THEN 1 ELSE 0 END)
            FROM entry_pathway_mappings
            GROUP BY pathway_id
            """.trimIndent(),
            null
        ).use { c ->
            while (c.moveToNext()) {
                val pid = c.getString(0) ?: continue
                learningByPathway[pid] = c.getInt(1)
                specificByPathway[pid] = c.getInt(2)
            }
        }

        val countBySource = mutableMapOf<String, Int>()
        db.rawQuery(
            "SELECT source_id, COUNT(*) FROM entry_search_index GROUP BY source_id",
            null
        ).use { c ->
            while (c.moveToNext()) {
                val sid = c.getString(0) ?: continue
                countBySource[sid] = c.getInt(1)
            }
        }

        return BigDictionaryStats(
            totalIndexedEntries = totalIndexed,
            rawBigDbEntries = rawCount,
            unmappedEntries = unmappedCount,
            learningCountByPathway = learningByPathway,
            dialectSpecificCountByPathway = specificByPathway,
            countBySourceId = countBySource
        ).also { cachedStats = it }
    }

    /**
     * Fetches strictly pathway-filtered, learning-eligible entries directly from the SQLite database.
     *
     * Linguistic isolation guarantees enforced at the SQL layer:
     * - Entries with `is_unmapped = 1` are NEVER returned (they have no rows in `entry_pathway_mappings`).
     * - For `basa_sasak_alus`, ONLY `register_normalized = 'ALUS'` rows are returned.
     * - Dialect-specific entries are ordered before cross-dialect core entries.
     */
    fun getLearningEntriesForPathway(pathwayId: String): List<DictionaryEntry> {
        val db = getReadableDb()
        val isAlusPathway = pathwayId == SasakLinguisticCatalog.PATHWAY_BASA_ALUS
        val extraRegisterClause = if (isAlusPathway) {
            "AND m.register_normalized = 'ALUS' AND e.speech_register = 'ALUS'"
        } else {
            "AND m.register_normalized NOT IN ('ALUS', 'KASAR') AND e.speech_register NOT IN ('ALUS', 'KASAR')"
        }

        val sql = """
            SELECT e.entry_id, e.original_headword, e.display_headword, e.clean_meaning,
                   e.dialect_label, e.regional_label, e.speech_register, e.word_class,
                   e.example_sentence, e.example_translation, e.source_title, e.source_page,
                   e.validation_status, e.phonetic_note, e.source_id, e.extraction_quality,
                   e.printed_page, e.pdf_page, e.is_unmapped, e.pos_code,
                   m.mapping_basis, m.is_dialect_specific, m.theme_tag, e.entry_origin,
                   COALESCE(m.classification_origin, 'SOURCE_ORIGINAL') AS classification_origin
            FROM entry_pathway_mappings m
            INNER JOIN entry_search_index e ON e.entry_id = m.entry_id
            WHERE m.pathway_id = ?
              AND m.learning_eligible = 1
              AND e.is_unmapped = 0
              $extraRegisterClause
            ORDER BY
              CASE WHEN COALESCE(m.classification_origin, 'SOURCE_ORIGINAL') = 'SOURCE_ORIGINAL' THEN 0 ELSE 1 END ASC,
              CASE WHEN e.entry_origin = 'CURATED' THEN 0 ELSE 1 END ASC,
              m.is_dialect_specific DESC,
              m.difficulty_tier ASC,
              e.display_headword ASC
        """.trimIndent()

        val results = mutableListOf<DictionaryEntry>()
        db.rawQuery(sql, arrayOf(pathwayId)).use { c ->
            while (c.moveToNext()) {
                results.add(readEntryFromLearningCursor(c, pathwayId))
            }
        }
        return results
    }

    /**
     * Indexed, parameterized, paginated search across all 14,360+ entries in the Big Dictionary.
     */
    fun searchEntries(
        query: String = "",
        direction: SearchDirection = SearchDirection.ALL,
        pathwayId: String? = null,
        unmappedOnly: Boolean = false,
        register: SpeechRegister? = null,
        posCode: String? = null,
        sourceId: String? = null,
        validationFilter: String? = null,
        audioEntryIdsOnly: Set<String>? = null,
        limit: Int = 80,
        offset: Int = 0
    ): DictionarySearchResult {
        val db = getReadableDb()
        val whereClauses = mutableListOf<String>()
        val args = mutableListOf<String>()

        val cleanedQuery = query.trim().lowercase()
        val dotFreeQuery = cleanedQuery
            .replace(".", "")
            .replace("'", "")
            .replace("^", "")
            .replace("*", "")

        if (cleanedQuery.isNotEmpty()) {
            val likeRaw = "%$cleanedQuery%"
            val likeClean = "%$dotFreeQuery%"
            when (direction) {
                SearchDirection.SASAK_TO_INDO -> {
                    whereClauses.add("(e.clean_headword_search LIKE ? OR lower(e.original_headword) LIKE ? OR lower(e.example_sentence) LIKE ?)")
                    args.add(likeClean)
                    args.add(likeRaw)
                    args.add(likeRaw)
                }
                SearchDirection.INDO_TO_SASAK -> {
                    whereClauses.add("(e.meaning_search LIKE ? OR lower(e.example_translation) LIKE ?)")
                    args.add(likeRaw)
                    args.add(likeRaw)
                }
                SearchDirection.ALL -> {
                    whereClauses.add(
                        "(e.clean_headword_search LIKE ? OR lower(e.original_headword) LIKE ? OR e.meaning_search LIKE ? OR lower(e.regional_label) LIKE ? OR lower(e.dialect_label) LIKE ?)"
                    )
                    args.add(likeClean)
                    args.add(likeRaw)
                    args.add(likeRaw)
                    args.add(likeRaw)
                    args.add(likeRaw)
                }
            }
        }

        if (unmappedOnly) {
            whereClauses.add("e.is_unmapped = 1")
        } else if (!pathwayId.isNullOrBlank()) {
            whereClauses.add("EXISTS (SELECT 1 FROM entry_pathway_mappings pm WHERE pm.entry_id = e.entry_id AND pm.pathway_id = ?)")
            args.add(pathwayId)
        }

        if (register != null) {
            whereClauses.add("e.speech_register = ?")
            args.add(register.name)
        }

        if (!posCode.isNullOrBlank()) {
            whereClauses.add("e.pos_code = ?")
            args.add(posCode)
        }

        if (!sourceId.isNullOrBlank()) {
            whereClauses.add("e.source_id = ?")
            args.add(sourceId)
        }

        if (!validationFilter.isNullOrBlank()) {
            when (validationFilter) {
                "VERIFIED" -> whereClauses.add("e.validation_status = 'VERIFIED'")
                "CANDIDATE_EXTRACT" -> whereClauses.add("e.extraction_quality = 'CANDIDATE_EXTRACT'")
                "REVIEW_REQUIRED" -> whereClauses.add("e.extraction_quality = 'REVIEW_REQUIRED'")
                "NEEDS_VERIFICATION" -> whereClauses.add("e.validation_status = 'NEEDS_VERIFICATION'")
            }
        }

        if (audioEntryIdsOnly != null) {
            if (audioEntryIdsOnly.isEmpty()) {
                return DictionarySearchResult(entries = emptyList(), totalMatches = 0, hasMore = false)
            }
            val placeholders = audioEntryIdsOnly.joinToString(",") { "?" }
            whereClauses.add("e.entry_id IN ($placeholders)")
            args.addAll(audioEntryIdsOnly)
        }

        val whereSql = if (whereClauses.isEmpty()) "" else "WHERE " + whereClauses.joinToString(" AND ")

        val countSql = "SELECT COUNT(*) FROM entry_search_index e $whereSql"
        val totalMatches = querySingleInt(db, countSql, args.toTypedArray())

        // Rank exact / prefix matches + verified curated entries first when searching
        val orderSql = if (dotFreeQuery.isNotEmpty()) {
            """
            ORDER BY
              CASE
                WHEN e.clean_headword_search = ? THEN 0
                WHEN e.clean_headword_search LIKE ? THEN 1
                WHEN e.entry_origin = 'CURATED' THEN 2
                ELSE 3
              END ASC,
              CASE WHEN e.validation_status = 'VERIFIED' THEN 0 ELSE 1 END ASC,
              e.display_headword ASC
            """.trimIndent()
        } else {
            """
            ORDER BY
              CASE WHEN e.entry_origin = 'CURATED' THEN 0 ELSE 1 END ASC,
              CASE WHEN e.is_unmapped = 0 THEN 0 ELSE 1 END ASC,
              e.display_headword ASC
            """.trimIndent()
        }

        val queryArgs = mutableListOf<String>().apply {
            addAll(args)
            if (dotFreeQuery.isNotEmpty()) {
                add(dotFreeQuery)
                add("$dotFreeQuery%")
            }
            add(limit.toString())
            add(offset.toString())
        }

        val selectSql = """
            SELECT e.entry_id, e.original_headword, e.display_headword, e.clean_meaning,
                   e.dialect_label, e.regional_label, e.speech_register, e.word_class,
                   e.example_sentence, e.example_translation, e.source_title, e.source_page,
                   e.validation_status, e.phonetic_note, e.source_id, e.extraction_quality,
                   e.printed_page, e.pdf_page, e.is_unmapped, e.pos_code,
                   COALESCE(NULLIF(e.raw_entry_text, ''), d.raw_entry_text, '') AS full_raw_text,
                   (SELECT GROUP_CONCAT(pm2.pathway_id, ',') FROM entry_pathway_mappings pm2 WHERE pm2.entry_id = e.entry_id) AS mapped_pathways,
                   (SELECT CASE
                        WHEN EXISTS (SELECT 1 FROM entry_pathway_mappings pm3 WHERE pm3.entry_id = e.entry_id AND COALESCE(pm3.classification_origin, 'SOURCE_ORIGINAL') = 'SOURCE_ORIGINAL') THEN 'SOURCE_ORIGINAL'
                        WHEN EXISTS (SELECT 1 FROM entry_pathway_mappings pm3 WHERE pm3.entry_id = e.entry_id AND pm3.classification_origin = 'PROVISIONAL_HEURISTIC') THEN 'PROVISIONAL_HEURISTIC'
                        ELSE 'UNMAPPED'
                    END) AS classification_origin
            FROM entry_search_index e
            LEFT JOIN dictionary_entries d ON d.entry_id = e.entry_id
            $whereSql
            $orderSql
            LIMIT ? OFFSET ?
        """.trimIndent()

        val items = mutableListOf<DictionaryEntry>()
        db.rawQuery(selectSql, queryArgs.toTypedArray()).use { c ->
            while (c.moveToNext()) {
                items.add(readEntryFromSearchCursor(c))
            }
        }

        return DictionarySearchResult(
            entries = items,
            totalMatches = totalMatches,
            hasMore = offset + items.size < totalMatches
        )
    }

    /**
     * Fetches full details (including raw dictionary text and all pathway mappings) for specific IDs.
     */
    fun getEntriesByIds(entryIds: List<String>): Map<String, DictionaryEntry> {
        val uniqueIds = entryIds.filter { it.isNotBlank() }.distinct()
        if (uniqueIds.isEmpty()) return emptyMap()
        val db = getReadableDb()
        val results = mutableMapOf<String, DictionaryEntry>()
        // Chunk by 400 to stay safely below SQLite bind-parameter limit
        uniqueIds.chunked(400).forEach { chunk ->
            val placeholders = chunk.joinToString(",") { "?" }
            val sql = """
                SELECT e.entry_id, e.original_headword, e.display_headword, e.clean_meaning,
                       e.dialect_label, e.regional_label, e.speech_register, e.word_class,
                       e.example_sentence, e.example_translation, e.source_title, e.source_page,
                       e.validation_status, e.phonetic_note, e.source_id, e.extraction_quality,
                       e.printed_page, e.pdf_page, e.is_unmapped, e.pos_code,
                       COALESCE(NULLIF(e.raw_entry_text, ''), d.raw_entry_text, '') AS full_raw_text,
                       (SELECT GROUP_CONCAT(pm2.pathway_id, ',') FROM entry_pathway_mappings pm2 WHERE pm2.entry_id = e.entry_id) AS mapped_pathways,
                       (SELECT CASE
                            WHEN EXISTS (SELECT 1 FROM entry_pathway_mappings pm3 WHERE pm3.entry_id = e.entry_id AND COALESCE(pm3.classification_origin, 'SOURCE_ORIGINAL') = 'SOURCE_ORIGINAL') THEN 'SOURCE_ORIGINAL'
                            WHEN EXISTS (SELECT 1 FROM entry_pathway_mappings pm3 WHERE pm3.entry_id = e.entry_id AND pm3.classification_origin = 'PROVISIONAL_HEURISTIC') THEN 'PROVISIONAL_HEURISTIC'
                            ELSE 'UNMAPPED'
                        END) AS classification_origin
                FROM entry_search_index e
                LEFT JOIN dictionary_entries d ON d.entry_id = e.entry_id
                WHERE e.entry_id IN ($placeholders)
            """.trimIndent()
            db.rawQuery(sql, chunk.toTypedArray()).use { c ->
                while (c.moveToNext()) {
                    val entry = readEntryFromSearchCursor(c)
                    results[entry.entryId] = entry
                }
            }
        }
        return results
    }

    private fun readEntryFromLearningCursor(c: Cursor, pathwayId: String): DictionaryEntry {
        return DictionaryEntry(
            entryId = c.getString(0).orEmpty(),
            originalVocabulary = c.getString(1).orEmpty(),
            normalizedDisplayForm = c.getString(2).orEmpty(),
            indonesianMeaning = c.getString(3).orEmpty(),
            dialectOrSubdialectLabel = c.getString(4).orEmpty(),
            regionalLabel = c.getString(5).orEmpty(),
            speechRegister = parseRegister(c.getString(6)),
            wordClass = c.getString(7).orEmpty(),
            exampleSentence = c.getString(8).orEmpty(),
            exampleTranslation = c.getString(9).orEmpty(),
            sourceDocument = c.getString(10).orEmpty(),
            sourcePage = c.getString(11).orEmpty(),
            validationStatus = parseValidation(c.getString(12)),
            pathwayIds = listOf(pathwayId),
            pronunciationNote = c.getString(13).orEmpty(),
            sourceId = c.getString(14).orEmpty(),
            extractionQuality = c.getString(15).orEmpty(),
            printedPage = if (c.isNull(16)) null else c.getInt(16),
            pdfPage = if (c.isNull(17)) null else c.getInt(17),
            isUnmapped = c.getInt(18) == 1,
            posCode = c.getString(19).orEmpty(),
            mappingBasis = c.getString(20).orEmpty(),
            isDialectSpecific = c.getInt(21) == 1,
            themeTag = c.getString(22).orEmpty(),
            classificationOrigin = c.getString(24).orEmpty().ifBlank { "SOURCE_ORIGINAL" }
        )
    }

    private fun readEntryFromSearchCursor(c: Cursor): DictionaryEntry {
        val pathwaysCsv = c.getString(21).orEmpty()
        return DictionaryEntry(
            entryId = c.getString(0).orEmpty(),
            originalVocabulary = c.getString(1).orEmpty(),
            normalizedDisplayForm = c.getString(2).orEmpty(),
            indonesianMeaning = c.getString(3).orEmpty(),
            dialectOrSubdialectLabel = c.getString(4).orEmpty(),
            regionalLabel = c.getString(5).orEmpty(),
            speechRegister = parseRegister(c.getString(6)),
            wordClass = c.getString(7).orEmpty(),
            exampleSentence = c.getString(8).orEmpty(),
            exampleTranslation = c.getString(9).orEmpty(),
            sourceDocument = c.getString(10).orEmpty(),
            sourcePage = c.getString(11).orEmpty(),
            validationStatus = parseValidation(c.getString(12)),
            pathwayIds = pathwaysCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
            pronunciationNote = c.getString(13).orEmpty(),
            sourceId = c.getString(14).orEmpty(),
            extractionQuality = c.getString(15).orEmpty(),
            printedPage = if (c.isNull(16)) null else c.getInt(16),
            pdfPage = if (c.isNull(17)) null else c.getInt(17),
            isUnmapped = c.getInt(18) == 1,
            posCode = c.getString(19).orEmpty(),
            rawEntryText = c.getString(20).orEmpty(),
            classificationOrigin = c.getString(22).orEmpty().ifBlank { "UNMAPPED" }
        )
    }

    private fun querySingleInt(db: SQLiteDatabase, sql: String, args: Array<String>? = null): Int {
        db.rawQuery(sql, args).use { c ->
            return if (c.moveToFirst()) c.getInt(0) else 0
        }
    }

    private fun parseRegister(raw: String?): SpeechRegister {
        return SpeechRegister.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
            ?: SpeechRegister.UMUM
    }

    private fun parseValidation(raw: String?): ValidationStatus {
        return ValidationStatus.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
            ?: ValidationStatus.NEEDS_VERIFICATION
    }

    companion object {
        private const val ASSET_PATH = "databases/salingo_dictionary.sqlite"
        private const val INSTALLED_DB_NAME = "salingo_dictionary_v3.sqlite"

        @Volatile
        private var INSTANCE: BigDictionaryDatabase? = null

        fun getInstance(context: Context): BigDictionaryDatabase {
            return INSTANCE ?: synchronized(this) {
                val appContext = context.applicationContext
                INSTANCE ?: BigDictionaryDatabase {
                    ensureAssetCopied(appContext)
                }.also { INSTANCE = it }
            }
        }

        /**
         * Opens an existing SQLite file directly (primarily for local Robolectric/JVM tests).
         */
        fun openFile(file: File): BigDictionaryDatabase {
            return BigDictionaryDatabase { file }
        }

        private fun ensureAssetCopied(context: Context): File {
            // Remove older v2 copy if present so updated dialect isolation schema is used immediately
            context.getDatabasePath("salingo_dictionary_v2.sqlite").let { oldFile ->
                if (oldFile.exists()) oldFile.delete()
            }
            val targetFile = context.getDatabasePath(INSTALLED_DB_NAME)
            if (targetFile.exists() && targetFile.length() > 1_000_000L) {
                return targetFile
            }
            targetFile.parentFile?.mkdirs()
            val tempFile = File(targetFile.parentFile, "$INSTALLED_DB_NAME.tmp")
            context.assets.open(ASSET_PATH).use { input ->
                FileOutputStream(tempFile).use { output ->
                    input.copyTo(output, bufferSize = 32 * 1024)
                    output.flush()
                }
            }
            if (targetFile.exists()) {
                targetFile.delete()
            }
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }
            return targetFile
        }
    }
}
