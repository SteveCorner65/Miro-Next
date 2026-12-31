package com.stevecorner65.miro

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.stevecorner65.miro.core.designsystem.MediaCoverPlaceholder
import com.stevecorner65.miro.core.designsystem.MiroBrandBadge
import com.stevecorner65.miro.core.designsystem.MiroProgressBar
import com.stevecorner65.miro.core.designsystem.SectionHeader
import com.stevecorner65.miro.core.model.MediaItem
import com.stevecorner65.miro.core.model.MediaType
import com.stevecorner65.miro.core.model.UiProfile

/**
 * Dispatcher for MIRO's three genuinely distinguishable UI profiles.
 * All three consume the exact same data, reader engine, and anime player.
 */
@Composable
fun HomeScreenDispatcher(
    profile: UiProfile,
    items: List<MediaItem>,
    strings: MiroStrings,
    onOpenMedia: (MediaItem) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onSwitchProfile: (UiProfile) -> Unit,
) {
    when (profile) {
        UiProfile.DARTOTSU -> DartotsuInspiredHome(items, strings, onOpenMedia, onToggleFavorite, onSwitchProfile)
        UiProfile.YUGEN -> YugenInspiredHome(items, strings, onOpenMedia, onToggleFavorite, onSwitchProfile)
        UiProfile.YORUMI -> YorumiInspiredHome(items, strings, onOpenMedia, onToggleFavorite, onSwitchProfile)
    }
}

@Composable
private fun ProfileQuickSwitchRow(
    active: UiProfile,
    strings: MiroStrings,
    onSwitch: (UiProfile) -> Unit,
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        items(UiProfile.entries) { profile ->
            FilterChip(
                selected = profile == active,
                onClick = { onSwitch(profile) },
                label = { Text(strings.profileLabel(profile), maxLines = 1) },
            )
        }
    }
}

/**
 * PROFILE A — DARTOTSU INSPIRED:
 * Analytical, tracking-first layout with KPI stat tiles, tracker pills, and dense progress rows.
 */
