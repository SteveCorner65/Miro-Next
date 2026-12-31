package com.stevecorner65.miro.core.data

import com.stevecorner65.miro.core.model.ExtensionInfo
import java.io.File
import java.security.MessageDigest

data class ExtensionSecurityCheck(
    val allowedToFetchMetadata: Boolean,
    val allowedToExecuteInProcess: Boolean,
    val reasons: List<String>,
)

/**
 * Enforces MIRO's strict extension security policy:
 * - Only HTTPS repository URLs are allowed.
 * - Untrusted third-party APK/JS code is NEVER silently executed inside the main app process.
 * - SHA-256 package integrity checks are verified before any future sandboxed install.
 */
object ExtensionSecurityValidator {

    fun validateRepoUrl(url: String): ExtensionSecurityCheck {
        val trimmed = url.trim()
        val reasons = mutableListOf<String>()
        if (!trimmed.startsWith("https://", ignoreCase = true)) {
            reasons += "Repository URL must use HTTPS."
        }
        if (trimmed.contains("..") || trimmed.contains("localhost", ignoreCase = true) || trimmed.contains("127.0.0.1")) {
            reasons += "Repository URL targets disallowed local or traversal path."
        }
        return ExtensionSecurityCheck(
            allowedToFetchMetadata = reasons.isEmpty(),
            allowedToExecuteInProcess = false,
            reasons = reasons,
        )
    }

    fun validateExtensionExecution(info: ExtensionInfo): ExtensionSecurityCheck {
        val reasons = mutableListOf<String>()
        if (!info.signatureVerified) {
            reasons += "Package signature is not verified."
        }
        reasons += "In-process execution of third-party extensions is disabled for security; isolated sandbox runtime required."
        return ExtensionSecurityCheck(
            allowedToFetchMetadata = true,
            allowedToExecuteInProcess = false,
            reasons = reasons,
        )
    }

    fun verifyFileSha256(file: File, expectedHex: String): Boolean {
        if (!file.exists() || !file.isFile || expectedHex.isBlank()) return false
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(8192)
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                digest.update(buf, 0, n)
            }
        }
        val actual = digest.digest().joinToString("") { "%02x".format(it) }
        return actual.equals(expectedHex.trim(), ignoreCase = true)
    }
}
