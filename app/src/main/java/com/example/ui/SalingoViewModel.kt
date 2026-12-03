package com.example.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.audio_metadata.AudioAsset
import com.example.audio.audio_metadata.AudioValidationStatus
import com.example.audio.audio_repository.AudioRepository
import com.example.data.linguistic.CurriculumCatalog
import com.example.data.linguistic.DictionaryImportExport
import com.example.data.linguistic.SasakLinguisticCatalog
import com.example.data.local.UserPrefsSnapshot
import com.example.data.model.BigDictionaryStats
import com.example.data.model.CurriculumLevel
import com.example.data.model.CurriculumSection
import com.example.data.model.CurriculumUnit
import com.example.data.model.DictionaryEntry
import com.example.data.model.DictionarySearchResult
import com.example.data.model.LearningHistoryItem
import com.example.data.model.LearningPathway
import com.example.data.model.PathwayProgressState
import com.example.data.model.SearchDirection
import com.example.data.model.SpeechRegister
import com.example.data.model.StreakInfo
import com.example.data.model.VocabularyMasteryRecord
import com.example.data.repository.SalingoRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DictionaryFilterState(
    val query: String = "",
    val direction: SearchDirection = SearchDirection.ALL,
    val selectedPathwayId: String? = null,
    val unmappedOnly: Boolean = false,
    val selectedRegister: SpeechRegister? = null,
    val selectedPosCode: String? = null,
    val selectedSourceId: String? = null,
    val selectedValidationFilter: String? = null,
    val onlyWithAudio: Boolean = false
)

