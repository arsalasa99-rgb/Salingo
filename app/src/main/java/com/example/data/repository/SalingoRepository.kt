package com.example.data.repository

import com.example.data.linguistic.CurriculumCatalog
import com.example.data.linguistic.SasakLinguisticCatalog
import com.example.data.local.DictionaryDao
import com.example.data.local.DictionaryEntryEntity
import com.example.data.local.LearningHistoryDao
import com.example.data.local.LearningHistoryEntity
import com.example.data.local.PathwayProgressDao
import com.example.data.local.PathwayProgressEntity
import com.example.data.local.UserPreferencesStore
import com.example.data.local.UserPrefsSnapshot
import com.example.data.model.CurriculumLevel
import com.example.data.model.DictionaryEntry
import com.example.data.model.LearningHistoryItem
import com.example.data.model.PathwayProgressState
import com.example.data.model.SpeechRegister
import com.example.data.model.StreakInfo
import com.example.data.model.ValidationStatus
import com.example.data.remote.FirestoreSyncRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID

/**
 * Offline-first repository backed by Room + DataStore, with seamless Firestore cloud sync
 * whenever the user is signed in with Google.
 */
class SalingoRepository(
    private val progressDao: PathwayProgressDao,
    private val historyDao: LearningHistoryDao,
    private val dictionaryDao: DictionaryDao,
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

    suspend fun importDictionaryEntries(entries: List<DictionaryEntry>): Int {
        if (entries.isEmpty()) return 0
        dictionaryDao.insertAll(entries.map { it.toEntity() })
        return entries.size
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
     * Completes a lesson, updates independent pathway progress, computes calendar-day Streak,
     * appends learning history, and syncs to Firestore when signed in.
     */
    suspend fun recordLessonCompletion(
        pathwayId: String,
        level: CurriculumLevel,
        correctCount: Int,
        totalCount: Int,
        todayDateIso: String = currentDateIso()
    ): StreakInfo {
        val curriculum = CurriculumCatalog.buildCurriculumForPathway(pathwayId)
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

        // Cloud sync if authenticated with Google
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

        // Push local baseline to cloud safely, or hydrate if cloud already exists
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
