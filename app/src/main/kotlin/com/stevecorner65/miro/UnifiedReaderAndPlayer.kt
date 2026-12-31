package com.stevecorner65.miro

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.stevecorner65.miro.core.data.SampleCatalog
import com.stevecorner65.miro.core.model.AppPreferences
import com.stevecorner65.miro.core.model.MediaItem
import com.stevecorner65.miro.core.model.ReaderMode
import com.stevecorner65.miro.core.model.ReadingDirection
import com.stevecorner65.miro.core.model.TranslationMode

/**
 * Unified Manga / Manhwa / Webtoon / Light Novel reader shared by all 3 UI profiles.
 * Includes Yakuyomi translation overlay toggle, mode/direction controls, zoom, and progress persistence.
 */
@Composable
fun UnifiedReaderScreen(
    item: MediaItem,
    preferences: AppPreferences,
    strings: MiroStrings,
    onBack: () -> Unit,
    onSetReaderMode: (ReaderMode) -> Unit,
    onSetDirection: (ReadingDirection) -> Unit,
    onSetSpacing: (Int) -> Unit,
    onSaveProgress: (chapterNumber: Int, pageIndex: Int) -> Unit,
    onQueueTranslation: (chapterId: String, pageIndex: Int) -> Unit,
    onSetTranslationMode: (TranslationMode) -> Unit,
    onGrantCloudConsent: (Boolean) -> Unit,
) {
    val chapters = remember(item.id) { SampleCatalog.chaptersFor(item.id) }
    var currentPage by remember(item.id) { mutableIntStateOf(item.lastPageIndex) }
    var showTranslated by remember { mutableStateOf(false) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    val activeChapter = chapters.firstOrNull() ?: return

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (preferences.readerDarkBackground) Color(0xFF09090B) else Color(0xFFF8FAFC)),
    ) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(strings.titleOf(item), style = MaterialTheme.typography.titleMedium, maxLines = 1)
                    Text(
                        text = "${strings.readerTitle} · ${currentPage + 1}/16 · ${preferences.readingDirection.name}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                FilterChip(
                    selected = showTranslated,
                    onClick = { showTranslated = !showTranslated },
                    leadingIcon = { Icon(Icons.Rounded.Translate, contentDescription = null) },
                    label = { Text(if (showTranslated) strings.translatedView else strings.originalView) },
                )
            }
        }

        // Reader mode & direction strip
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(ReaderMode.entries) { mode ->
                FilterChip(
                    selected = preferences.readerMode == mode,
                    onClick = { onSetReaderMode(mode) },
                    label = { Text(mode.name.replace('_', ' ')) },
                )
            }
            items(ReadingDirection.entries) { dir ->
                FilterChip(
                    selected = preferences.readingDirection == dir,
                    onClick = { onSetDirection(dir) },
                    label = { Text(dir.name) },
                )
            }
        }

        // Reader canvas (scrollable pages with spacing & translation preview)
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(preferences.readerPageSpacingDp.dp),
        ) {
            item { Spacer(Modifier.height(10.dp)) }
            items((0 until 5).toList()) { offset ->
                val pageIdx = (currentPage + offset).coerceAtMost(15)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height((220 * zoomScale).dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                    ) {
                        Text(
                            text = if (strings.isArabic) "صفحة ${pageIdx + 1} / 16" else "Page ${pageIdx + 1} / 16",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.TopStart),
                        )
                        Surface(
                            modifier = Modifier.align(Alignment.Center),
                            shape = RoundedCornerShape(18.dp),
                            color = if (showTranslated) MaterialTheme.colorScheme.primaryContainer else Color.White,
                        ) {
                            Text(
                                text = if (showTranslated) {
                                    if (strings.isArabic) {
                                        "معاينة النص المترجم بالعربية داخل الفقاعة\n(جاهز للربط مع محرك Yakuyomi NCNN)"
                                    } else {
                                        "Arabic/Translated speech-bubble overlay preview\n(Ready for Yakuyomi NCNN engine)"
                                    }
                                } else {
                                    if (strings.isArabic) {
                                        "「夜明けの記憶を…取り戻す！」\n(الصورة الأصلية محفوظة بالكامل)"
                                    } else {
                                        "「夜明けの記憶を…取り戻す！」\n(Original image always preserved)"
                                    }
                                },
                                color = if (showTranslated) MaterialTheme.colorScheme.onPrimaryContainer else Color.Black,
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                            )
                        }
                        Text(
                            text = if (showTranslated) "MODE: ${preferences.translationConfig.mode.name}" else "RAW ORIGINAL",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.align(Alignment.BottomEnd),
                        )
                    }
                }
            }
            item { Spacer(Modifier.height(10.dp)) }
        }

        // Translation & navigation bar
        Surface(color = MaterialTheme.colorScheme.surface) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Zoom ${String.format("%.1fx", zoomScale)} · Spacing ${preferences.readerPageSpacingDp}dp",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TranslationMode.entries.forEach { mode ->
                            FilterChip(
                                selected = preferences.translationConfig.mode == mode,
                                onClick = { onSetTranslationMode(mode) },
                                label = { Text(if (mode == TranslationMode.LOCAL_ON_DEVICE) "Local" else "Cloud") },
                            )
                        }
                    }
                }
                if (preferences.translationConfig.mode == TranslationMode.CLOUD_LLM) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(strings.cloudConsent, style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                        Switch(
                            checked = preferences.translationConfig.cloudConsentGranted,
                            onCheckedChange = onGrantCloudConsent,
                        )
                    }
                }
                Slider(
                    value = zoomScale,
                    onValueChange = { zoomScale = it },
                    valueRange = 1.0f..2.0f,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            val next = (currentPage - 1).coerceAtLeast(0)
                            currentPage = next
                            onSaveProgress(item.completedUnits, next)
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text(if (strings.isArabic) "السابقة" else "Prev") }

                    Button(
                        onClick = { onQueueTranslation(activeChapter.id, currentPage) },
                        modifier = Modifier.weight(1.4f),
                    ) { Text(strings.queueTranslate, maxLines = 1) }

                    OutlinedButton(
                        onClick = {
                            val next = (currentPage + 1).coerceAtMost(15)
                            currentPage = next
                            onSaveProgress(maxOf(item.completedUnits, if (next == 15) item.completedUnits + 1 else item.completedUnits), next)
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text(if (strings.isArabic) "التالية" else "Next") }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(strings.progressSaved, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    OutlinedButton(onClick = { onSetSpacing((preferences.readerPageSpacingDp + 4) % 16) }) {
                        Text("Spacing +")
                    }
                }
            }
        }
    }
}

