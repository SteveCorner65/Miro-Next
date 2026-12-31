package com.stevecorner65.miro

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.stevecorner65.miro.core.data.BackupManager
import com.stevecorner65.miro.core.data.CloudTranslationClient
import com.stevecorner65.miro.core.data.CrossSourceMatcher
import com.stevecorner65.miro.core.data.ExtensionRepoClient
import com.stevecorner65.miro.core.data.MangaDexSourceClient
import com.stevecorner65.miro.core.data.SampleCatalog
import com.stevecorner65.miro.core.data.TranslationQueueController
import com.stevecorner65.miro.core.model.AppLanguage
import com.stevecorner65.miro.core.model.AppPreferences
import com.stevecorner65.miro.core.model.BackupPayload
import com.stevecorner65.miro.core.model.ChapterUnit
import com.stevecorner65.miro.core.model.ExtensionInfo
import com.stevecorner65.miro.core.model.ExtensionRepo
import com.stevecorner65.miro.core.model.ExtensionType
import com.stevecorner65.miro.core.model.MediaItem
import com.stevecorner65.miro.core.model.ProgressSnapshot
import com.stevecorner65.miro.core.model.ReaderMode
import com.stevecorner65.miro.core.model.ReadingDirection
import com.stevecorner65.miro.core.model.TranslationConfig
import com.stevecorner65.miro.core.model.TranslationMode
import com.stevecorner65.miro.core.model.UiProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

data class MiroUiState(
    val preferences: AppPreferences = AppPreferences(),
    val items: List<MediaItem> = SampleCatalog.items,
    val liveSearchResults: List<MediaItem> = emptyList(),
    val isSearchingLive: Boolean = false,
    val activeChapters: List<ChapterUnit> = emptyList(),
    val activePageUrls: List<String> = emptyList(),
    val isLoadingReader: Boolean = false,
    val lastTranslatedText: String = "",
    val isTranslating: Boolean = false,
    val hasCloudApiKey: Boolean = false,
    val repos: List<ExtensionRepo> = SampleCatalog.defaultRepos,
    val extensions: List<ExtensionInfo> = SampleCatalog.sampleExtensions,
    val isRefreshingRepos: Boolean = false,
    val lastBackupJson: String = "",
    val statusBanner: String? = null,
)

class MiroViewModel(application: Application) : AndroidViewModel(application) {
    private val prefsStore = application.getSharedPreferences("miro_state_v1", Context.MODE_PRIVATE)
    private val credentialStore = SecureCredentialStore(application)
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private val mangaDexClient = MangaDexSourceClient()
    private val extensionRepoClient = ExtensionRepoClient()
    private val cloudTranslationClient = CloudTranslationClient()
    val translationQueue = TranslationQueueController(maxQueueSize = 6)

    private val _state = MutableStateFlow(loadInitialState())
    val state: StateFlow<MiroUiState> = _state.asStateFlow()

    private fun loadInitialState(): MiroUiState {
        val loadedPrefs = prefsStore.getString(KEY_PREFS, null)?.let {
            runCatching { json.decodeFromString<AppPreferences>(it) }.getOrNull()
        } ?: AppPreferences()

        val loadedProgress = prefsStore.getString(KEY_PROGRESS, null)?.let {
            runCatching { json.decodeFromString<List<ProgressSnapshot>>(it) }.getOrNull()
        }.orEmpty()

        val mergedItems = SampleCatalog.items.map { base ->
            val snap = loadedProgress.find { it.mediaId == base.id }
            if (snap != null) CrossSourceMatcher.mergeProgress(base, snap) else base
        }

        val loadedRepos = prefsStore.getString(KEY_REPOS, null)?.let {
            runCatching { json.decodeFromString<List<ExtensionRepo>>(it) }.getOrNull()
        } ?: SampleCatalog.defaultRepos

        return MiroUiState(
            preferences = loadedPrefs,
            items = mergedItems,
            repos = loadedRepos,
            hasCloudApiKey = credentialStore.hasApiKey(),
        )
    }

    private fun persist() {
        val current = _state.value
        val snapshots = current.items.map {
            ProgressSnapshot(
                mediaId = it.id,
                completedUnits = it.completedUnits,
                lastPageIndex = it.lastPageIndex,
                lastPlaybackPositionMs = it.lastPlaybackPositionMs,
                isFavorite = it.isFavorite,
                libraryStatus = it.libraryStatus,
                updatedAtEpochMs = it.updatedAtEpochMs,
            )
        }
        prefsStore.edit()
            .putString(KEY_PREFS, json.encodeToString(current.preferences))
            .putString(KEY_PROGRESS, json.encodeToString(snapshots))
            .putString(KEY_REPOS, json.encodeToString(current.repos))
            .apply()
    }

    // --- Real MangaDex API integration ---
    fun searchMangaDex(query: String) {
        viewModelScope.launch {
            _state.update { it.copy(isSearchingLive = true, statusBanner = null) }
            val result = mangaDexClient.searchManga(query, limit = 20)
            result.fold(
                onSuccess = { remoteItems ->
                    _state.update { current ->
                        val mergedCatalog = CrossSourceMatcher.deduplicateByCanonicalKey(current.items + remoteItems)
                        current.copy(
                            isSearchingLive = false,
                            liveSearchResults = remoteItems,
                            items = mergedCatalog,
                            statusBanner = "MangaDex: ${remoteItems.size} results loaded",
                        )
                    }
                },
                onFailure = { err ->
                    _state.update {
                        it.copy(
                            isSearchingLive = false,
                            statusBanner = "MangaDex error: ${err.message}",
                        )
                    }
                },
            )
        }
    }

