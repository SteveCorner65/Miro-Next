package com.stevecorner65.miro.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class TextRegionKind {
    DIALOGUE,
    NARRATION,
    THOUGHT,
    SOUND_EFFECT,
    SIGNAGE,
}

@Serializable
enum class CharacterGender {
    UNKNOWN,
    MALE,
    FEMALE,
}

@Serializable
data class NormalizedRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    val width: Float get() = (right - left).coerceAtLeast(0f)
    val height: Float get() = (bottom - top).coerceAtLeast(0f)
    val centerX: Float get() = (left + right) / 2f
    val centerY: Float get() = (top + bottom) / 2f
    val area: Float get() = width * height
}

@Serializable
data class DetectedTextRegion(
    val regionId: String,
    val bounds: NormalizedRect,
    val rawText: String,
    val detectedLanguage: String = "en",
    val kind: TextRegionKind = TextRegionKind.DIALOGUE,
    val confidence: Float = 1.0f,
    val bubblePolygonHint: Boolean = true,
)

@Serializable
data class CharacterGlossaryEntry(
    val mediaId: String,
    val originalName: String,
    val arabicName: String,
    val gender: CharacterGender = CharacterGender.UNKNOWN,
    val roleNote: String = "",
)

@Serializable
data class DialogueContextItem(
    val regionId: String,
    val readingOrder: Int,
    val sourceText: String,
    val kind: TextRegionKind,
    val speakerName: String? = null,
    val speakerGender: CharacterGender = CharacterGender.UNKNOWN,
    val previousLines: List<String> = emptyList(),
    val nextLines: List<String> = emptyList(),
)

@Serializable
enum class InpaintStrategy {
    SOLID_BUBBLE_FILL,
    EDGE_BLENDED_FILL,
    SOFT_GRADIENT_PATCH,
    PRESERVE_ARTWORK_OUTLINE,
}

@Serializable
data class TypesettingPlan(
    val regionId: String,
    val targetBounds: NormalizedRect,
    val translatedText: String,
    val isRtl: Boolean = true,
    val recommendedFontSizeSp: Float,
    val maxLines: Int,
    val lineSpacingMultiplier: Float = 1.25f,
    val inpaintStrategy: InpaintStrategy,
    val outlineOnly: Boolean = false,
    val paddingFraction: Float = 0.08f,
)

@Serializable
enum class QualityIssueCode {
    EMPTY_TRANSLATION,
    LOW_ARABIC_RATIO,
    LEFTOVER_SOURCE_TEXT,
    LINE_COUNT_MISMATCH,
    REPEATED_PHRASE,
    OVERSIZED_TEXT,
    MIXED_SCRIPT_UNJUSTIFIED,
}

@Serializable
data class TranslationQualityReport(
    val score: Float,
    val arabicCharRatio: Float,
    val expectedLines: Int,
    val actualLines: Int,
    val issues: List<QualityIssueCode> = emptyList(),
    val passed: Boolean,
)

@Serializable
data class LocalModelSpec(
    val id: String,
    val displayName: String,
    val engineFamily: String,
    val supportedAbis: List<String>,
    val approxSizeBytes: Long,
    val sha256Checksum: String,
    val licenseId: String,
    val redistributable: Boolean,
    val downloadUrl: String = "",
)

@Serializable
enum class LocalModelState {
    NOT_INSTALLED,
    DOWNLOADING,
    VERIFYING,
    READY,
    INCOMPATIBLE_ABI,
    CHECKSUM_FAILED,
    LICENSE_BLOCKED,
}

@Serializable
data class LocalModelStatus(
    val spec: LocalModelSpec,
    val state: LocalModelState,
    val installedSizeBytes: Long = 0L,
    val statusNote: String = "",
)
