package com.stevecorner65.miro.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class EntitlementSource {
    FREE_ALLOWANCE,
    REWARDED_AD,
    ADMIN_GRANT,
    PROMO_GRANT,
    SUBSCRIPTION,
}

@Serializable
data class RewardPolicyConfig(
    val freeInitialUnlocks: Int = 10,
    val unlocksPerRewardedAd: Int = 10,
    val requireExplicitConsent: Boolean = true,
    val testAdsEnabled: Boolean = true,
    val fallbackAllowReadWhenAdUnavailable: Boolean = true,
    val adMobConfigured: Boolean = false,
)

@Serializable
data class AccessBalance(
    val freeRemaining: Int,
    val rewardedRemaining: Int,
    val adminGrantRemaining: Int,
    val totalUnlockedChapters: Int,
    val lastRewardEventId: String? = null,
) {
    val totalRemaining: Int
        get() = (freeRemaining + rewardedRemaining + adminGrantRemaining).coerceAtLeast(0)
}

@Serializable
enum class BadgeRarity {
    COMMON,
    RARE,
    EPIC,
    LEGENDARY,
}

@Serializable
data class ProgressionTitle(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val minLevel: Int,
)

@Serializable
data class AchievementBadge(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val descriptionAr: String,
    val descriptionEn: String,
    val rarity: BadgeRarity,
    val unlockedAtEpochMs: Long? = null,
) {
    val isUnlocked: Boolean get() = unlockedAtEpochMs != null
}

@Serializable
data class UserProgressionState(
    val totalXp: Long = 0L,
    val level: Int = 1,
    val xpIntoCurrentLevel: Long = 0L,
    val xpForNextLevel: Long = 100L,
    val selectedTitleId: String = "new_reader",
    val chaptersCompleted: Int = 0,
    val episodesCompleted: Int = 0,
    val novelsCompleted: Int = 0,
    val uniqueCategoriesExplored: Int = 0,
    val unlockedBadgeIds: Set<String> = emptySet(),
    val streakDays: Int = 0,
) {
    val levelProgressFraction: Float
        get() = if (xpForNextLevel <= 0L) 1f else (xpIntoCurrentLevel.toFloat() / xpForNextLevel.toFloat()).coerceIn(0f, 1f)
}

@Serializable
data class SourceHealthStatus(
    val sourceId: String,
    val displayName: String,
    val requiresAuth: Boolean,
    val available: Boolean,
    val note: String,
)
