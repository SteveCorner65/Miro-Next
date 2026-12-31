package com.stevecorner65.miro.core.data

import com.stevecorner65.miro.core.model.AppPreferences
import com.stevecorner65.miro.core.model.BackupPayload
import com.stevecorner65.miro.core.model.LibraryStatus
import com.stevecorner65.miro.core.model.ProgressSnapshot
import com.stevecorner65.miro.core.model.TranslationConfig
import com.stevecorner65.miro.core.model.TranslationMode
import com.stevecorner65.miro.core.model.TranslationStage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MiroCoreDataTest {

    @Test
    fun mergeProgress_doesNotOverwriteNewerLocalProgress() {
        val local = SampleCatalog.items.first().copy(
            completedUnits = 50,
            lastPageIndex = 10,
            updatedAtEpochMs = 2_000L,
        )
        val olderIncoming = ProgressSnapshot(
            mediaId = local.id,
            completedUnits = 20,
            lastPageIndex = 2,
            lastPlaybackPositionMs = 0L,
            isFavorite = false,
            libraryStatus = LibraryStatus.PLAN_TO_CONSUME,
            updatedAtEpochMs = 1_000L,
        )

        val merged = CrossSourceMatcher.mergeProgress(local, olderIncoming)
        assertEquals(50, merged.completedUnits)
        assertEquals(10, merged.lastPageIndex)
        assertEquals(2_000L, merged.updatedAtEpochMs)
    }

    @Test
    fun mergeProgress_acceptsNewerIncomingProgress() {
        val local = SampleCatalog.items.first().copy(
            completedUnits = 50,
            lastPageIndex = 10,
            updatedAtEpochMs = 2_000L,
        )
        val newerIncoming = ProgressSnapshot(
            mediaId = local.id,
            completedUnits = 65,
            lastPageIndex = 4,
            lastPlaybackPositionMs = 0L,
            isFavorite = true,
            libraryStatus = LibraryStatus.READING_WATCHING,
            updatedAtEpochMs = 3_000L,
        )

        val merged = CrossSourceMatcher.mergeProgress(local, newerIncoming)
        assertEquals(65, merged.completedUnits)
        assertEquals(4, merged.lastPageIndex)
        assertEquals(3_000L, merged.updatedAtEpochMs)
    }

    @Test
    fun backupManager_roundTripAndTamperDetection() {
        val payload = BackupPayload(
            schemaVersion = 1,
            createdAtEpochMs = 1_700_000_000_000L,
            preferences = AppPreferences(),
            progressItems = listOf(
                ProgressSnapshot("manga_01", 64, 12, 0L, true, LibraryStatus.READING_WATCHING, 1_700_000_000_000L),
            ),
            customRepos = SampleCatalog.defaultRepos,
            checksumSha256 = "",
        )

        val encoded = BackupManager.createBackup(payload)
        val parsed = BackupManager.validateAndParse(encoded)
        assertTrue(parsed.isSuccess)
        assertEquals(64, parsed.getOrThrow().progressItems.first().completedUnits)

        val tampered = encoded.replace("64", "99")
        val tamperedResult = BackupManager.validateAndParse(tampered)
        assertFalse(tamperedResult.isSuccess)
    }

    @Test
    fun translationQueue_requiresCloudConsent() {
        val controller = TranslationQueueController(maxQueueSize = 2)
        val noConsent = TranslationConfig(
            enabled = true,
            mode = TranslationMode.CLOUD_LLM,
            cloudConsentGranted = false,
        )
        val denied = controller.enqueue("manga_01", "ch_1", 0, noConsent)
        assertTrue(denied.isFailure)

        val withConsent = noConsent.copy(cloudConsentGranted = true)
        val allowed = controller.enqueue("manga_01", "ch_1", 0, withConsent)
        assertTrue(allowed.isSuccess)
        assertEquals(TranslationStage.LOADING_IMAGE, allowed.getOrThrow().stage)
    }

    @Test
    fun translationQueue_reportsMissingLocalModelsHonestly() {
        val controller = TranslationQueueController()
        val localWithoutModels = TranslationConfig(
            enabled = true,
            mode = TranslationMode.LOCAL_ON_DEVICE,
            localModelsReady = false,
        )
        val result = controller.enqueue("manga_01", "ch_1", 0, localWithoutModels)
        assertTrue(result.isSuccess)
        assertEquals(TranslationStage.FAILED, result.getOrThrow().stage)
    }
}
