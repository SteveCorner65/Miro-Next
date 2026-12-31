package com.stevecorner65.miro

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stevecorner65.miro.core.model.MediaItem

private enum class NovelTheme(val bg: Color, val fg: Color, val labelAr: String, val labelEn: String) {
    DARK(Color(0xFF101014), Color(0xFFEAEAF0), "داكن", "Dark"),
    SEPIA(Color(0xFFF4ECD8), Color(0xFF3E2F1E), "بني دافئ", "Sepia"),
    LIGHT(Color(0xFFFAFAFA), Color(0xFF18181B), "فاتح", "Light"),
}

/**
 * Dedicated Light Novel prose reader supporting Arabic RTL, English LTR,
 * real local `.txt`/`.md` import via Android SAF, adjustable font size, line height,
 * Dark/Sepia/Light reading themes, chapter navigation, and progress save.
 */
@Composable
fun LightNovelReaderScreen(
    item: MediaItem,
    strings: MiroStrings,
    onBack: () -> Unit,
    onSaveProgress: (chapterNumber: Int, scrollOffset: Int) -> Unit,
) {
    val context = LocalContext.current
    var fontSizeSp by remember { mutableFloatStateOf(18f) }
    var lineHeightMultiplier by remember { mutableFloatStateOf(1.65f) }
    var activeTheme by remember { mutableStateOf(NovelTheme.DARK) }
    var chapterIndex by remember { mutableIntStateOf(item.completedUnits.coerceIn(1, maxOf(1, item.totalUnits))) }
    var importedText by remember { mutableStateOf<String?>(null) }
    var importedFileLabel by remember { mutableStateOf<String?>(null) }
    val scrollState = rememberScrollState()

    val importNovelLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            val content = runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    stream.bufferedReader(Charsets.UTF_8).readText()
                }
            }.getOrNull()
            if (!content.isNullOrBlank()) {
                importedText = content
                importedFileLabel = uri.lastPathSegment ?: "novel.txt"
            }
        }
    }

    val paragraphs = remember(item.id, chapterIndex, strings.isArabic, importedText) {
        val loaded = importedText
        if (!loaded.isNullOrBlank()) {
            loaded.split(Regex("\\n\\s*\\n")).map { it.trim() }.filter { it.isNotEmpty() }
        } else if (strings.isArabic) {
            listOf(
                "الفصل $chapterIndex — ${item.titleAr}",
                item.synopsisAr.ifBlank { "استورد أي ملف رواية (.txt / .md) من هاتفك للقراءة الفورية مع كامل دعم العربية RTL." },
                "اضغط زر «استيراد ملف رواية» بالأسفل لفتح فصل حقيقي من ذاكرة جهازك مع حفظ التقدّم تلقائياً.",
            )
        } else {
            listOf(
                "Chapter $chapterIndex — ${item.titleEn}",
                item.synopsisEn.ifBlank { "Import any local novel file (.txt / .md) from your phone for instant RTL/LTR reading." },
                "Tap \"Import Novel File\" below to open a real chapter from device storage with automatic progress save.",
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(activeTheme.bg),
    ) {
        Surface(color = activeTheme.bg.copy(alpha = 0.96f)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = activeTheme.fg)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(strings.titleOf(item), style = MaterialTheme.typography.titleMedium, color = activeTheme.fg)
                    Text(
                        text = importedFileLabel ?: if (strings.isArabic) "قارئ الروايات · الفصل $chapterIndex" else "Light Novel · Chapter $chapterIndex",
                        style = MaterialTheme.typography.labelMedium,
                        color = activeTheme.fg.copy(alpha = 0.7f),
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            paragraphs.forEachIndexed { idx, text ->
                Text(
                    text = text,
                    color = activeTheme.fg,
                    fontSize = if (idx == 0) (fontSizeSp + 4f).sp else fontSizeSp.sp,
                    lineHeight = (fontSizeSp * lineHeightMultiplier).sp,
                )
            }
            Spacer(Modifier.height(24.dp))
        }

        Surface(color = MaterialTheme.colorScheme.surface) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NovelTheme.entries.forEach { t ->
                        FilterChip(
                            selected = activeTheme == t,
                            onClick = { activeTheme = t },
                            label = { Text(if (strings.isArabic) t.labelAr else t.labelEn) },
                        )
                    }
                }
                OutlinedButton(
                    onClick = { importNovelLauncher.launch(arrayOf("text/plain", "text/markdown", "*/*")) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (strings.isArabic) "استيراد ملف رواية (.txt / .md)" else "Import Novel File (.txt / .md)")
                }
                Text(
                    text = if (strings.isArabic) "حجم الخط: ${fontSizeSp.toInt()} · تباعد الأسطر: ${String.format("%.2f", lineHeightMultiplier)}" else "Font: ${fontSizeSp.toInt()} · Line height: ${String.format("%.2f", lineHeightMultiplier)}",
                    style = MaterialTheme.typography.labelMedium,
                )
                Slider(value = fontSizeSp, onValueChange = { fontSizeSp = it }, valueRange = 14f..28f)
                Slider(value = lineHeightMultiplier, onValueChange = { lineHeightMultiplier = it }, valueRange = 1.3f..2.2f)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            if (chapterIndex > 1) {
                                chapterIndex--
                                onSaveProgress(chapterIndex, scrollState.value)
                            }
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text(if (strings.isArabic) "الفصل السابق" else "Prev Ch.") }
                    Button(
                        onClick = {
                            chapterIndex++
                            onSaveProgress(chapterIndex, 0)
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text(if (strings.isArabic) "الفصل التالي" else "Next Ch.") }
                }
            }
        }
    }
}
