package com.stevecorner65.miro.core.data

import com.stevecorner65.miro.core.model.BackupPayload
import com.stevecorner65.miro.core.model.MediaItem
import com.stevecorner65.miro.core.model.ProgressSnapshot
import com.stevecorner65.miro.core.model.TrackerLink
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.MessageDigest

/**
 * Resolves unified media identities across sources and prevents older sync/backup
 * data from silently overwriting newer user progress.
 */
object CrossSourceMatcher {

    fun mergeProgress(local: MediaItem, incoming: ProgressSnapshot): MediaItem {
        if (incoming.updatedAtEpochMs < local.updatedAtEpochMs) {
            return local
        }
        return local.copy(
            completedUnits = maxOf(local.completedUnits, incoming.completedUnits),
            lastPageIndex = if (incoming.updatedAtEpochMs > local.updatedAtEpochMs) incoming.lastPageIndex else local.lastPageIndex,
            lastPlaybackPositionMs = if (incoming.updatedAtEpochMs > local.updatedAtEpochMs) incoming.lastPlaybackPositionMs else local.lastPlaybackPositionMs,
            isFavorite = incoming.isFavorite || local.isFavorite,
            libraryStatus = incoming.libraryStatus ?: local.libraryStatus,
            updatedAtEpochMs = incoming.updatedAtEpochMs,
        )
    }

    fun mergeTrackerLink(existing: List<TrackerLink>, incoming: TrackerLink): List<TrackerLink> {
        val current = existing.find { it.service == incoming.service }
        if (current != null && current.updatedAtEpochMs > incoming.updatedAtEpochMs) {
            return existing
        }
        return existing.filterNot { it.service == incoming.service } + incoming
    }

    fun deduplicateByCanonicalKey(items: List<MediaItem>): List<MediaItem> =
        items.groupBy { it.canonicalKey.lowercase().trim() }
            .values
            .map { group ->
                group.reduce { acc, item ->
                    val newer = if (item.updatedAtEpochMs >= acc.updatedAtEpochMs) item else acc
                    newer.copy(
                        sources = (acc.sources + item.sources).distinctBy { "${it.sourceId}:${it.externalId}" },
                        trackerLinks = (acc.trackerLinks + item.trackerLinks)
                            .groupBy { it.service }
                            .mapNotNull { (_, links) -> links.maxByOrNull { it.updatedAtEpochMs } },
                    )
                }
            }
}

/**
 * Local JSON backup and restore manager with SHA-256 integrity verification.
 */
object BackupManager {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun createBackup(
        payloadWithoutChecksum: BackupPayload,
    ): String {
        val normalized = payloadWithoutChecksum.copy(checksumSha256 = "")
        val rawBody = json.encodeToString(normalized)
        val checksum = sha256(rawBody)
        return json.encodeToString(normalized.copy(checksumSha256 = checksum))
    }

    fun validateAndParse(serializedJson: String): Result<BackupPayload> = runCatching {
        val parsed = json.decodeFromString<BackupPayload>(serializedJson)
        require(parsed.checksumSha256.isNotBlank()) { "Backup checksum is missing" }
        val recomputedBody = json.encodeToString(parsed.copy(checksumSha256 = ""))
        val actual = sha256(recomputedBody)
        require(actual == parsed.checksumSha256) { "Backup integrity check failed (checksum mismatch)" }
        parsed
    }
}
