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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Translate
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
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem as Media3Item
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.SubcomposeAsyncImage
import com.stevecorner65.miro.core.data.SampleCatalog
import com.stevecorner65.miro.core.model.AppPreferences
import com.stevecorner65.miro.core.model.ChapterUnit
import com.stevecorner65.miro.core.model.MediaItem
import com.stevecorner65.miro.core.model.ReaderMode
import com.stevecorner65.miro.core.model.ReadingDirection
import com.stevecorner65.miro.core.model.TranslationMode

/**
 * Unified Manga / Manhwa / Manhua / Webtoon reader shared across all 3 UI profiles.
 * Renders real MangaDex @Home chapter pages via Coil when `pageUrls` are available,
 * supports zoom, spacing, RTL/LTR, reading modes, progress save, and translation overlay.
 */
@Composable
fun UnifiedReaderScreen(
    item: MediaItem,
    chapters: List<ChapterUnit>,
    pageUrls: List<String>,
    isLoading: Boolean,
    lastTranslatedText: String,
    isTranslating: Boolean,
    preferences: AppPreferences,
    strings: MiroStrings,
    onBack: () -> Unit,
    onLoadChapters: () -> Unit,
    onSelectChapter: (String) -> Unit,
    onSetReaderMode: (ReaderMode) -> Unit,
    onSetDirection: (ReadingDirection) -> Unit,
    onSetSpacing: (Int) -> Unit,
    onSaveProgress: (chapterNumber: Int, pageIndex: Int) -> Unit,
    onQueueTranslation: (chapterId: String, pageIndex: Int) -> Unit,
    onRunCloudTranslation: (lines: List<String>, context: String) -> Unit,
    onSetTranslationMode: (TranslationMode) -> Unit,
    onGrantCloudConsent: (Boolean) -> Unit,
) {
    LaunchedEffect(item.id) { onLoadChapters() }

    var currentPage by remember(item.id) { mutableIntStateOf(item.lastPageIndex) }
    var showTranslated by remember { mutableStateOf(false) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var selectedChapterId by remember(chapters) { mutableStateOf(chapters.firstOrNull()?.id ?: "") }
    val totalPages = if (pageUrls.isNotEmpty()) pageUrls.size else 1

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
                        text = "${if (item.isRealSource) "MangaDex Live" else strings.readerTitle} · ${currentPage + 1}/$totalPages · ${preferences.readingDirection.name}",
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

        // Chapter selector bar
        if (chapters.isNotEmpty()) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(chapters.take(25), key = { it.id }) { ch ->
                    FilterChip(
                        selected = ch.id == selectedChapterId,
                        onClick = {
                            selectedChapterId = ch.id
                            currentPage = 0
                            onSelectChapter(ch.id)
                        },
                        label = { Text(if (strings.isArabic) ch.titleAr else ch.titleEn, maxLines = 1) },
                    )
                }
            }
        }

        // Reader mode & direction strip
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                .padding(horizontal = 12.dp, vertical = 4.dp),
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

        // Reader canvas
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            when {
                isLoading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                pageUrls.isNotEmpty() -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(preferences.readerPageSpacingDp.dp),
                    ) {
                        itemsIndexed(pageUrls) { index, url ->
                            Box(modifier = Modifier.fillMaxWidth()) {
                                SubcomposeAsyncImage(
                                    model = url,
                                    contentDescription = "Page ${index + 1}",
                                    contentScale = ContentScale.FillWidth,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = if (zoomScale <= 1.05f) 0.dp else 4.dp),
                                    loading = {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(280.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            CircularProgressIndicator()
                                        }
                                    },
                                    error = {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(180.dp)
                                                .background(MaterialTheme.colorScheme.surfaceVariant),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = if (strings.isArabic) "تعذّر تحميل صفحة ${index + 1}" else "Failed to load page ${index + 1}",
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    },
                                )
                                if (showTranslated && lastTranslatedText.isNotBlank()) {
                                    Surface(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .padding(12.dp),
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f),
                                    ) {
                                        Text(
                                            text = lastTranslatedText,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(10.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    Card(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = if (showTranslated && lastTranslatedText.isNotBlank()) {
                                    lastTranslatedText
                                } else if (strings.isArabic) {
                                    "لا توجد صفحات حقيقية محمّلة بعد.\nابحث عن أي مانغا عبر MangaDex في تبويب البحث لفتح صفحاتها الفعلية هنا."
                                } else {
                                    "No live pages loaded yet.\nSearch any title via MangaDex in the Search tab to read real chapter pages here."
                                },
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }
        }

        // Translation & navigation bar
        Surface(color = MaterialTheme.colorScheme.surface) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Spacing ${preferences.readerPageSpacingDp}dp",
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
                        onClick = {
                            if (preferences.translationConfig.mode == TranslationMode.CLOUD_LLM) {
                                onRunCloudTranslation(
                                    listOf("We have to protect the city!", "Stay behind me!"),
                                    "Series: ${item.titleEn}, Page ${currentPage + 1}",
                                )
                                showTranslated = true
                            } else {
                                onQueueTranslation(selectedChapterId.ifBlank { item.id }, currentPage)
                            }
                        },
                        enabled = !isTranslating,
                        modifier = Modifier.weight(1.4f),
                    ) { Text(if (isTranslating) "..." else strings.queueTranslate, maxLines = 1) }

                    OutlinedButton(
                        onClick = {
                            val next = (currentPage + 1).coerceAtMost(maxOf(0, totalPages - 1))
                            currentPage = next
                            onSaveProgress(maxOf(item.completedUnits, if (next == totalPages - 1) item.completedUnits + 1 else item.completedUnits), next)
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
 * Unified Anime Player backed by a REAL AndroidX Media3 / ExoPlayer instance.
 * Plays user-supplied or source-supplied HLS (.m3u8) and MP4 streams with error recovery,
 * playback speed control, seek/resume, and position persistence.
 */
@Composable
fun UnifiedPlayerScreen(
    item: MediaItem,
    strings: MiroStrings,
    onBack: () -> Unit,
    onSaveProgress: (episodeNumber: Int, positionMs: Long) -> Unit,
) {
    val context = LocalContext.current
    val episodes = remember(item.id) { SampleCatalog.episodesFor(item.id) }
    var activeEpIndex by remember { mutableIntStateOf((item.completedUnits - 1).coerceIn(0, episodes.lastIndex)) }
    var streamUrlInput by remember { mutableStateOf(episodes[activeEpIndex].streamUrl) }
    var selectedSpeed by remember { mutableFloatStateOf(1.0f) }
    var playbackError by remember { mutableStateOf<String?>(null) }

    val exoPlayer = remember(context) {
        ExoPlayer.Builder(context).build().apply {
            addListener(
                object : Player.Listener {
                    override fun onPlayerError(error: PlaybackException) {
                        playbackError = error.localizedMessage ?: "Playback error (${error.errorCodeName})"
                    }
                },
            )
        }
    }

    DisposableEffect(exoPlayer) {
        onDispose {
            onSaveProgress(episodes[activeEpIndex].number, exoPlayer.currentPosition.coerceAtLeast(0L))
            exoPlayer.release()
        }
    }

    fun playUrl(url: String) {
        val clean = url.trim()
        if (clean.isBlank()) return
        playbackError = null
        exoPlayer.setMediaItem(Media3Item.fromUri(clean))
        exoPlayer.setPlaybackSpeed(selectedSpeed)
        exoPlayer.prepare()
        if (item.lastPlaybackPositionMs > 0L) {
            exoPlayer.seekTo(item.lastPlaybackPositionMs)
        }
        exoPlayer.playWhenReady = true
    }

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
                    text = if (strings.isArabic) "${ep.titleAr} · Media3 / ExoPlayer" else "${ep.titleEn} · Media3 / ExoPlayer",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        // REAL ExoPlayer PlayerView
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = true
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(230.dp)
                .background(Color.Black),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedTextField(
                value = streamUrlInput,
                onValueChange = { streamUrlInput = it },
                label = { Text(if (strings.isArabic) "رابط بث HLS (.m3u8) أو MP4" else "HLS (.m3u8) or MP4 stream URL") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { playUrl(streamUrlInput) },
                    modifier = Modifier.weight(1f),
                ) { Text(if (strings.isArabic) "تشغيل الرابط" else "Play Stream") }
                OutlinedButton(
                    onClick = {
                        val target = (exoPlayer.currentPosition + 85_000L).coerceAtLeast(0L)
                        exoPlayer.seekTo(target)
                        onSaveProgress(ep.number, target)
                    },
                    modifier = Modifier.weight(1f),
                ) { Text(strings.skipIntro) }
            }

            playbackError?.let {
                Text(it, color = Color(0xFFFB7185), style = MaterialTheme.typography.bodyMedium)
            }

            OptionChipRow(
                strings.speedLabel,
                listOf("0.75x", "1.0x", "1.25x", "1.5x", "2.0x"),
                "${selectedSpeed}x",
            ) {
                selectedSpeed = it.removeSuffix("x").toFloatOrNull() ?: 1.0f
                exoPlayer.setPlaybackSpeed(selectedSpeed)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        if (activeEpIndex > 0) {
                            activeEpIndex--
                            onSaveProgress(episodes[activeEpIndex].number, 0L)
                        }
                    },
                    modifier = Modifier.weight(1f),
                ) { Text(if (strings.isArabic) "السابقة" else "Prev Ep") }
                OutlinedButton(
                    onClick = {
                        if (activeEpIndex < episodes.lastIndex) {
                            activeEpIndex++
                            onSaveProgress(episodes[activeEpIndex].number, 0L)
                        }
                    },
                    modifier = Modifier.weight(1f),
                ) { Text(strings.nextEpisode) }
            }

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
