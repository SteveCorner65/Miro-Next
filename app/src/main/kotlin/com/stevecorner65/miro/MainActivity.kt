package com.stevecorner65.miro

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.stevecorner65.miro.core.designsystem.MiroTheme
import com.stevecorner65.miro.core.model.MediaItem
import com.stevecorner65.miro.core.model.MediaType

private enum class MainTab { HOME, LIBRARY, SEARCH, EXTENSIONS, SETTINGS }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MiroAppRoot()
        }
    }
}

@Composable
private fun MiroAppRoot(viewModel: MiroViewModel = viewModel()) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsState()
    val strings = remember(state.preferences.language) {
        MiroStrings.forLanguage(state.preferences.language)
    }

    var activeTab by remember { mutableStateOf(MainTab.HOME) }
    var openMediaId by remember { mutableStateOf<String?>(null) }
    var showProfileScreen by remember { mutableStateOf(false) }
    var showDiagnosticsScreen by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            val payload = viewModel.buildBackupJson()
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(payload.toByteArray(Charsets.UTF_8))
                }
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            val text = runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    input.bufferedReader(Charsets.UTF_8).readText()
                }.orEmpty()
            }.getOrDefault("")
            if (text.isNotBlank()) {
                viewModel.restoreFromBackupJson(text)
            }
        }
    }

    LaunchedEffect(state.statusBanner) {
        val msg = state.statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    val openItem: MediaItem? = openMediaId?.let { id -> state.items.find { it.id == id } }

    MiroTheme(
        profile = state.preferences.uiProfile,
        language = state.preferences.language,
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (openItem == null && !showProfileScreen && !showDiagnosticsScreen) {
                    NavigationBar {
                        NavigationBarItem(selected = activeTab == MainTab.HOME, onClick = { activeTab = MainTab.HOME }, icon = { Icon(Icons.Rounded.Home, contentDescription = null) }, label = { Text(strings.navHome, maxLines = 1) })
                        NavigationBarItem(selected = activeTab == MainTab.LIBRARY, onClick = { activeTab = MainTab.LIBRARY }, icon = { Icon(Icons.Rounded.CollectionsBookmark, contentDescription = null) }, label = { Text(strings.navLibrary, maxLines = 1) })
                        NavigationBarItem(selected = activeTab == MainTab.SEARCH, onClick = { activeTab = MainTab.SEARCH }, icon = { Icon(Icons.Rounded.Search, contentDescription = null) }, label = { Text(strings.navSearch, maxLines = 1) })
                        NavigationBarItem(selected = activeTab == MainTab.EXTENSIONS, onClick = { activeTab = MainTab.EXTENSIONS }, icon = { Icon(Icons.Rounded.Extension, contentDescription = null) }, label = { Text(strings.navExtensions, maxLines = 1) })
                        NavigationBarItem(selected = activeTab == MainTab.SETTINGS, onClick = { activeTab = MainTab.SETTINGS }, icon = { Icon(Icons.Rounded.Settings, contentDescription = null) }, label = { Text(strings.navSettings, maxLines = 1) })
                    }
                }
            },
        ) { innerPadding ->
            Box(modifier = Modifier.padding(innerPadding)) {
                if (showProfileScreen) {
                    ProfileProgressionScreen(
                        progression = state.progression,
                        accessBalance = state.accessBalance,
                        rewardPolicy = state.rewardPolicy,
                        strings = strings,
                        onSelectTitle = viewModel::selectProgressionTitle,
                        onRequestSimulatedRewardInfo = viewModel::checkAdMobStatus,
                        onBack = { showProfileScreen = false },
                    )
                } else if (showDiagnosticsScreen) {
                    DeveloperDiagnosticsScreen(
                        modelStatuses = state.localModelStatuses,
                        sourceHealth = state.sourceHealth,
                        cachedTranslationsCount = state.cachedTranslationsCount,
                        lastQualityScore = state.lastQualityScore,
                        rewardPolicy = state.rewardPolicy,
                        strings = strings,
                        onBack = { showDiagnosticsScreen = false },
                    )
                } else if (openItem != null) {
                    when (openItem.type) {
                        MediaType.ANIME -> UnifiedPlayerScreen(
                            item = openItem,
                            strings = strings,
                            onBack = { openMediaId = null },
                            onSaveProgress = { ep, pos ->
                                viewModel.updatePlayerProgress(openItem.id, ep, pos)
                                viewModel.awardProgressionForUnit(openItem.id, ep, openItem.type)
                            },
                        )
                        MediaType.LIGHT_NOVEL -> LightNovelReaderScreen(
                            item = openItem,
                            strings = strings,
                            onBack = { openMediaId = null },
                            onSaveProgress = { ch, offset ->
                                viewModel.updateReaderProgress(openItem.id, ch, offset)
                                viewModel.awardProgressionForUnit(openItem.id, ch, openItem.type)
                            },
                        )
                        else -> UnifiedReaderScreen(
                            item = openItem,
                            chapters = state.activeChapters,
                            pageUrls = state.activePageUrls,
                            isOfflineLoaded = state.isOfflineChapterLoaded,
                            isLoading = state.isLoadingReader,
                            lastTranslatedText = state.lastTranslatedText,
                            isTranslating = state.isTranslating,
                            preferences = state.preferences,
                            strings = strings,
                            onBack = { openMediaId = null },
                            onLoadChapters = { viewModel.loadMangaChapters(openItem) },
                            onSelectChapter = { chId -> viewModel.loadChapterPages(openItem.id, chId) },
                            onDownloadChapter = { chId, title ->
                                viewModel.downloadChapterOffline(openItem.id, chId, title)
                            },
                            onSetReaderMode = viewModel::setReaderMode,
                            onSetDirection = viewModel::setReadingDirection,
                            onSetSpacing = viewModel::setReaderSpacing,
                            onSaveProgress = { ch, page ->
                                viewModel.updateReaderProgress(openItem.id, ch, page)
                                viewModel.awardProgressionForUnit(openItem.id, ch, openItem.type)
                            },
                            onQueueTranslation = { chapterId, page ->
                                viewModel.enqueueTranslation(openItem.id, chapterId, page)
                            },
                            onRunCloudTranslation = viewModel::runCloudTranslationSample,
                            onSetTranslationMode = viewModel::setTranslationMode,
                            onGrantCloudConsent = { granted ->
                                viewModel.updateTranslationConfig { it.copy(cloudConsentGranted = granted) }
                            },
                        )
                    }
                } else {
                    when (activeTab) {
                        MainTab.HOME -> HomeScreenDispatcher(
                            profile = state.preferences.uiProfile,
                            items = state.items,
                            strings = strings,
                            onOpenMedia = { openMediaId = it.id },
                            onToggleFavorite = viewModel::toggleFavorite,
                            onSwitchProfile = viewModel::setUiProfile,
                        )
                        MainTab.LIBRARY -> LibraryScreen(
                            items = state.items,
                            downloads = state.downloads,
                            strings = strings,
                            onOpenMedia = { openMediaId = it.id },
                            onToggleFavorite = viewModel::toggleFavorite,
                            onSyncAniList = viewModel::syncItemToAniList,
                        )
                        MainTab.SEARCH -> SearchScreen(
                            items = state.items,
                            isSearchingLive = state.isSearchingLive,
                            strings = strings,
                            onSearchMangaDex = viewModel::searchMangaDex,
                            onSearchAniList = viewModel::searchAniList,
                            onSearchJikanAnime = viewModel::searchJikanAnime,
                            onSearchJikanNovels = viewModel::searchJikanLightNovels,
                            onSearchKitsu = viewModel::searchKitsu,
                            onOpenMedia = { openMediaId = it.id },
                        )
                        MainTab.EXTENSIONS -> ExtensionsScreen(
                            repos = state.repos,
                            extensions = state.extensions,
                            isRefreshing = state.isRefreshingRepos,
                            strings = strings,
                            onToggleRepo = viewModel::toggleRepo,
                            onRefreshRepo = viewModel::refreshExtensionRepo,
                            onAddRepo = viewModel::addCustomRepo,
                        )
                        MainTab.SETTINGS -> SettingsScreen(
                            state = state,
                            strings = strings,
                            onSwitchProfile = viewModel::setUiProfile,
                            onSwitchLanguage = viewModel::setLanguage,
                            onSetTranslationMode = viewModel::setTranslationMode,
                            onUpdateCloudEndpoint = { endpoint ->
                                viewModel.updateTranslationConfig { it.copy(cloudEndpoint = endpoint) }
                            },
                            onUpdateCloudModel = { model ->
                                viewModel.updateTranslationConfig { it.copy(cloudModel = model) }
                            },
                            onSaveApiKey = viewModel::saveCloudApiKey,
                            onSaveAniListToken = viewModel::saveAniListToken,
                            onSaveMalToken = viewModel::saveMalToken,
                            onOpenProfileProgression = { showProfileScreen = true },
                            onOpenDiagnostics = { showDiagnosticsScreen = true },
                            onExportBackupSaf = {
                                exportBackupLauncher.launch("miro-backup.json")
                            },
                            onImportBackupSaf = {
                                importBackupLauncher.launch(arrayOf("application/json", "text/plain"))
                            },
                            onVerifyBackup = viewModel::verifyLastBackup,
                        )
                    }
                }
            }
        }
    }
}
