package com.example.data.repository

import com.example.data.linguistic.CurriculumCatalog
import com.example.data.linguistic.SasakLinguisticCatalog
import com.example.data.local.BigDictionaryDatabase
import com.example.data.local.DictionaryDao
import com.example.data.local.DictionaryEntryEntity
import com.example.data.local.LearningHistoryDao
import com.example.data.local.LearningHistoryEntity
import com.example.data.local.PathwayProgressDao
import com.example.data.local.PathwayProgressEntity
import com.example.data.local.UserPreferencesStore
import com.example.data.local.UserPrefsSnapshot
import com.example.data.local.VocabularyMasteryDao
import com.example.data.local.VocabularyMasteryEntity
import com.example.data.model.BigDictionaryStats
import com.example.data.model.CurriculumLevel
import com.example.data.model.CurriculumSection
import com.example.data.model.DictionaryEntry
import com.example.data.model.DictionarySearchResult
import com.example.data.model.LearningHistoryItem
import com.example.data.model.PathwayProgressState
import com.example.data.model.SearchDirection
import com.example.data.model.SpeechRegister
import com.example.data.model.StreakInfo
import com.example.data.model.ValidationStatus
import com.example.data.model.VocabularyMasteryRecord
import com.example.data.remote.FirestoreSyncRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID

/**
 * Centralized offline-first repository combining:
 * 1. Bundled SALINGO Big Dictionary SQLite database (`salingo_dictionary.sqlite`, 14,280+ entries)
 * 2. Local Room persistence (independent pathway progress, learning history, imported entries,
 *    and per-pathway vocabulary mastery / missed-word review state)
 * 3. DataStore preferences & optional Firestore cloud sync when signed in with Google.
 */