    fun loadMangaChapters(item: MediaItem) {
        if (!item.isRealSource) {
            _state.update {
                it.copy(
                    activeChapters = SampleCatalog.chaptersFor(item.id),
                    activePageUrls = emptyList(),
                    isLoadingReader = false,
                )
            }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isLoadingReader = true, activePageUrls = emptyList()) }
            val res = mangaDexClient.fetchChapters(item.id, languages = listOf("ar", "en"))
            res.fold(
                onSuccess = { chapters ->
                    _state.update { it.copy(activeChapters = chapters, isLoadingReader = false) }
                    if (chapters.isNotEmpty()) {
                        loadChapterPages(chapters.first().id)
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

    fun loadChapterPages(chapterId: String) {
        viewModelScope.launch {
            _state.update { it.copy(isLoadingReader = true) }
            val res = mangaDexClient.fetchChapterPages(chapterId, dataSaver = true)
            res.fold(
                onSuccess = { urls ->
                    _state.update {
                        it.copy(
                            activePageUrls = urls,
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
                            statusBanner = "Fetched ${fetched.size} extension entries from ${repo.name}",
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

    // --- Real Cloud LLM Translation + Android Keystore API Key ---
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
                        it.copy(
                            isTranslating = false,
                            statusBanner = "Translation error: ${err.message}",
                        )
                    }
                },
            )
        }
    }

    // --- Standard State / Persistence Operations ---
    fun setUiProfile(profile: UiProfile) {
        _state.update { it.copy(preferences = it.preferences.copy(uiProfile = profile)) }
        persist()
    }

    fun setLanguage(language: AppLanguage) {
        _state.update { it.copy(preferences = it.preferences.copy(language = language)) }
        persist()
    }

    fun toggleFavorite(mediaId: String) {
        val now = System.currentTimeMillis()
        _state.update { current ->
            current.copy(
                items = current.items.map {
                    if (it.id == mediaId) it.copy(isFavorite = !it.isFavorite, updatedAtEpochMs = now) else it
                },
            )
        }
        persist()
    }

    fun updateReaderProgress(mediaId: String, completedChapters: Int, pageIndex: Int) {
        val now = System.currentTimeMillis()
        _state.update { current ->
            current.copy(
                items = current.items.map {
                    if (it.id == mediaId) {
                        it.copy(
                            completedUnits = if (it.totalUnits > 0) completedChapters.coerceIn(0, it.totalUnits) else completedChapters.coerceAtLeast(0),
                            lastPageIndex = pageIndex.coerceAtLeast(0),
                            updatedAtEpochMs = now,
                        )
                    } else {
                        it
                    }
                },
            )
        }
        persist()
    }

    fun updatePlayerProgress(mediaId: String, completedEpisodes: Int, positionMs: Long) {
        val now = System.currentTimeMillis()
        _state.update { current ->
            current.copy(
                items = current.items.map {
                    if (it.id == mediaId) {
                        it.copy(
                            completedUnits = if (it.totalUnits > 0) completedEpisodes.coerceIn(0, it.totalUnits) else completedEpisodes.coerceAtLeast(0),
                            lastPlaybackPositionMs = positionMs.coerceAtLeast(0L),
                            updatedAtEpochMs = now,
                        )
                    } else {
                        it
                    }
                },
            )
        }
        persist()
    }

    fun setReaderMode(mode: ReaderMode) {
        _state.update { it.copy(preferences = it.preferences.copy(readerMode = mode)) }
        persist()
    }

    fun setReadingDirection(direction: ReadingDirection) {
        _state.update { it.copy(preferences = it.preferences.copy(readingDirection = direction)) }
        persist()
    }

    fun setReaderSpacing(spacingDp: Int) {
        _state.update { it.copy(preferences = it.preferences.copy(readerPageSpacingDp = spacingDp.coerceIn(0, 24))) }
        persist()
    }

    fun updateTranslationConfig(transform: (TranslationConfig) -> TranslationConfig) {
        _state.update {
            it.copy(
                preferences = it.preferences.copy(
                    translationConfig = transform(it.preferences.translationConfig),
                ),
            )
        }
        persist()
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
        _state.update { current ->
            current.copy(
                repos = current.repos.map {
                    if (it.id == repoId) it.copy(enabled = !it.enabled) else it
                },
            )
        }
        persist()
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
        _state.update { it.copy(repos = it.repos + newRepo, statusBanner = "Added repository: ${newRepo.name}") }
        persist()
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
                _state.update { current ->
                    val mergedItems = current.items.map { local ->
                        val incoming = payload.progressItems.find { it.mediaId == local.id }
                        if (incoming != null) CrossSourceMatcher.mergeProgress(local, incoming) else local
                    }
                    current.copy(
                        preferences = payload.preferences,
                        items = mergedItems,
                        repos = (current.repos + payload.customRepos).distinctBy { it.id },
                        lastBackupJson = rawJson,
                        statusBanner = "Restored backup cleanly (${payload.progressItems.size} items, SHA-256 verified)",
                    )
                }
                persist()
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

    fun clearStatusBanner() {
        _state.update { it.copy(statusBanner = null) }
    }

    private companion object {
        const val KEY_PREFS = "prefs_json"
        const val KEY_PROGRESS = "progress_json"
        const val KEY_REPOS = "repos_json"
    }
}
