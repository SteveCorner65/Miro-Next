package com.stevecorner65.miro.core.data

import com.stevecorner65.miro.core.model.QualityIssueCode
import com.stevecorner65.miro.core.model.TextRegionKind
import com.stevecorner65.miro.core.model.TranslationQualityReport

/**
 * Deterministic Arabic manga/manhwa translation quality evaluator.
 * Detects empty output, untranslated English fragments, line-count mismatches,
 * duplicate dialogue phrases, and mixed-script issues without faking scores.
 */
object ArabicTranslationQuality {
    private val arabicRegex = Regex("[\\u0600-\\u06FF\\u0750-\\u077F\\u08A0-\\u08FF]")
    private val latinWordRegex = Regex("[A-Za-z]{3,}")
    private val allowedLoanAcronyms = setOf(
        "SMS", "TV", "PC", "HP", "MP", "XP", "LVL", "ID", "VIP", "OK", "DNA", "AI", "RPG", "CEO",
    )

    fun evaluate(
        sourceLines: List<String>,
        translatedLines: List<String>,
        kinds: List<TextRegionKind> = emptyList(),
        requireArabicTarget: Boolean = true,
    ): TranslationQualityReport {
        val issues = mutableListOf<QualityIssueCode>()
        val expected = sourceLines.size
        val actual = translatedLines.count { it.isNotBlank() }

        if (actual == 0) {
            return TranslationQualityReport(
                score = 0f,
                arabicCharRatio = 0f,
                expectedLines = expected,
                actualLines = 0,
                issues = listOf(QualityIssueCode.EMPTY_TRANSLATION),
                passed = false,
            )
        }

        if (expected > 0 && translatedLines.size != expected) {
            issues += QualityIssueCode.LINE_COUNT_MISMATCH
        }

        val joined = translatedLines.joinToString(" ")
        val letters = joined.filter { it.isLetter() }
        val arabicCount = arabicRegex.findAll(letters).count()
        val arabicRatio = if (letters.isEmpty()) 0f else arabicCount.toFloat() / letters.length.toFloat()

        if (requireArabicTarget && arabicRatio < 0.65f) {
            issues += QualityIssueCode.LOW_ARABIC_RATIO
        }

        // Check leftover non-acronym Latin words in dialogue lines
        var leftoverFound = false
        var mixedFound = false
        translatedLines.forEachIndexed { idx, line ->
            val kind = kinds.getOrElse(idx) { TextRegionKind.DIALOGUE }
            if (kind == TextRegionKind.SIGNAGE) return@forEachIndexed
            val latinTokens = latinWordRegex.findAll(line)
                .map { it.value }
                .filterNot { it.uppercase() in allowedLoanAcronyms }
                .toList()
            if (latinTokens.isNotEmpty()) {
                val hasArabic = arabicRegex.containsMatchIn(line)
                if (hasArabic) mixedFound = true else leftoverFound = true
            }
        }
        if (leftoverFound) issues += QualityIssueCode.LEFTOVER_SOURCE_TEXT
        if (mixedFound) issues += QualityIssueCode.MIXED_SCRIPT_UNJUSTIFIED

        // Detect repeated identical dialogue lines when source lines differ
        val normalizedSrc = sourceLines.map { it.trim().lowercase() }
        val normalizedTr = translatedLines.map { it.trim().lowercase() }.filter { it.isNotBlank() }
        if (normalizedTr.size >= 3 && normalizedTr.toSet().size < normalizedTr.size && normalizedSrc.toSet().size == normalizedSrc.size) {
            issues += QualityIssueCode.REPEATED_PHRASE
        }

        // Warn when any single translated line explodes relative to source length
        val oversized = sourceLines.zip(translatedLines).any { (src, tr) ->
            src.length >= 4 && tr.length > src.length * 4 && tr.length > 90
        }
        if (oversized) {
            issues += QualityIssueCode.OVERSIZED_TEXT
        }

        var score = 1.0f
        issues.forEach { code ->
            score -= when (code) {
                QualityIssueCode.EMPTY_TRANSLATION -> 1.0f
                QualityIssueCode.LOW_ARABIC_RATIO -> 0.45f
                QualityIssueCode.LEFTOVER_SOURCE_TEXT -> 0.30f
                QualityIssueCode.LINE_COUNT_MISMATCH -> 0.25f
                QualityIssueCode.MIXED_SCRIPT_UNJUSTIFIED -> 0.15f
                QualityIssueCode.REPEATED_PHRASE -> 0.20f
                QualityIssueCode.OVERSIZED_TEXT -> 0.10f
            }
        }
        val finalScore = score.coerceIn(0f, 1f)
        return TranslationQualityReport(
            score = finalScore,
            arabicCharRatio = arabicRatio,
            expectedLines = expected,
            actualLines = actual,
            issues = issues.distinct(),
            passed = finalScore >= 0.70f && QualityIssueCode.EMPTY_TRANSLATION !in issues,
        )
    }

    /**
     * Parses numbered LLM responses (e.g. "1. مرحباً\n2. كيف حالك؟") cleanly back into ordered lines.
     */
    fun parseOrderedTranslationLines(rawOutput: String): List<String> =
        rawOutput
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { line ->
                line.replaceFirst(Regex("^\\d+\\s*[.):\\-]\\s*"), "").trim()
            }
            .filter { it.isNotEmpty() }
            .toList()
}
