package com.stevecorner65.miro

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.stevecorner65.miro.core.database.DownloadRecordEntity
import com.stevecorner65.miro.core.designsystem.MiroProgressBar
import com.stevecorner65.miro.core.designsystem.SectionHeader
import com.stevecorner65.miro.core.model.AppLanguage
import com.stevecorner65.miro.core.model.ExtensionInfo
import com.stevecorner65.miro.core.model.ExtensionRepo
import com.stevecorner65.miro.core.model.ExtensionType
import com.stevecorner65.miro.core.model.MediaItem
import com.stevecorner65.miro.core.model.MediaType
import com.stevecorner65.miro.core.model.TranslationMode
import com.stevecorner65.miro.core.model.UiProfile

@Composable
fun LibraryScreen(
    items: List<MediaItem>,
    downloads: List<DownloadRecordEntity>,
    strings: MiroStrings,
    onOpenMedia: (MediaItem) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onSyncAniList: (MediaItem) -> Unit,
) {
    var favoritesOnly by remember { mutableStateOf(false) }
    val filtered = remember(items, favoritesOnly) {
        if (favoritesOnly) items.filter { it.isFavorite } else items
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { SectionHeader(strings.libraryTitle) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !favoritesOnly, onClick = { favoritesOnly = false }, label = { Text(strings.allItems) })
                FilterChip(selected = favoritesOnly, onClick = { favoritesOnly = true }, label = { Text(strings.favoritesOnly) })
            }
        }
        if (downloads.isNotEmpty()) {
            item {
                SectionHeader(if (strings.isArabic) "التنزيلات للعمل دون إنترنت" else "Offline Downloads")
            }
            items(downloads.take(5), key = { it.chapterId }) { dl ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("${dl.chapterTitle} — ${dl.status}", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${dl.downloadedPages}/${dl.totalPages} pages · ${dl.sizeBytes / 1024} KB",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        items(filtered, key = { it.id }) { item ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenMedia(item) },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (item.coverUrl.isNotBlank()) {
                                AsyncImage(
                                    model = item.coverUrl,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(width = 48.dp, height = 68.dp)
                                        .clip(RoundedCornerShape(8.dp)),
                                )
                            }
                            Column {
                                Text(strings.titleOf(item), style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${strings.mediaTypeLabel(item.type)} · ${if (item.isRealSource) "LIVE" else "LOCAL"} · ${item.completedUnits}/${item.totalUnits}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (item.id.startsWith("anilist_")) {
                            IconButton(onClick = { onSyncAniList(item) }) {
                                Icon(Icons.Rounded.Sync, contentDescription = "Sync to AniList")
                            }
                        }
                        IconButton(onClick = { onToggleFavorite(item.id) }) {
                            Icon(
                                imageVector = if (item.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = null,
                                tint = if (item.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    MiroProgressBar(item.progressFraction)
                }
            }
        }
    }
}

@Composable
fun SearchScreen(
    items: List<MediaItem>,
    isSearchingLive: Boolean,
    strings: MiroStrings,
    onSearchMangaDex: (String) -> Unit,
    onSearchAniList: (query: String, isAnime: Boolean) -> Unit,
    onSearchJikanAnime: (String) -> Unit,
    onSearchJikanNovels: (String) -> Unit,
    onSearchKitsu: (query: String, isAnime: Boolean) -> Unit,
    onOpenMedia: (MediaItem) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf<MediaType?>(null) }

    val results = remember(items, query, selectedType) {
        val q = query.trim().lowercase()
        items.filter { item ->
            val typeOk = selectedType == null || item.type == selectedType
            val textOk = q.isBlank() ||
                item.titleAr.lowercase().contains(q) ||
                item.titleEn.lowercase().contains(q) ||
                item.titleOriginal.lowercase().contains(q) ||
                item.genres.any { it.lowercase().contains(q) }
            typeOk && textOk
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SectionHeader(
                title = strings.navSearch,
                subtitle = if (strings.isArabic) "بحث مباشر: MangaDex + AniList + Jikan (MAL) + Kitsu" else "Live Search: MangaDex + AniList + Jikan (MAL) + Kitsu",
            )
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(strings.searchHint) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onSearchMangaDex(query) },
                    enabled = !isSearchingLive,
                    modifier = Modifier.weight(1f),
                ) {
                    if (isSearchingLive) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Text("MangaDex", maxLines = 1)
                    }
                }
                OutlinedButton(
                    onClick = { onSearchAniList(query, true) },
                    enabled = !isSearchingLive,
                    modifier = Modifier.weight(1f),
                ) { Text("AniList", maxLines = 1) }
                OutlinedButton(
                    onClick = { onSearchAniList(query, false) },
                    enabled = !isSearchingLive,
                    modifier = Modifier.weight(1f),
                ) { Text("AL Manga", maxLines = 1) }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onSearchJikanAnime(query) },
                    enabled = !isSearchingLive,
                    modifier = Modifier.weight(1f),
                ) { Text("Jikan Anime", maxLines = 1) }
                OutlinedButton(
                    onClick = { onSearchJikanNovels(query) },
                    enabled = !isSearchingLive,
                    modifier = Modifier.weight(1f),
                ) { Text("Jikan LN", maxLines = 1) }
                OutlinedButton(
                    onClick = { onSearchKitsu(query, true) },
                    enabled = !isSearchingLive,
                    modifier = Modifier.weight(1f),
                ) { Text("Kitsu", maxLines = 1) }
            }
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(selected = selectedType == null, onClick = { selectedType = null }, label = { Text(strings.allItems) })
                }
                items(MediaType.entries) { type ->
                    FilterChip(selected = selectedType == type, onClick = { selectedType = type }, label = { Text(strings.mediaTypeLabel(type)) })
                }
            }
        }
        if (results.isEmpty()) {
            item { Text(strings.noResults, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(results, key = { it.id }) { item ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenMedia(item) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (item.coverUrl.isNotBlank()) {
                            AsyncImage(
                                model = item.coverUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(width = 52.dp, height = 74.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(strings.titleOf(item), style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${item.titleEn} · ${strings.mediaTypeLabel(item.type)} · ${if (item.isRealSource) "LIVE" else "LOCAL"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (item.isRealSource) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ExtensionsScreen(
    repos: List<ExtensionRepo>,
    extensions: List<ExtensionInfo>,
    isRefreshing: Boolean,
    strings: MiroStrings,
    onToggleRepo: (String) -> Unit,
    onRefreshRepo: (ExtensionRepo) -> Unit,
    onAddRepo: (String, String, ExtensionType) -> Unit,
) {
    var repoName by remember { mutableStateOf("") }
    var repoUrl by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SectionHeader(
                title = strings.extensionsTitle,
                subtitle = if (strings.isArabic) {
                    "جلب فهارس HTTPS الحقيقية بأمان بدون تنفيذ ملفات APK غير موثوقة"
                } else {
                    "Safely fetch HTTPS index.min.json manifests without executing untrusted APKs"
                },
            )
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = repoName,
                        onValueChange = { repoName = it },
                        label = { Text(if (strings.isArabic) "اسم المستودع" else "Repository name") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = repoUrl,
                        onValueChange = { repoUrl = it },
                        label = { Text("HTTPS index.min.json URL") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    Button(
                        onClick = {
                            onAddRepo(repoName, repoUrl, ExtensionType.MIHON)
                            repoName = ""
                            repoUrl = ""
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(strings.addRepo) }
                }
            }
        }
        items(repos, key = { it.id }) { repo ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(repo.name, style = MaterialTheme.typography.titleMedium)
                            Text("${repo.type.name} · ${repo.url}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = repo.enabled, onCheckedChange = { onToggleRepo(repo.id) })
                    }
                    OutlinedButton(onClick = { onRefreshRepo(repo) }, enabled = !isRefreshing) {
                        Text(if (strings.isArabic) "تحديث الفهرس" else "Refresh Index")
                    }
                }
            }
        }
        items(extensions, key = { it.id }) { ext ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${ext.name} v${ext.version}", style = MaterialTheme.typography.titleMedium)
                    Text("${ext.type.name} · lang: ${ext.language}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    ext.compatibilityNote?.let {
                        Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    state: MiroUiState,
    strings: MiroStrings,
    onSwitchProfile: (UiProfile) -> Unit,
    onSwitchLanguage: (AppLanguage) -> Unit,
    onSetTranslationMode: (TranslationMode) -> Unit,
    onUpdateCloudEndpoint: (String) -> Unit,
    onUpdateCloudModel: (String) -> Unit,
    onSaveApiKey: (String) -> Unit,
    onSaveAniListToken: (String) -> Unit,
    onSaveMalToken: (String) -> Unit,
    onOpenProfileProgression: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onExportBackupSaf: () -> Unit,
    onImportBackupSaf: () -> Unit,
    onVerifyBackup: () -> Unit,
) {
    var endpointInput by remember(state.preferences.translationConfig.cloudEndpoint) {
        mutableStateOf(state.preferences.translationConfig.cloudEndpoint)
    }
    var modelInput by remember(state.preferences.translationConfig.cloudModel) {
        mutableStateOf(state.preferences.translationConfig.cloudModel)
    }
    var apiKeyInput by remember { mutableStateOf("") }
    var aniListTokenInput by remember { mutableStateOf("") }
    var malTokenInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            SectionHeader(
                title = strings.settingsTitle,
                subtitle = "${BuildConfig.APPLICATION_ID} · v${BuildConfig.VERSION_NAME} · Room DB v2",
            )
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (strings.isArabic) "ملف القارئ والتشخيصات" else "Profile & Diagnostics",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onOpenProfileProgression, modifier = Modifier.weight(1f)) {
                            Text(if (strings.isArabic) "المستوى والأوسمة" else "Level & Badges", maxLines = 1)
                        }
                        OutlinedButton(onClick = onOpenDiagnostics, modifier = Modifier.weight(1f)) {
                            Text(if (strings.isArabic) "تشخيص المطوّر" else "Diagnostics", maxLines = 1)
                        }
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.profileTitle, style = MaterialTheme.typography.titleMedium)
                    Text(strings.profileSubtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    UiProfile.entries.forEach { profile ->
                        FilterChip(
                            selected = state.preferences.uiProfile == profile,
                            onClick = { onSwitchProfile(profile) },
                            label = { Text(strings.profileLabel(profile)) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.languageTitle, style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = state.preferences.language == AppLanguage.ARABIC, onClick = { onSwitchLanguage(AppLanguage.ARABIC) }, label = { Text("العربية (RTL)") })
                        FilterChip(selected = state.preferences.language == AppLanguage.ENGLISH, onClick = { onSwitchLanguage(AppLanguage.ENGLISH) }, label = { Text("English (LTR)") })
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("AniList & MyAnimeList OAuth (Keystore)", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = aniListTokenInput,
                        onValueChange = { aniListTokenInput = it },
                        label = {
                            Text(if (state.hasAniListToken) "AniList Token (saved encrypted)" else "Paste AniList OAuth Bearer Token")
                        },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(onClick = { onSaveAniListToken(aniListTokenInput); aniListTokenInput = "" }) {
                        Text(if (strings.isArabic) "حفظ رمز AniList بأمان" else "Save AniList Token Securely")
                    }
                    OutlinedTextField(
                        value = malTokenInput,
                        onValueChange = { malTokenInput = it },
                        label = {
                            Text(if (state.hasMalToken) "MAL Token (saved encrypted)" else "Paste MAL OAuth2 PKCE Access Token")
                        },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedButton(onClick = { onSaveMalToken(malTokenInput); malTokenInput = "" }) {
                        Text(if (strings.isArabic) "حفظ رمز MAL بأمان" else "Save MAL Token Securely")
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.translationTitle, style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = state.preferences.translationConfig.mode == TranslationMode.LOCAL_ON_DEVICE, onClick = { onSetTranslationMode(TranslationMode.LOCAL_ON_DEVICE) }, label = { Text(if (strings.isArabic) "محلي (NCNN)" else "Local (NCNN)") })
                        FilterChip(selected = state.preferences.translationConfig.mode == TranslationMode.CLOUD_LLM, onClick = { onSetTranslationMode(TranslationMode.CLOUD_LLM) }, label = { Text(if (strings.isArabic) "سحابي (LLM)" else "Cloud (LLM)") })
                    }
                    OutlinedTextField(value = endpointInput, onValueChange = { endpointInput = it; onUpdateCloudEndpoint(it) }, label = { Text("HTTPS Endpoint (/v1/chat/completions)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = modelInput, onValueChange = { modelInput = it; onUpdateCloudModel(it) }, label = { Text("Model (e.g. gpt-4o-mini)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = apiKeyInput,
                        onValueChange = { apiKeyInput = it },
                        label = { Text(if (state.hasCloudApiKey) "API Key (saved in Android Keystore)" else "API Key (encrypted via Android Keystore)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(onClick = { onSaveApiKey(apiKeyInput); apiKeyInput = "" }) {
                        Text(if (strings.isArabic) "حفظ المفتاح بأمان" else "Save Key Securely")
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.backupTitle, style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onExportBackupSaf, modifier = Modifier.weight(1f)) { Text(strings.exportBackup) }
                        OutlinedButton(onClick = onImportBackupSaf, modifier = Modifier.weight(1f)) { Text(if (strings.isArabic) "استعادة ملف" else "Restore File") }
                    }
                    OutlinedButton(onClick = onVerifyBackup, modifier = Modifier.fillMaxWidth()) { Text(strings.verifyBackup) }
                }
            }
        }
    }
}
