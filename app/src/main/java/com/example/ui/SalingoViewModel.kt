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
import com.example.data.model.CurriculumLevel
import com.example.data.model.CurriculumSection
import com.example.data.model.CurriculumUnit
import com.example.data.model.DictionaryEntry
import com.example.data.model.LearningHistoryItem
import com.example.data.model.LearningPathway
import com.example.data.model.PathwayProgressState
import com.example.data.model.SearchDirection
import com.example.data.model.SpeechRegister
import com.example.data.model.StreakInfo
import com.example.data.repository.SalingoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DictionaryFilterState(
    val query: String = "",
    val direction: SearchDirection = SearchDirection.ALL,
    val selectedPathwayId: String? = null,
    val selectedDialectOrRegion: String? = null,
    val selectedRegister: SpeechRegister? = null
)

data class SalingoAppUiState(
    val isPrefsLoaded: Boolean = false,
    val prefs: UserPrefsSnapshot = UserPrefsSnapshot(),
    val activePathway: LearningPathway = SasakLinguisticCatalog.learningPathways.first(),
    val sections: List<CurriculumSection> = CurriculumCatalog.buildCurriculumForPathway(SasakLinguisticCatalog.PATHWAY_NGENO_NGENE),
    val allProgress: Map<String, PathwayProgressState> = emptyMap(),
    val activeProgress: PathwayProgressState = PathwayProgressState(SasakLinguisticCatalog.PATHWAY_NGENO_NGENE),
    val recentHistory: List<LearningHistoryItem> = emptyList(),
    val allDictionaryEntries: List<DictionaryEntry> = SasakLinguisticCatalog.dictionaryEntries,
    val filteredDictionaryEntries: List<DictionaryEntry> = SasakLinguisticCatalog.dictionaryEntries,
    val dictionaryFilter: DictionaryFilterState = DictionaryFilterState(),
    val availableDialectsAndRegions: List<String> = emptyList(),
    val audioAssets: List<AudioAsset> = emptyList(),
    val statusBannerMessage: String? = null
)

