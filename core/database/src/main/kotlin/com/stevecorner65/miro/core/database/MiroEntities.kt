package com.stevecorner65.miro.core.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.stevecorner65.miro.core.model.ContentStatus
import com.stevecorner65.miro.core.model.ExtensionRepo
import com.stevecorner65.miro.core.model.ExtensionType
import com.stevecorner65.miro.core.model.LibraryStatus
import com.stevecorner65.miro.core.model.MediaItem
import com.stevecorner65.miro.core.model.MediaType

@Entity(
    tableName = "media_items",
    indices = [Index(value = ["canonicalKey"], unique = true)],
)
data class MediaEntity(
    @PrimaryKey val id: String,
    val canonicalKey: String,
    val titleAr: String,
    val titleEn: String,
    val titleOriginal: String,
    val type: String,
    val status: String,
    val genresCsv: String,
    val synopsisAr: String,
    val synopsisEn: String,
    val totalUnits: Int,
    val completedUnits: Int,
    val lastPageIndex: Int,
    val lastPlaybackPositionMs: Long,
    val rating: Double,
    val isFavorite: Boolean,
    val libraryStatus: String?,
    val accentColorHex: Long,
    val coverUrl: String,
    val isRealSource: Boolean,
    val preferredSourceId: String?,
    val updatedAtEpochMs: Long,
) {
    fun toDomain(): MediaItem = MediaItem(
        id = id,
        canonicalKey = canonicalKey,
        titleAr = titleAr,
        titleEn = titleEn,
        titleOriginal = titleOriginal,
        type = runCatching { MediaType.valueOf(type) }.getOrDefault(MediaType.MANGA),
        status = runCatching { ContentStatus.valueOf(status) }.getOrDefault(ContentStatus.ONGOING),
        genres = genresCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
        synopsisAr = synopsisAr,
        synopsisEn = synopsisEn,
        totalUnits = totalUnits,
        completedUnits = completedUnits,
        lastPageIndex = lastPageIndex,
        lastPlaybackPositionMs = lastPlaybackPositionMs,
        rating = rating,
        isFavorite = isFavorite,
        libraryStatus = libraryStatus?.let { runCatching { LibraryStatus.valueOf(it) }.getOrNull() },
        accentColorHex = accentColorHex,
        preferredSourceId = preferredSourceId,
        updatedAtEpochMs = updatedAtEpochMs,
        coverUrl = coverUrl,
        isRealSource = isRealSource,
    )

    companion object {
        fun fromDomain(item: MediaItem): MediaEntity = MediaEntity(
            id = item.id,
            canonicalKey = item.canonicalKey,
            titleAr = item.titleAr,
            titleEn = item.titleEn,
            titleOriginal = item.titleOriginal,
            type = item.type.name,
            status = item.status.name,
            genresCsv = item.genres.joinToString(","),
            synopsisAr = item.synopsisAr,
            synopsisEn = item.synopsisEn,
            totalUnits = item.totalUnits,
            completedUnits = item.completedUnits,
            lastPageIndex = item.lastPageIndex,
            lastPlaybackPositionMs = item.lastPlaybackPositionMs,
            rating = item.rating,
            isFavorite = item.isFavorite,
            libraryStatus = item.libraryStatus?.name,
            accentColorHex = item.accentColorHex,
            coverUrl = item.coverUrl,
            isRealSource = item.isRealSource,
            preferredSourceId = item.preferredSourceId,
            updatedAtEpochMs = item.updatedAtEpochMs,
        )
    }
}

@Entity(tableName = "download_records")
data class DownloadRecordEntity(
    @PrimaryKey val chapterId: String,
    val mediaId: String,
    val chapterTitle: String,
    val status: String, // PENDING, DOWNLOADING, COMPLETED, FAILED
    val downloadedPages: Int,
    val totalPages: Int,
    val localDirPath: String,
    val sizeBytes: Long,
    val errorMessage: String? = null,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "history_entries")
data class HistoryEntryEntity(
    @PrimaryKey(autoGenerate = true) val entryId: Long = 0,
    val mediaId: String,
    val unitLabel: String,
    val pageOrPosition: Long,
    val visitedAtEpochMs: Long,
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey val bookmarkId: String,
    val mediaId: String,
    val chapterId: String,
    val pageOrOffset: Int,
    val note: String,
    val createdAtEpochMs: Long,
)

@Entity(tableName = "extension_repos")
data class ExtensionRepoEntity(
    @PrimaryKey val id: String,
    val name: String,
    val url: String,
    val type: String,
    val enabled: Boolean,
) {
    fun toDomain(): ExtensionRepo = ExtensionRepo(
        id = id,
        name = name,
        url = url,
        type = runCatching { ExtensionType.valueOf(type) }.getOrDefault(ExtensionType.MIHON),
        enabled = enabled,
    )

    companion object {
        fun fromDomain(repo: ExtensionRepo): ExtensionRepoEntity = ExtensionRepoEntity(
            id = repo.id,
            name = repo.name,
            url = repo.url,
            type = repo.type.name,
            enabled = repo.enabled,
        )
    }
}

@Entity(tableName = "translation_cache")
data class TranslationCacheEntity(
    @PrimaryKey val cacheKey: String,
    val mediaId: String,
    val chapterId: String,
    val pageIndex: Int,
    val sourceLang: String,
    val targetLang: String,
    val translatedLinesJson: String,
    val qualityScore: Float,
    val engineMode: String,
    val createdAtEpochMs: Long,
)

@Entity(
    tableName = "character_glossary",
    primaryKeys = ["mediaId", "originalName"],
)
data class CharacterGlossaryEntity(
    val mediaId: String,
    val originalName: String,
    val arabicName: String,
    val gender: String,
    val roleNote: String,
)

@Entity(tableName = "reward_events")
data class RewardEventEntity(
    @PrimaryKey val rewardEventId: String,
    val entitlementSource: String,
    val deltaUnlocks: Int,
    val createdAtEpochMs: Long,
)

