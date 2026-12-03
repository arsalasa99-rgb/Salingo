package com.example.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "pathway_progress")
data class PathwayProgressEntity(
    @PrimaryKey val pathwayId: String,
    val completedLevelIdsCsv: String = "",
    val unlockedLevelNumber: Int = 1,
    val completedUnitIdsCsv: String = "",
    val totalCompletedSessions: Int = 0,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "learning_history")
data class LearningHistoryEntity(
    @PrimaryKey val id: String,
    val pathwayId: String,
    val levelId: String,
    val unitId: String,
    val lessonTitle: String,
    val correctCount: Int,
    val totalCount: Int,
    val activityDate: String,
    val completedAtMillis: Long
)

@Entity(tableName = "dictionary_entries")
data class DictionaryEntryEntity(
    @PrimaryKey val entryId: String,
    val originalVocabulary: String,
    val normalizedDisplayForm: String,
    val indonesianMeaning: String,
    val dialectOrSubdialectLabel: String,
    val regionalLabel: String,
    val speechRegister: String,
    val wordClass: String,
    val exampleSentence: String,
    val exampleTranslation: String,
    val sourceDocument: String,
    val sourcePage: String,
    val validationStatus: String,
    val pathwayIdsCsv: String,
    val pronunciationNote: String,
    val verifiedAudioPath: String? = null
)

@Entity(tableName = "audio_assets")
data class AudioAssetEntity(
    @PrimaryKey val id: String,
    val title: String,
    val fileName: String,
    val storedFilePath: String,
    val mimeType: String,
    val durationMs: Long = 0L,
    val vocabularyEntryId: String = "",
    val lessonId: String = "",
    val pathwayId: String = "",
    val dialectLabel: String = "",
    val speechRegister: String = "UMUM",
    val speakerName: String = "",
    val description: String = "",
    val sourceInfo: String = "",
    val validationStatus: String = "TEMPORARY_UNVERIFIED",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "vocabulary_mastery",
    primaryKeys = ["pathwayId", "entryId"]
)
data class VocabularyMasteryEntity(
    val pathwayId: String,
    val entryId: String,
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
    val needsReview: Boolean = false,
    val lastAttemptMillis: Long = System.currentTimeMillis()
)

@Dao
interface PathwayProgressDao {
    @Query("SELECT * FROM pathway_progress")
    fun observeAllProgress(): Flow<List<PathwayProgressEntity>>

    @Query("SELECT * FROM pathway_progress WHERE pathwayId = :pathwayId LIMIT 1")
    suspend fun getProgress(pathwayId: String): PathwayProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgress(entity: PathwayProgressEntity)
}

@Dao
interface LearningHistoryDao {
    @Query("SELECT * FROM learning_history ORDER BY completedAtMillis DESC LIMIT 50")
    fun observeRecentHistory(): Flow<List<LearningHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(entity: LearningHistoryEntity)
}

@Dao
interface DictionaryDao {
    @Query("SELECT * FROM dictionary_entries ORDER BY normalizedDisplayForm ASC")
    fun observeAllEntries(): Flow<List<DictionaryEntryEntity>>

    @Query("SELECT COUNT(*) FROM dictionary_entries")
    suspend fun countEntries(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<DictionaryEntryEntity>)

    @Query("UPDATE dictionary_entries SET verifiedAudioPath = :audioPath WHERE entryId = :entryId")
    suspend fun updateVerifiedAudioPath(entryId: String, audioPath: String?)
}

@Dao
interface AudioAssetDao {
    @Query("SELECT * FROM audio_assets ORDER BY updatedAtMillis DESC")
    fun observeAllAudioAssets(): Flow<List<AudioAssetEntity>>

    @Query("SELECT * FROM audio_assets WHERE vocabularyEntryId = :entryId ORDER BY updatedAtMillis DESC")
    suspend fun getAudioAssetsForVocabulary(entryId: String): List<AudioAssetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAudioAsset(entity: AudioAssetEntity)

    @Query("DELETE FROM audio_assets WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface VocabularyMasteryDao {
    @Query("SELECT * FROM vocabulary_mastery")
    fun observeAllMastery(): Flow<List<VocabularyMasteryEntity>>

    @Query("SELECT * FROM vocabulary_mastery WHERE pathwayId = :pathwayId ORDER BY needsReview DESC, wrongCount DESC, lastAttemptMillis ASC")
    suspend fun getMasteryForPathway(pathwayId: String): List<VocabularyMasteryEntity>

    @Query("SELECT * FROM vocabulary_mastery WHERE pathwayId = :pathwayId AND entryId = :entryId LIMIT 1")
    suspend fun getMasteryRecord(pathwayId: String, entryId: String): VocabularyMasteryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMastery(entity: VocabularyMasteryEntity)
}
