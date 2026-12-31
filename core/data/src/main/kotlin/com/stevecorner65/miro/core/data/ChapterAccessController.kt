package com.stevecorner65.miro.core.data

import com.stevecorner65.miro.core.model.AccessBalance
import com.stevecorner65.miro.core.model.EntitlementSource
import com.stevecorner65.miro.core.model.RewardPolicyConfig

data class UnlockAttemptResult(
    val allowed: Boolean,
    val consumedFrom: EntitlementSource? = null,
    val updatedBalance: AccessBalance,
    val requiresRewardedAdPrompt: Boolean = false,
    val reason: String,
)

/**
 * Sustainable, configurable chapter-access accounting engine:
 * - Default policy: 10 free chapter unlocks, then 1 completed rewarded ad grants +10 unlocks.
 * - Separates free allowance, rewarded unlocks, and admin grants.
 * - Prevents duplicate reward claims via `processedRewardEventIds`.
 * - Never blocks navigation or account access; provides graceful fallback when ads are unavailable.
 *
 * NOTE: Client-side accounting is for offline UX and prototyping. When a backend is connected,
 * server-side verification (SSV) must be authoritative for account balances.
 */
class ChapterAccessController(
    val policy: RewardPolicyConfig = RewardPolicyConfig(),
) {
    private val unlockedChapterIds = mutableSetOf<String>()
    private val processedRewardEventIds = mutableSetOf<String>()

    fun initialBalance(): AccessBalance = AccessBalance(
        freeRemaining = policy.freeInitialUnlocks.coerceAtLeast(0),
        rewardedRemaining = 0,
        adminGrantRemaining = 0,
        totalUnlockedChapters = 0,
    )

    fun attemptUnlockChapter(
        chapterId: String,
        balance: AccessBalance,
        adAvailable: Boolean = policy.adMobConfigured,
    ): UnlockAttemptResult {
        if (chapterId in unlockedChapterIds) {
            return UnlockAttemptResult(
                allowed = true,
                consumedFrom = null,
                updatedBalance = balance,
                reason = "Chapter already unlocked.",
            )
        }

        return when {
            balance.freeRemaining > 0 -> {
                unlockedChapterIds += chapterId
                UnlockAttemptResult(
                    allowed = true,
                    consumedFrom = EntitlementSource.FREE_ALLOWANCE,
                    updatedBalance = balance.copy(
                        freeRemaining = balance.freeRemaining - 1,
                        totalUnlockedChapters = balance.totalUnlockedChapters + 1,
                    ),
                    reason = "Unlocked using free allowance.",
                )
            }
            balance.rewardedRemaining > 0 -> {
                unlockedChapterIds += chapterId
                UnlockAttemptResult(
                    allowed = true,
                    consumedFrom = EntitlementSource.REWARDED_AD,
                    updatedBalance = balance.copy(
                        rewardedRemaining = balance.rewardedRemaining - 1,
                        totalUnlockedChapters = balance.totalUnlockedChapters + 1,
                    ),
                    reason = "Unlocked using rewarded ad balance.",
                )
            }
            balance.adminGrantRemaining > 0 -> {
                unlockedChapterIds += chapterId
                UnlockAttemptResult(
                    allowed = true,
                    consumedFrom = EntitlementSource.ADMIN_GRANT,
                    updatedBalance = balance.copy(
                        adminGrantRemaining = balance.adminGrantRemaining - 1,
                        totalUnlockedChapters = balance.totalUnlockedChapters + 1,
                    ),
                    reason = "Unlocked using admin grant.",
                )
            }
            !adAvailable && policy.fallbackAllowReadWhenAdUnavailable -> {
                unlockedChapterIds += chapterId
                UnlockAttemptResult(
                    allowed = true,
                    consumedFrom = EntitlementSource.PROMO_GRANT,
                    updatedBalance = balance.copy(
                        totalUnlockedChapters = balance.totalUnlockedChapters + 1,
                    ),
                    requiresRewardedAdPrompt = false,
                    reason = "Ads unavailable; graceful fallback access granted.",
                )
            }
            else -> UnlockAttemptResult(
                allowed = false,
                updatedBalance = balance,
                requiresRewardedAdPrompt = true,
                reason = "Free unlocks exhausted. Watch one rewarded ad (with consent) for +${policy.unlocksPerRewardedAd} unlocks.",
            )
        }
    }

    /**
     * Grants unlocks ONLY after explicit consent and SDK completion confirmation.
     * Duplicate `rewardEventId` values are rejected.
     */
    fun grantRewardedAdCompletion(
        rewardEventId: String,
        consentGranted: Boolean,
        adCompletedConfirmedBySdk: Boolean,
        balance: AccessBalance,
    ): Result<AccessBalance> {
        if (policy.requireExplicitConsent && !consentGranted) {
            return Result.failure(IllegalStateException("Explicit user consent is required before starting a rewarded ad."))
        }
        if (!adCompletedConfirmedBySdk) {
            return Result.failure(IllegalStateException("Reward is only granted after the ad SDK confirms completion."))
        }
        if (rewardEventId.isBlank()) {
            return Result.failure(IllegalArgumentException("Reward event ID is required for deduplication."))
        }
        if (!processedRewardEventIds.add(rewardEventId)) {
            return Result.failure(IllegalStateException("Duplicate reward event rejected: $rewardEventId"))
        }
        return Result.success(
            balance.copy(
                rewardedRemaining = balance.rewardedRemaining + policy.unlocksPerRewardedAd.coerceAtLeast(1),
                lastRewardEventId = rewardEventId,
            ),
        )
    }
}