data class SalingoAppUiState(
    val isPrefsLoaded: Boolean = false,
    val prefs: UserPrefsSnapshot = UserPrefsSnapshot(),
    val activePathway: LearningPathway = SasakLinguisticCatalog.learningPathways.first(),
    val sections: List<CurriculumSection> = CurriculumCatalog.buildCurriculumForPathway(SasakLinguisticCatalog.PATHWAY_NGENO_NGENE),
    val allProgress: Map<String, PathwayProgressState> = emptyMap(),
    val activeProgress: PathwayProgressState = PathwayProgressState(SasakLinguisticCatalog.PATHWAY_NGENO_NGENE),
    val recentHistory: List<LearningHistoryItem> = emptyList(),
    val activePathwayVocabById: Map<String, DictionaryEntry> = SasakLinguisticCatalog.entryById,
    val allDictionaryEntries: List<DictionaryEntry> = SasakLinguisticCatalog.dictionaryEntries,
    val dictionarySearchResult: DictionarySearchResult = DictionarySearchResult(),
    val dictionaryStats: BigDictionaryStats = BigDictionaryStats(),
    val dictionaryFilter: DictionaryFilterState = DictionaryFilterState(),
    val isDictionaryLoading: Boolean = false,
    val audioAssets: List<AudioAsset> = emptyList(),
    val vocabularyMastery: List<VocabularyMasteryRecord> = emptyList(),
    val statusBannerMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class SalingoViewModel(
    private val repository: SalingoRepository,
    private val audioRepository: AudioRepository
) : ViewModel() {

    private val _dictionaryFilter = MutableStateFlow(DictionaryFilterState())
    private val _dictionaryPageLimit = MutableStateFlow(DEFAULT_DICT_PAGE_SIZE)
    private val _dictionaryRefreshTick = MutableStateFlow(0)
    private val _dictionarySearchResult = MutableStateFlow(DictionarySearchResult())
    private val _isDictionaryLoading = MutableStateFlow(false)
    private val _dictionaryStats = MutableStateFlow(BigDictionaryStats())
    private val _statusBanner = MutableStateFlow<String?>(null)
    private val _lastStreakCelebration = MutableStateFlow<StreakInfo?>(null)
    val lastStreakCelebration: StateFlow<StreakInfo?> = _lastStreakCelebration.asStateFlow()

    // Cache loaded learning pools by pathwayId to avoid redundant SQLite reads when toggling
    private val pathwayPoolCache = mutableMapOf<String, List<DictionaryEntry>>()

    init {
        viewModelScope.launch {
            repository.ensureDictionarySeeded()
            try {
                _dictionaryStats.value = repository.getBigDictionaryStats()
            } catch (_: Exception) {
                // Keep defaults gracefully if DB is unavailable in isolated preview
            }
        }

        // Reactive indexed SQLite query for Dictionary screen (never loads all 14,360 rows into RAM)
        viewModelScope.launch {
            combine(
                _dictionaryFilter,
                _dictionaryPageLimit,
                audioRepository.allAudioAssets,
                _dictionaryRefreshTick
            ) { filter, limit, assets, _ ->
                Triple(filter, limit, assets)
            }.collect { (filter, limit, assets) ->
                _isDictionaryLoading.value = true
                try {
                    val audioEntryIds = if (filter.onlyWithAudio) {
                        assets
                            .filter { it.vocabularyEntryId.isNotBlank() && isAudioPlayable(it) }
                            .map { it.vocabularyEntryId }
                            .toSet()
                    } else {
                        null
                    }
                    val result = repository.searchBigDictionary(
                        query = filter.query,
                        direction = filter.direction,
                        pathwayId = filter.selectedPathwayId,
                        unmappedOnly = filter.unmappedOnly,
                        register = filter.selectedRegister,
                        posCode = filter.selectedPosCode,
                        sourceId = filter.selectedSourceId,
                        validationFilter = filter.selectedValidationFilter,
                        audioEntryIdsOnly = audioEntryIds,
                        limit = limit,
                        offset = 0
                    )
                    _dictionarySearchResult.value = result
                } catch (_: Exception) {
                    // Preserve last known result on transient error
                } finally {
                    _isDictionaryLoading.value = false
                }
            }
        }
    }

    // Load dialect-filtered learning vocabulary directly from Big Dictionary SQLite whenever pathway changes
    private val activePathwayPoolFlow = repository.userPrefs
        .map { it.activePathwayId }
        .distinctUntilChanged()
        .flatMapLatest { pathwayId ->
            flow {
                val cached = pathwayPoolCache[pathwayId]
                if (cached != null) {
                    emit(pathwayId to cached)
                } else {
                    val loaded = try {
                        repository.getLearningEntriesForPathway(pathwayId)
                    } catch (_: Exception) {
                        emptyList()
                    }
                    if (loaded.isNotEmpty()) {
                        pathwayPoolCache[pathwayId] = loaded
                    }
                    emit(pathwayId to loaded)
                }
            }
        }

    private data class CoreBundle(
        val prefs: UserPrefsSnapshot,
        val progressMap: Map<String, PathwayProgressState>,
        val history: List<LearningHistoryItem>,
        val roomDictionary: List<DictionaryEntry>,
        val audioAssets: List<AudioAsset>,
        val mastery: List<VocabularyMasteryRecord>,
        val activePool: Pair<String, List<DictionaryEntry>>
    )

    private val coreBundleFlow = combine(
        repository.userPrefs,
        repository.allPathwayProgress,
        repository.recentHistory,
        repository.dictionaryEntries,
        audioRepository.allAudioAssets,
        repository.allVocabularyMastery,
        activePathwayPoolFlow
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        CoreBundle(
            prefs = values[0] as UserPrefsSnapshot,
            progressMap = values[1] as Map<String, PathwayProgressState>,
            history = values[2] as List<LearningHistoryItem>,
            roomDictionary = values[3] as List<DictionaryEntry>,
            audioAssets = values[4] as List<AudioAsset>,
            mastery = values[5] as List<VocabularyMasteryRecord>,
            activePool = values[6] as Pair<String, List<DictionaryEntry>>
        )
    }

    val uiState: StateFlow<SalingoAppUiState> = combine(
        coreBundleFlow,
        _dictionaryFilter,
        _dictionarySearchResult,
        _dictionaryStats,
        _isDictionaryLoading,
        _statusBanner
    ) { values ->
        val core = values[0] as CoreBundle
        val filter = values[1] as DictionaryFilterState
        val searchResult = values[2] as DictionarySearchResult
        val stats = values[3] as BigDictionaryStats
        val isDictLoading = values[4] as Boolean
        val banner = values[5] as String?

        val activePathway = SasakLinguisticCatalog.pathwayById(core.prefs.activePathwayId)
        val dbPoolForActive = if (core.activePool.first == activePathway.id && core.activePool.second.isNotEmpty()) {
            core.activePool.second
        } else {
            null
        }

        val sections = CurriculumCatalog.buildCurriculumForPathway(
            pathwayId = activePathway.id,
            databaseEntries = dbPoolForActive,
            masteryRecords = core.mastery,
            audioAssets = core.audioAssets,
            isAudioPlayable = ::isAudioPlayable
        )

        val defaultUnlocked = if (activePathway.id == SasakLinguisticCatalog.PATHWAY_BASA_ALUS) 33 else 1
        val activeProgress = core.progressMap[activePathway.id]
            ?: PathwayProgressState(pathwayId = activePathway.id, unlockedLevelNumber = defaultUnlocked)

        val vocabLookup = buildMap {
            putAll(SasakLinguisticCatalog.entryById)
            core.roomDictionary.forEach { put(it.entryId, it) }
            dbPoolForActive?.forEach { put(it.entryId, it) }
        }

        SalingoAppUiState(
            isPrefsLoaded = true,
            prefs = core.prefs,
            activePathway = activePathway,
            sections = sections,
            allProgress = core.progressMap,
            activeProgress = activeProgress,
            recentHistory = core.history,
            activePathwayVocabById = vocabLookup,
            allDictionaryEntries = core.roomDictionary,
            dictionarySearchResult = searchResult,
            dictionaryStats = stats,
            dictionaryFilter = filter,
            isDictionaryLoading = isDictLoading,
            audioAssets = core.audioAssets,
            vocabularyMastery = core.mastery,
            statusBannerMessage = banner
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = SalingoAppUiState()
    )

    fun isAudioPlayable(asset: AudioAsset): Boolean = audioRepository.isAudioFilePlayable(asset)

    fun findAudioForVocabulary(entry: DictionaryEntry, pathwayId: String? = null): AudioAsset? {
        return AudioRepository.resolveForVocabulary(
            assets = uiState.value.audioAssets,
            entryId = entry.entryId,
            vocabDisplayForm = entry.normalizedDisplayForm,
            activePathwayId = pathwayId,
            isFilePlayable = ::isAudioPlayable
        )
    }

    fun findAudioForExercise(
        lessonId: String,
        highlightText: String,
        correctAnswer: String,
        vocabularyEntryId: String = "",
        activePathwayId: String? = uiState.value.activePathway.id
    ): AudioAsset? {
        return AudioRepository.resolveForExercise(
            assets = uiState.value.audioAssets,
            lessonId = lessonId,
            highlightText = highlightText,
            correctAnswer = correctAnswer,
            vocabularyEntryId = vocabularyEntryId,
            activePathwayId = activePathwayId,
            isFilePlayable = ::isAudioPlayable
        )
    }

    fun findAudioForPathway(pathwayId: String): AudioAsset? {
        return AudioRepository.resolveForPathway(
            assets = uiState.value.audioAssets,
            pathwayId = pathwayId,
            isFilePlayable = ::isAudioPlayable
        )
    }

    fun saveNewAudioAsset(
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
        validationStatus: AudioValidationStatus,
        onComplete: (Result<AudioAsset>) -> Unit
    ) {
        viewModelScope.launch {
            val result = audioRepository.saveNewAudio(
                sourceUri = sourceUri,
                originalFileName = originalFileName,
                mimeType = mimeType,
                title = title,
                vocabularyEntryId = vocabularyEntryId,
                lessonId = lessonId,
                pathwayId = pathwayId,
                dialectLabel = dialectLabel,
                speechRegister = speechRegister,
                speakerName = speakerName,
                description = description,
                sourceInfo = sourceInfo,
                validationStatus = validationStatus
            )
            result.onSuccess {
                _statusBanner.value = "Audio \"${it.title}\" berhasil disimpan secara permanen."
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Gagal menyimpan file audio."
            }
            onComplete(result)
        }
    }

    fun updateExistingAudioAsset(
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
        validationStatus: AudioValidationStatus,
        onComplete: (Result<AudioAsset>) -> Unit
    ) {
        viewModelScope.launch {
            val result = audioRepository.updateExistingAudio(
                existing = existing,
                replacementUri = replacementUri,
                replacementFileName = replacementFileName,
                replacementMimeType = replacementMimeType,
                title = title,
                vocabularyEntryId = vocabularyEntryId,
                lessonId = lessonId,
                pathwayId = pathwayId,
                dialectLabel = dialectLabel,
                speechRegister = speechRegister,
                speakerName = speakerName,
                description = description,
                sourceInfo = sourceInfo,
                validationStatus = validationStatus
            )
            result.onSuccess {
                _statusBanner.value = "Audio \"${it.title}\" berhasil diperbarui."
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Gagal memperbarui audio."
            }
            onComplete(result)
        }
    }

    fun deleteAudioAsset(asset: AudioAsset) {
        viewModelScope.launch {
            audioRepository.deleteAudio(asset)
            _statusBanner.value = "Audio \"${asset.title}\" telah dihapus."
        }
    }

    fun completeOnboarding(displayName: String, localEmail: String = "", isGuest: Boolean) {
        viewModelScope.launch {
            repository.completeOnboarding(displayName, localEmail, isGuest)
        }
    }

    fun onGoogleAuthenticated(uid: String, displayName: String?, email: String?) {
        viewModelScope.launch {
            repository.completeOnboarding(
                displayName = displayName ?: "Pembelajar Sasak",
                localEmail = email ?: "",
                isGuest = false
            )
            repository.syncFromCloudIfSignedIn(uid)
        }
    }

    fun onSignedOut() {
        viewModelScope.launch {
            repository.markSignedOutToGuest()
            _statusBanner.value = "Keluar dari akun Google. Progres lokal tetap tersimpan."
        }
    }

    fun logoutSession(isGoogleUser: Boolean) {
        viewModelScope.launch {
            repository.logoutSession()
            _statusBanner.value = if (isGoogleUser) {
                "Berhasil keluar dari akun Google. Akun, riwayat belajar, dan streak tetap tersimpan aman."
            } else {
                "Berhasil keluar dari sesi. Profil, riwayat belajar, dan streak tetap tersimpan aman."
            }
        }
    }

    fun selectPathway(pathwayId: String) {
        val pathway = SasakLinguisticCatalog.pathwayById(pathwayId)
        if (!pathway.isSelectable) {
            _statusBanner.value = "Variasi ini sedang dalam tahap pemetaan linguistik."
            return
        }
        viewModelScope.launch {
            repository.selectPathway(pathwayId)
        }
    }

    fun updateDisplayName(name: String) {
        viewModelScope.launch {
            repository.updateDisplayName(name)
        }
    }

    fun updateProfile(
        displayName: String,
        localEmail: String,
        dailyGoalMinutes: Int,
        onResult: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = repository.updateProfile(
                displayName = displayName,
                localEmail = localEmail,
                dailyGoalMinutes = dailyGoalMinutes
            )
            result.onSuccess {
                _statusBanner.value = "Profil berhasil diperbarui."
                onResult(true)
            }.onFailure { err ->
                _statusBanner.value = err.message ?: "Gagal memperbarui profil."
                onResult(false)
            }
        }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            repository.setDarkMode(enabled)
        }
    }

    fun setSoundEffectsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setSoundEffectsEnabled(enabled)
        }
    }

    fun setLearningAudioEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setLearningAudioEnabled(enabled)
        }
    }

    fun setVibrationFeedbackEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setVibrationFeedbackEnabled(enabled)
        }
    }

    fun recordQuestionOutcome(pathwayId: String, vocabularyEntryId: String, isCorrect: Boolean) {
        if (vocabularyEntryId.isBlank()) return
        viewModelScope.launch {
            repository.recordVocabularyAnswer(
                pathwayId = pathwayId,
                entryId = vocabularyEntryId,
                isCorrect = isCorrect
            )
        }
    }

    fun recordLessonCompletion(
        pathwayId: String,
        level: CurriculumLevel,
        correctCount: Int,
        totalCount: Int
    ) {
        viewModelScope.launch {
            val streak = repository.recordLessonCompletion(
                pathwayId = pathwayId,
                level = level,
                correctCount = correctCount,
                totalCount = totalCount,
                activeCurriculum = uiState.value.sections
            )
            _lastStreakCelebration.value = streak
        }
    }

    fun findUnitById(unitId: String): CurriculumUnit? {
        return uiState.value.sections.flatMap { it.units }.firstOrNull { it.id == unitId }
    }

    fun findLevelById(levelId: String): CurriculumLevel? {
        return uiState.value.sections.flatMap { it.units }.flatMap { it.levels }.firstOrNull { it.id == levelId }
    }

    fun updateSearchQuery(query: String) {
        _dictionaryPageLimit.value = DEFAULT_DICT_PAGE_SIZE
        _dictionaryFilter.value = _dictionaryFilter.value.copy(query = query)
    }

    fun updateSearchDirection(direction: SearchDirection) {
        _dictionaryPageLimit.value = DEFAULT_DICT_PAGE_SIZE
        _dictionaryFilter.value = _dictionaryFilter.value.copy(direction = direction)
    }

    fun updatePathwayFilter(pathwayId: String?) {
        _dictionaryPageLimit.value = DEFAULT_DICT_PAGE_SIZE
        _dictionaryFilter.value = _dictionaryFilter.value.copy(
            selectedPathwayId = pathwayId,
            unmappedOnly = false
        )
    }

    fun toggleUnmappedFilter() {
        _dictionaryPageLimit.value = DEFAULT_DICT_PAGE_SIZE
        val next = !_dictionaryFilter.value.unmappedOnly
        _dictionaryFilter.value = _dictionaryFilter.value.copy(
            unmappedOnly = next,
            selectedPathwayId = if (next) null else _dictionaryFilter.value.selectedPathwayId
        )
    }

    fun updateRegisterFilter(register: SpeechRegister?) {
        _dictionaryPageLimit.value = DEFAULT_DICT_PAGE_SIZE
        _dictionaryFilter.value = _dictionaryFilter.value.copy(selectedRegister = register)
    }

    fun updatePosFilter(posCode: String?) {
        _dictionaryPageLimit.value = DEFAULT_DICT_PAGE_SIZE
        _dictionaryFilter.value = _dictionaryFilter.value.copy(selectedPosCode = posCode)
    }

    fun updateSourceFilter(sourceId: String?) {
        _dictionaryPageLimit.value = DEFAULT_DICT_PAGE_SIZE
        _dictionaryFilter.value = _dictionaryFilter.value.copy(selectedSourceId = sourceId)
    }

    fun updateValidationFilter(validationFilter: String?) {
        _dictionaryPageLimit.value = DEFAULT_DICT_PAGE_SIZE
        _dictionaryFilter.value = _dictionaryFilter.value.copy(selectedValidationFilter = validationFilter)
    }

    fun toggleOnlyWithAudioFilter() {
        _dictionaryPageLimit.value = DEFAULT_DICT_PAGE_SIZE
        _dictionaryFilter.value = _dictionaryFilter.value.copy(
            onlyWithAudio = !_dictionaryFilter.value.onlyWithAudio
        )
    }

    fun loadMoreDictionaryEntries() {
        _dictionaryPageLimit.value = _dictionaryPageLimit.value + DEFAULT_DICT_PAGE_SIZE
    }

    fun clearDictionaryFilters() {
        _dictionaryPageLimit.value = DEFAULT_DICT_PAGE_SIZE
        _dictionaryFilter.value = DictionaryFilterState()
    }

    fun importDictionaryData(rawText: String, isJson: Boolean) {
        viewModelScope.launch {
            try {
                val parsed = if (isJson) {
                    DictionaryImportExport.parseJson(rawText)
                } else {
                    DictionaryImportExport.parseCsv(rawText)
                }
                if (parsed.isEmpty()) {
                    _statusBanner.value = "Tidak ada entri valid yang ditemukan. Periksa format data."
                } else {
                    val count = repository.importDictionaryEntries(parsed)
                    _dictionaryRefreshTick.value += 1
                    _statusBanner.value = "Berhasil mengimpor $count entri kosakata ke Kamus Digital."
                }
            } catch (e: Exception) {
                _statusBanner.value = "Gagal membaca format impor: ${e.localizedMessage ?: "format tidak valid"}"
            }
        }
    }

    fun dismissBanner() {
        _statusBanner.value = null
    }

    companion object {
        private const val DEFAULT_DICT_PAGE_SIZE = 80
    }
}
