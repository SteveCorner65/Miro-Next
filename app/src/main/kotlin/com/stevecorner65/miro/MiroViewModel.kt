package com.stevecorner65.miro

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import android.os.Build
import com.stevecorner65.miro.core.data.AniListClient
import com.stevecorner65.miro.core.data.BackupManager
import com.stevecorner65.miro.core.data.ChapterAccessController
import com.stevecorner65.miro.core.data.CloudTranslationClient
import com.stevecorner65.miro.core.data.CrossSourceMatcher
import com.stevecorner65.miro.core.data.ExtensionRepoClient
import com.stevecorner65.miro.core.data.JikanAnimeClient
import com.stevecorner65.miro.core.data.KitsuClient
import com.stevecorner65.miro.core.data.LocalModelManager
import com.stevecorner65.miro.core.data.MangaDexSourceClient
import com.stevecorner65.miro.core.data.MyAnimeListAuthClient
import com.stevecorner65.miro.core.data.ProgressionEngine
import com.stevecorner65.miro.core.data.SampleCatalog
import com.stevecorner65.miro.core.data.TranslationQueueController
import com.stevecorner65.miro.core.database.DownloadRecordEntity
import com.stevecorner65.miro.core.database.ExtensionRepoEntity
import com.stevecorner65.miro.core.database.HistoryEntryEntity
import com.stevecorner65.miro.core.database.MediaEntity
import com.stevecorner65.miro.core.database.MiroDatabase
import com.stevecorner65.miro.core.database.TranslationCacheEntity
import com.stevecorner65.miro.core.model.AccessBalance
import com.stevecorner65.miro.core.model.AppLanguage
import com.stevecorner65.miro.core.model.AppPreferences
import com.stevecorner65.miro.core.model.BackupPayload
import com.stevecorner65.miro.core.model.ChapterUnit
import com.stevecorner65.miro.core.model.ExtensionInfo
import com.stevecorner65.miro.core.model.ExtensionRepo
import com.stevecorner65.miro.core.model.ExtensionType
import com.stevecorner65.miro.core.model.LocalModelStatus
import com.stevecorner65.miro.core.model.MediaItem
import com.stevecorner65.miro.core.model.MediaType
import com.stevecorner65.miro.core.model.ProgressSnapshot
import com.stevecorner65.miro.core.model.ReaderMode
import com.stevecorner65.miro.core.model.ReadingDirection
import com.stevecorner65.miro.core.model.RewardPolicyConfig
import com.stevecorner65.miro.core.model.SourceHealthStatus
import com.stevecorner65.miro.core.model.TranslationConfig
import com.stevecorner65.miro.core.model.TranslationMode
import com.stevecorner65.miro.core.model.UiProfile
import com.stevecorner65.miro.core.model.UserProgressionState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

data class MiroUiState(
    val preferences: AppPreferences = AppPreferences(),
    val items: List<MediaItem> = SampleCatalog.items,
    val downloads: List<DownloadRecordEntity> = emptyList(),
    val history: List<HistoryEntryEntity> = emptyList(),
    val isSearchingLive: Boolean = false,
    val activeChapters: List<ChapterUnit> = emptyList(),
    val activePageUrls: List<String> = emptyList(),
    val isOfflineChapterLoaded: Boolean = false,
    val isLoadingReader: Boolean = false,
    val lastTranslatedText: String = "",
    val lastQualityScore: Float? = null,
    val cachedTranslationsCount: Int = 0,
    val isTranslating: Boolean = false,
    val hasCloudApiKey: Boolean = false,
    val hasAniListToken: Boolean = false,
    val hasMalToken: Boolean = false,
    val localModelStatuses: List<LocalModelStatus> = emptyList(),
    val sourceHealth: List<SourceHealthStatus> = emptyList(),
    val rewardPolicy: RewardPolicyConfig = RewardPolicyConfig(),
    val accessBalance: AccessBalance = AccessBalance(10, 0, 0, 0),
    val progression: UserProgressionState = UserProgressionState(),
    val repos: List<ExtensionRepo> = SampleCatalog.defaultRepos,
    val extensions: List<ExtensionInfo> = SampleCatalog.sampleExtensions,
    val isRefreshingRepos: Boolean = false,
    val lastBackupJson: String = "",
    val statusBanner: String? = null,
)

class MiroViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val prefsStore = application.getSharedPreferences("miro_prefs_v2", Context.MODE_PRIVATE)
    private val credentialStore = SecureCredentialStore(application)
    private val dao = MiroDatabase.getInstance(application).miroDao()
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private val mangaDexClient = MangaDexSourceClient()
    private val aniListClient = AniListClient()
    private val jikanClient = JikanAnimeClient()
    private val kitsuClient = KitsuClient()
    private val malAuthClient = MyAnimeListAuthClient()
    private val extensionRepoClient = ExtensionRepoClient()
    private val cloudTranslationClient = CloudTranslationClient()
    private val accessController = ChapterAccessController(RewardPolicyConfig())
    val translationQueue = TranslationQueueController(maxQueueSize = 6)

    private val _state = MutableStateFlow(
        MiroUiState(
            preferences = loadPreferences(),
            hasCloudApiKey = credentialStore.hasApiKey(),
            hasAniListToken = credentialStore.hasAniListToken(),
            hasMalToken = credentialStore.hasMalToken(),
            localModelStatuses = evaluateLocalModels(application),
            sourceHealth = buildSourceHealthList(),
            rewardPolicy = accessController.policy,
            accessBalance = accessController.initialBalance(),
            progression = loadProgression(),
        ),
    )
    val state: StateFlow<MiroUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val existingMedia = dao.observeAllMedia().first()
            if (existingMedia.isEmpty()) {
                dao.upsertMediaAll(SampleCatalog.items.map(MediaEntity::fromDomain))
            }
            val existingRepos = dao.observeRepos().first()
            if (existingRepos.isEmpty()) {
                dao.upsertRepos(SampleCatalog.defaultRepos.map(ExtensionRepoEntity::fromDomain))
            }
            val cacheCount = runCatching { dao.countCachedTranslations() }.getOrDefault(0)
            _state.update { it.copy(cachedTranslationsCount = cacheCount) }
        }
        viewModelScope.launch {
            dao.observeAllMedia().collect { entities ->
                if (entities.isNotEmpty()) {
                    _state.update { it.copy(items = entities.map(MediaEntity::toDomain)) }
                }
            }
        }
        viewModelScope.launch {
            dao.observeRepos().collect { entities ->
                if (entities.isNotEmpty()) {
                    _state.update { it.copy(repos = entities.map(ExtensionRepoEntity::toDomain)) }
                }
            }
        }
        viewModelScope.launch {
            dao.observeDownloads().collect { list ->
                _state.update { it.copy(downloads = list) }
            }
        }
        viewModelScope.launch {
            dao.observeHistory().collect { list ->
                _state.update { it.copy(history = list) }
            }
        }
    }

    private fun evaluateLocalModels(context: Context): List<LocalModelStatus> {
        val abis = Build.SUPPORTED_ABIS?.toList().orEmpty()
        val root = File(context.filesDir, "models/yakuyomi")
        val nativeLoaded = YakuyomiNativeBridge.isNativeLibraryLoaded
        return LocalModelManager.supportedManifest.map { spec ->
            LocalModelManager.evaluateStatus(spec, deviceAbis = abis, modelsRootDir = root, nativeLibraryLoaded = nativeLoaded)
        }
    }

    private fun buildSourceHealthList(): List<SourceHealthStatus> = listOf(
        SourceHealthStatus("mangadex_api_v5", "MangaDex API v5", false, true, "Search, covers, AR/EN chapters, @Home pages"),
        SourceHealthStatus("anilist_graphql", "AniList GraphQL", false, true, "Public Anime/Manga discovery + optional OAuth sync"),
        SourceHealthStatus("jikan_mal_v4", "Jikan v4 (MAL)", false, true, "Anime, Light Novels & episode metadata (no stream URLs)"),
        SourceHealthStatus("kitsu_api", "Kitsu JSON:API", false, true, "Public Anime & Manga discovery"),
        SourceHealthStatus("mal_oauth_pkce", "MyAnimeList OAuth2 PKCE", true, false, "Requires user-registered MAL Client ID"),
    )

    private fun loadProgression(): UserProgressionState =
        prefsStore.getString(KEY_PROGRESSION, null)?.let {
            runCatching { json.decodeFromString<UserProgressionState>(it) }.getOrNull()
        } ?: UserProgressionState()

    private fun persistProgression(progression: UserProgressionState) {
        prefsStore.edit().putString(KEY_PROGRESSION, json.encodeToString(progression)).apply()
    }

    private fun loadPreferences(): AppPreferences =
        prefsStore.getString(KEY_PREFS, null)?.let {
            runCatching { json.decodeFromString<AppPreferences>(it) }.getOrNull()
        } ?: AppPreferences()

    private fun persistPreferences(prefs: AppPreferences) {
        prefsStore.edit().putString(KEY_PREFS, json.encodeToString(prefs)).apply()
    }

    // --- Real MangaDex API v5 Search, Chapters, Pages & Offline Fallback ---
    fun searchMangaDex(query: String) {
        viewModelScope.launch {
            _state.update { it.copy(isSearchingLive = true) }
            val result = mangaDexClient.searchManga(query, limit = 20)
            result.fold(
                onSuccess = { remoteItems ->
                    dao.upsertMediaAll(remoteItems.map(MediaEntity::fromDomain))
                    _state.update {
                        it.copy(
                            isSearchingLive = false,
                            statusBanner = "MangaDex: ${remoteItems.size} live results saved to Room DB",
                        )
                    }
                },
                onFailure = { err ->
                    _state.update {
                        it.copy(isSearchingLive = false, statusBanner = "MangaDex error: ${err.message}")
                    }
                },
            )
        }
    }

    // --- Real AniList GraphQL Discovery (Anime & Manga) ---
    fun searchAniList(query: String, isAnime: Boolean) {
        viewModelScope.launch {
            _state.update { it.copy(isSearchingLive = true) }
            val result = aniListClient.searchMedia(query, isAnime = isAnime, perPage = 15)
            result.fold(
                onSuccess = { remoteItems ->
                    dao.upsertMediaAll(remoteItems.map(MediaEntity::fromDomain))
                    _state.update {
                        it.copy(
                            isSearchingLive = false,
                            statusBanner = "AniList: ${remoteItems.size} live results loaded",
                        )
                    }
                },
                onFailure = { err ->
                    _state.update {
                        it.copy(isSearchingLive = false, statusBanner = "AniList error: ${err.message}")
                    }
                },
            )
        }
    }

    fun saveAniListToken(token: String) {
        credentialStore.saveAniListToken(token)
        _state.update {
            it.copy(
                hasAniListToken = credentialStore.hasAniListToken(),
                statusBanner = if (token.isBlank()) "AniList token cleared" else "AniList token encrypted (Android Keystore)",
            )
        }
    }

    fun syncItemToAniList(item: MediaItem) {
        val token = credentialStore.getAniListToken()
        val remoteId = item.id.removePrefix("anilist_").toIntOrNull()
        if (remoteId == null) {
            _state.update { it.copy(statusBanner = "This title is not linked to an AniList ID.") }
            return
        }
        viewModelScope.launch {
            val res = aniListClient.syncProgress(remoteId, item.completedUnits, token)
            res.fold(
                onSuccess = { synced ->
                    _state.update { it.copy(statusBanner = "AniList synced progress: $synced") }
                },
                onFailure = { err ->
                    _state.update { it.copy(statusBanner = "AniList sync failed: ${err.message}") }
                },
            )
        }
    }

    fun loadMangaChapters(item: MediaItem) {
        if (!item.isRealSource || item.id.startsWith("anilist_")) {
            _state.update {
                it.copy(
                    activeChapters = SampleCatalog.chaptersFor(item.id),
                    activePageUrls = emptyList(),
                    isOfflineChapterLoaded = false,
                    isLoadingReader = false,
                )
            }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isLoadingReader = true, activePageUrls = emptyList(), isOfflineChapterLoaded = false) }
            val res = mangaDexClient.fetchChapters(item.id, languages = listOf("ar", "en"))
            res.fold(
                onSuccess = { chapters ->
                    _state.update { it.copy(activeChapters = chapters, isLoadingReader = false) }
                    if (chapters.isNotEmpty()) {
                        loadChapterPages(item.id, chapters.first().id)
                    } else {
                        _state.update { it.copy(statusBanner = "No Arabic/English chapters found on MangaDex.") }
                    }
                },
                onFailure = { err ->
                    _state.update {
                        it.copy(isLoadingReader = false, statusBanner = "Chapter fetch failed: ${err.message}")
                    }
                },
            )
        }
    }

    fun loadChapterPages(mediaId: String, chapterId: String) {
        viewModelScope.launch {
            val offlineUris = ChapterDownloadWorker.listLocalPageUris(appContext, mediaId, chapterId)
            if (offlineUris.isNotEmpty()) {
                _state.update {
                    it.copy(
                        activePageUrls = offlineUris,
                        isOfflineChapterLoaded = true,
                        isLoadingReader = false,
                        statusBanner = "Loaded ${offlineUris.size} offline pages",
                    )
                }
                return@launch
            }
            _state.update { it.copy(isLoadingReader = true, isOfflineChapterLoaded = false) }
            val res = mangaDexClient.fetchChapterPages(chapterId, dataSaver = true)
            res.fold(
                onSuccess = { urls ->
                    _state.update {
                        it.copy(
                            activePageUrls = urls,
                            isOfflineChapterLoaded = false,
                            isLoadingReader = false,
                            statusBanner = "Loaded ${urls.size} real pages",
                        )
                    }
                },
                onFailure = { err ->
                    _state.update {
                        it.copy(isLoadingReader = false, statusBanner = "Page fetch failed: ${err.message}")
                    }
                },
            )
        }
    }

    fun downloadChapterOffline(mediaId: String, chapterId: String, chapterTitle: String) {
        ChapterDownloadWorker.enqueue(appContext, mediaId, chapterId, chapterTitle)
        _state.update { it.copy(statusBanner = "Queued offline download: $chapterTitle") }
    }

    // --- Real Extension Repo Refresh ---
    fun refreshExtensionRepo(repo: ExtensionRepo) {
        viewModelScope.launch {
            _state.update { it.copy(isRefreshingRepos = true) }
            val res = extensionRepoClient.fetchIndex(repo.id, repo.url, repo.type)
            res.fold(
                onSuccess = { fetched ->
                    _state.update { current ->
                        val others = current.extensions.filterNot { it.repoId == repo.id }
                        current.copy(
                            extensions = others + fetched.take(40),
                            isRefreshingRepos = false,
                            statusBanner = "Fetched ${fetched.size} entries from ${repo.name}",
                        )
                    }
                },
                onFailure = { err ->
                    _state.update {
                        it.copy(isRefreshingRepos = false, statusBanner = "Repo refresh failed: ${err.message}")
                    }
                },
            )
        }
    }

    // --- Real Cloud LLM Translation + Android Keystore ---
    fun saveCloudApiKey(key: String) {
        credentialStore.saveApiKey(key)
        _state.update {
            it.copy(
                hasCloudApiKey = credentialStore.hasApiKey(),
                statusBanner = if (key.isBlank()) "API key cleared" else "API key saved securely (Android Keystore)",
            )
        }
    }

    fun runCloudTranslationSample(lines: List<String>, contextSummary: String) {
        val config = _state.value.preferences.translationConfig
        val apiKey = credentialStore.getApiKey()
        viewModelScope.launch {
            _state.update { it.copy(isTranslating = true) }
            val res = cloudTranslationClient.translateDialogue(lines, contextSummary, config, apiKey)
            res.fold(
                onSuccess = { translated ->
                    _state.update {
                        it.copy(
                            isTranslating = false,
                            lastTranslatedText = translated,
                            statusBanner = "Cloud translation completed",
                        )
                    }
                },
                onFailure = { err ->
                    _state.update {
                        it.copy(isTranslating = false, statusBanner = "Translation error: ${err.message}")
                    }
                },
            )
        }
    }

    // --- Persistent UI/Library/Progress Mutations via Room ---
    fun setUiProfile(profile: UiProfile) {
        val updated = _state.value.preferences.copy(uiProfile = profile)
        _state.update { it.copy(preferences = updated) }
        persistPreferences(updated)
    }

    fun setLanguage(language: AppLanguage) {
        val updated = _state.value.preferences.copy(language = language)
        _state.update { it.copy(preferences = updated) }
        persistPreferences(updated)
    }

    fun toggleFavorite(mediaId: String) {
        val item = _state.value.items.find { it.id == mediaId } ?: return
        val now = System.currentTimeMillis()
        viewModelScope.launch { dao.setFavorite(mediaId, !item.isFavorite, now) }
    }

    fun updateReaderProgress(mediaId: String, completedChapters: Int, pageIndex: Int) {
        val now = System.currentTimeMillis()
        viewModelScope.launch {
            dao.updateReaderProgress(mediaId, completedChapters.coerceAtLeast(0), pageIndex.coerceAtLeast(0), now)
            dao.insertHistory(
                HistoryEntryEntity(
                    mediaId = mediaId,
                    unitLabel = "Ch $completedChapters · p${pageIndex + 1}",
                    pageOrPosition = pageIndex.toLong(),
                    visitedAtEpochMs = now,
                ),
            )
        }
    }

    fun updatePlayerProgress(mediaId: String, completedEpisodes: Int, positionMs: Long) {
        val now = System.currentTimeMillis()
        viewModelScope.launch {
            dao.updatePlayerProgress(mediaId, completedEpisodes.coerceAtLeast(0), positionMs.coerceAtLeast(0L), now)
            dao.insertHistory(
                HistoryEntryEntity(
                    mediaId = mediaId,
                    unitLabel = "Ep $completedEpisodes · ${positionMs / 1000}s",
                    pageOrPosition = positionMs,
                    visitedAtEpochMs = now,
                ),
            )
        }
    }

    fun setReaderMode(mode: ReaderMode) {
        val updated = _state.value.preferences.copy(readerMode = mode)
        _state.update { it.copy(preferences = updated) }
        persistPreferences(updated)
    }

    fun setReadingDirection(direction: ReadingDirection) {
        val updated = _state.value.preferences.copy(readingDirection = direction)
        _state.update { it.copy(preferences = updated) }
        persistPreferences(updated)
    }

    fun setReaderSpacing(spacingDp: Int) {
        val updated = _state.value.preferences.copy(readerPageSpacingDp = spacingDp.coerceIn(0, 24))
        _state.update { it.copy(preferences = updated) }
        persistPreferences(updated)
    }

    fun updateTranslationConfig(transform: (TranslationConfig) -> TranslationConfig) {
        val updated = _state.value.preferences.copy(
            translationConfig = transform(_state.value.preferences.translationConfig),
        )
        _state.update { it.copy(preferences = updated) }
        persistPreferences(updated)
    }

    fun enqueueTranslation(mediaId: String, chapterId: String, pageIndex: Int) {
        val config = _state.value.preferences.translationConfig
        val result = translationQueue.enqueue(mediaId, chapterId, pageIndex, config)
        val message = result.fold(
            onSuccess = { job -> job.errorMessage ?: "Queued page ${pageIndex + 1} (${job.mode.name})" },
            onFailure = { err -> err.message ?: "Translation enqueue failed" },
        )
        _state.update { it.copy(statusBanner = message) }
    }

    fun setTranslationMode(mode: TranslationMode) {
        updateTranslationConfig { it.copy(mode = mode) }
    }

    fun toggleRepo(repoId: String) {
        val repo = _state.value.repos.find { it.id == repoId } ?: return
        viewModelScope.launch { dao.upsertRepo(ExtensionRepoEntity.fromDomain(repo.copy(enabled = !repo.enabled))) }
    }

    fun addCustomRepo(name: String, url: String, type: ExtensionType) {
        if (name.isBlank() || url.isBlank()) return
        val newRepo = ExtensionRepo(
            id = "repo_custom_${System.currentTimeMillis()}",
            name = name.trim(),
            url = url.trim(),
            type = type,
            enabled = true,
        )
        viewModelScope.launch { dao.upsertRepo(ExtensionRepoEntity.fromDomain(newRepo)) }
        _state.update { it.copy(statusBanner = "Added repository: ${newRepo.name}") }
    }

    fun buildBackupJson(): String {
        val current = _state.value
        val payload = BackupPayload(
            schemaVersion = 1,
            appId = BuildConfig.APPLICATION_ID,
            createdAtEpochMs = System.currentTimeMillis(),
            preferences = current.preferences,
            progressItems = current.items.map {
                ProgressSnapshot(
                    mediaId = it.id,
                    completedUnits = it.completedUnits,
                    lastPageIndex = it.lastPageIndex,
                    lastPlaybackPositionMs = it.lastPlaybackPositionMs,
                    isFavorite = it.isFavorite,
                    libraryStatus = it.libraryStatus,
                    updatedAtEpochMs = it.updatedAtEpochMs,
                )
            },
            customRepos = current.repos,
            checksumSha256 = "",
        )
        return BackupManager.createBackup(payload).also { encoded ->
            _state.update { it.copy(lastBackupJson = encoded, statusBanner = "Backup created (${encoded.length} bytes)") }
        }
    }

    fun restoreFromBackupJson(rawJson: String) {
        val parsed = BackupManager.validateAndParse(rawJson)
        parsed.fold(
            onSuccess = { payload ->
                viewModelScope.launch {
                    val currentItems = _state.value.items
                    val merged = currentItems.map { local ->
                        val incoming = payload.progressItems.find { it.mediaId == local.id }
                        if (incoming != null) CrossSourceMatcher.mergeProgress(local, incoming) else local
                    }
                    dao.upsertMediaAll(merged.map(MediaEntity::fromDomain))
                    dao.upsertRepos(payload.customRepos.map(ExtensionRepoEntity::fromDomain))
                }
                _state.update { it.copy(preferences = payload.preferences, lastBackupJson = rawJson, statusBanner = "Restored ${payload.progressItems.size} items (SHA-256 verified)") }
                persistPreferences(payload.preferences)
            },
            onFailure = { err ->
                _state.update { it.copy(statusBanner = "Restore failed: ${err.message}") }
            },
        )
    }

    fun verifyLastBackup() {
        val raw = _state.value.lastBackupJson
        if (raw.isBlank()) {
            _state.update { it.copy(statusBanner = "No backup created yet.") }
            return
        }
        val check = BackupManager.validateAndParse(raw)
        val msg = check.fold(
            onSuccess = { "SHA-256 OK — ${it.progressItems.size} items verified" },
            onFailure = { "Integrity error: ${it.message}" },
        )
        _state.update { it.copy(statusBanner = msg) }
    }

    // --- Real Jikan v4 (MAL) & Kitsu JSON:API Discovery ---
    fun searchJikanAnime(query: String) {
        viewModelScope.launch {
            _state.update { it.copy(isSearchingLive = true) }
            jikanClient.searchAnime(query, limit = 15).fold(
                onSuccess = { remoteItems ->
                    dao.upsertMediaAll(remoteItems.map(MediaEntity::fromDomain))
                    _state.update { it.copy(isSearchingLive = false, statusBanner = "Jikan (MAL): ${remoteItems.size} anime loaded") }
                },
                onFailure = { err ->
                    _state.update { it.copy(isSearchingLive = false, statusBanner = "Jikan error: ${err.message}") }
                },
            )
        }
    }

    fun searchJikanLightNovels(query: String) {
        viewModelScope.launch {
            _state.update { it.copy(isSearchingLive = true) }
            jikanClient.searchLightNovels(query, limit = 15).fold(
                onSuccess = { remoteItems ->
                    dao.upsertMediaAll(remoteItems.map(MediaEntity::fromDomain))
                    _state.update { it.copy(isSearchingLive = false, statusBanner = "Jikan Novels: ${remoteItems.size} results loaded") }
                },
                onFailure = { err ->
                    _state.update { it.copy(isSearchingLive = false, statusBanner = "Jikan Novel error: ${err.message}") }
                },
            )
        }
    }

    fun searchKitsu(query: String, isAnime: Boolean) {
        viewModelScope.launch {
            _state.update { it.copy(isSearchingLive = true) }
            val result = if (isAnime) kitsuClient.searchAnime(query) else kitsuClient.searchManga(query)
            result.fold(
                onSuccess = { remoteItems ->
                    dao.upsertMediaAll(remoteItems.map(MediaEntity::fromDomain))
                    _state.update { it.copy(isSearchingLive = false, statusBanner = "Kitsu: ${remoteItems.size} results loaded") }
                },
                onFailure = { err ->
                    _state.update { it.copy(isSearchingLive = false, statusBanner = "Kitsu error: ${err.message}") }
                },
            )
        }
    }

    fun saveMalToken(accessToken: String) {
        credentialStore.saveMalTokens(accessToken)
        _state.update {
            it.copy(
                hasMalToken = credentialStore.hasMalToken(),
                statusBanner = if (accessToken.isBlank()) "MAL token cleared" else "MAL token encrypted (Android Keystore)",
            )
        }
    }

    fun selectProgressionTitle(titleId: String) {
        val updated = _state.value.progression.copy(selectedTitleId = titleId)
        _state.update { it.copy(progression = updated) }
        persistProgression(updated)
    }

    fun awardProgressionForUnit(mediaId: String, unitNumber: Int, mediaType: MediaType) {
        val (updated, gained) = ProgressionEngine.recordUnitCompleted(
            current = _state.value.progression,
            unitKey = "${mediaId}_u_$unitNumber",
            mediaType = mediaType,
        )
        if (gained > 0L) {
            _state.update { it.copy(progression = updated) }
            persistProgression(updated)
        }
    }

    fun checkAdMobStatus() {
        val configured = _state.value.rewardPolicy.adMobConfigured
        val msg = if (configured) {
            "AdMob rewarded ads configured (consent-gated)."
        } else {
            "AdMob SDK credentials not yet configured; graceful fallback reading remains enabled."
        }
        _state.update { it.copy(statusBanner = msg) }
    }

    fun clearStatusBanner() {
        _state.update { it.copy(statusBanner = null) }
    }

    private companion object {
        const val KEY_PREFS = "prefs_json_v2"
        const val KEY_PROGRESSION = "progression_json_v1"
    }
}
