package com.stevecorner65.miro.core.data

import com.stevecorner65.miro.core.model.LocalModelSpec
import com.stevecorner65.miro.core.model.LocalModelState
import com.stevecorner65.miro.core.model.LocalModelStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

/**
 * Manages optional on-device Yakuyomi NCNN model downloads with:
 * - Atomic `.part` -> `.bin` writes
 * - Mandatory SHA-256 verification before marking ready
 * - Storage usage calculation & safe deletion
 * - Honest refusal to auto-download unverified or license-blocked weights
 */
class ModelDownloadManager(
    private val httpClient: OkHttpClient = MangaDexSourceClient.defaultHttpClient(),
) {

    fun totalStorageBytes(modelsRootDir: File): Long {
        if (!modelsRootDir.exists() || !modelsRootDir.isDirectory) return 0L
        return modelsRootDir.listFiles()
            ?.filter { it.isFile }
            ?.sumOf { it.length() }
            ?: 0L
    }

    fun deleteModel(modelsRootDir: File, specId: String): Boolean {
        val bin = File(modelsRootDir, "${specId}.bin")
        val part = File(modelsRootDir, "${specId}.part")
        var deleted = false
        if (part.exists()) deleted = part.delete() || deleted
        if (bin.exists()) deleted = bin.delete() || deleted
        return deleted
    }

    /**
     * Downloads a model ONLY when a pinned HTTPS download URL and SHA-256 checksum are present.
     * Quarantines/deletes the temporary file if integrity verification fails.
     */
    suspend fun downloadAndVerifyModel(
        spec: LocalModelSpec,
        modelsRootDir: File,
        deviceAbis: List<String>,
        nativeLibraryLoaded: Boolean,
        onProgress: (bytesRead: Long, totalBytes: Long) -> Unit = { _, _ -> },
    ): Result<LocalModelStatus> = withContext(Dispatchers.IO) {
        runCatching {
            require(deviceAbis.any { it in spec.supportedAbis }) {
                "Device ABI is incompatible with ${spec.displayName}."
            }
            require(spec.redistributable && spec.downloadUrl.startsWith("https://")) {
                "Automated download disabled: verify upstream model license and provide a pinned HTTPS artifact URL."
            }
            require(spec.sha256Checksum.length == 64) {
                "Automated download disabled: pinned 64-char SHA-256 checksum is required."
            }

            modelsRootDir.mkdirs()
            val partFile = File(modelsRootDir, "${spec.id}.part")
            val finalFile = File(modelsRootDir, "${spec.id}.bin")

            val request = Request.Builder()
                .url(spec.downloadUrl)
                .header("User-Agent", "MIRO-Android/0.3.0")
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("Model download HTTP ${response.code}: ${response.message}")
                }
                val body = response.body ?: error("Empty model response body")
                val total = body.contentLength().coerceAtLeast(spec.approxSizeBytes)
                var copied = 0L
                body.byteStream().use { input ->
                    FileOutputStream(partFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            copied += read
                            onProgress(copied, total)
                        }
                    }
                }
            }

            val actualHash = LocalModelManager.computeSha256(partFile)
            if (!actualHash.equals(spec.sha256Checksum, ignoreCase = true)) {
                partFile.delete()
                return@runCatching LocalModelStatus(
                    spec = spec,
                    state = LocalModelState.CHECKSUM_FAILED,
                    statusNote = "SHA-256 mismatch; downloaded file deleted.",
                )
            }

            if (finalFile.exists()) finalFile.delete()
            if (!partFile.renameTo(finalFile)) {
                partFile.delete()
                error("Failed to finalize model file atomically.")
            }

            LocalModelManager.evaluateStatus(
                spec = spec,
                deviceAbis = deviceAbis,
                modelsRootDir = modelsRootDir,
                nativeLibraryLoaded = nativeLibraryLoaded,
            )
        }
    }
}
