package com.stevecorner65.miro.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MiroDao {
    // --- Media Library ---
    @Query("SELECT * FROM media_items ORDER BY updatedAtEpochMs DESC")
    fun observeAllMedia(): Flow<List<MediaEntity>>

    @Query("SELECT * FROM media_items WHERE id = :id LIMIT 1")
    suspend fun getMediaById(id: String): MediaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMedia(item: MediaEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMediaAll(items: List<MediaEntity>)

    @Query("UPDATE media_items SET isFavorite = :favorite, updatedAtEpochMs = :updatedAt WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean, updatedAt: Long)

    @Query("UPDATE media_items SET completedUnits = :completedUnits, lastPageIndex = :pageIndex, updatedAtEpochMs = :updatedAt WHERE id = :id")
    suspend fun updateReaderProgress(id: String, completedUnits: Int, pageIndex: Int, updatedAt: Long)

    @Query("UPDATE media_items SET completedUnits = :completedUnits, lastPlaybackPositionMs = :positionMs, updatedAtEpochMs = :updatedAt WHERE id = :id")
    suspend fun updatePlayerProgress(id: String, completedUnits: Int, positionMs: Long, updatedAt: Long)

    // --- Downloads ---
    @Query("SELECT * FROM download_records ORDER BY updatedAtEpochMs DESC")
    fun observeDownloads(): Flow<List<DownloadRecordEntity>>

    @Query("SELECT * FROM download_records WHERE chapterId = :chapterId LIMIT 1")
    suspend fun getDownload(chapterId: String): DownloadRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDownload(record: DownloadRecordEntity)

    @Query("DELETE FROM download_records WHERE chapterId = :chapterId")
    suspend fun deleteDownload(chapterId: String)

    // --- History ---
    @Query("SELECT * FROM history_entries ORDER BY visitedAtEpochMs DESC LIMIT 100")
    fun observeHistory(): Flow<List<HistoryEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(entry: HistoryEntryEntity)

    // --- Bookmarks ---
    @Query("SELECT * FROM bookmarks WHERE mediaId = :mediaId ORDER BY createdAtEpochMs DESC")
    fun observeBookmarksForMedia(mediaId: String): Flow<List<BookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE bookmarkId = :bookmarkId")
    suspend fun deleteBookmark(bookmarkId: String)

    // --- Extension Repositories ---
    @Query("SELECT * FROM extension_repos")
    fun observeRepos(): Flow<List<ExtensionRepoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRepo(repo: ExtensionRepoEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRepos(repos: List<ExtensionRepoEntity>)

    @Query("DELETE FROM extension_repos WHERE id = :repoId")
    suspend fun deleteRepo(repoId: String)

    // --- Translation Cache ---
    @Query("SELECT * FROM translation_cache WHERE cacheKey = :cacheKey LIMIT 1")
    suspend fun getCachedTranslation(cacheKey: String): TranslationCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCachedTranslation(entry: TranslationCacheEntity)

    @Query("SELECT COUNT(*) FROM translation_cache")
    suspend fun countCachedTranslations(): Int

    // --- Character Glossary ---
    @Query("SELECT * FROM character_glossary WHERE mediaId = :mediaId")
    suspend fun getGlossaryForMedia(mediaId: String): List<CharacterGlossaryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGlossaryEntry(entry: CharacterGlossaryEntity)

    // --- Reward Ledger ---
    @Query("SELECT * FROM reward_events ORDER BY createdAtEpochMs DESC LIMIT 50")
    fun observeRewardEvents(): Flow<List<RewardEventEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertRewardEvent(event: RewardEventEntity): Long
}

