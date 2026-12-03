package com.example.data.model

enum class PathwayCategory(val labelId: String) {
    GEOGRAPHICAL_DIALECT("Dialek Geografis"),
    UNMAPPED_PLACEHOLDER("Dalam Pemetaan"),
    SPEECH_REGISTER("Tingkatan Tutur (Register)")
}

enum class PathwayAvailability(val label: String) {
    AVAILABLE("Tersedia"),
    PARTIAL("Tahap Awal"),
    IN_MAPPING("Dalam Pemetaan")
}

data class LearningPathway(
    val id: String,
    val name: String,
    val subtitle: String,
    val description: String,
    val regionNote: String,
    val category: PathwayCategory,
    val availability: PathwayAvailability,
    val accentHexIndex: Int,
    val hasVerifiedAudioPreview: Boolean = false,
    val samplePhraseSasak: String? = null,
    val samplePhraseIndo: String? = null,
    val isSelectable: Boolean = true
)

enum class SpeechRegister(val displayLabel: String) {
    BIASA("Biasa / Jamak"),
    ALUS("Basa Alus / Halus"),
    KASAR("Kasar"),
    UMUM("Umum")
}

enum class ValidationStatus(val displayLabel: String) {
    VERIFIED("Terverifikasi Kamus"),
    NEEDS_VERIFICATION("Perlu Verifikasi Manual")
}

data class DictionaryEntry(
    val entryId: String,
    val originalVocabulary: String,
    val normalizedDisplayForm: String,
    val indonesianMeaning: String,
    val dialectOrSubdialectLabel: String,
    val regionalLabel: String,
    val speechRegister: SpeechRegister,
    val wordClass: String,
    val exampleSentence: String,
    val exampleTranslation: String,
    val sourceDocument: String,
    val sourcePage: String,
    val validationStatus: ValidationStatus,
    val pathwayIds: List<String> = emptyList(),
    val pronunciationNote: String = "",
    val verifiedAudioPath: String? = null,
    val sourceId: String = "",
    val extractionQuality: String = "CURATED_VERIFIED",
    val rawEntryText: String = "",
    val printedPage: Int? = null,
    val pdfPage: Int? = null,
    val isUnmapped: Boolean = false,
    val posCode: String = "",
    val mappingBasis: String = "",
    val isDialectSpecific: Boolean = false,
    val themeTag: String = "",
    val classificationOrigin: String = "SOURCE_ORIGINAL"
)

data class DictionarySearchResult(
    val entries: List<DictionaryEntry> = emptyList(),
    val totalMatches: Int = 0,
    val hasMore: Boolean = false
)

data class BigDictionaryStats(
    val totalIndexedEntries: Int = 0,
    val rawBigDbEntries: Int = 0,
    val unmappedEntries: Int = 0,
    val learningCountByPathway: Map<String, Int> = emptyMap(),
    val dialectSpecificCountByPathway: Map<String, Int> = emptyMap(),
    val countBySourceId: Map<String, Int> = emptyMap()
)

data class VocabularyMasteryRecord(
    val pathwayId: String,
    val entryId: String,
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
    val needsReview: Boolean = false,
    val lastAttemptMillis: Long = 0L
)

enum class NodeType(val label: String) {
    STAR_LESSON("Pelajaran Baru"),
    DUMBBELL_REVIEW("Latihan Ulang"),
    BOOK_MATERIAL("Materi & Kosakata"),
    HEADPHONES_LISTENING("Latihan Menyimak"),
    TROPHY_ASSESSMENT("Evaluasi Unit")
}

enum class ExerciseFormat(val label: String) {
    MULTIPLE_CHOICE("Pilihan Ganda"),
    MATCH_PAIRS("Pasangkan Kata"),
    WORD_BANK("Susun Kalimat"),
    FILL_IN_BLANK("Lengkapi Kalimat"),
    TRANSLATION("Terjemahan"),
    LISTENING("Menyimak")
}

data class MatchPair(
    val sasak: String,
    val indonesian: String
)

data class ExerciseQuestion(
    val id: String,
    val format: ExerciseFormat,
    val prompt: String,
    val highlightText: String = "",
    val options: List<String> = emptyList(),
    val correctAnswer: String = "",
    val acceptableAnswers: List<String> = emptyList(),
    val matchPairs: List<MatchPair> = emptyList(),
    val wordBankTokens: List<String> = emptyList(),
    val explanation: String,
    val sourceNote: String = "",
    val phoneticHint: String = "",
    val verifiedAudioPath: String? = null,
    val vocabularyEntryId: String = "",
    val pathwayId: String = "",
    val dialectLabel: String = "",
    val registerLabel: String = "",
    val isReviewItem: Boolean = false
)

data class CurriculumLevel(
    val id: String,
    val levelNumber: Int,
    val unitId: String,
    val title: String,
    val objective: String,
    val durationMinutes: Int,
    val nodeType: NodeType,
    val isContentValidated: Boolean,
    val vocabularyEntryIds: List<String> = emptyList(),
    val exercises: List<ExerciseQuestion> = emptyList(),
    val pathwayId: String = "",
    val isContentLimited: Boolean = false,
    val contentCoverageNote: String = ""
)

data class CurriculumUnit(
    val id: String,
    val unitNumber: Int,
    val sectionId: String,
    val title: String,
    val subtitle: String,
    val introduction: String,
    val learningObjectives: List<String>,
    val culturalOrRegisterNote: String,
    val vocabularyEntryIds: List<String>,
    val levels: List<CurriculumLevel>,
    val isContentValidated: Boolean,
    val pathwayId: String = "",
    val isContentLimited: Boolean = false,
    val contentCoverageNote: String = "",
    val verifiedDialectEntryCount: Int = 0
)

data class CurriculumSection(
    val id: String,
    val sectionNumber: Int,
    val name: String,
    val cefrInspiredTarget: String,
    val description: String,
    val units: List<CurriculumUnit>
)

data class PathwayProgressState(
    val pathwayId: String,
    val completedLevelIds: Set<String> = emptySet(),
    val unlockedLevelNumber: Int = 1,
    val completedUnitIds: Set<String> = emptySet(),
    val totalCompletedSessions: Int = 0
)

data class LearningHistoryItem(
    val id: String,
    val pathwayId: String,
    val levelId: String,
    val unitId: String,
    val lessonTitle: String,
    val correctCount: Int,
    val totalCount: Int,
    val activityDate: String,
    val completedAtMillis: Long
)

data class StreakInfo(
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val lastActivityDate: String = ""
)

enum class SearchDirection(val label: String) {
    ALL("Semua"),
    SASAK_TO_INDO("Sasak → ID"),
    INDO_TO_SASAK("ID → Sasak")
}
