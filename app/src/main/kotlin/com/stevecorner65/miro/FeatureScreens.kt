package com.stevecorner65.miro

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.unit.dp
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
    strings: MiroStrings,
    onOpenMedia: (MediaItem) -> Unit,
    onToggleFavorite: (String) -> Unit,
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
                FilterChip(
                    selected = !favoritesOnly,
                    onClick = { favoritesOnly = false },
                    label = { Text(strings.allItems) },
                )
                FilterChip(
                    selected = favoritesOnly,
                    onClick = { favoritesOnly = true },
                    label = { Text(strings.favoritesOnly) },
                )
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.titleOf(item), style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${strings.mediaTypeLabel(item.type)} · ${item.sources.size} sources · ${item.completedUnits}/${item.totalUnits}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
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
    strings: MiroStrings,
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
        item { SectionHeader(strings.navSearch) }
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
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedType == null,
                        onClick = { selectedType = null },
                        label = { Text(strings.allItems) },
                    )
                }
                items(MediaType.entries) { type ->
                    FilterChip(
                        selected = selectedType == type,
                        onClick = { selectedType = type },
                        label = { Text(strings.mediaTypeLabel(type)) },
                    )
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
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(strings.titleOf(item), style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${item.titleEn} · ${item.titleOriginal} · ${strings.mediaTypeLabel(item.type)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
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
    strings: MiroStrings,
    onToggleRepo: (String) -> Unit,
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
                    "يتطلب التثبيت الخارجي التحقق من التوقيع وعزل التنفيذ وموافقة المستخدم"
                } else {
                    "External install requires signature validation, process isolation & user consent"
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
                        label = { Text("HTTPS URL") },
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(repo.name, style = MaterialTheme.typography.titleMedium)
                        Text("${repo.type.name} · ${repo.url}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = repo.enabled, onCheckedChange = { onToggleRepo(repo.id) })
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
    onCreateBackup: () -> Unit,
    onVerifyBackup: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            SectionHeader(
                title = strings.settingsTitle,
                subtitle = "${BuildConfig.APPLICATION_ID} · v${BuildConfig.VERSION_NAME}",
            )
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
                        FilterChip(
                            selected = state.preferences.language == AppLanguage.ARABIC,
                            onClick = { onSwitchLanguage(AppLanguage.ARABIC) },
                            label = { Text("العربية (RTL)") },
                        )
                        FilterChip(
                            selected = state.preferences.language == AppLanguage.ENGLISH,
                            onClick = { onSwitchLanguage(AppLanguage.ENGLISH) },
                            label = { Text("English (LTR)") },
                        )
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.translationTitle, style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = state.preferences.translationConfig.mode == TranslationMode.LOCAL_ON_DEVICE,
                            onClick = { onSetTranslationMode(TranslationMode.LOCAL_ON_DEVICE) },
                            label = { Text(if (strings.isArabic) "محلي (NCNN)" else "Local (NCNN)") },
                        )
                        FilterChip(
                            selected = state.preferences.translationConfig.mode == TranslationMode.CLOUD_LLM,
                            onClick = { onSetTranslationMode(TranslationMode.CLOUD_LLM) },
                            label = { Text(if (strings.isArabic) "سحابي (LLM)" else "Cloud (LLM)") },
                        )
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.backupTitle, style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onCreateBackup, modifier = Modifier.weight(1f)) {
                            Text(strings.exportBackup)
                        }
                        OutlinedButton(onClick = onVerifyBackup, modifier = Modifier.weight(1f)) {
                            Text(strings.verifyBackup)
                        }
                    }
                    if (state.lastBackupJson.isNotBlank()) {
                        Text(
                            text = if (strings.isArabic) {
                                "آخر نسخة: ${state.lastBackupJson.length} بايت (SHA-256 موثّق)"
                            } else {
                                "Last backup: ${state.lastBackupJson.length} bytes (SHA-256 verified)"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}
