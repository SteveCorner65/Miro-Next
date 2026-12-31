package com.stevecorner65.miro

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.stevecorner65.miro.core.data.ProgressionEngine
import com.stevecorner65.miro.core.designsystem.MiroProgressBar
import com.stevecorner65.miro.core.designsystem.SectionHeader
import com.stevecorner65.miro.core.model.AccessBalance
import com.stevecorner65.miro.core.model.LocalModelStatus
import com.stevecorner65.miro.core.model.RewardPolicyConfig
import com.stevecorner65.miro.core.model.SourceHealthStatus
import com.stevecorner65.miro.core.model.UserProgressionState

@Composable
fun ProfileProgressionScreen(
    progression: UserProgressionState,
    accessBalance: AccessBalance,
    rewardPolicy: RewardPolicyConfig,
    strings: MiroStrings,
    onSelectTitle: (String) -> Unit,
    onRequestSimulatedRewardInfo: () -> Unit,
    onBack: () -> Unit,
) {
    val activeTitle = ProgressionEngine.titleById(progression.selectedTitleId)
    val availableTitles = ProgressionEngine.availableTitlesForLevel(progression.level)
    val badges = ProgressionEngine.badgesWithStatus(progression.unlockedBadgeIds)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                }
                SectionHeader(
                    title = if (strings.isArabic) "ملف القارئ والتقدّم" else "Reader Profile & Progression",
                    subtitle = if (strings.isArabic) activeTitle.nameAr else activeTitle.nameEn,
                )
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (strings.isArabic) "المستوى ${progression.level} · ${progression.totalXp} XP" else "Level ${progression.level} · ${progression.totalXp} XP",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    MiroProgressBar(progression.levelProgressFraction)
                    Text(
                        text = "${progression.xpIntoCurrentLevel} / ${progression.xpForNextLevel} XP",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(if (strings.isArabic) "الفصول: ${progression.chaptersCompleted}" else "Chapters: ${progression.chaptersCompleted}")
                        Text(if (strings.isArabic) "الحلقات: ${progression.episodesCompleted}" else "Episodes: ${progression.episodesCompleted}")
                        Text(if (strings.isArabic) "الروايات: ${progression.novelsCompleted}" else "Novels: ${progression.novelsCompleted}")
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (strings.isArabic) "رصيد القراءة المجانية والمكافآت" else "Free Reading & Rewarded Unlocks",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = if (strings.isArabic) {
                            "مجاني متبقٍ: ${accessBalance.freeRemaining} · مكافآت: ${accessBalance.rewardedRemaining} · منح: ${accessBalance.adminGrantRemaining}"
                        } else {
                            "Free left: ${accessBalance.freeRemaining} · Rewarded: ${accessBalance.rewardedRemaining} · Grants: ${accessBalance.adminGrantRemaining}"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = if (strings.isArabic) {
                            "السياسة: ${rewardPolicy.freeInitialUnlocks} فصول مجانية ثم إعلان بموافقة صريحة مقابل +${rewardPolicy.unlocksPerRewardedAd} فصول. حالة AdMob: غير مفعّل بعد (يتطلب معرف وحدة إعلانية)."
                        } else {
                            "Policy: ${rewardPolicy.freeInitialUnlocks} free unlocks, then consent-gated rewarded ad for +${rewardPolicy.unlocksPerRewardedAd} unlocks. AdMob status: awaiting live SDK credentials."
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(onClick = onRequestSimulatedRewardInfo) {
                        Text(if (strings.isArabic) "التحقق من حالة الإعلانات" else "Check Rewarded Ad Status")
                    }
                }
            }
        }
        item {
            SectionHeader(if (strings.isArabic) "الألقاب المتاحة" else "Available Titles")
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                availableTitles.forEach { title ->
                    FilterChip(
                        selected = title.id == progression.selectedTitleId,
                        onClick = { onSelectTitle(title.id) },
                        label = { Text("${if (strings.isArabic) title.nameAr else title.nameEn} (Lv.${title.minLevel})") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        item {
            SectionHeader(if (strings.isArabic) "الأوسمة والإنجازات" else "Achievement Badges")
        }
        items(badges, key = { it.id }) { badge ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = if (badge.isUnlocked) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = if (badge.isUnlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(if (strings.isArabic) badge.nameAr else badge.nameEn, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${if (strings.isArabic) badge.descriptionAr else badge.descriptionEn} · ${badge.rarity.name}",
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
fun DeveloperDiagnosticsScreen(
    modelStatuses: List<LocalModelStatus>,
    sourceHealth: List<SourceHealthStatus>,
    cachedTranslationsCount: Int,
    lastQualityScore: Float?,
    rewardPolicy: RewardPolicyConfig,
    strings: MiroStrings,
    onBack: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                }
                SectionHeader(
                    title = if (strings.isArabic) "تشخيصات المطوّر والسياسات" else "Developer Diagnostics & Policy",
                    subtitle = if (strings.isArabic) {
                        "عرض محلي فقط — الإدارة الحقيقية تتطلب خادماً مع تحقق RBAC"
                    } else {
                        "Local read-only diagnostics — production admin actions require server-side RBAC backend"
                    },
                )
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(if (strings.isArabic) "محرك الترجمة والتخزين المؤقت" else "Translation Engine & Cache", style = MaterialTheme.typography.titleMedium)
                    Text("Cached pages (Room v2): $cachedTranslationsCount")
                    Text("Last quality score: ${lastQualityScore?.let { "%.0f%%".format(it * 100f) } ?: "N/A"}")
                    Text("Supported live mode: Cloud LLM (HTTPS, consent-gated)")
                }
            }
        }
        item {
            SectionHeader(if (strings.isArabic) "نماذج Yakuyomi المحلية (NCNN)" else "Yakuyomi Local NCNN Models")
        }
        items(modelStatuses, key = { it.spec.id }) { status ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(status.spec.displayName, style = MaterialTheme.typography.titleMedium)
                    Text("${status.state.name} · ${status.spec.licenseId}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text(status.statusNote, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            SectionHeader(if (strings.isArabic) "حالة مصادر المحتوى" else "Content Source Health")
        }
        items(sourceHealth, key = { it.sourceId }) { src ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(src.displayName, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${if (src.available) "ACTIVE" else "METADATA/PENDING"} · auth=${if (src.requiresAuth) "required" else "none"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(src.note, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(if (strings.isArabic) "سياسة المكافآت والإعلانات" else "Reward & Ad Policy", style = MaterialTheme.typography.titleMedium)
                    Text("Free initial unlocks: ${rewardPolicy.freeInitialUnlocks}")
                    Text("Unlocks per completed ad: ${rewardPolicy.unlocksPerRewardedAd}")
                    Text("AdMob live configured: ${rewardPolicy.adMobConfigured}")
                    Text("Server-side verification (SSV): Required before production launch")
                }
            }
        }
        item {
            Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                Text(if (strings.isArabic) "عودة" else "Back")
            }
        }
    }
}
