package com.stevecorner65.miro.core.data

import com.stevecorner65.miro.core.model.TranslationConfig
import com.stevecorner65.miro.core.model.TranslationJob
import com.stevecorner65.miro.core.model.TranslationMode
import com.stevecorner65.miro.core.model.TranslationStage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Defines the bounded Yakuyomi-inspired manga translation pipeline contract.
 * Actual NCNN native weights (DBNet, 48px CTC OCR, AOT-GAN inpainter) and live
 * cloud LLM calls are pluggable adapters so this module stays deterministic and testable.
 */
class TranslationQueueController(
    private val maxQueueSize: Int = 6,
) {
    private val _jobs = MutableStateFlow<List<TranslationJob>>(emptyList())
    val jobs: StateFlow<List<TranslationJob>> = _jobs.asStateFlow()

    val orderedPipelineStages: List<TranslationStage> = listOf(
        TranslationStage.LOADING_IMAGE,
        TranslationStage.DETECTING_TEXT,
        TranslationStage.OCR_EXTRACTING,
        TranslationStage.GROUPING_DIALOGUE,
        TranslationStage.COLLECTING_CONTEXT,
        TranslationStage.TRANSLATING,
        TranslationStage.REMOVING_TEXT,
        TranslationStage.RECONSTRUCTING_BACKGROUND,
        TranslationStage.TYPESETTING,
        TranslationStage.CACHING,
        TranslationStage.COMPLETED,
    )

    fun enqueue(
        mediaId: String,
        chapterId: String,
        pageIndex: Int,
        config: TranslationConfig,
    ): Result<TranslationJob> {
        if (config.mode == TranslationMode.CLOUD_LLM && !config.cloudConsentGranted) {
            return Result.failure(
                IllegalStateException("Cloud translation requires explicit user consent before uploading images."),
            )
        }
        val existing = _jobs.value.find {
            it.mediaId == mediaId && it.chapterId == chapterId && it.pageIndex == pageIndex
        }
        if (existing != null && existing.stage != TranslationStage.FAILED) {
            return Result.success(existing)
        }
        val activeJobs = _jobs.value.filter { it.stage != TranslationStage.COMPLETED && it.stage != TranslationStage.FAILED }
        if (activeJobs.size >= maxQueueSize) {
            return Result.failure(IllegalStateException("Translation queue is full (max $maxQueueSize)."))
        }

        val job = TranslationJob(
            id = "${chapterId}_p${pageIndex}",
            mediaId = mediaId,
            chapterId = chapterId,
            pageIndex = pageIndex,
            mode = config.mode,
            stage = if (config.mode == TranslationMode.LOCAL_ON_DEVICE && !config.localModelsReady) {
                TranslationStage.FAILED
            } else {
                TranslationStage.LOADING_IMAGE
            },
            progress = 0f,
            errorMessage = if (config.mode == TranslationMode.LOCAL_ON_DEVICE && !config.localModelsReady) {
                "Local NCNN models are not yet downloaded/verified."
            } else {
                null
            },
        )
        _jobs.value = _jobs.value.filterNot { it.id == job.id } + job
        return Result.success(job)
    }

    fun cancel(jobId: String) {
        _jobs.value = _jobs.value.filterNot { it.id == jobId }
    }

    fun clearAll() {
        _jobs.value = emptyList()
    }
}