class SalingoRepository(
    private val progressDao: PathwayProgressDao,
    private val historyDao: LearningHistoryDao,
    private val dictionaryDao: DictionaryDao,
    private val masteryDao: VocabularyMasteryDao,
    private val bigDictionaryDb: BigDictionaryDatabase,
    private val prefsStore: UserPreferencesStore,
    private val firestoreSync: FirestoreSyncRepository?
) {

    val userPrefs: Flow<UserPrefsSnapshot> = prefsStore.prefsFlow

    val allPathwayProgress: Flow<Map<String, PathwayProgressState>> =
        progressDao.observeAllProgress().map { entities ->
            entities.associate { entity ->
                entity.pathwayId to PathwayProgressState(
                    pathwayId = entity.pathwayId,
                    completedLevelIds = entity.completedLevelIdsCsv
                        .split(",")
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .toSet(),
                    unlockedLevelNumber = entity.unlockedLevelNumber.coerceIn(1, 48),
                    completedUnitIds = entity.completedUnitIdsCsv
                        .split(",")
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .toSet(),
                    totalCompletedSessions = entity.totalCompletedSessions
                )
            }
        }

    val recentHistory: Flow<List<LearningHistoryItem>> =
        historyDao.observeRecentHistory().map { list ->
            list.map {
                LearningHistoryItem(
                    id = it.id,
                    pathwayId = it.pathwayId,
                    levelId = it.levelId,
                    unitId = it.unitId,
                    lessonTitle = it.lessonTitle,
                    correctCount = it.correctCount,
                    totalCount = it.totalCount,
                    activityDate = it.activityDate,
                    completedAtMillis = it.completedAtMillis
                )
            }
        }

    val allVocabularyMastery: Flow<List<VocabularyMasteryRecord>> =
        masteryDao.observeAllMastery().map { entities ->
            entities.map {
                VocabularyMasteryRecord(
                    pathwayId = it.pathwayId,
                    entryId = it.entryId,
                    correctCount = it.correctCount,
                    wrongCount = it.wrongCount,
                    needsReview = it.needsReview,
                    lastAttemptMillis = it.lastAttemptMillis
                )
            }
        }

    /**
     * Local Room curated / user-imported entries (also used by AudioManagementScreen quick picker).
     */
    val dictionaryEntries: Flow<List<DictionaryEntry>> =
        dictionaryDao.observeAllEntries().map { entities ->
            if (entities.isEmpty()) {
                SasakLinguisticCatalog.dictionaryEntries
            } else {
                entities.map { it.toDomain() }
            }
        }

    suspend fun ensureDictionarySeeded() {
        if (dictionaryDao.countEntries() == 0) {
            dictionaryDao.insertAll(SasakLinguisticCatalog.dictionaryEntries.map { it.toEntity() })
        }
    }

    suspend fun getBigDictionaryStats(): BigDictionaryStats = withContext(Dispatchers.IO) {
        bigDictionaryDb.getCorpusStats()
    }

    /**
     * Loads the dialect-filtered, learning-eligible entries directly from the Big Dictionary SQLite
     * database (strictly excluding unmapped rows and enforcing ALUS-only for Basa Sasak Alus).
     */
    suspend fun getLearningEntriesForPathway(pathwayId: String): List<DictionaryEntry> = withContext(Dispatchers.IO) {
        bigDictionaryDb.getLearningEntriesForPathway(pathwayId)
    }

    /**
     * Fetches full Big Dictionary entries by IDs (for Guidebook & Audio detail linking).
     */
    suspend fun getEntriesByIds(entryIds: List<String>): Map<String, DictionaryEntry> = withContext(Dispatchers.IO) {
        bigDictionaryDb.getEntriesByIds(entryIds)
    }

    /**
     * Fast, indexed, offline search over the entire 14,360-entry Big Dictionary SQLite database,
     * merged cleanly with any user-imported Room entries.
     */
    suspend fun searchBigDictionary(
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
    ): DictionarySearchResult = withContext(Dispatchers.IO) {
        val dbResult = bigDictionaryDb.searchEntries(
            query = query,
            direction = direction,
            pathwayId = pathwayId,
            unmappedOnly = unmappedOnly,
            register = register,
            posCode = posCode,
            sourceId = sourceId,
            validationFilter = validationFilter,
            audioEntryIdsOnly = audioEntryIdsOnly,
            limit = limit,
            offset = offset
        )

        // Include any user-imported Room entries (entryId not already in Big DB) on page 0
        if (offset == 0 && sourceId == null) {
            val roomEntries = dictionaryDao.observeAllEntries().first()
                .map { it.toDomain() }
                .filter { it.entryId.startsWith("imp_") }
            if (roomEntries.isNotEmpty()) {
                val q = query.trim().lowercase()
                val matchingImported = roomEntries.filter { entry ->
                    val matchesQ = q.isEmpty() ||
                        entry.normalizedDisplayForm.lowercase().contains(q) ||
                        entry.indonesianMeaning.lowercase().contains(q)
                    val matchesReg = register == null || entry.speechRegister == register
                    val matchesPathway = if (unmappedOnly) {
                        entry.pathwayIds.isEmpty()
                    } else {
                        pathwayId == null || pathwayId in entry.pathwayIds
                    }
                    val matchesAudio = audioEntryIdsOnly == null || entry.entryId in audioEntryIdsOnly
                    matchesQ && matchesReg && matchesPathway && matchesAudio
                }
                if (matchingImported.isNotEmpty()) {
                    return@withContext DictionarySearchResult(
                        entries = matchingImported + dbResult.entries,
                        totalMatches = dbResult.totalMatches + matchingImported.size,
                        hasMore = dbResult.hasMore
                    )
                }
            }
        }
        dbResult
    }

    suspend fun importDictionaryEntries(entries: List<DictionaryEntry>): Int {
        if (entries.isEmpty()) return 0
        val tagged = entries.map { e ->
            if (e.entryId.startsWith("imp_") || e.entryId.startsWith("ss_")) e
            else e.copy(entryId = "imp_${e.entryId}")
        }
        dictionaryDao.insertAll(tagged.map { it.toEntity() })
        return tagged.size
    }

    /**
     * Records per-vocabulary-item answer outcome for spaced-repetition review per pathway.
     */
    suspend fun recordVocabularyAnswer(
        pathwayId: String,
        entryId: String,
        isCorrect: Boolean
    ) {
        if (pathwayId.isBlank() || entryId.isBlank()) return
        val existing = masteryDao.getMasteryRecord(pathwayId, entryId)
        val nextCorrect = (existing?.correctCount ?: 0) + if (isCorrect) 1 else 0
        val nextWrong = (existing?.wrongCount ?: 0) + if (isCorrect) 0 else 1
        // Mark needsReview when answered wrong; clear once answered right more than wrong
        val nextNeedsReview = if (!isCorrect) true else (nextCorrect < nextWrong + 1)
        masteryDao.upsertMastery(
            VocabularyMasteryEntity(
                pathwayId = pathwayId,
                entryId = entryId,
                correctCount = nextCorrect,
                wrongCount = nextWrong,
                needsReview = nextNeedsReview,
                lastAttemptMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun completeOnboarding(
        displayName: String,
        localEmail: String = "",
        isGuest: Boolean
    ) {
        prefsStore.completeOnboarding(displayName, localEmail, isGuest)
        syncProfileIfSignedIn()
    }

    suspend fun selectPathway(pathwayId: String) {
        prefsStore.selectPathway(pathwayId)
        val existing = progressDao.getProgress(pathwayId)
        if (existing == null) {
            val initialUnlocked = if (pathwayId == SasakLinguisticCatalog.PATHWAY_BASA_ALUS) 33 else 1
            val entity = PathwayProgressEntity(
                pathwayId = pathwayId,
                completedLevelIdsCsv = "",
                unlockedLevelNumber = initialUnlocked,
                completedUnitIdsCsv = "",
                totalCompletedSessions = 0
            )
            progressDao.upsertProgress(entity)
            syncPathwayProgressIfSignedIn(
                PathwayProgressState(
                    pathwayId = pathwayId,
                    unlockedLevelNumber = initialUnlocked
                )
            )
        }
        syncProfileIfSignedIn()
    }

    suspend fun updateDisplayName(name: String) {
        prefsStore.updateDisplayName(name)
        syncProfileIfSignedIn()
    }

    suspend fun updateProfile(
        displayName: String,
        localEmail: String,
        dailyGoalMinutes: Int
    ): Result<Unit> {
        val cleanName = displayName.trim()
        val cleanEmail = localEmail.trim()
        if (cleanName.length < 2) {
            return Result.failure(IllegalArgumentException("Nama tampilan minimal 2 karakter."))
        }
        if (cleanEmail.isNotEmpty() && !EMAIL_REGEX.matches(cleanEmail)) {
            return Result.failure(IllegalArgumentException("Format email tidak valid. Contoh: nama@email.com"))
        }
        if (dailyGoalMinutes !in 5..60) {
            return Result.failure(IllegalArgumentException("Target belajar harian harus antara 5 hingga 60 menit."))
        }
        prefsStore.updateProfile(
            displayName = cleanName,
            localEmail = cleanEmail,
            dailyGoalMinutes = dailyGoalMinutes
        )
        syncProfileIfSignedIn()
        return Result.success(Unit)
    }

    suspend fun setDarkMode(enabled: Boolean) {
        prefsStore.setDarkMode(enabled)
    }

    suspend fun setSoundEffectsEnabled(enabled: Boolean) {
        prefsStore.setSoundEffectsEnabled(enabled)
    }

    suspend fun setLearningAudioEnabled(enabled: Boolean) {
        prefsStore.setLearningAudioEnabled(enabled)
    }

    suspend fun setVibrationFeedbackEnabled(enabled: Boolean) {
        prefsStore.setVibrationFeedbackEnabled(enabled)
    }

    suspend fun markSignedOutToGuest() {
        prefsStore.markSignedOutToGuest()
    }

    /**
     * Logs out the current session while strictly preserving ALL user account info,
     * Room pathway progress, learning history, vocabulary mastery, and streak data.
     */
    suspend fun logoutSession() {
        prefsStore.markSessionLoggedOut()
    }

    /**
     * Completes a lesson, updates independent pathway progress, computes calendar-day Streak,
     * appends learning history, and syncs to Firestore when signed in.
     */
    suspend fun recordLessonCompletion(
        pathwayId: String,
        level: CurriculumLevel,
        correctCount: Int,
        totalCount: Int,
        activeCurriculum: List<CurriculumSection>? = null,
        todayDateIso: String = currentDateIso()
    ): StreakInfo {
        val curriculum = activeCurriculum ?: CurriculumCatalog.buildCurriculumForPathway(
            pathwayId = pathwayId,
            databaseEntries = getLearningEntriesForPathway(pathwayId)
        )
        val allLevels = curriculum.flatMap { it.units }.flatMap { it.levels }

        val existing = progressDao.getProgress(pathwayId)
        val completedLevels = existing?.completedLevelIdsCsv
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.toMutableSet() ?: mutableSetOf()
        completedLevels.add(level.id)

        // Unlock next validated level in sequence
        val currentIdx = allLevels.indexOfFirst { it.id == level.id }
        val nextLevelNum = if (currentIdx >= 0 && currentIdx + 1 < allLevels.size) {
            allLevels[currentIdx + 1].levelNumber
        } else {
            (level.levelNumber + 1).coerceAtMost(48)
        }
        val prevUnlocked = existing?.unlockedLevelNumber ?: level.levelNumber
        val updatedUnlocked = maxOf(prevUnlocked, nextLevelNum).coerceIn(1, 48)

        val completedUnits = curriculum.flatMap { it.units }
            .filter { unit ->
                unit.isContentValidated && unit.levels.all { it.id in completedLevels }
            }
            .map { it.id }
            .toSet()

        val newSessions = (existing?.totalCompletedSessions ?: 0) + 1
        val updatedEntity = PathwayProgressEntity(
            pathwayId = pathwayId,
            completedLevelIdsCsv = completedLevels.joinToString(","),
            unlockedLevelNumber = updatedUnlocked,
            completedUnitIdsCsv = completedUnits.joinToString(","),
            totalCompletedSessions = newSessions,
            updatedAtMillis = System.currentTimeMillis()
        )
        progressDao.upsertProgress(updatedEntity)

        val historyItem = LearningHistoryItem(
            id = "hist_${UUID.randomUUID().toString().replace("-", "").take(16)}",
            pathwayId = pathwayId,
            levelId = level.id,
            unitId = level.unitId,
            lessonTitle = level.title,
            correctCount = correctCount,
            totalCount = totalCount.coerceAtLeast(1),
            activityDate = todayDateIso,
            completedAtMillis = System.currentTimeMillis()
        )
        historyDao.insertHistory(
            LearningHistoryEntity(
                id = historyItem.id,
                pathwayId = historyItem.pathwayId,
                levelId = historyItem.levelId,
                unitId = historyItem.unitId,
                lessonTitle = historyItem.lessonTitle,
                correctCount = historyItem.correctCount,
                totalCount = historyItem.totalCount,
                activityDate = historyItem.activityDate,
                completedAtMillis = historyItem.completedAtMillis
            )
        )

        val currentPrefs = prefsStore.prefsFlow.first()
        val updatedStreak = computeUpdatedStreak(currentPrefs.streak, todayDateIso)
        prefsStore.updateStreak(
            currentStreak = updatedStreak.currentStreak,
            longestStreak = updatedStreak.longestStreak,
            lastActivityDate = updatedStreak.lastActivityDate
        )

        val domainProgress = PathwayProgressState(
            pathwayId = pathwayId,
            completedLevelIds = completedLevels,
            unlockedLevelNumber = updatedUnlocked,
            completedUnitIds = completedUnits,
            totalCompletedSessions = newSessions
        )
        syncPathwayProgressIfSignedIn(domainProgress)
        if (isSignedIn()) {
            firestoreSync?.addLearningHistory(historyItem)
        }
        syncProfileIfSignedIn()

        return updatedStreak
    }

    suspend fun syncFromCloudIfSignedIn(uid: String) {
        val sync = firestoreSync ?: return
        if (uid.isBlank() || Firebase.auth.currentUser?.uid != uid) return

        syncProfileIfSignedIn()
        val localProgress = progressDao.observeAllProgress().first()
        localProgress.forEach { entity ->
            sync.upsertPathwayProgress(
                PathwayProgressState(
                    pathwayId = entity.pathwayId,
                    completedLevelIds = entity.completedLevelIdsCsv.split(",").filter { it.isNotBlank() }.toSet(),
                    unlockedLevelNumber = entity.unlockedLevelNumber,
                    completedUnitIds = entity.completedUnitIdsCsv.split(",").filter { it.isNotBlank() }.toSet(),
                    totalCompletedSessions = entity.totalCompletedSessions
                )
            )
        }
    }

    private suspend fun syncProfileIfSignedIn() {
        val sync = firestoreSync ?: return
        if (!isSignedIn()) return
        val prefs = prefsStore.prefsFlow.first()
        sync.upsertUserProfile(
            displayName = prefs.displayName,
            activePathwayId = prefs.activePathwayId,
            selectedPathwayIds = prefs.selectedPathwayIds,
            currentStreak = prefs.streak.currentStreak,
            longestStreak = prefs.streak.longestStreak,
            lastActivityDate = prefs.streak.lastActivityDate.takeIf { it.isNotBlank() }
        )
    }

    private suspend fun syncPathwayProgressIfSignedIn(state: PathwayProgressState) {
        val sync = firestoreSync ?: return
        if (!isSignedIn()) return
        sync.upsertPathwayProgress(state)
    }

    private fun isSignedIn(): Boolean {
        return try {
            !Firebase.auth.currentUser?.uid.isNullOrBlank()
        } catch (_: Exception) {
            false
        }
    }

    companion object {
        private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

        fun currentDateIso(): String {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            return fmt.format(Calendar.getInstance().time)
        }

        fun computeUpdatedStreak(previous: StreakInfo, todayDateIso: String): StreakInfo {
            if (previous.lastActivityDate == todayDateIso) {
                val safeCurrent = previous.currentStreak.coerceAtLeast(1)
                return StreakInfo(
                    currentStreak = safeCurrent,
                    longestStreak = maxOf(previous.longestStreak, safeCurrent),
                    lastActivityDate = todayDateIso
                )
            }
            val nextStreak = if (isPreviousCalendarDay(previous.lastActivityDate, todayDateIso)) {
                previous.currentStreak + 1
            } else {
                1
            }
            return StreakInfo(
                currentStreak = nextStreak,
                longestStreak = maxOf(previous.longestStreak, nextStreak),
                lastActivityDate = todayDateIso
            )
        }

        private fun isPreviousCalendarDay(previousIso: String, todayIso: String): Boolean {
            if (previousIso.isBlank() || todayIso.isBlank()) return false
            return try {
                val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
                val prevDate = fmt.parse(previousIso) ?: return false
                val todayDate = fmt.parse(todayIso) ?: return false
                val cal = Calendar.getInstance().apply {
                    time = prevDate
                    add(Calendar.DAY_OF_YEAR, 1)
                }
                fmt.format(cal.time) == fmt.format(todayDate)
            } catch (_: Exception) {
                false
            }
        }
    }
}

private fun DictionaryEntry.toEntity(): DictionaryEntryEntity = DictionaryEntryEntity(
    entryId = entryId,
    originalVocabulary = originalVocabulary,
    normalizedDisplayForm = normalizedDisplayForm,
    indonesianMeaning = indonesianMeaning,
    dialectOrSubdialectLabel = dialectOrSubdialectLabel,
    regionalLabel = regionalLabel,
    speechRegister = speechRegister.name,
    wordClass = wordClass,
    exampleSentence = exampleSentence,
    exampleTranslation = exampleTranslation,
    sourceDocument = sourceDocument,
    sourcePage = sourcePage,
    validationStatus = validationStatus.name,
    pathwayIdsCsv = pathwayIds.joinToString(","),
    pronunciationNote = pronunciationNote,
    verifiedAudioPath = verifiedAudioPath
)

private fun DictionaryEntryEntity.toDomain(): DictionaryEntry = DictionaryEntry(
    entryId = entryId,
    originalVocabulary = originalVocabulary,
    normalizedDisplayForm = normalizedDisplayForm,
    indonesianMeaning = indonesianMeaning,
    dialectOrSubdialectLabel = dialectOrSubdialectLabel,
    regionalLabel = regionalLabel,
    speechRegister = SpeechRegister.entries.firstOrNull { it.name == speechRegister } ?: SpeechRegister.UMUM,
    wordClass = wordClass,
    exampleSentence = exampleSentence,
    exampleTranslation = exampleTranslation,
    sourceDocument = sourceDocument,
    sourcePage = sourcePage,
    validationStatus = ValidationStatus.entries.firstOrNull { it.name == validationStatus } ?: ValidationStatus.NEEDS_VERIFICATION,
    pathwayIds = pathwayIdsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
    pronunciationNote = pronunciationNote,
    verifiedAudioPath = verifiedAudioPath
)
