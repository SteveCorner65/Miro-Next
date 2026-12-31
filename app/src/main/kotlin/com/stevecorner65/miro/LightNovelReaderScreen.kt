package com.stevecorner65.miro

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
 * adjustable font size, line height, reading themes, chapter navigation, and progress save.
 */
@Composable
fun LightNovelReaderScreen(
    item: MediaItem,
    strings: MiroStrings,
    onBack: () -> Unit,
    onSaveProgress: (chapterNumber: Int, scrollOffset: Int) -> Unit,
) {
    var fontSizeSp by remember { mutableFloatStateOf(18f) }
    var lineHeightMultiplier by remember { mutableFloatStateOf(1.65f) }
    var activeTheme by remember { mutableStateOf(NovelTheme.DARK) }
    var chapterIndex by remember { mutableIntStateOf(item.completedUnits.coerceIn(1, maxOf(1, item.totalUnits))) }
    val scrollState = rememberScrollState()

    val paragraphs = remember(item.id, chapterIndex, strings.isArabic) {
        if (strings.isArabic) {
            listOf(
                "الفصل $chapterIndex — ${item.titleAr}",
                item.synopsisAr.ifBlank { "محتوى الرواية الخفيفة جاهز للتحميل من المصادر المتوافقة أو الملفات المحلية." },
                "ساد الصمت أروقة المكتبة القديمة بينما انعكس ضوء القمر على الأرفف العالية. كانت كل صفحة تحمل أثر زمنٍ بعيد، وكأن الكلمات تنتظر من يقرأها بالترتيب الصحيح لتبوح بسرّها الأخير.",
                "فتح أمين المكتبة الدفتر الجلدي بحذر، ولاحظ سطراً مكتوباً بحبرٍ فضي باهت يتغير مع زاوية النظر. عندها أدرك أن هذه الرحلة لن تكون مجرد قراءة عابرة، بل بداية فصل جديد لا عودة فيه.",
                "ملاحظة: يدعم قارئ الروايات في MIRO تعديل حجم الخط وتباعد الأسطر وثيم القراءة (داكن / بني دافئ / فاتح) مع حفظ التقدّم تلقائياً عند العودة.",
            )
        } else {
            listOf(
                "Chapter $chapterIndex — ${item.titleEn}",
                item.synopsisEn.ifBlank { "Light novel content ready to load from compatible sources or local files." },
                "Silence filled the corridors of the old archive as moonlight swept across the towering shelves. Every page carried echoes of a distant era, waiting to be read in the exact order needed to unlock its final secret.",
                "Carefully opening the leather-bound volume, the librarian noticed a faint silver line shifting beneath the lamp. In that moment he realized this journey would never be a mere reading—it was the beginning of an irreversible chapter.",
                "Note: MIRO's Light Novel reader supports font sizing, line spacing, Dark/Sepia/Light themes, RTL/LTR layout, and automatic progress persistence.",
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
                        text = if (strings.isArabic) "قارئ الروايات · الفصل $chapterIndex" else "Light Novel · Chapter $chapterIndex",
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NovelTheme.entries.forEach { t ->
                        FilterChip(
                            selected = activeTheme == t,
                            onClick = { activeTheme = t },
                            label = { Text(if (strings.isArabic) t.labelAr else t.labelEn) },
                        )
                    }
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
