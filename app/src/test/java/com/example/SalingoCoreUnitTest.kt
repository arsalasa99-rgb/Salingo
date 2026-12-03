package com.example

import com.example.audio.audio_metadata.AudioAsset
import com.example.audio.audio_metadata.AudioPlaybackSpeed
import com.example.audio.audio_metadata.AudioValidationStatus
import com.example.audio.audio_metadata.SupportedAudioFormats
import com.example.audio.audio_repository.AudioRepository
import com.example.audio.audio_settings.AudioSettingsState
import com.example.data.linguistic.CurriculumCatalog
import com.example.data.linguistic.DictionaryImportExport
import com.example.data.linguistic.SasakLinguisticCatalog
import com.example.data.model.ExerciseFormat
import com.example.data.model.PathwayCategory
import com.example.data.model.StreakInfo
import com.example.data.model.ValidationStatus
import com.example.data.repository.SalingoRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SalingoCoreUnitTest {

    @Test
    fun `seven learning pathways preserve dialect vs speech register classification`() {
        val pathways = SasakLinguisticCatalog.learningPathways
        assertEquals(7, pathways.size)

        val sixth = pathways[5]
        assertEquals(SasakLinguisticCatalog.PATHWAY_LAINNYA, sixth.id)
        assertEquals(PathwayCategory.UNMAPPED_PLACEHOLDER, sixth.category)
        assertTrue(sixth.name.contains("Variasi Sasak Lainnya"))
        assertTrue(sixth.name.contains("Dalam Pemetaan"))
        assertFalse(sixth.isSelectable)

        val seventh = pathways[6]
        assertEquals(SasakLinguisticCatalog.PATHWAY_BASA_ALUS, seventh.id)
        assertEquals(PathwayCategory.SPEECH_REGISTER, seventh.category)
        assertTrue(seventh.isSelectable)
    }

    @Test
    fun `curriculum has 3 sections, 12 units, 48 levels and validated exercises`() {
        val sections = CurriculumCatalog.buildCurriculumForPathway(SasakLinguisticCatalog.PATHWAY_NGENO_NGENE)
        assertEquals(3, sections.size)
        assertEquals(listOf("TUNAS", "BEBALE", "KRAMA"), sections.map { it.name })

        val units = sections.flatMap { it.units }
        assertEquals(12, units.size)

        val levels = units.flatMap { it.levels }
        assertEquals(48, levels.size)

        // Active levels have verified exercises with traceable entry IDs
        val firstLevel = levels.first()
        assertTrue(firstLevel.isContentValidated)
        assertTrue(firstLevel.exercises.size >= 3)
        assertTrue(firstLevel.exercises.all { it.vocabularyEntryId.isNotBlank() && it.pathwayId == SasakLinguisticCatalog.PATHWAY_NGENO_NGENE })

        // Without uploaded real audio assets, LISTENING challenges are never fabricated
        val formatsWithoutAudio = levels.filter { it.isContentValidated }
            .flatMap { it.exercises }
            .map { it.format }
            .toSet()
        assertTrue(ExerciseFormat.MULTIPLE_CHOICE in formatsWithoutAudio)
        assertTrue(ExerciseFormat.MATCH_PAIRS in formatsWithoutAudio)
        assertTrue(ExerciseFormat.WORD_BANK in formatsWithoutAudio)
        assertTrue(ExerciseFormat.FILL_IN_BLANK in formatsWithoutAudio)
        assertTrue(ExerciseFormat.TRANSLATION in formatsWithoutAudio)
        assertFalse(ExerciseFormat.LISTENING in formatsWithoutAudio)

        // Any unvalidated units must have zero fabricated exercises
        units.filter { !it.isContentValidated }.flatMap { it.levels }.forEach { lvl ->
            assertFalse(lvl.isContentValidated)
            assertTrue(lvl.exercises.isEmpty())
        }
    }

    @Test
    fun `streak calculation increments on consecutive days and preserves longest streak`() {
        val day1 = SalingoRepository.computeUpdatedStreak(StreakInfo(), "2026-12-01")
        assertEquals(1, day1.currentStreak)
        assertEquals(1, day1.longestStreak)
        assertEquals("2026-12-01", day1.lastActivityDate)

        // Same day completion should not double-increment
        val sameDay = SalingoRepository.computeUpdatedStreak(day1, "2026-12-01")
        assertEquals(1, sameDay.currentStreak)
        assertEquals(1, sameDay.longestStreak)

        // Next calendar day increments streak
        val day2 = SalingoRepository.computeUpdatedStreak(sameDay, "2026-12-02")
        assertEquals(2, day2.currentStreak)
        assertEquals(2, day2.longestStreak)

        // Skipping a day resets current streak to 1 but keeps longestStreak = 2
        val afterGap = SalingoRepository.computeUpdatedStreak(day2, "2026-12-05")
        assertEquals(1, afterGap.currentStreak)
        assertEquals(2, afterGap.longestStreak)
    }

    @Test
    fun `dictionary CSV importer flags incomplete records for manual verification`() {
        val csv = """
            entryId,originalVocabulary,normalizedDisplayForm,indonesianMeaning,dialectLabel,regionalLabel,speechRegister,wordClass,exampleSentence,exampleTranslation,sourceDocument,sourcePage
            test_1,bale,Bale,rumah,Umum,Selong,Umum,n,Bale tiang solah,Rumah saya bagus,Kamus Selong 2025,Hal. 4
            test_2,kelaq,Kelaq,sayur
        """.trimIndent()

        val parsed = DictionaryImportExport.parseCsv(csv)
        assertEquals(2, parsed.size)
        assertEquals(ValidationStatus.VERIFIED, parsed[0].validationStatus)
        assertEquals(ValidationStatus.NEEDS_VERIFICATION, parsed[1].validationStatus)
        assertEquals("kelaq", parsed[1].originalVocabulary)
    }

    @Test
    fun `supported audio formats validate mp3 wav m4a ogg and format duration cleanly`() {
        assertTrue(SupportedAudioFormats.isSupported("sugeng_rauh.mp3", "audio/mpeg"))
        assertTrue(SupportedAudioFormats.isSupported("tampi_asih.WAV", "audio/wav"))
        assertTrue(SupportedAudioFormats.isSupported("silaq.m4a", "audio/mp4"))
        assertTrue(SupportedAudioFormats.isSupported("bale.ogg", "audio/ogg"))
        assertFalse(SupportedAudioFormats.isSupported("document.pdf", "application/pdf"))
        assertFalse(SupportedAudioFormats.isSupported("image.png", "image/png"))

        assertEquals("0:00", SupportedAudioFormats.formatDuration(0L))
        assertEquals("0:04", SupportedAudioFormats.formatDuration(4500L))
        assertEquals("1:05", SupportedAudioFormats.formatDuration(65_000L))
        assertEquals(listOf("0.75x", "1x", "1.25x"), AudioPlaybackSpeed.entries.map { it.label })
    }

    @Test
    fun `audio resolver prioritizes verified native audio and excludes missing files`() {
        val tempAudio = AudioAsset(
            id = "aud_temp",
            title = "Sugeng Rauh",
            fileName = "temp.wav",
            storedFilePath = "/valid/temp.wav",
            mimeType = "audio/wav",
            vocabularyEntryId = "ntb_001",
            lessonId = "ngeno_u1_l1",
            pathwayId = SasakLinguisticCatalog.PATHWAY_NGENO_NGENE,
            validationStatus = AudioValidationStatus.TEMPORARY_UNVERIFIED
        )
        val verifiedAudio = AudioAsset(
            id = "aud_verified",
            title = "Sugeng Rauh",
            fileName = "native.mp3",
            storedFilePath = "/valid/native.mp3",
            mimeType = "audio/mpeg",
            vocabularyEntryId = "ntb_001",
            lessonId = "ngeno_u1_l1",
            pathwayId = SasakLinguisticCatalog.PATHWAY_NGENO_NGENE,
            validationStatus = AudioValidationStatus.VERIFIED_NATIVE
        )
        val missingFileAudio = AudioAsset(
            id = "aud_missing",
            title = "Tabeq",
            fileName = "missing.ogg",
            storedFilePath = "/missing/missing.ogg",
            mimeType = "audio/ogg",
            vocabularyEntryId = "ntb_002",
            pathwayId = SasakLinguisticCatalog.PATHWAY_BASA_ALUS,
            validationStatus = AudioValidationStatus.VERIFIED_NATIVE
        )

        val assets = listOf(tempAudio, verifiedAudio, missingFileAudio)
        val playability: (AudioAsset) -> Boolean = { it.storedFilePath.startsWith("/valid/") }

        val resolvedVocab = AudioRepository.resolveForVocabulary(
            assets = assets,
            entryId = "ntb_001",
            vocabDisplayForm = "Sugeng Rauh",
            isFilePlayable = playability
        )
        assertEquals("aud_verified", resolvedVocab?.id)

        val missingVocab = AudioRepository.resolveForVocabulary(
            assets = assets,
            entryId = "ntb_002",
            vocabDisplayForm = "Tabeq",
            isFilePlayable = playability
        )
        assertNull(missingVocab)

        val resolvedExercise = AudioRepository.resolveForExercise(
            assets = assets,
            lessonId = "ngeno_u1_l1",
            highlightText = "Sugeng rauh leq Lombok",
            correctAnswer = "Selamat datang",
            isFilePlayable = playability
        )
        assertEquals("aud_verified", resolvedExercise?.id)

        val resolvedPathway = AudioRepository.resolveForPathway(
            assets = assets,
            pathwayId = SasakLinguisticCatalog.PATHWAY_NGENO_NGENE,
            isFilePlayable = playability
        )
        assertEquals("aud_verified", resolvedPathway?.id)
        assertNull(
            AudioRepository.resolveForPathway(
                assets = assets,
                pathwayId = SasakLinguisticCatalog.PATHWAY_BASA_ALUS,
                isFilePlayable = playability
            )
        )
    }

    @Test
    fun `audio settings keep sound effects learning audio and vibration independent`() {
        val defaultSettings = AudioSettingsState()
        assertTrue(defaultSettings.soundEffectsEnabled)
        assertTrue(defaultSettings.learningAudioEnabled)
        assertTrue(defaultSettings.vibrationFeedbackEnabled)

        val mutedSfxOnly = defaultSettings.copy(soundEffectsEnabled = false)
        assertFalse(mutedSfxOnly.soundEffectsEnabled)
        assertTrue(mutedSfxOnly.learningAudioEnabled)
        assertTrue(mutedSfxOnly.vibrationFeedbackEnabled)

        val mutedLearningOnly = defaultSettings.copy(learningAudioEnabled = false)
        assertTrue(mutedLearningOnly.soundEffectsEnabled)
        assertFalse(mutedLearningOnly.learningAudioEnabled)
        assertTrue(mutedLearningOnly.vibrationFeedbackEnabled)
    }
}
