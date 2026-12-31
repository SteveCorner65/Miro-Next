package com.stevecorner65.miro.core.data

import com.stevecorner65.miro.core.model.ExtensionInfo
import com.stevecorner65.miro.core.model.ExtensionType
import com.stevecorner65.miro.core.model.LocalModelSpec
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class Milestone5Tests {

    @Test
    fun extensionPackageManagerComparesSemverAndDetectsUpdates() {
        assertTrue(ExtensionPackageManager.compareVersions("1.4.10", "1.4.2") > 0)
        assertEquals(0, ExtensionPackageManager.compareVersions("2.0.0", "2.0.0"))
        assertTrue(ExtensionPackageManager.compareVersions("1.9", "2.0") < 0)

        val installed = listOf(
            ExtensionInfo("eu.kanade.test", "Test", "1.2.0", ExtensionType.MIHON, "r1", "ar", installed = true),
        )
        val remote = listOf(
            ExtensionInfo("eu.kanade.test", "Test", "1.3.1", ExtensionType.MIHON, "r1", "ar"),
        )
        val updates = ExtensionPackageManager.detectUpdates(installed, remote)
        assertEquals(1, updates.size)
        assertTrue(updates.first().hasUpdate)
        assertEquals("1.3.1", updates.first().version)

        val compat = ExtensionPackageManager.evaluateCompatibility(installed.first())
        assertFalse(compat.canInstallInIsolatedSandbox)
        assertTrue("ISOLATED_PROCESS_REQUIRED" in compat.requestedPermissions)
    }

    @Test
    fun modelDownloadManagerCalculatesStorageDeletesAndBlocksUnpinnedDownloads() = runTest {
        val dir: File = Files.createTempDirectory("miro_model_test").toFile()
        try {
            val file = File(dir, "m1.bin").apply { writeBytes(ByteArray(2048)) }
            val mgr = ModelDownloadManager()
            assertEquals(2048L, mgr.totalStorageBytes(dir))
            assertTrue(mgr.deleteModel(dir, "m1"))
            assertFalse(file.exists())
            assertEquals(0L, mgr.totalStorageBytes(dir))

            val unpinnedSpec = LocalModelSpec(
                id = "unpinned",
                displayName = "Unpinned",
                engineFamily = "NCNN",
                supportedAbis = listOf("arm64-v8a"),
                approxSizeBytes = 1024L,
                sha256Checksum = "",
                licenseId = "Check upstream",
                redistributable = false,
                downloadUrl = "https://example.com/model.bin",
            )
            val res = mgr.downloadAndVerifyModel(unpinnedSpec, dir, listOf("arm64-v8a"), nativeLibraryLoaded = false)
            assertTrue(res.isFailure)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun rewardSsvAndAdminClientsEnforceHttpsAndTokens() = runTest {
        val ssv = RewardSsvVerifier()
        assertTrue(
            ssv.verifyReward(
                endpointUrl = "http://insecure.example/verify",
                bearerToken = "tok",
                payload = RewardSsvRequest("evt_1", "unit_1", "user_1"),
            ).isFailure,
        )
        assertTrue(
            ssv.verifyReward(
                endpointUrl = "https://api.example/verify",
                bearerToken = "",
                payload = RewardSsvRequest("evt_1", "unit_1", "user_1"),
            ).isFailure,
        )

        val admin = AdminApiClient()
        assertTrue(admin.fetchOverview("http://admin.example", "tok").isFailure)
        assertTrue(admin.fetchOverview("https://admin.example", "").isFailure)
        assertTrue(admin.fetchAuditLogs("https://admin.example", "").isFailure)
    }
}
