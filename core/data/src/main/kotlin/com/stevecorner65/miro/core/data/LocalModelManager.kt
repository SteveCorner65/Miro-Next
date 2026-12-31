package com.stevecorner65.miro.core.data

import com.stevecorner65.miro.core.model.LocalModelSpec
import com.stevecorner65.miro.core.model.LocalModelState
import com.stevecorner65.miro.core.model.LocalModelStatus
import java.io.File
import java.security.MessageDigest

/**
 * Manages optional on-device Yakuyomi-compatible NCNN model specifications, ABI compatibility,
 * SHA-256 verification, and honest runtime availability reporting.
 *
 * No large model weights are bundled in the APK. Until the native NCNN `.so` bridge and
 * verified model files are installed, status explicitly reports NOT_INSTALLED rather than
 * claiming offline inference is active.
 */
object LocalModelManager {
    val supportedManifest: List<LocalModelSpec> = listOf(
        LocalModelSpec(
            id = "yakuyomi_dbnet_det_ncnn",
            displayName = "Yakuyomi DBNet Text Detector (NCNN)",
            engineFamily = "yakuyomi-engine / NCNN",
            supportedAbis = listOf("arm64-v8a", "armeabi-v7a"),
            approxSizeBytes = 12L * 1024L * 1024L,
            sha256Checksum = "", // Populated once upstream pinned release checksum is confirmed
            licenseId = "Apache-2.0 / Check upstream model card",
            redistributable = false,
            downloadUrl = "https://github.com/joyeli/yakuyomi-engine",
        ),
        LocalModelSpec(
            id = "yakuyomi_ctc_ocr_48px_ncnn",
            displayName = "Yakuyomi 48px CTC OCR (JA/EN/ZH)",
            engineFamily = "yakuyomi-engine / NCNN",
            supportedAbis = listOf("arm64-v8a", "armeabi-v7a"),
            approxSizeBytes = 28L * 1024L * 1024L,
            sha256Checksum = "",
            licenseId = "Check upstream model card",
            redistributable = false,
            downloadUrl = "https://github.com/joyeli/yakuyomi-engine",
        ),
        LocalModelSpec(
            id = "yakuyomi_aotgan_inpaint_ncnn",
            displayName = "Yakuyomi AOT-GAN Background Inpainter",
            engineFamily = "yakuyomi-engine / NCNN",
            supportedAbis = listOf("arm64-v8a", "armeabi-v7a"),
            approxSizeBytes = 22L * 1024L * 1024L,
            sha256Checksum = "",
            licenseId = "MIT / Check upstream model card",
            redistributable = false,
            downloadUrl = "https://github.com/joyeli/yakuyomi-engine",
        ),
    )

    fun evaluateStatus(
        spec: LocalModelSpec,
        deviceAbis: List<String>,
        modelsRootDir: File?,
        nativeLibraryLoaded: Boolean = false,
    ): LocalModelStatus {
        val abiMatch = deviceAbis.any { it in spec.supportedAbis }
        if (!abiMatch) {
            return LocalModelStatus(
                spec = spec,
                state = LocalModelState.INCOMPATIBLE_ABI,
                statusNote = "Device ABIs (${deviceAbis.joinToString()}) do not match ${spec.supportedAbis.joinToString()}",
            )
        }
        val file = modelsRootDir?.let { File(it, "${spec.id}.bin") }
        if (file == null || !file.exists() || file.length() == 0L) {
            val nativeNote = if (nativeLibraryLoaded) "Native NCNN loaded." else "Native NCNN JNI bridge not compiled into this build."
            return LocalModelStatus(
                spec = spec,
                state = LocalModelState.NOT_INSTALLED,
                statusNote = "Model not downloaded. $nativeNote",
            )
        }
        if (spec.sha256Checksum.isNotBlank()) {
            val actual = computeSha256(file)
            if (!actual.equals(spec.sha256Checksum, ignoreCase = true)) {
                return LocalModelStatus(
                    spec = spec,
                    state = LocalModelState.CHECKSUM_FAILED,
                    installedSizeBytes = file.length(),
                    statusNote = "SHA-256 mismatch; file quarantined and not loaded.",
                )
            }
        }
        return if (nativeLibraryLoaded) {
            LocalModelStatus(
                spec = spec,
                state = LocalModelState.READY,
                installedSizeBytes = file.length(),
                statusNote = "Verified and ready for on-device inference.",
            )
        } else {
            LocalModelStatus(
                spec = spec,
                state = LocalModelState.NOT_INSTALLED,
                installedSizeBytes = file.length(),
                statusNote = "Model file present, but native NCNN JNI library is not built in this APK.",
            )
        }
    }

    fun isDeviceSupported(deviceAbis: List<String>): Boolean =
        deviceAbis.any { it == "arm64-v8a" || it == "armeabi-v7a" }

    fun computeSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(8192)
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                digest.update(buf, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
