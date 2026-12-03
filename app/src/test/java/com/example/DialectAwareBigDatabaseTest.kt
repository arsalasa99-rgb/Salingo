package com.example

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.audio.audio_metadata.AudioAsset
import com.example.audio.audio_metadata.AudioValidationStatus
import com.example.audio.audio_repository.AudioRepository
import com.example.data.linguistic.CurriculumCatalog
import com.example.data.linguistic.DialectAwareLearningEngine
import com.example.data.linguistic.SasakLinguisticCatalog
import com.example.data.local.BigDictionaryDatabase
import com.example.data.local.SalingoDatabase
import com.example.data.local.UserPreferencesStore
import com.example.data.model.ExerciseFormat
import com.example.data.model.SearchDirection
import com.example.data.model.SpeechRegister
import com.example.data.model.VocabularyMasteryRecord
import com.example.data.repository.SalingoRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Comprehensive Robolectric verification suite testing SALINGO's Big Database integration
 * (`salingo_dictionary.sqlite`, 14,280 raw entries + curated verified records) and the
 * Dialect-Aware Learning & Challenge Engine across all 6 active pathways completely offline.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DialectAwareBigDatabaseTest {

    private lateinit var bigDb: BigDictionaryDatabase
    private lateinit var roomDb: SalingoDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        // Locate bundled SQLite asset directly from source tree or Robolectric assets
        val assetFile = listOf(
            File("src/main/assets/databases/salingo_dictionary.sqlite"),
            File("app/src/main/assets/databases/salingo_dictionary.sqlite")
        ).firstOrNull { it.exists() }
        bigDb = if (assetFile != null) {
            BigDictionaryDatabase.openFile(assetFile)
        } else {
            BigDictionaryDatabase.getInstance(context)
        }
        roomDb = Room.inMemoryDatabaseBuilder(context, SalingoDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        bigDb.close()
        roomDb.close()
    }

    @Test
    fun `1_big_database_preserves_all_14280_raw_entries_and_isolates_unmapped_entries`() {
        val stats = bigDb.getCorpusStats()
        assertEquals("Original 14,280 raw entries must be preserved intact", 14_280, stats.rawBigDbEntries)
        assertTrue("Total indexed entries must include raw + curated", stats.totalIndexedEntries >= 14_360)
        assertTrue("Unmapped general dictionary entries must stay explicitly unmapped", stats.unmappedEntries > 13_000)

        // Verify unmapped entries NEVER leak into ANY of the 6 active learning pathways
        val allSixPathways = listOf(
            SasakLinguisticCatalog.PATHWAY_NGENO_NGENE,
            SasakLinguisticCatalog.PATHWAY_MENO_MENE,
            SasakLinguisticCatalog.PATHWAY_NGETO_NGETE,
            SasakLinguisticCatalog.PATHWAY_KUTO_KUTE,
            SasakLinguisticCatalog.PATHWAY_MERIAQ_MERIKU,
            SasakLinguisticCatalog.PATHWAY_BASA_ALUS
        )
        allSixPathways.forEach { pid ->
            val pool = bigDb.getLearningEntriesForPathway(pid)
            assertTrue("Pathway $pid must load real database entries", pool.isNotEmpty())
            assertTrue("Unmapped entries must NEVER appear in $pid learning pool", pool.none { it.isUnmapped })
        }
    }

    @Test
    fun `2_ngeno_ngene_and_meno_mene_produce_distinct_dialect_aware_curricula`() {
        val ngenoPool = bigDb.getLearningEntriesForPathway(SasakLinguisticCatalog.PATHWAY_NGENO_NGENE)
        val menoPool = bigDb.getLearningEntriesForPathway(SasakLinguisticCatalog.PATHWAY_MENO_MENE)

        // Ngeno-Ngene must include authentic Kecamatan Selong 2025 entries directly from Big DB
        assertTrue("Ngeno-Ngene must include KAMUS_2025_SELONG entries", ngenoPool.any { it.sourceId == "KAMUS_2025_SELONG" })
        // Meno-Mene must NOT pull Selong-only (Ngeno-Ngene) raw Big DB entries
        assertTrue("Meno-Mene must NOT pull raw Selong-only entries", menoPool.none { it.entryId.startsWith("KAMUS_2025_SELONG-") })

        val ngenoCurriculum = DialectAwareLearningEngine.buildCurriculum(SasakLinguisticCatalog.PATHWAY_NGENO_NGENE, ngenoPool)
        val menoCurriculum = DialectAwareLearningEngine.buildCurriculum(SasakLinguisticCatalog.PATHWAY_MENO_MENE, menoPool)

        val ngenoUnit1Ids = ngenoCurriculum.flatMap { it.units }.first { it.unitNumber == 1 }.vocabularyEntryIds
        val menoUnit1Ids = menoCurriculum.flatMap { it.units }.first { it.unitNumber == 1 }.vocabularyEntryIds
        assertNotEquals("Switching from Ngeno-Ngene to Meno-Mene must genuinely change unit vocabulary", ngenoUnit1Ids, menoUnit1Ids)
    }

    @Test
    fun `3_ngeto_ngete_kuto_kute_and_meriaq_meriku_load_mapped_data_and_flag_limited_coverage_honestly`() {
        val meriaqPool = bigDb.getLearningEntriesForPathway(SasakLinguisticCatalog.PATHWAY_MERIAQ_MERIKU)
        val ngetoPool = bigDb.getLearningEntriesForPathway(SasakLinguisticCatalog.PATHWAY_NGETO_NGETE)
        val kutoPool = bigDb.getLearningEntriesForPathway(SasakLinguisticCatalog.PATHWAY_KUTO_KUTE)

        // Meriaq-Meriku must surface Pujut/Sade attested non-ALUS form ('Meriaq'), while ALUS 'Kaji' stays strictly in Basa Sasak Alus
        assertTrue("Meriaq-Meriku must include 'Meriaq'", meriaqPool.any { it.normalizedDisplayForm.equals("Meriaq", ignoreCase = true) })
        val alusPool = bigDb.getLearningEntriesForPathway(SasakLinguisticCatalog.PATHWAY_BASA_ALUS)
        assertTrue("ALUS entry 'Kaji' must live in Basa Sasak Alus rather than leaking into regional Meriaq-Meriku", alusPool.any { it.normalizedDisplayForm.equals("Kaji", ignoreCase = true) })

        val meriaqCurriculum = DialectAwareLearningEngine.buildCurriculum(SasakLinguisticCatalog.PATHWAY_MERIAQ_MERIKU, meriaqPool)
        val ngetoCurriculum = DialectAwareLearningEngine.buildCurriculum(SasakLinguisticCatalog.PATHWAY_NGETO_NGETE, ngetoPool)
        val kutoCurriculum = DialectAwareLearningEngine.buildCurriculum(SasakLinguisticCatalog.PATHWAY_KUTO_KUTE, kutoPool)

        // Sparse dialects must transparently flag limited dialect-specific coverage rather than fabricating words
        assertTrue("Ngeto-Ngete should honestly flag limited dialect-specific coverage", ngetoCurriculum.flatMap { it.units }.any { it.isContentLimited })
        assertTrue("Kuto-Kute should honestly flag limited dialect-specific coverage", kutoCurriculum.flatMap { it.units }.any { it.isContentLimited })
        assertTrue("Meriaq-Meriku should honestly flag limited dialect-specific coverage", meriaqCurriculum.flatMap { it.units }.any { it.isContentLimited })
    }

    @Test
    fun `4_basa_sasak_alus_strictly_isolates_alus_register_without_mixing_biasa_or_kasar`() {
        val alusPool = bigDb.getLearningEntriesForPathway(SasakLinguisticCatalog.PATHWAY_BASA_ALUS)
        assertTrue("Basa Sasak Alus must load rich verified Alus corpus", alusPool.size >= 30)
        assertTrue(
            "EVERY entry in Basa Sasak Alus pool MUST be SpeechRegister.ALUS",
            alusPool.all { it.speechRegister == SpeechRegister.ALUS }
        )
        assertTrue(
            "Basa Sasak Alus must NEVER contain BIASA or KASAR entries",
            alusPool.none { it.speechRegister == SpeechRegister.BIASA || it.speechRegister == SpeechRegister.KASAR }
        )

        val alusCurriculum = DialectAwareLearningEngine.buildCurriculum(SasakLinguisticCatalog.PATHWAY_BASA_ALUS, alusPool)
        // Section 3 (KRAMA) comes first for Basa Sasak Alus
        assertEquals("KRAMA", alusCurriculum.first().name)

        val alusEntryById = alusPool.associateBy { it.entryId }
        val activeAlusLevels = alusCurriculum.flatMap { it.units }.flatMap { it.levels }.filter { it.isContentValidated }
        assertTrue(activeAlusLevels.isNotEmpty())
        activeAlusLevels.flatMap { it.exercises }.forEach { q ->
            val srcEntry = alusEntryById[q.vocabularyEntryId]
            assertNotNull("Every Alus challenge must trace back to an Alus DB entry (${q.id})", srcEntry)
            assertEquals("Every Alus challenge entry must strictly be ALUS", SpeechRegister.ALUS, srcEntry?.speechRegister)
        }
    }

    @Test
    fun `5_all_generated_challenges_across_all_6_pathways_have_verifiable_non_ambiguous_answers`() {
        val pathways = listOf(
            SasakLinguisticCatalog.PATHWAY_NGENO_NGENE,
            SasakLinguisticCatalog.PATHWAY_MENO_MENE,
            SasakLinguisticCatalog.PATHWAY_NGETO_NGETE,
            SasakLinguisticCatalog.PATHWAY_KUTO_KUTE,
            SasakLinguisticCatalog.PATHWAY_MERIAQ_MERIKU,
            SasakLinguisticCatalog.PATHWAY_BASA_ALUS
        )
        pathways.forEach { pid ->
            val pool = bigDb.getLearningEntriesForPathway(pid)
            val sections = DialectAwareLearningEngine.buildCurriculum(pid, pool)
            val activeLevels = sections.flatMap { it.units }.flatMap { it.levels }.filter { it.isContentValidated }
            assertTrue("Pathway $pid must have active validated levels", activeLevels.isNotEmpty())

            activeLevels.forEach { lvl ->
                assertTrue("Level ${lvl.id} must have exercises", lvl.exercises.isNotEmpty())
                lvl.exercises.forEach { q ->
                    assertEquals(pid, q.pathwayId)
                    assertTrue("Question ${q.id} must reference a real DB entry", q.vocabularyEntryId.isNotBlank())
                    assertTrue("Question ${q.id} must include source provenance", q.sourceNote.isNotBlank())
                    when (q.format) {
                        ExerciseFormat.MULTIPLE_CHOICE,
                        ExerciseFormat.FILL_IN_BLANK,
                        ExerciseFormat.LISTENING -> {
                            assertTrue("MCQ ${q.id} must have >= 2 options", q.options.size >= 2)
                            assertTrue("Correct answer '${q.correctAnswer}' must exist in options ${q.options}", q.correctAnswer in q.options)
                            assertEquals(
                                "Distractors in ${q.id} must be unique with no duplicates",
                                q.options.size,
                                q.options.map { it.lowercase().trim() }.distinct().size
                            )
                        }
                        ExerciseFormat.MATCH_PAIRS -> {
                            assertTrue("Match pairs ${q.id} must have >= 3 pairs", q.matchPairs.size >= 3)
                            assertEquals(q.matchPairs.size, q.matchPairs.map { it.sasak.lowercase() }.distinct().size)
                            assertEquals(q.matchPairs.size, q.matchPairs.map { it.indonesian.lowercase() }.distinct().size)
                        }
                        ExerciseFormat.WORD_BANK -> {
                            assertTrue("Word bank ${q.id} must have tokens", q.wordBankTokens.size >= 3)
                            assertTrue("Word bank ${q.id} must have correct sentence", q.correctAnswer.isNotBlank())
                        }
                        ExerciseFormat.TRANSLATION -> {
                            assertTrue("Translation ${q.id} must have verifiable answer", q.correctAnswer.isNotBlank())
                        }
                    }
                }
            }
        }
    }

    @Test
    fun `6_audio_matching_enforces_strict_dialect_isolation_and_gates_listening_challenges`() {
        val menoOnlyAudio = AudioAsset(
            id = "aud_meno_01",
            title = "Inaq",
            fileName = "inaq_meno.mp3",
            storedFilePath = "/valid/inaq_meno.mp3",
            mimeType = "audio/mpeg",
            vocabularyEntryId = "ss_016",
            pathwayId = SasakLinguisticCatalog.PATHWAY_MENO_MENE,
            validationStatus = AudioValidationStatus.VERIFIED_NATIVE
        )
        val playable: (AudioAsset) -> Boolean = { it.storedFilePath.startsWith("/valid/") }

        // Must resolve for Meno-Mene
        assertNotNull(
            AudioRepository.resolveForVocabulary(
                assets = listOf(menoOnlyAudio),
                entryId = "ss_016",
                vocabDisplayForm = "Inaq",
                activePathwayId = SasakLinguisticCatalog.PATHWAY_MENO_MENE,
                isFilePlayable = playable
            )
        )
        // Must NEVER bleed into Ngeno-Ngene or Basa Sasak Alus
        assertNull(
            AudioRepository.resolveForVocabulary(
                assets = listOf(menoOnlyAudio),
                entryId = "ss_016",
                vocabDisplayForm = "Inaq",
                activePathwayId = SasakLinguisticCatalog.PATHWAY_NGENO_NGENE,
                isFilePlayable = playable
            )
        )
        assertNull(
            AudioRepository.resolveForExercise(
                assets = listOf(menoOnlyAudio),
                lessonId = "ngeno_ngene_l7",
                highlightText = "Inaq",
                correctAnswer = "ibu",
                vocabularyEntryId = "ss_016",
                activePathwayId = SasakLinguisticCatalog.PATHWAY_NGENO_NGENE,
                isFilePlayable = playable
            )
        )

        // Listening challenge appears in Meno-Mene Unit 2 when matching real audio exists, and NOT in Ngeno-Ngene
        val menoWithAudio = DialectAwareLearningEngine.buildCurriculum(
            pathwayId = SasakLinguisticCatalog.PATHWAY_MENO_MENE,
            pathwayEntries = bigDb.getLearningEntriesForPathway(SasakLinguisticCatalog.PATHWAY_MENO_MENE),
            audioAssets = listOf(menoOnlyAudio),
            isAudioPlayable = playable
        )
        val ngenoWithMenoAudio = DialectAwareLearningEngine.buildCurriculum(
            pathwayId = SasakLinguisticCatalog.PATHWAY_NGENO_NGENE,
            pathwayEntries = bigDb.getLearningEntriesForPathway(SasakLinguisticCatalog.PATHWAY_NGENO_NGENE),
            audioAssets = listOf(menoOnlyAudio),
            isAudioPlayable = playable
        )
        assertTrue(
            "Meno-Mene should generate a LISTENING question when matching real audio exists",
            menoWithAudio.flatMap { it.units }.flatMap { it.levels }.flatMap { it.exercises }
                .any { it.format == ExerciseFormat.LISTENING && it.vocabularyEntryId == "ss_016" }
        )
        assertFalse(
            "Ngeno-Ngene must NOT generate a LISTENING question using Meno-Mene audio",
            ngenoWithMenoAudio.flatMap { it.units }.flatMap { it.levels }.flatMap { it.exercises }
                .any { it.format == ExerciseFormat.LISTENING }
        )
    }

    @Test
    fun `7_missed_words_and_progress_are_stored_independently_per_pathway_and_surfaced_in_review`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val repo = SalingoRepository(
            progressDao = roomDb.pathwayProgressDao(),
            historyDao = roomDb.learningHistoryDao(),
            dictionaryDao = roomDb.dictionaryDao(),
            masteryDao = roomDb.vocabularyMasteryDao(),
            bigDictionaryDb = bigDb,
            prefsStore = UserPreferencesStore(context),
            firestoreSync = null
        )

        // Complete Level 1 in Ngeno-Ngene only
        val ngenoSections = CurriculumCatalog.buildCurriculumForPathway(
            pathwayId = SasakLinguisticCatalog.PATHWAY_NGENO_NGENE,
            databaseEntries = repo.getLearningEntriesForPathway(SasakLinguisticCatalog.PATHWAY_NGENO_NGENE)
        )
        val ngenoLevel1 = ngenoSections.first().units.first().levels.first()
        repo.recordLessonCompletion(
            pathwayId = SasakLinguisticCatalog.PATHWAY_NGENO_NGENE,
            level = ngenoLevel1,
            correctCount = 3,
            totalCount = 4,
            activeCurriculum = ngenoSections,
            todayDateIso = "2026-12-02"
        )

        // Record a missed word in Meno-Mene ONLY
        repo.recordVocabularyAnswer(
            pathwayId = SasakLinguisticCatalog.PATHWAY_MENO_MENE,
            entryId = "ss_004",
            isCorrect = false
        )

        val progressMap = repo.allPathwayProgress.first()
        assertTrue(ngenoLevel1.id in progressMap[SasakLinguisticCatalog.PATHWAY_NGENO_NGENE]?.completedLevelIds.orEmpty())
        assertNull("Meno-Mene progress must stay independent of Ngeno-Ngene", progressMap[SasakLinguisticCatalog.PATHWAY_MENO_MENE])

        // Missed word in Meno-Mene must surface as isReviewItem = true in Meno-Mene DUMBBELL_REVIEW
        val masteryList = repo.allVocabularyMastery.first()
        assertTrue(masteryList.any { it.pathwayId == SasakLinguisticCatalog.PATHWAY_MENO_MENE && it.entryId == "ss_004" && it.needsReview })

        val menoWithReview = DialectAwareLearningEngine.buildCurriculum(
            pathwayId = SasakLinguisticCatalog.PATHWAY_MENO_MENE,
            pathwayEntries = repo.getLearningEntriesForPathway(SasakLinguisticCatalog.PATHWAY_MENO_MENE),
            masteryRecords = masteryList
        )
        val reviewLevel = menoWithReview.first().units.first().levels[1]
        assertTrue(
            "Missed word ss_004 must be surfaced as a review challenge in DUMBBELL_REVIEW",
            reviewLevel.exercises.any { it.vocabularyEntryId == "ss_004" && it.isReviewItem }
        )
    }

    @Test
    fun `8_dictionary_search_and_multi_filters_work_fast_and_accurately_across_14360_entries_offline`() {
        // Dot-stripped search finds 2017 syllabified entries like "la.lo" and "bang.ket"
        val laloRes = bigDb.searchEntries(query = "lalo", direction = SearchDirection.SASAK_TO_INDO)
        assertTrue("Searching 'lalo' must find matches across 2017/2025/curated", laloRes.totalMatches >= 3)
        assertTrue(laloRes.entries.any { it.sourceId == "KAMUS_2017_KANTOR_BAHASA_NTB" })
        assertTrue(laloRes.entries.any { it.sourceId == "KAMUS_2025_SELONG" })

        // Indonesian-to-Sasak search
        val rumahRes = bigDb.searchEntries(query = "rumah", direction = SearchDirection.INDO_TO_SASAK)
        assertTrue("Searching 'rumah' must return Sasak translations", rumahRes.totalMatches > 0)

        // Source filter: KAMUS_2025_SELONG
        val selongRes = bigDb.searchEntries(sourceId = "KAMUS_2025_SELONG", limit = 40)
        assertTrue("Selong 2025 source filter must return 929+ entries", selongRes.totalMatches >= 929)
        assertTrue(selongRes.hasMore)
        assertTrue(selongRes.entries.all { it.sourceId == "KAMUS_2025_SELONG" })

        // Unmapped filter returns strictly unmapped entries
        val unmappedRes = bigDb.searchEntries(unmappedOnly = true, limit = 25)
        assertTrue(unmappedRes.totalMatches > 13_000)
        assertTrue(unmappedRes.entries.all { it.isUnmapped })

        // Register filter: KASAR returns genuine Kamus 2017 ksr entries
        val kasarRes = bigDb.searchEntries(register = SpeechRegister.KASAR, limit = 25)
        assertTrue("KASAR filter must return Kamus 2017 ksr entries", kasarRes.totalMatches >= 20)
        assertTrue(kasarRes.entries.all { it.speechRegister == SpeechRegister.KASAR })

        // Register filter + Basa Sasak Alus pathway
        val alusRes = bigDb.searchEntries(
            pathwayId = SasakLinguisticCatalog.PATHWAY_BASA_ALUS,
            register = SpeechRegister.ALUS
        )
        assertTrue(alusRes.totalMatches >= 30)
        assertTrue(alusRes.entries.all { it.speechRegister == SpeechRegister.ALUS })
    }

    @Test
    fun `9_five_regional_dialects_strictly_exclude_alus_and_kasar_and_preserve_classification_origin`() {
        val regionalPathways = listOf(
            SasakLinguisticCatalog.PATHWAY_NGENO_NGENE,
            SasakLinguisticCatalog.PATHWAY_MENO_MENE,
            SasakLinguisticCatalog.PATHWAY_NGETO_NGETE,
            SasakLinguisticCatalog.PATHWAY_KUTO_KUTE,
            SasakLinguisticCatalog.PATHWAY_MERIAQ_MERIKU
        )

        regionalPathways.forEach { pid ->
            val pool = bigDb.getLearningEntriesForPathway(pid)
            assertTrue("Regional pathway $pid must have non-empty learning pool", pool.isNotEmpty())
            assertTrue(
                "Regional pathway $pid MUST contain ZERO ALUS entries",
                pool.none { it.speechRegister == SpeechRegister.ALUS }
            )
            assertTrue(
                "Regional pathway $pid MUST contain ZERO KASAR entries",
                pool.none { it.speechRegister == SpeechRegister.KASAR }
            )
            assertTrue(
                "Every entry in $pid must declare SOURCE_ORIGINAL or PROVISIONAL_HEURISTIC",
                pool.all { it.classificationOrigin == "SOURCE_ORIGINAL" || it.classificationOrigin == "PROVISIONAL_HEURISTIC" }
            )

            // Verify generated challenges across ALL active levels also strictly exclude ALUS/KASAR
            val entryById = pool.associateBy { it.entryId }
            val sections = DialectAwareLearningEngine.buildCurriculum(pid, pool)
            val allQuestions = sections
                .flatMap { it.units }
                .flatMap { it.levels }
                .filter { it.isContentValidated }
                .flatMap { it.exercises }
            assertTrue("Regional pathway $pid must generate active challenges", allQuestions.isNotEmpty())
            allQuestions.forEach { q ->
                val src = entryById[q.vocabularyEntryId]
                assertNotNull("Question ${q.id} in $pid must trace to regional pool", src)
                assertNotEquals("Question ${q.id} in $pid must NOT use ALUS", SpeechRegister.ALUS, src?.speechRegister)
                assertNotEquals("Question ${q.id} in $pid must NOT use KASAR", SpeechRegister.KASAR, src?.speechRegister)
            }
        }
    }

    @Test
    fun `10_edit_profile_validates_and_persists_while_logout_preserves_all_progress_and_streak`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val repo = SalingoRepository(
            progressDao = roomDb.pathwayProgressDao(),
            historyDao = roomDb.learningHistoryDao(),
            dictionaryDao = roomDb.dictionaryDao(),
            masteryDao = roomDb.vocabularyMasteryDao(),
            bigDictionaryDb = bigDb,
            prefsStore = UserPreferencesStore(context),
            firestoreSync = null
        )

        // Onboarding & pathway setup
        repo.completeOnboarding(displayName = "Lalu Awal", localEmail = "awal@salingo.id", isGuest = false)
        repo.selectPathway(SasakLinguisticCatalog.PATHWAY_NGENO_NGENE)

        // Validation failures
        assertTrue(repo.updateProfile("A", "awal@salingo.id", 10).isFailure)
        assertTrue(repo.updateProfile("Lalu Valid", "bukan-email", 10).isFailure)
        assertTrue(repo.updateProfile("Lalu Valid", "valid@salingo.id", 2).isFailure)

        // Valid Edit Profile update
        val updateResult = repo.updateProfile("Baiq Lestari", "lestari@lombok.id", 15)
        assertTrue("Valid profile update must succeed", updateResult.isSuccess)

        // Record real learning activity, streak, and vocabulary mastery
        val sections = CurriculumCatalog.buildCurriculumForPathway(
            pathwayId = SasakLinguisticCatalog.PATHWAY_NGENO_NGENE,
            databaseEntries = repo.getLearningEntriesForPathway(SasakLinguisticCatalog.PATHWAY_NGENO_NGENE)
        )
        val firstLevel = sections.first().units.first().levels.first()
        val streakAfterLesson = repo.recordLessonCompletion(
            pathwayId = SasakLinguisticCatalog.PATHWAY_NGENO_NGENE,
            level = firstLevel,
            correctCount = 4,
            totalCount = 4,
            activeCurriculum = sections,
            todayDateIso = "2026-12-03"
        )
        assertTrue(streakAfterLesson.currentStreak >= 1)
        repo.recordVocabularyAnswer(SasakLinguisticCatalog.PATHWAY_NGENO_NGENE, "ss_001", isCorrect = true)

        // Perform real session logout
        repo.logoutSession()

        // Verify signed-out state while 100% of user profile, progress, history, mastery, and streak are preserved
        val prefsAfterLogout = repo.userPrefs.first()
        assertTrue("Logout must mark session as signed out", prefsAfterLogout.isSignedOutSession)
        assertEquals("Baiq Lestari", prefsAfterLogout.displayName)
        assertEquals("lestari@lombok.id", prefsAfterLogout.localEmail)
        assertEquals(15, prefsAfterLogout.dailyGoalMinutes)
        assertTrue("Selected pathway must remain preserved after logout", prefsAfterLogout.hasSelectedPathway)
        assertEquals(streakAfterLesson.currentStreak, prefsAfterLogout.streak.currentStreak)

        val progressAfterLogout = repo.allPathwayProgress.first()
        assertTrue(
            "Completed level MUST remain intact after logout",
            firstLevel.id in progressAfterLogout[SasakLinguisticCatalog.PATHWAY_NGENO_NGENE]?.completedLevelIds.orEmpty()
        )
        assertTrue("Learning history MUST remain intact after logout", repo.recentHistory.first().isNotEmpty())
        assertTrue("Vocabulary mastery MUST remain intact after logout", repo.allVocabularyMastery.first().isNotEmpty())
    }
}
