package com.stevecorner65.miro.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class MediaType {
    MANGA,
    MANHWA,
    WEBTOON,
    ANIME,
    LIGHT_NOVEL,
}

@Serializable
enum class ContentStatus {
    ONGOING,
    COMPLETED,
    HIATUS,
    UPCOMING,
}

@Serializable
enum class LibraryStatus {
    READING_WATCHING,
    COMPLETED,
    PLAN_TO_CONSUME,
    ON_HOLD,
    DROPPED,
}

@Serializable
enum class TrackerService {
    ANILIST,
    MYANIMELIST,
    MANGABAKA,
}

@Serializable
enum class UiProfile {
    DARTOTSU,
    YUGEN,
    YORUMI,
}

@Serializable
enum class AppLanguage(val code: String, val isRtl: Boolean) {
    ARABIC("ar", true),
    ENGLISH("en", false),
}

@Serializable
enum class ReaderMode {
    VERTICAL_SCROLL,
    WEBTOON,
    HORIZONTAL_SINGLE,
    HORIZONTAL_DOUBLE,
}

@Serializable
enum class ReadingDirection {
    RTL,
    LTR,
}

@Serializable
data class SourceIdentity(
    val sourceId: String,
    val sourceName: String,
    val externalId: String,
)

@Serializable
data class TrackerLink(
    val service: TrackerService,
    val remoteId: String,
    val progress: Int = 0,
    val score: Double = 0.0,
    val updatedAtEpochMs: Long = 0L,
)

@Serializable
data class MediaItem(
    val id: String,
    val canonicalKey: String,
    val titleAr: String,
    val titleEn: String,
    val titleOriginal: String = "",
    val type: MediaType,
    val status: ContentStatus,
    val genres: List<String> = emptyList(),
    val synopsisAr: String = "",
    val synopsisEn: String = "",
    val totalUnits: Int = 0,
    val completedUnits: Int = 0,
    val lastPageIndex: Int = 0,
    val lastPlaybackPositionMs: Long = 0L,
    val rating: Double = 0.0,
    val isFavorite: Boolean = false,
    val libraryStatus: LibraryStatus? = null,
    val customLists: List<String> = emptyList(),
    val accentColorHex: Long = 0xFF6750A4,
    val sources: List<SourceIdentity> = emptyList(),
    val preferredSourceId: String? = null,
    val trackerLinks: List<TrackerLink> = emptyList(),
    val linkedAdaptationId: String? = null,
    val updatedAtEpochMs: Long = 0L,
    val coverUrl: String = "",
    val isRealSource: Boolean = false,
) {
    val progressFraction: Float
        get() = if (totalUnits <= 0) 0f else (completedUnits.toFloat() / totalUnits.toFloat()).coerceIn(0f, 1f)
}

@Serializable
data class ChapterUnit(
    val id: String,
    val mediaId: String,
    val number: Double,
    val titleAr: String,
    val titleEn: String,
    val pageCount: Int,
    val isDownloaded: Boolean = false,
    val sourceId: String = "local",
)

@Serializable
data class EpisodeUnit(
    val id: String,
    val mediaId: String,
    val number: Int,
    val titleAr: String,
    val titleEn: String,
    val durationMs: Long,
    val streamUrl: String = "",
    val availableQualities: List<String> = listOf("1080p", "720p", "480p", "Auto"),
    val availableSubtitles: List<String> = listOf("العربية", "English", "Off"),
    val availableAudio: List<String> = listOf("Japanese", "Arabic"),
    val introStartMs: Long? = null,
    val introEndMs: Long? = null,
    val isDownloaded: Boolean = false,
)
