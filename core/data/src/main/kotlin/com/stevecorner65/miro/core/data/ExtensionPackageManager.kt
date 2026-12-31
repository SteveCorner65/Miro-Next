package com.stevecorner65.miro.core.data

import com.stevecorner65.miro.core.model.ExtensionInfo
import com.stevecorner65.miro.core.model.ExtensionType

data class ExtensionCompatibilityReport(
    val extensionId: String,
    val compatible: Boolean,
    val canInstallInIsolatedSandbox: Boolean,
    val requestedPermissions: List<String>,
    val reasons: List<String>,
)

/**
 * Manages extension version comparison, update discovery, compatibility checks,
 * and strict permission/sandbox enforcement.
 *
 * Untrusted third-party extensions are NEVER executed inside MIRO's main process.
 */
object ExtensionPackageManager {

    /**
     * Compares semantic versions like "1.4.2" vs "1.4.10".
     * Returns > 0 if `candidate` is newer than `installed`.
     */
    fun compareVersions(candidate: String, installed: String): Int {
        val a = candidate.split(".", "-", "_").mapNotNull { it.toIntOrNull() }
        val b = installed.split(".", "-", "_").mapNotNull { it.toIntOrNull() }
        val maxLen = maxOf(a.size, b.size)
        for (i in 0 until maxLen) {
            val av = a.getOrElse(i) { 0 }
            val bv = b.getOrElse(i) { 0 }
            if (av != bv) return av.compareTo(bv)
        }
        return 0
    }

    fun detectUpdates(
        installed: List<ExtensionInfo>,
        remoteCatalog: List<ExtensionInfo>,
    ): List<ExtensionInfo> {
        val remoteById = remoteCatalog.associateBy { it.id }
        return installed.mapNotNull { local ->
            val remote = remoteById[local.id] ?: return@mapNotNull null
            if (compareVersions(remote.version, local.version) > 0) {
                remote.copy(hasUpdate = true, installed = true, enabled = local.enabled)
            } else {
                null
            }
        }
    }

    fun evaluateCompatibility(info: ExtensionInfo): ExtensionCompatibilityReport {
        val reasons = mutableListOf<String>()
        val permissions = when (info.type) {
            ExtensionType.LOCAL_IMPORT -> listOf("SAF_DOCUMENT_READ")
            ExtensionType.LNREADER_JS -> listOf("INTERNET_HTTPS", "SANDBOXED_JS_ONLY")
            else -> listOf("INTERNET_HTTPS", "ISOLATED_PROCESS_REQUIRED")
        }

        val compatible = info.type == ExtensionType.LOCAL_IMPORT ||
            info.type == ExtensionType.MIHON ||
            info.type == ExtensionType.TACHIYOMI_COMPAT ||
            info.type == ExtensionType.ANIYOMI ||
            info.type == ExtensionType.LNREADER_JS

        if (!info.signatureVerified && info.type != ExtensionType.LOCAL_IMPORT) {
            reasons += "Signature not yet verified; cannot install without trusted signature."
        }
        if (info.type != ExtensionType.LOCAL_IMPORT) {
            reasons += "In-process execution disabled; isolated sandbox runtime required before enabling."
        }

        return ExtensionCompatibilityReport(
            extensionId = info.id,
            compatible = compatible,
            canInstallInIsolatedSandbox = compatible && info.signatureVerified,
            requestedPermissions = permissions,
            reasons = reasons,
        )
    }
}
