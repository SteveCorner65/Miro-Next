package com.stevecorner65.miro.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        MediaEntity::class,
        DownloadRecordEntity::class,
        HistoryEntryEntity::class,
        BookmarkEntity::class,
        ExtensionRepoEntity::class,
        TranslationCacheEntity::class,
        CharacterGlossaryEntity::class,
        RewardEventEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class MiroDatabase : RoomDatabase() {
    abstract fun miroDao(): MiroDao

    companion object {
        @Volatile
        private var instance: MiroDatabase? = null

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `translation_cache` (
                        `cacheKey` TEXT NOT NULL,
                        `mediaId` TEXT NOT NULL,
                        `chapterId` TEXT NOT NULL,
                        `pageIndex` INTEGER NOT NULL,
                        `sourceLang` TEXT NOT NULL,
                        `targetLang` TEXT NOT NULL,
                        `translatedLinesJson` TEXT NOT NULL,
                        `qualityScore` REAL NOT NULL,
                        `engineMode` TEXT NOT NULL,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`cacheKey`)
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `character_glossary` (
                        `mediaId` TEXT NOT NULL,
                        `originalName` TEXT NOT NULL,
                        `arabicName` TEXT NOT NULL,
                        `gender` TEXT NOT NULL,
                        `roleNote` TEXT NOT NULL,
                        PRIMARY KEY(`mediaId`, `originalName`)
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `reward_events` (
                        `rewardEventId` TEXT NOT NULL,
                        `entitlementSource` TEXT NOT NULL,
                        `deltaUnlocks` INTEGER NOT NULL,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`rewardEventId`)
                    )
                    """.trimIndent(),
                )
            }
        }

        fun getInstance(context: Context): MiroDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    MiroDatabase::class.java,
                    "miro_next.db",
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
    }
}

