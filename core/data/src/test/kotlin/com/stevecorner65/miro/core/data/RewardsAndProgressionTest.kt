package com.stevecorner65.miro.core.data

import com.stevecorner65.miro.core.model.EntitlementSource
import com.stevecorner65.miro.core.model.MediaType
import com.stevecorner65.miro.core.model.RewardPolicyConfig
import com.stevecorner65.miro.core.model.UserProgressionState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RewardsAndProgressionTest {

    @Test
    fun chapterAccessGives10FreeThenRequiresConsentAndPreventsDuplicateRewards() {
        val controller = ChapterAccessController(
            RewardPolicyConfig(
                freeInitialUnlocks = 10,
                unlocksPerRewardedAd = 10,
                requireExplicitConsent = true,
                fallbackAllowReadWhenAdUnavailable = false,
                adMobConfigured = true,
            ),
        )
        var bal = controller.initialBalance()
        assertEquals(10, bal.freeRemaining)

        repeat(10) { idx ->
            val res = controller.attemptUnlockChapter("ch_$idx", bal, adAvailable = true)
            assertTrue(res.allowed)
            assertEquals(EntitlementSource.FREE_ALLOWANCE, res.consumedFrom)
            bal = res.updatedBalance
        }
        assertEquals(0, bal.freeRemaining)

        // 11th chapter requires rewarded ad prompt
        val blocked = controller.attemptUnlockChapter("ch_10", bal, adAvailable = true)
        assertFalse(blocked.allowed)
        assertTrue(blocked.requiresRewardedAdPrompt)

        // Reject without consent
        assertTrue(
            controller.grantRewardedAdCompletion("evt_1", consentGranted = false, adCompletedConfirmedBySdk = true, bal).isFailure,
        )
        // Reject without SDK completion confirmation (never reward clicks)
        assertTrue(
            controller.grantRewardedAdCompletion("evt_1", consentGranted = true, adCompletedConfirmedBySdk = false, bal).isFailure,
        )

        // Grant with consent + SDK completion
        bal = controller.grantRewardedAdCompletion("evt_1", consentGranted = true, adCompletedConfirmedBySdk = true, bal).getOrThrow()
        assertEquals(10, bal.rewardedRemaining)

        // Reject duplicate reward event ID
        assertTrue(
            controller.grantRewardedAdCompletion("evt_1", consentGranted = true, adCompletedConfirmedBySdk = true, bal).isFailure,
        )

        // Unlock 11th chapter now succeeds from REWARDED_AD bucket
        val unlocked = controller.attemptUnlockChapter("ch_10", bal, adAvailable = true)
        assertTrue(unlocked.allowed)
        assertEquals(EntitlementSource.REWARDED_AD, unlocked.consumedFrom)
        assertEquals(9, unlocked.updatedBalance.rewardedRemaining)
    }

    @Test
    fun chapterAccessGracefullyFallsBackWhenAdsAreUnavailable() {
        val controller = ChapterAccessController(
            RewardPolicyConfig(
                freeInitialUnlocks = 0,
                unlocksPerRewardedAd = 10,
                fallbackAllowReadWhenAdUnavailable = true,
                adMobConfigured = false,
            ),
        )
        val res = controller.attemptUnlockChapter("ch_offline", controller.initialBalance(), adAvailable = false)
        assertTrue(res.allowed)
        assertEquals(EntitlementSource.PROMO_GRANT, res.consumedFrom)
    }

    @Test
    fun progressionEngineAwardsXpPreventsFarmingAndUnlocksBadges() {
        var state = UserProgressionState()
        val (afterFirst, gain1) = ProgressionEngine.recordUnitCompleted(state, "unique_ch_1", MediaType.MANGA)
        assertTrue(gain1 > 0L)
        assertTrue("first_step" in afterFirst.unlockedBadgeIds)

        // Re-completing same unit yields 0 XP (anti-farming)
        val (afterDup, gainDup) = ProgressionEngine.recordUnitCompleted(afterFirst, "unique_ch_1", MediaType.MANGA)
        assertEquals(0L, gainDup)
        assertEquals(afterFirst.totalXp, afterDup.totalXp)

        state = afterFirst
        state = ProgressionEngine.recordUnitCompleted(state, "unique_ep_1", MediaType.ANIME).first
        state = ProgressionEngine.recordUnitCompleted(state, "unique_ln_1", MediaType.LIGHT_NOVEL).first
        assertTrue("omnivore_reader" in state.unlockedBadgeIds)
        assertTrue(state.level >= 2)
    }
}
