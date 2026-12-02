package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        PathwayProgressEntity::class,
        LearningHistoryEntity::class,
        DictionaryEntryEntity::class,
        AudioAssetEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class SalingoDatabase : RoomDatabase() {
    abstract fun pathwayProgressDao(): PathwayProgressDao
    abstract fun learningHistoryDao(): LearningHistoryDao
    abstract fun dictionaryDao(): DictionaryDao
    abstract fun audioAssetDao(): AudioAssetDao

    companion object {
        @Volatile
        private var INSTANCE: SalingoDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `audio_assets` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `fileName` TEXT NOT NULL,
                        `storedFilePath` TEXT NOT NULL,
                        `mimeType` TEXT NOT NULL,
                        `durationMs` INTEGER NOT NULL,
                        `vocabularyEntryId` TEXT NOT NULL,
                        `lessonId` TEXT NOT NULL,
                        `pathwayId` TEXT NOT NULL,
                        `dialectLabel` TEXT NOT NULL,
                        `speechRegister` TEXT NOT NULL,
                        `speakerName` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `sourceInfo` TEXT NOT NULL,
                        `validationStatus` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): SalingoDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SalingoDatabase::class.java,
                    "salingo_local.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