class SalingoViewModel(
    private val repository: SalingoRepository,
    private val audioRepository: AudioRepository
) : ViewModel() {

    private val _dictionaryFilter = MutableStateFlow(DictionaryFilterState())
    private val _statusBanner = MutableStateFlow<String?>(null)
    private val _lastStreakCelebration = MutableStateFlow<StreakInfo?>(null)
    val lastStreakCelebration: StateFlow<StreakInfo?> = _lastStreakCelebration.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureDictionarySeeded()
        }
    }

    val uiState: StateFlow<SalingoAppUiState> = combine(
        repository.userPrefs,
        repository.allPathwayProgress,
        repository.recentHistory,
        repository.dictionaryEntries,
        audioRepository.allAudioAssets,
        _dictionaryFilter,
        _statusBanner
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val prefs = values[0] as UserPrefsSnapshot
        @Suppress("UNCHECKED_CAST")
        val progressMap = values[1] as Map<String, PathwayProgressState>
        @Suppress("UNCHECKED_CAST")
        val history = values[2] as List<LearningHistoryItem>
        @Suppress("UNCHECKED_CAST")
        val dictionary = values[3] as List<DictionaryEntry>
        @Suppress("UNCHECKED_CAST")
        val audioAssets = values[4] as List<AudioAsset>
        val filter = values[5] as DictionaryFilterState
        val banner = values[6] as String?

        val activePathway = SasakLinguisticCatalog.pathwayById(prefs.activePathwayId)
        val sections = CurriculumCatalog.buildCurriculumForPathway(activePathway.id)
        val defaultUnlocked = if (activePathway.id == SasakLinguisticCatalog.PATHWAY_BASA_ALUS) 33 else 1
        val activeProgress = progressMap[activePathway.id]
            ?: PathwayProgressState(pathwayId = activePathway.id, unlockedLevelNumber = defaultUnlocked)

        val filteredDict = applyDictionaryFilters(dictionary, filter)
        val dialects = dictionary.map { it.dialectOrSubdialectLabel }.distinct().sorted()

        SalingoAppUiState(
            isPrefsLoaded = true,
            prefs = prefs,
            activePathway = activePathway,
            sections = sections,
            allProgress = progressMap,
            activeProgress = activeProgress,
            recentHistory = history,
            allDictionaryEntries = dictionary,
            filteredDictionaryEntries = filteredDict,
            dictionaryFilter = filter,
            availableDialectsAndRegions = dialects,
            audioAssets = audioAssets,
            statusBannerMessage = banner
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = SalingoAppUiState()
    )

    fun isAudioPlayable(asset: AudioAsset): Boolean = audioRepository.isAudioFilePlayable(asset)

    fun findAudioForVocabulary(entry: DictionaryEntry): AudioAsset? {
        return AudioRepository.resolveForVocabulary(
            assets = uiState.value.audioAssets,
            entryId = entry.entryId,
            vocabDisplayForm = entry.normalizedDisplayForm,
            isFilePlayable = ::isAudioPlayable
        )
    }

    fun findAudioForExercise(lessonId: String, highlightText: String, correctAnswer: String): AudioAsset? {
        return AudioRepository.resolveForExercise(
            assets = uiState.value.audioAssets,
            lessonId = lessonId,
            highlightText = highlightText,
            correctAnswer = correctAnswer,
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
                totalCount = totalCount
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
        _dictionaryFilter.value = _dictionaryFilter.value.copy(query = query)
    }

    fun updateSearchDirection(direction: SearchDirection) {
        _dictionaryFilter.value = _dictionaryFilter.value.copy(direction = direction)
    }

    fun updatePathwayFilter(pathwayId: String?) {
        _dictionaryFilter.value = _dictionaryFilter.value.copy(selectedPathwayId = pathwayId)
    }

    fun updateDialectFilter(dialect: String?) {
        _dictionaryFilter.value = _dictionaryFilter.value.copy(selectedDialectOrRegion = dialect)
    }

    fun updateRegisterFilter(register: SpeechRegister?) {
        _dictionaryFilter.value = _dictionaryFilter.value.copy(selectedRegister = register)
    }

    fun clearDictionaryFilters() {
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

    private fun applyDictionaryFilters(
        entries: List<DictionaryEntry>,
        filter: DictionaryFilterState
    ): List<DictionaryEntry> {
        val q = filter.query.trim().lowercase()
        return entries.filter { entry ->
            val matchesQuery = if (q.isEmpty()) {
                true
            } else {
                when (filter.direction) {
                    SearchDirection.SASAK_TO_INDO ->
                        entry.originalVocabulary.lowercase().contains(q) ||
                            entry.normalizedDisplayForm.lowercase().contains(q) ||
                            entry.exampleSentence.lowercase().contains(q)
                    SearchDirection.INDO_TO_SASAK ->
                        entry.indonesianMeaning.lowercase().contains(q) ||
                            entry.exampleTranslation.lowercase().contains(q)
                    SearchDirection.ALL ->
                        entry.originalVocabulary.lowercase().contains(q) ||
                            entry.normalizedDisplayForm.lowercase().contains(q) ||
                            entry.indonesianMeaning.lowercase().contains(q) ||
                            entry.exampleSentence.lowercase().contains(q) ||
                            entry.exampleTranslation.lowercase().contains(q) ||
                            entry.regionalLabel.lowercase().contains(q)
                }
            }
            val matchesPathway = filter.selectedPathwayId == null ||
                entry.pathwayIds.contains(filter.selectedPathwayId)
            val matchesDialect = filter.selectedDialectOrRegion == null ||
                entry.dialectOrSubdialectLabel == filter.selectedDialectOrRegion ||
                entry.regionalLabel == filter.selectedDialectOrRegion
            val matchesRegister = filter.selectedRegister == null ||
                entry.speechRegister == filter.selectedRegister

            matchesQuery && matchesPathway && matchesDialect && matchesRegister
        }
    }
}
