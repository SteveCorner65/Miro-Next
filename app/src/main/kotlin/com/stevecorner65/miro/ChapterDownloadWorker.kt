package com.stevecorner65.miro

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.stevecorner65.miro.core.data.MangaDexSourceClient
import com.stevecorner65.miro.core.database.DownloadRecordEntity
import com.stevecorner65.miro.core.database.MiroDatabase
import okhttp3.Request
import java.io.File

/**
 * Real offline chapter downloader using Android WorkManager.
 * Downloads actual MangaDex @Home page images into app-scoped storage and persists
 * status/progress/errors inside Room (`download_records`).
 */
class ChapterDownloadWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val mediaId = inputData.getString(KEY_MEDIA_ID) ?: return Result.failure()
        val chapterId = inputData.getString(KEY_CHAPTER_ID) ?: return Result.failure()
        val chapterTitle = inputData.getString(KEY_CHAPTER_TITLE) ?: chapterId

        val dao = MiroDatabase.getInstance(applicationContext).miroDao()
        val targetDir = chapterDir(applicationContext, mediaId, chapterId).apply { mkdirs() }
        val http = MangaDexSourceClient.defaultHttpClient()
        val mdClient = MangaDexSourceClient(http)

        dao.upsertDownload(
            DownloadRecordEntity(
                chapterId = chapterId,
                mediaId = mediaId,
                chapterTitle = chapterTitle,
                status = "DOWNLOADING",
                downloadedPages = 0,
                totalPages = 0,
                localDirPath = targetDir.absolutePath,
                sizeBytes = 0L,
                updatedAtEpochMs = System.currentTimeMillis(),
            ),
        )

        val pagesResult = mdClient.fetchChapterPages(chapterId, dataSaver = true)
        val pageUrls = pagesResult.getOrElse { err ->
            dao.upsertDownload(
                DownloadRecordEntity(
                    chapterId = chapterId,
                    mediaId = mediaId,
                    chapterTitle = chapterTitle,
                    status = "FAILED",
                    downloadedPages = 0,
                    totalPages = 0,
                    localDirPath = targetDir.absolutePath,
                    sizeBytes = 0L,
                    errorMessage = err.message ?: "Failed to fetch chapter pages",
                    updatedAtEpochMs = System.currentTimeMillis(),
                ),
            )
            return Result.failure()
        }

        var totalBytes = 0L
        var completed = 0
        for ((index, url) in pageUrls.withIndex()) {
            if (isStopped) {
                dao.upsertDownload(
                    DownloadRecordEntity(
                        chapterId = chapterId,
                        mediaId = mediaId,
                        chapterTitle = chapterTitle,
                        status = "FAILED",
                        downloadedPages = completed,
                        totalPages = pageUrls.size,
                        localDirPath = targetDir.absolutePath,
                        sizeBytes = totalBytes,
                        errorMessage = "Download cancelled",
                        updatedAtEpochMs = System.currentTimeMillis(),
                    ),
                )
                return Result.failure()
            }

            val outFile = File(targetDir, "page_%03d.jpg".format(index))
            if (outFile.exists() && outFile.length() > 0L) {
                totalBytes += outFile.length()
                completed++
                continue
            }

            val ok = runCatching {
                val req = Request.Builder().url(url).build()
                http.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code}")
                    val bytes = resp.body?.bytes() ?: error("Empty image body")
                    val tempFile = File(targetDir, "page_%03d.part".format(index))
                    tempFile.writeBytes(bytes)
                    tempFile.renameTo(outFile)
                    totalBytes += outFile.length()
                }
            }.isSuccess

            if (ok) {
                completed++
                dao.upsertDownload(
                    DownloadRecordEntity(
                        chapterId = chapterId,
                        mediaId = mediaId,
                        chapterTitle = chapterTitle,
                        status = "DOWNLOADING",
                        downloadedPages = completed,
                        totalPages = pageUrls.size,
                        localDirPath = targetDir.absolutePath,
                        sizeBytes = totalBytes,
                        updatedAtEpochMs = System.currentTimeMillis(),
                    ),
                )
            }
        }

        val finalStatus = if (completed == pageUrls.size && pageUrls.isNotEmpty()) "COMPLETED" else "FAILED"
        dao.upsertDownload(
            DownloadRecordEntity(
                chapterId = chapterId,
                mediaId = mediaId,
                chapterTitle = chapterTitle,
                status = finalStatus,
                downloadedPages = completed,
                totalPages = pageUrls.size,
                localDirPath = targetDir.absolutePath,
                sizeBytes = totalBytes,
                errorMessage = if (finalStatus == "COMPLETED") null else "Incomplete download ($completed/${pageUrls.size})",
                updatedAtEpochMs = System.currentTimeMillis(),
            ),
        )
        return if (finalStatus == "COMPLETED") Result.success() else Result.retry()
    }

    companion object {
        const val KEY_MEDIA_ID = "media_id"
        const val KEY_CHAPTER_ID = "chapter_id"
        const val KEY_CHAPTER_TITLE = "chapter_title"

        fun chapterDir(context: Context, mediaId: String, chapterId: String): File =
            File(context.filesDir, "downloads/${sanitize(mediaId)}/${sanitize(chapterId)}")

        fun listLocalPageUris(context: Context, mediaId: String, chapterId: String): List<String> {
            val dir = chapterDir(context, mediaId, chapterId)
            if (!dir.exists() || !dir.isDirectory) return emptyList()
            return dir.listFiles()
                ?.filter { it.isFile && it.name.endsWith(".jpg") && it.length() > 0L }
                ?.sortedBy { it.name }
                ?.map { it.toURI().toString() }
                .orEmpty()
        }

        fun enqueue(
            context: Context,
            mediaId: String,
            chapterId: String,
            chapterTitle: String,
        ) {
            val input = Data.Builder()
                .putString(KEY_MEDIA_ID, mediaId)
                .putString(KEY_CHAPTER_ID, chapterId)
                .putString(KEY_CHAPTER_TITLE, chapterTitle)
                .build()
            val req = OneTimeWorkRequestBuilder<ChapterDownloadWorker>()
                .setInputData(input)
                .build()
            WorkManager.getInstance(context)
                .enqueueUniqueWork("dl_$chapterId", ExistingWorkPolicy.KEEP, req)
        }

        private fun sanitize(value: String): String =
            value.replace(Regex("[^a-zA-Z0-9._-]"), "_")
    }
}
