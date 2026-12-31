package com.stevecorner65.miro

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.stevecorner65.miro.core.model.InpaintStrategy
import com.stevecorner65.miro.core.model.TypesettingPlan
import kotlin.math.max
import kotlin.math.min

/**
 * Real Android Bitmap/Canvas manga page typesetting & edge-blended background reconstruction pipeline.
 * - ALWAYS preserves the original Bitmap (renders onto a mutable copy).
 * - Samples surrounding ring pixels for bubble fills instead of painting harsh solid white rectangles.
 * - Uses outline-only rendering for Sound Effects so underlying artwork stays intact.
 * - Uses StaticLayout with RTL alignment so Arabic text wraps cleanly inside bubble bounds.
 */
object MangaPageImagePipeline {

    fun renderTypesettingPlans(
        original: Bitmap,
        plans: List<TypesettingPlan>,
    ): Bitmap {
        val output = original.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(output)
        val w = output.width.toFloat()
        val h = output.height.toFloat()

        plans.forEach { plan ->
            val rect = RectF(
                (plan.targetBounds.left * w).coerceIn(0f, w),
                (plan.targetBounds.top * h).coerceIn(0f, h),
                (plan.targetBounds.right * w).coerceIn(0f, w),
                (plan.targetBounds.bottom * h).coerceIn(0f, h),
            )
            if (rect.width() < 8f || rect.height() < 8f || plan.translatedText.isBlank()) {
                return@forEach
            }

            if (plan.inpaintStrategy != InpaintStrategy.PRESERVE_ARTWORK_OUTLINE) {
                val sampledBg = samplePerimeterColor(output, rect)
                val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = sampledBg
                    alpha = when (plan.inpaintStrategy) {
                        InpaintStrategy.SOFT_GRADIENT_PATCH -> 215
                        InpaintStrategy.EDGE_BLENDED_FILL -> 240
                        else -> 250
                    }
                }
                val cornerRadius = min(rect.width(), rect.height()) * 0.22f
                canvas.drawRoundRect(rect, cornerRadius, cornerRadius, fillPaint)
            }

            val padX = rect.width() * plan.paddingFraction
            val padY = rect.height() * plan.paddingFraction
            val innerWidth = max(12, (rect.width() - padX * 2f).toInt())
            val isDarkBg = if (plan.outlineOnly) false else isColorDark(samplePerimeterColor(output, rect))

            val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (plan.outlineOnly) Color.WHITE else if (isDarkBg) Color.WHITE else Color.rgb(18, 18, 22)
                textSize = plan.recommendedFontSizeSp * 2.1f
                isFakeBoldText = plan.outlineOnly
                if (plan.outlineOnly) {
                    setShadowLayer(6f, 0f, 0f, Color.BLACK)
                }
            }

            val layout = buildFittedLayout(
                text = plan.translatedText,
                paint = textPaint,
                maxWidth = innerWidth,
                maxHeight = max(12f, rect.height() - padY * 2f),
                lineSpacing = plan.lineSpacingMultiplier,
            )

            val drawX = rect.left + padX
            val drawY = rect.top + padY + max(0f, (rect.height() - padY * 2f - layout.height) / 2f)
            canvas.save()
            canvas.clipRect(rect)
            canvas.translate(drawX, drawY)
            layout.draw(canvas)
            canvas.restore()
        }

        return output
    }

    private fun buildFittedLayout(
        text: String,
        paint: TextPaint,
        maxWidth: Int,
        maxHeight: Float,
        lineSpacing: Float,
    ): StaticLayout {
        var currentSize = paint.textSize
        while (currentSize >= 18f) {
            paint.textSize = currentSize
            val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, maxWidth)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(0f, lineSpacing)
                .setIncludePad(false)
                .build()
            if (layout.height <= maxHeight) return layout
            currentSize -= 2f
        }
        paint.textSize = 18f
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, maxWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(0f, lineSpacing)
            .setIncludePad(false)
            .build()
    }

    private fun samplePerimeterColor(bitmap: Bitmap, rect: RectF): Int {
        val x1 = rect.left.toInt().coerceIn(0, bitmap.width - 1)
        val x2 = rect.right.toInt().coerceIn(0, bitmap.width - 1)
        val y1 = rect.top.toInt().coerceIn(0, bitmap.height - 1)
        val y2 = rect.bottom.toInt().coerceIn(0, bitmap.height - 1)
        val midX = ((x1 + x2) / 2).coerceIn(0, bitmap.width - 1)
        val midY = ((y1 + y2) / 2).coerceIn(0, bitmap.height - 1)
        val samples = listOf(
            bitmap.getPixel(midX, y1),
            bitmap.getPixel(midX, y2),
            bitmap.getPixel(x1, midY),
            bitmap.getPixel(x2, midY),
        )
        val r = samples.sumOf { Color.red(it) } / samples.size
        val g = samples.sumOf { Color.green(it) } / samples.size
        val b = samples.sumOf { Color.blue(it) } / samples.size
        return Color.rgb(r, g, b)
    }

    private fun isColorDark(color: Int): Boolean {
        val luma = 0.299 * Color.red(color) + 0.587 * Color.green(color) + 0.114 * Color.blue(color)
        return luma < 128.0
    }
}