@Composable
private fun DartotsuInspiredHome(
    items: List<MediaItem>,
    strings: MiroStrings,
    onOpenMedia: (MediaItem) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onSwitchProfile: (UiProfile) -> Unit,
) {
    val totalUnitsDone = items.sumOf { it.completedUnits }
    val avgRating = if (items.isEmpty()) 0.0 else items.map { it.rating }.average()
    val favoritesCount = items.count { it.isFavorite }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MiroBrandBadge(isPreview = BuildConfig.IS_PREVIEW)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        text = "PROFILE A · DARTOTSU",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }
        item { ProfileQuickSwitchRow(UiProfile.DARTOTSU, strings, onSwitchProfile) }

        item {
            SectionHeader(title = strings.statsTitle)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StatTile(if (strings.isArabic) "فصل/حلقة" else "Units", "$totalUnitsDone", Modifier.weight(1f))
                StatTile(if (strings.isArabic) "المتوسط" else "Mean", String.format("%.1f", avgRating), Modifier.weight(1f))
                StatTile(if (strings.isArabic) "المفضلة" else "Favs", "$favoritesCount", Modifier.weight(1f))
            }
        }

        item {
            SectionHeader(title = strings.trackersTitle)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("AniList", "MyAnimeList", "MangaBaka")) { service ->
                    AssistChip(
                        onClick = {},
                        label = { Text(service) },
                        leadingIcon = { Icon(Icons.Rounded.Sync, contentDescription = null) },
                    )
                }
            }
        }

        item { SectionHeader(title = strings.continueTitle) }

        items(items, key = { it.id }) { item ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenMedia(item) },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    MediaCoverPlaceholder(
                        title = strings.mediaTypeLabel(item.type),
                        badge = "${item.rating}",
                        accentColorHex = item.accentColorHex,
                        modifier = Modifier.width(68.dp),
                        height = 84.dp,
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(strings.titleOf(item), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = "${strings.mediaTypeLabel(item.type)} · ${item.completedUnits}/${item.totalUnits} · ${strings.statusLabel(item.status)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        MiroProgressBar(item.progressFraction)
                    }
                    IconButton(onClick = { onToggleFavorite(item.id) }) {
                        Icon(
                            imageVector = if (item.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = null,
                            tint = if (item.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(value, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * PROFILE B — YUGEN INSPIRED:
 * Android-native Material 3 Expressive hub with category chips, rounded tonal cards, and clean grid.
 */
@Composable
private fun YugenInspiredHome(
    items: List<MediaItem>,
    strings: MiroStrings,
    onOpenMedia: (MediaItem) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onSwitchProfile: (UiProfile) -> Unit,
) {
    var selectedType by remember { mutableStateOf<MediaType?>(null) }
    val filtered = remember(items, selectedType) {
        if (selectedType == null) items else items.filter { it.type == selectedType }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MiroBrandBadge(isPreview = BuildConfig.IS_PREVIEW)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        text = "PROFILE B · YUGEN",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }
        }
        item { ProfileQuickSwitchRow(UiProfile.YUGEN, strings, onSwitchProfile) }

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

        item {
            SectionHeader(
                title = strings.continueTitle,
                subtitle = if (strings.isArabic) "واجهة أندرويد أصلية مستوحاة من Material 3" else "Native Android Material 3 workspace",
            )
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(filtered, key = { it.id }) { item ->
                    Card(
                        modifier = Modifier
                            .width(156.dp)
                            .clickable { onOpenMedia(item) },
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            MediaCoverPlaceholder(
                                title = strings.titleOf(item),
                                badge = strings.mediaTypeLabel(item.type),
                                accentColorHex = item.accentColorHex,
                                modifier = Modifier.fillMaxWidth(),
                                height = 148.dp,
                            )
                            MiroProgressBar(item.progressFraction)
                            Text(
                                text = "${item.completedUnits}/${item.totalUnits}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        item { SectionHeader(title = strings.featuredTitle) }

        items(filtered.chunked(2)) { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                pair.forEach { item ->
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenMedia(item) },
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(strings.mediaTypeLabel(item.type), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                IconButton(
                                    onClick = { onToggleFavorite(item.id) },
                                    modifier = Modifier.height(28.dp),
                                ) {
                                    Icon(
                                        imageVector = if (item.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                        contentDescription = null,
                                    )
                                }
                            }
                            Text(strings.titleOf(item), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(strings.synopsisOf(item), style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/**
 * PROFILE C — YORUMI INSPIRED:
 * Visual discovery cinema-first layout with full-bleed hero showcase and wide poster shelves.
 */
@Composable
private fun YorumiInspiredHome(
    items: List<MediaItem>,
    strings: MiroStrings,
    onOpenMedia: (MediaItem) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onSwitchProfile: (UiProfile) -> Unit,
) {
    val hero = items.firstOrNull { it.type == MediaType.ANIME } ?: items.first()
    val mangaShelf = items.filter { it.type != MediaType.ANIME }
    val animeShelf = items.filter { it.type == MediaType.ANIME }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(276.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(hero.accentColorHex).copy(alpha = 0.85f),
                                Color(0xFF1A0D16),
                                MaterialTheme.colorScheme.background,
                            ),
                        ),
                    )
                    .padding(16.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopStart),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MiroBrandBadge(isPreview = BuildConfig.IS_PREVIEW)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.Black.copy(alpha = 0.45f),
                    ) {
                        Text(
                            text = "PROFILE C · YORUMI",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }

                Column(
                    modifier = Modifier.align(Alignment.BottomStart),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "${strings.mediaTypeLabel(hero.type)} · ★ ${hero.rating} · ${strings.statusLabel(hero.status)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    Text(
                        text = strings.titleOf(hero),
                        style = MaterialTheme.typography.headlineLarge,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = strings.synopsisOf(hero),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.86f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = { onOpenMedia(hero) }) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text(strings.openPlayer)
                        }
                        OutlinedButton(onClick = { onToggleFavorite(hero.id) }) {
                            Icon(
                                imageVector = if (hero.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = null,
                            )
                        }
                    }
                }
            }
        }

        item {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                ProfileQuickSwitchRow(UiProfile.YORUMI, strings, onSwitchProfile)
            }
        }

        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = if (strings.isArabic) "عروض الأنمي" else "Anime Showcase")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(animeShelf, key = { it.id }) { item ->
                        Column(
                            modifier = Modifier
                                .width(220.dp)
                                .clickable { onOpenMedia(item) },
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            MediaCoverPlaceholder(
                                title = strings.titleOf(item),
                                badge = "★ ${item.rating}",
                                accentColorHex = item.accentColorHex,
                                modifier = Modifier.fillMaxWidth(),
                                height = 128.dp,
                            )
                            Text(
                                text = "${item.completedUnits}/${item.totalUnits} · ${strings.statusLabel(item.status)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = if (strings.isArabic) "مانغا ومانهوا وروايات" else "Manga, Manhwa & Novels")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(mangaShelf, key = { it.id }) { item ->
                        Column(
                            modifier = Modifier
                                .width(140.dp)
                                .clip(MaterialTheme.shapes.medium)
                                .clickable { onOpenMedia(item) },
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            MediaCoverPlaceholder(
                                title = strings.titleOf(item),
                                badge = strings.mediaTypeLabel(item.type),
                                accentColorHex = item.accentColorHex,
                                modifier = Modifier.fillMaxWidth(),
                                height = 192.dp,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Rounded.AutoStories, contentDescription = null, modifier = Modifier.height(14.dp), tint = MaterialTheme.colorScheme.primary)
                                Text("${item.completedUnits}/${item.totalUnits}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}