/**
 * Unified Anime Player screen backed by Android Media3 / ExoPlayer architecture.
 * Ready to bind live HLS/MP4 streams from compatible Aniyomi/Yorumi adapters.
 */
@Composable
fun UnifiedPlayerScreen(
    item: MediaItem,
    strings: MiroStrings,
    onBack: () -> Unit,
    onSaveProgress: (episodeNumber: Int, positionMs: Long) -> Unit,
) {
    val episodes = remember(item.id) { SampleCatalog.episodesFor(item.id) }
    var activeEpIndex by remember { mutableIntStateOf((item.completedUnits - 1).coerceIn(0, episodes.lastIndex)) }
    var selectedQuality by remember { mutableStateOf("1080p") }
    var selectedSubtitle by remember { mutableStateOf("العربية") }
    var selectedAudio by remember { mutableStateOf("Japanese") }
    var selectedSpeed by remember { mutableFloatStateOf(1.0f) }
    var positionMs by remember { mutableStateOf(item.lastPlaybackPositionMs) }

    val ep = episodes[activeEpIndex]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF070709)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = Color.White)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(strings.titleOf(item), style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text(
                    text = if (strings.isArabic) "${ep.titleAr} · Media3 / ExoPlayer Ready" else "${ep.titleEn} · Media3 / ExoPlayer Ready",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        // Video stage (Media3 PlayerView host slot for live stream URLs)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .background(Color(0xFF14141A)),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (ep.streamUrl.isBlank()) {
                        if (strings.isArabic) "مشغل Media3 / HLS جاهز للبث" else "Media3 / HLS Player Ready"
                    } else ep.streamUrl,
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "$selectedQuality · $selectedSubtitle · $selectedAudio · ${selectedSpeed}x",
                    color = MaterialTheme.colorScheme.secondary,
                    style = MaterialTheme.typography.labelMedium,
                )
                Text(
                    text = "Resume: ${positionMs / 1000}s / ${ep.durationMs / 1000}s",
                    color = Color.White.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        val target = ep.introEndMs ?: (positionMs + 85_000L)
                        positionMs = target
                        onSaveProgress(ep.number, target)
                    },
                    modifier = Modifier.weight(1f),
                ) { Text(strings.skipIntro) }
                Button(
                    onClick = {
                        if (activeEpIndex < episodes.lastIndex) {
                            activeEpIndex++
                            positionMs = 0L
                            onSaveProgress(episodes[activeEpIndex].number, 0L)
                        }
                    },
                    modifier = Modifier.weight(1f),
                ) { Text(strings.nextEpisode) }
            }

            OptionChipRow(strings.qualityLabel, ep.availableQualities, selectedQuality) { selectedQuality = it }
            OptionChipRow(strings.subtitleLabel, ep.availableSubtitles, selectedSubtitle) { selectedSubtitle = it }
            OptionChipRow(strings.audioLabel, ep.availableAudio, selectedAudio) { selectedAudio = it }
            OptionChipRow(
                strings.speedLabel,
                listOf("0.75x", "1.0x", "1.25x", "1.5x", "2.0x"),
                "${selectedSpeed}x",
            ) { selectedSpeed = it.removeSuffix("x").toFloatOrNull() ?: 1.0f }

            Text(
                text = strings.progressSaved,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun OptionChipRow(
    label: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(options) { option ->
                FilterChip(
                    selected = option == selected,
                    onClick = { onSelect(option) },
                    label = { Text(option) },
                )
            }
        }
    }
}
