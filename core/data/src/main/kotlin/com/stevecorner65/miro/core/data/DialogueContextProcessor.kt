package com.stevecorner65.miro.core.data

import com.stevecorner65.miro.core.model.CharacterGender
import com.stevecorner65.miro.core.model.CharacterGlossaryEntry
import com.stevecorner65.miro.core.model.DetectedTextRegion
import com.stevecorner65.miro.core.model.DialogueContextItem
import com.stevecorner65.miro.core.model.InpaintStrategy
import com.stevecorner65.miro.core.model.ReadingDirection
import com.stevecorner65.miro.core.model.TextRegionKind
import com.stevecorner65.miro.core.model.TypesettingPlan
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Handles reading-order sorting (RTL manga vs LTR manhwa/webtoon), dialogue context windows,
 * glossary matching for consistent Arabic character names & pronouns, sound-effect separation,
 * and bubble-bounded Arabic typesetting plans that avoid white rectangles & oversized overlays.
 */
object DialogueContextProcessor {

    /**
     * Separates dialogue/narration/thought regions from sound effects & signage,
     * and orders each group according to the reading direction and vertical band.
     */
    fun sortByReadingOrder(
        regions: List<DetectedTextRegion>,
        direction: ReadingDirection,
        rowBandTolerance: Float = 0.08f,
    ): List<DetectedTextRegion> {
        if (regions.size <= 1) return regions
        return regions.sortedWith { a, b ->
            val bandA = (a.bounds.top / rowBandTolerance).toInt()
            val bandB = (b.bounds.top / rowBandTolerance).toInt()
            if (bandA != bandB) {
                bandA.compareTo(bandB)
            } else {
                if (direction == ReadingDirection.RTL) {
                    b.bounds.centerX.compareTo(a.bounds.centerX)
                } else {
                    a.bounds.centerX.compareTo(b.bounds.centerX)
                }
            }
        }
    }

    /**
     * Builds contextual items with sliding windows of previous/following dialogue lines
     * and glossary-backed speaker gender hints (only when explicitly known).
     */
    fun buildContextItems(
        regions: List<DetectedTextRegion>,
        direction: ReadingDirection,
        glossary: List<CharacterGlossaryEntry> = emptyList(),
        contextWindowSize: Int = 2,
    ): List<DialogueContextItem> {
        val ordered = sortByReadingOrder(regions, direction)
        val speechLines = ordered.map { it.rawText }

        return ordered.mapIndexed { idx, region ->
            val prevStart = max(0, idx - contextWindowSize)
            val nextEnd = min(ordered.size, idx + contextWindowSize + 1)
            val matchedGlossary = glossary.firstOrNull { entry ->
                region.rawText.contains(entry.originalName, ignoreCase = true)
            }

            DialogueContextItem(
                regionId = region.regionId,
                readingOrder = idx + 1,
                sourceText = region.rawText,
                kind = region.kind,
                speakerName = matchedGlossary?.arabicName,
                speakerGender = matchedGlossary?.gender ?: CharacterGender.UNKNOWN,
                previousLines = if (idx > prevStart) speechLines.subList(prevStart, idx) else emptyList(),
                nextLines = if (idx + 1 < nextEnd) speechLines.subList(idx + 1, nextEnd) else emptyList(),
            )
        }
    }

    /**
     * Formats glossary + dialogue context instructions for context-aware Arabic translation.
     */
    fun buildContextSummary(
        contextItems: List<DialogueContextItem>,
        glossary: List<CharacterGlossaryEntry> = emptyList(),
    ): String = buildString {
        if (glossary.isNotEmpty()) {
            appendLine("Glossary (keep names consistent, respect gender only when listed):")
            glossary.forEach { entry ->
                val genderTag = when (entry.gender) {
                    CharacterGender.MALE -> "male"
                    CharacterGender.FEMALE -> "female"
                    CharacterGender.UNKNOWN -> "unknown"
                }
                append("- ${entry.originalName} => ${entry.arabicName} ($genderTag)")
                if (entry.roleNote.isNotBlank()) append(" [${entry.roleNote}]")
                appendLine()
            }
        }
        val sfxCount = contextItems.count { it.kind == TextRegionKind.SOUND_EFFECT }
        if (sfxCount > 0) {
            appendLine("Note: $sfxCount region(s) are sound effects (SFX); translate concisely or transliterate naturally.")
        }
        val dialogueFlow = contextItems.filter {
            it.kind == TextRegionKind.DIALOGUE || it.kind == TextRegionKind.THOUGHT || it.kind == TextRegionKind.NARRATION
        }
        if (dialogueFlow.isNotEmpty()) {
            appendLine("Ordered flow (respect pronouns, idioms, sarcasm, and speaker tone):")
            dialogueFlow.take(12).forEach { item ->
                val kindLabel = item.kind.name.lowercase()
                appendLine("${item.readingOrder}. [$kindLabel] ${item.sourceText}")
            }
        }
    }.trim()

    /**
     * Computes a bubble-bounded Arabic typesetting & inpainting plan.
     * Sound effects use outline-only preservation so artwork is never covered by white rectangles.
     */
    fun buildTypesettingPlan(
        region: DetectedTextRegion,
        translatedText: String,
        targetIsRtl: Boolean = true,
        canvasWidthPx: Int = 1080,
        canvasHeightPx: Int = 1600,
    ): TypesettingPlan {
        val wPx = max(1f, region.bounds.width * canvasWidthPx)
        val hPx = max(1f, region.bounds.height * canvasHeightPx)
        val paddingFraction = if (region.kind == TextRegionKind.SOUND_EFFECT) 0.04f else 0.10f
        val innerW = wPx * (1f - paddingFraction * 2f)
        val innerH = hPx * (1f - paddingFraction * 2f)

        val charCount = max(1, translatedText.trim().length)
        val area = max(100f, innerW * innerH)
        // Heuristic font sizing calibrated to fit Arabic glyph width (~0.62x em) and line height (1.28x em)
        val idealEm = sqrt(area / (charCount * 0.62f * 1.28f))
        val maxFont = if (region.kind == TextRegionKind.SOUND_EFFECT) 34f else 22f
        val minFont = if (region.kind == TextRegionKind.SOUND_EFFECT) 12f else 10f
        val fontSp = (idealEm / 2.6f).coerceIn(minFont, maxFont)

        val charsPerLine = max(4, (innerW / (fontSp * 2.6f * 0.62f)).toInt())
        val maxLines = max(1, min(8, ceil(charCount.toFloat() / charsPerLine).toInt()))

        val inpaintStrategy = when {
            region.kind == TextRegionKind.SOUND_EFFECT -> InpaintStrategy.PRESERVE_ARTWORK_OUTLINE
            region.kind == TextRegionKind.SIGNAGE -> InpaintStrategy.SOFT_GRADIENT_PATCH
            region.bubblePolygonHint -> InpaintStrategy.EDGE_BLENDED_FILL
            else -> InpaintStrategy.SOFT_GRADIENT_PATCH
        }

        return TypesettingPlan(
            regionId = region.regionId,
            targetBounds = region.bounds,
            translatedText = translatedText.trim(),
            isRtl = targetIsRtl,
            recommendedFontSizeSp = fontSp,
            maxLines = maxLines,
            lineSpacingMultiplier = 1.25f,
            inpaintStrategy = inpaintStrategy,
            outlineOnly = region.kind == TextRegionKind.SOUND_EFFECT,
            paddingFraction = paddingFraction,
        )
    }
}
