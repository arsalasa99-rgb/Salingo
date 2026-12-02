package com.example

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

        // Active levels have 10 validated exercises covering all 6 essential formats
        val firstLevel = levels.first()
        assertTrue(firstLevel.isContentValidated)
        assertEquals(10, firstLevel.exercises.size)

        val allFormatsUsed = levels.filter { it.isContentValidated }
            .flatMap { it.exercises }
            .map { it.format }
            .toSet()
        assertEquals(ExerciseFormat.entries.toSet(), allFormatsUsed)

        // Planned unvalidated units have zero fabricated exercises
        val unvalidatedUnits = units.filter { !it.isContentValidated }
        assertTrue(unvalidatedUnits.isNotEmpty())
        unvalidatedUnits.flatMap { it.levels }.forEach { lvl ->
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
}
