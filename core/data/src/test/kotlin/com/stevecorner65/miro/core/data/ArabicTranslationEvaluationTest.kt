package com.stevecorner65.miro.core.data

import com.stevecorner65.miro.core.model.CharacterGender
import com.stevecorner65.miro.core.model.CharacterGlossaryEntry
import com.stevecorner65.miro.core.model.DetectedTextRegion
import com.stevecorner65.miro.core.model.InpaintStrategy
import com.stevecorner65.miro.core.model.LocalModelState
import com.stevecorner65.miro.core.model.NormalizedRect
import com.stevecorner65.miro.core.model.QualityIssueCode
import com.stevecorner65.miro.core.model.ReadingDirection
import com.stevecorner65.miro.core.model.TextRegionKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ArabicTranslationEvaluationTest {

    @Test
    fun qualityEvaluatorPassesNaturalArabicDialogue() {
        val src = listOf(
            "You're late again, Akira!",
            "Sorry, the train stopped because of the rain.",
            "Hurry up or we'll miss the briefing.",
        )
        val tr = listOf(
            "لقد تأخرتَ مجدداً يا أكيرا!",
            "آسف، توقف القطار بسبب المطر.",
            "أسرع وإلا فاتنا الاجتماع.",
        )
        val report = ArabicTranslationQuality.evaluate(src, tr)
        assertTrue("Expected passing report, got ${report.issues} score=${report.score}", report.passed)
        assertTrue(report.arabicCharRatio > 0.9f)
        assertEquals(3, report.actualLines)
    }

    @Test
    fun qualityEvaluatorFlagsLeftoverEnglishAndLineMismatch() {
        val src = listOf(
            "Don't underestimate me!",
            "Watch this move!",
        )
        val tr = listOf(
            "Don't underestimate me!",
        )
        val report = ArabicTranslationQuality.evaluate(src, tr)
        assertFalse(report.passed)
        assertTrue(QualityIssueCode.LOW_ARABIC_RATIO in report.issues)
        assertTrue(QualityIssueCode.LEFTOVER_SOURCE_TEXT in report.issues)
        assertTrue(QualityIssueCode.LINE_COUNT_MISMATCH in report.issues)
    }

    @Test
    fun qualityEvaluatorFlagsMixedScriptButAllowsCommonAcronyms() {
        val src = listOf("Check your HP and MP before entering!")
        val good = listOf("تحقق من HP و MP قبل الدخول!")
        val bad = listOf("تحقق من health bar قبل الدخول!")

        assertTrue(ArabicTranslationQuality.evaluate(src, good).passed)
        val badReport = ArabicTranslationQuality.evaluate(src, bad)
        assertTrue(QualityIssueCode.MIXED_SCRIPT_UNJUSTIFIED in badReport.issues)
    }

    @Test
    fun qualityEvaluatorFlagsRepeatedTranslationsForDistinctSourceLines() {
        val src = listOf("Wait!", "Who are you?", "Stop right there!")
        val tr = listOf("انتظر!", "انتظر!", "انتظر!")
        val report = ArabicTranslationQuality.evaluate(src, tr)
        assertTrue(QualityIssueCode.REPEATED_PHRASE in report.issues)
    }

    @Test
    fun parsesNumberedLlmOutputCleanly() {
        val raw = """
            1. توقف مكانك!
            2) ليس لدي وقت للشرح.
            3 - سأحميك مهما حدث.
        """.trimIndent()
        val parsed = ArabicTranslationQuality.parseOrderedTranslationLines(raw)
        assertEquals(
            listOf("توقف مكانك!", "ليس لدي وقت للشرح.", "سأحميك مهما حدث."),
            parsed,
        )
    }

    @Test
    fun sortsReadingOrderDifferentlyForRtlMangaVsLtrManhwa() {
        val left = DetectedTextRegion("left", NormalizedRect(0.1f, 0.1f, 0.4f, 0.2f), "Second in manga")
        val right = DetectedTextRegion("right", NormalizedRect(0.6f, 0.1f, 0.9f, 0.2f), "First in manga")
        val bottom = DetectedTextRegion("bottom", NormalizedRect(0.2f, 0.5f, 0.7f, 0.6f), "Third")

        val rtlOrder = DialogueContextProcessor.sortByReadingOrder(listOf(left, bottom, right), ReadingDirection.RTL)
        assertEquals(listOf("right", "left", "bottom"), rtlOrder.map { it.regionId })

        val ltrOrder = DialogueContextProcessor.sortByReadingOrder(listOf(left, bottom, right), ReadingDirection.LTR)
        assertEquals(listOf("left", "right", "bottom"), ltrOrder.map { it.regionId })
    }

    @Test
    fun contextBuilderAppliesGlossaryGenderAndSeparatesSoundEffects() {
        val regions = listOf(
            DetectedTextRegion("r1", NormalizedRect(0.55f, 0.1f, 0.9f, 0.22f), "Ren, watch out!", kind = TextRegionKind.DIALOGUE),
            DetectedTextRegion("r2", NormalizedRect(0.1f, 0.1f, 0.4f, 0.22f), "BOOM!", kind = TextRegionKind.SOUND_EFFECT, bubblePolygonHint = false),
            DetectedTextRegion("r3", NormalizedRect(0.2f, 0.4f, 0.8f, 0.52f), "I got it, Hana.", kind = TextRegionKind.DIALOGUE),
        )
        val glossary = listOf(
            CharacterGlossaryEntry("m1", "Ren", "رين", CharacterGender.MALE, "Protagonist"),
            CharacterGlossaryEntry("m1", "Hana", "هانا", CharacterGender.FEMALE, "Partner"),
        )
        val items = DialogueContextProcessor.buildContextItems(regions, ReadingDirection.RTL, glossary)
        assertEquals("رين", items.first { it.regionId == "r1" }.speakerName)
        assertEquals(CharacterGender.MALE, items.first { it.regionId == "r1" }.speakerGender)
        assertEquals("هانا", items.first { it.regionId == "r3" }.speakerName)
        assertEquals(CharacterGender.FEMALE, items.first { it.regionId == "r3" }.speakerGender)

        val summary = DialogueContextProcessor.buildContextSummary(items, glossary)
        assertTrue(summary.contains("Ren => رين (male)"))
        assertTrue(summary.contains("Hana => هانا (female)"))
        assertTrue(summary.contains("sound effects"))
    }

    @Test
    fun typesettingPlanPreservesArtworkForSoundEffectsAndUsesEdgeBlendForBubbles() {
        val bubble = DetectedTextRegion("b1", NormalizedRect(0.1f, 0.1f, 0.45f, 0.25f), "Hello", kind = TextRegionKind.DIALOGUE, bubblePolygonHint = true)
        val sfx = DetectedTextRegion("s1", NormalizedRect(0.5f, 0.3f, 0.8f, 0.45f), "CRACK", kind = TextRegionKind.SOUND_EFFECT, bubblePolygonHint = false)

        val bubblePlan = DialogueContextProcessor.buildTypesettingPlan(bubble, "مرحباً بك يا صديقي!")
        assertEquals(InpaintStrategy.EDGE_BLENDED_FILL, bubblePlan.inpaintStrategy)
        assertFalse(bubblePlan.outlineOnly)
        assertTrue(bubblePlan.recommendedFontSizeSp in 10f..22f)

        val sfxPlan = DialogueContextProcessor.buildTypesettingPlan(sfx, "طق!")
        assertEquals(InpaintStrategy.PRESERVE_ARTWORK_OUTLINE, sfxPlan.inpaintStrategy)
        assertTrue(sfxPlan.outlineOnly)
    }

    @Test
    fun localModelManagerReportsHonestAbiAndNotInstalledStates() {
        val spec = LocalModelManager.supportedManifest.first()
        val x86Status = LocalModelManager.evaluateStatus(spec, deviceAbis = listOf("x86_64"), modelsRootDir = null)
        assertEquals(LocalModelState.INCOMPATIBLE_ABI, x86Status.state)

        val armStatus = LocalModelManager.evaluateStatus(spec, deviceAbis = listOf("arm64-v8a"), modelsRootDir = null)
        assertEquals(LocalModelState.NOT_INSTALLED, armStatus.state)
        assertTrue(armStatus.statusNote.contains("not downloaded", ignoreCase = true))
    }
}
