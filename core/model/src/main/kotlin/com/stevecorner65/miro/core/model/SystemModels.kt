package com.stevecorner65.miro.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class TranslationMode {
    LOCAL_ON_DEVICE,
    CLOUD_LLM,
}

@Serializable
enum class TranslationStage {
    IDLE,
    LOADING_IMAGE,
    DETECTING_TEXT,
    OCR_EXTRACTING,
    GROUPING_DIALOGUE,
    COLLECTING_CONTEXT,
    TRANSLATING,
    REMOVING_TEXT,
    RECONSTRUCTING_BACKGROUND,
    TYPESETTING,
    CACHING,
    COMPLETED,
    FAILED,
}

@Serializable
data class TranslationConfig(
    val enabled: Boolean = false,
    val mode: TranslationMode = TranslationMode.LOCAL_ON_DEVICE,
    val sourceLanguage: String = "ja",
    val targetLanguage: String = "ar",
    val cloudEndpoint: String = "",
    val cloudModel: String = "",
    val cloudConsentGranted: Boolean = false,
    val preserveOriginalImages: Boolean = true,
    val adaptiveFontSizing: Boolean = true,
    val soundEffectHandling: Boolean = true,
    val localModelsReady: Boolean = false,
)

@Serializable
data class TranslationJob(
    val id: String,
    val mediaId: String,
    val chapterId: String,
    val pageIndex: Int,
    val mode: TranslationMode,
    val stage: TranslationStage = TranslationStage.IDLE,
    val progress: Float = 0f,
    val errorMessage: String? = null,
    val cachedResultAvailable: Boolean = false,
)

@Serializable
enum class ExtensionType {
    MIHON,
    TACHIYOMI_COMPAT,
    ANIYOMI,
    TSUNDOKU,
    LNREADER_JS,
    LOCAL_IMPORT,
}

@Serializable
data class ExtensionRepo(
    val id: String,
    val name: String,
    val url: String,
    val type: ExtensionType,
    val enabled: Boolean = true,
)

@Serializable
data class ExtensionInfo(
    val id: String,
    val name: String,
    val version: String,
    val type: ExtensionType,
    val repoId: String,
    val language: String,
    val installed: Boolean = false,
    val enabled: Boolean = true,
    val hasUpdate: Boolean = false,
    val compatibilityNote: String? = null,
    val signatureVerified: Boolean = false,
)

@Serializable
data class AppPreferences(
    val uiProfile: UiProfile = UiProfile.YUGEN,
    val language: AppLanguage = AppLanguage.ARABIC,
    val readerMode: ReaderMode = ReaderMode.WEBTOON,
    val readingDirection: ReadingDirection = ReadingDirection.RTL,
    val readerPageSpacingDp: Int = 4,
    val readerDarkBackground: Boolean = true,
    val playerSpeed: Float = 1.0f,
    val playerAutoSkipIntro: Boolean = true,
    val cardDensityCompact: Boolean = false,
    val translationConfig: TranslationConfig = TranslationConfig(),
)

@Serializable
data class ProgressSnapshot(
    val mediaId: String,
    val completedUnits: Int,
    val lastPageIndex: Int,
    val lastPlaybackPositionMs: Long,
    val isFavorite: Boolean,
    val libraryStatus: LibraryStatus?,
    val updatedAtEpochMs: Long,
)

@Serializable
data class BackupPayload(
    val schemaVersion: Int = 1,
    val appId: String = "com.stevecorner65.miro",
    val createdAtEpochMs: Long,
    val preferences: AppPreferences,
    val progressItems: List<ProgressSnapshot>,
    val customRepos: List<ExtensionRepo>,
    val checksumSha256: String,
)
