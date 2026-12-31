package com.stevecorner65.miro.core.data

import com.stevecorner65.miro.core.model.AchievementBadge
import com.stevecorner65.miro.core.model.BadgeRarity
import com.stevecorner65.miro.core.model.MediaType
import com.stevecorner65.miro.core.model.ProgressionTitle
import com.stevecorner65.miro.core.model.UserProgressionState
import kotlin.math.max

/**
 * MIRO progression system (XP, Levels, bilingual AR/EN Titles, and Badges).
 * Original MIRO design with anti-farming deduplication on unique chapter/episode/novel unit IDs.
 */
object ProgressionEngine {
    const val XP_PER_CHAPTER = 25L
    const val XP_PER_EPISODE = 30L
    const val XP_PER_NOVEL_CHAPTER = 40L
    const val XP_NEW_CATEGORY_BONUS = 50L

    val titles: List<ProgressionTitle> = listOf(
        ProgressionTitle("new_reader", "قارئ جديد", "New Reader", minLevel = 1),
        ProgressionTitle("chapter_explorer", "مستكشف الفصول", "Chapter Explorer", minLevel = 2),
        ProgressionTitle("manhwa_enthusiast", "شغوف بالمانهوا", "Manhwa Enthusiast", minLevel = 4),
        ProgressionTitle("anime_explorer", "مستكشف الأنمي", "Anime Explorer", minLevel = 6),
        ProgressionTitle("novel_reader", "قارئ الروايات", "Novel Reader", minLevel = 8),
        ProgressionTitle("library_master", "سيد المكتبة", "Library Master", minLevel = 12),
    )

    val badgeDefinitions: List<AchievementBadge> = listOf(
        AchievementBadge(
            id = "first_step",
            nameAr = "الخطوة الأولى",
            nameEn = "First Step",
            descriptionAr = "أكمل أول فصل أو حلقة",
            descriptionEn = "Complete your first chapter or episode",
            rarity = BadgeRarity.COMMON,
        ),
        AchievementBadge(
            id = "chapter_ten",
            nameAr = "رحلة العشرة",
            nameEn = "Ten Down",
            descriptionAr = "أكمل 10 فصول مانغا أو مانهوا",
            descriptionEn = "Complete 10 manga or manhwa chapters",
            rarity = BadgeRarity.RARE,
        ),
        AchievementBadge(
            id = "anime_watcher",
            nameAr = "مشاهد الأنمي",
            nameEn = "Anime Watcher",
            descriptionAr = "أكمل 5 حلقات أنمي",
            descriptionEn = "Complete 5 anime episodes",
            rarity = BadgeRarity.RARE,
        ),
        AchievementBadge(
            id = "omnivore_reader",
            nameAr = "قارئ شامل",
            nameEn = "Omnivore Reader",
            descriptionAr = "استكشف 3 فئات مختلفة من المحتوى",
            descriptionEn = "Explore 3 different media categories",
            rarity = BadgeRarity.EPIC,
        ),
        AchievementBadge(
            id = "level_five",
            nameAr = "متمرّس MIRO",
            nameEn = "MIRO Veteran",
            descriptionAr = "وصل إلى المستوى 5",
            descriptionEn = "Reach Level 5",
            rarity = BadgeRarity.LEGENDARY,
        ),
    )

    private val rewardedUnitIds = mutableSetOf<String>()
    private val exploredTypes = mutableSetOf<MediaType>()

    fun xpRequiredForLevel(level: Int): Long =
        100L + (max(1, level) - 1) * 75L

    fun computeLevel(totalXp: Long): Triple<Int, Long, Long> {
        var remaining = totalXp.coerceAtLeast(0L)
        var lvl = 1
        while (remaining >= xpRequiredForLevel(lvl)) {
            remaining -= xpRequiredForLevel(lvl)
            lvl++
        }
        return Triple(lvl, remaining, xpRequiredForLevel(lvl))
    }

    /**
     * Awards XP for a unique completed unit. Re-completing the same `unitKey` awards 0 XP
     * to prevent trivial XP farming.
     */
    fun recordUnitCompleted(
        current: UserProgressionState,
        unitKey: String,
        mediaType: MediaType,
    ): Pair<UserProgressionState, Long> {
        if (unitKey.isBlank() || !rewardedUnitIds.add(unitKey)) {
            return current to 0L
        }

        val baseXp = when (mediaType) {
            MediaType.ANIME -> XP_PER_EPISODE
            MediaType.LIGHT_NOVEL -> XP_PER_NOVEL_CHAPTER
            else -> XP_PER_CHAPTER
        }
        val categoryBonus = if (exploredTypes.add(mediaType)) XP_NEW_CATEGORY_BONUS else 0L
        val gained = baseXp + categoryBonus
        val newTotalXp = current.totalXp + gained
        val (newLevel, xpInto, xpNext) = computeLevel(newTotalXp)

        val chapters = current.chaptersCompleted + if (mediaType != MediaType.ANIME && mediaType != MediaType.LIGHT_NOVEL) 1 else 0
        val episodes = current.episodesCompleted + if (mediaType == MediaType.ANIME) 1 else 0
        val novels = current.novelsCompleted + if (mediaType == MediaType.LIGHT_NOVEL) 1 else 0
        val categories = max(current.uniqueCategoriesExplored, exploredTypes.size)

        val badges = current.unlockedBadgeIds.toMutableSet()
        if (chapters + episodes + novels >= 1) badges += "first_step"
        if (chapters >= 10) badges += "chapter_ten"
        if (episodes >= 5) badges += "anime_watcher"
        if (categories >= 3) badges += "omnivore_reader"
        if (newLevel >= 5) badges += "level_five"

        val updated = current.copy(
            totalXp = newTotalXp,
            level = newLevel,
            xpIntoCurrentLevel = xpInto,
            xpForNextLevel = xpNext,
            chaptersCompleted = chapters,
            episodesCompleted = episodes,
            novelsCompleted = novels,
            uniqueCategoriesExplored = categories,
            unlockedBadgeIds = badges,
        )
        return updated to gained
    }

    fun availableTitlesForLevel(level: Int): List<ProgressionTitle> =
        titles.filter { it.minLevel <= level }

    fun titleById(id: String): ProgressionTitle =
        titles.firstOrNull { it.id == id } ?: titles.first()

    fun badgesWithStatus(unlockedIds: Set<String>, nowEpochMs: Long = 0L): List<AchievementBadge> =
        badgeDefinitions.map { def ->
            if (def.id in unlockedIds) def.copy(unlockedAtEpochMs = nowEpochMs.takeIf { it > 0L } ?: 1L)
            else def
        }
}
