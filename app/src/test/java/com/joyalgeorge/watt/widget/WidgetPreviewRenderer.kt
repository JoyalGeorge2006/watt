package com.joyalgeorge.watt.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.joyalgeorge.watt.domain.WidgetSize

/**
 * Draws the widget's composition with the platform's own text and shape rendering, from the same
 * [WidgetTokens] the widget itself uses.
 *
 * This exists for two jobs: it generates the picker's preview images (`previewImage`, so a launcher
 * that cannot run the widget still shows the real composition), and it produces the render we look
 * at before shipping. It is a renderer, not a mockup: the numbers are the widget's numbers, and
 * [WidgetPreviewRenderTest] pins its decisions to the widget's for every size.
 */
object WidgetPreviewRenderer {

    /** His phone: 1080x2400 at 420dpi. */
    const val DENSITY = 2.625f

    private val block = 0xFFF7D9E2.toInt()
    private val on0 = 0xFF3A1420.toInt()
    private val accent = 0xFF8C4A5F.toInt()

    /** The widget's real footprint, in dp, at each provider's cell size on a 5-column launcher. */
    fun boxDp(size: WidgetSize): Pair<Int, Int> = when (size) {
        WidgetSize.SMALL -> 171 to 80
        WidgetSize.WIDE -> 363 to 80
        WidgetSize.SQUARE -> 171 to 171
        WidgetSize.LARGE -> 363 to 171
    }

    /** What the preview shows: the same sample values on every size, never live data. */
    data class Sample(
        val heroValue: String = "12",
        val heroUnit: String = "hr",
        val stateMark: String = "Discharging",
        val mark: String = "6.4%/h · 95% 1h ago",
        val fraction: Float = 0.89f,
        val history: List<Int> = listOf(95, 94, 93, 92, 91, 90, 90, 89, 89, 88, 89, 89),
    )

    fun render(size: WidgetSize, sample: Sample = Sample(), density: Float = DENSITY): Bitmap {
        val (wDp, hDp) = boxDp(size)
        val w = (wDp * density).toInt()
        val h = (hDp * density).toInt()
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val px = { dp: Int -> dp * density }

        val tall = WidgetTokens.isTall(hDp)
        val pad = WidgetTokens.paddingDp(hDp)
        val content = WidgetTokens.contentHeightDp(hDp)
        val pills = WidgetTokens.pillCount()
        val gapDp = WidgetTokens.tallyGapDp(content)
        val pillH = WidgetTokens.pillHeightDp(content)
        val range = WidgetTokens.showsRange(wDp, hDp)
        val tally = WidgetTokens.showsTally(hDp)
        val rung = if (sample.heroUnit.isEmpty()) {
            WidgetTokens.LADDER.last()
        } else {
            WidgetTokens.heroRung(content, tall, range)
        }

        // the block
        canvas.drawRoundRect(
            RectF(0f, 0f, w.toFloat(), h.toFloat()),
            px(WidgetTokens.BLOCK_CORNER_DP), px(WidgetTokens.BLOCK_CORNER_DP),
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = block },
        )

        val left = px(pad).toFloat()
        val top = px(pad).toFloat()
        val contentH = px(content).toFloat()
        val tallyW = px(WidgetTokens.TALLY_WIDTH_DP).toFloat()
        val tallyX = w - px(pad) - tallyW

        // the level: ten equal pills, filled from the bottom
        val filled = WidgetTokens.filledPills(sample.fraction)
        val gap = px(gapDp).toFloat()
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        if (tally) repeat(pills) { i ->
            val bottom = top + contentH - i * (px(pillH) + gap)
            val isOn = i < filled
            pillPaint.color = if (isOn) accent else blend(on0, block, 0.40f)
            canvas.drawRoundRect(
                RectF(tallyX, bottom - px(pillH), tallyX + tallyW, bottom),
                tallyW / 2f, tallyW / 2f, pillPaint,
            )
        }

        val statePaint = textPaint(WidgetTokens.STATE_SIZE_SP, density, blend(on0, block, 0.70f), bold = true)
        val ratePaint = textPaint(WidgetTokens.RATE_SIZE_SP, density, blend(on0, block, 0.70f), bold = false)

        // the hero: the figure and its unit on one baseline
        val heroPaint = textPaint(rung.sizeSp, density, on0, bold = false, medium = true)
        val unitPaint = textPaint(WidgetTokens.UNIT_SIZE_SP, density, on0, bold = true)
        val stateH = if (tall) px(WidgetTokens.STATE_LINE_DP + WidgetTokens.SPACE_1_DP).toFloat() else 0f
        val rateH = if (tall) px(WidgetTokens.RATE_LINE_DP + WidgetTokens.SPACE_1_DP).toFloat() else 0f
        val sparkH = if (range) px(WidgetTokens.RANGE_HEIGHT_DP + WidgetTokens.SPACE_1_DP).toFloat() else 0f
        val bandTop = top + stateH
        val bandBottom = top + contentH - rateH - sparkH
        val lineH = px(rung.lineDp).toFloat()
        val heroTop = bandTop + (bandBottom - bandTop - lineH) / 2f
        val baseline = heroTop - heroPaint.fontMetrics.ascent

        if (tall) {
            canvas.drawText(tracked(sample.stateMark.uppercase()), left, top + px(WidgetTokens.STATE_LINE_DP) - px(3), statePaint)
        }

        canvas.drawText(sample.heroValue, left, baseline, heroPaint)
        if (sample.heroUnit.isNotEmpty()) {
            val unitX = left + heroPaint.measureText(sample.heroValue) + px(WidgetTokens.SPACE_1_DP)
            canvas.drawText(sample.heroUnit, unitX, baseline, unitPaint)
        }

        if (range) {
            val segments = WidgetTokens.rangeSegments(sample.history)
            val stripBottom = top + contentH - rateH
            if (segments.isEmpty()) {
                canvas.drawText("no 1h history", left, stripBottom - px(2), ratePaint)
            } else {
                segments.forEachIndexed { i, on ->
                    val bx = left + i * px(WidgetTokens.RANGE_SEGMENT_WIDTH_DP + WidgetTokens.RANGE_GAP_DP)
                    pillPaint.color = if (on) accent else blend(on0, block, 0.40f)
                    canvas.drawRoundRect(
                        RectF(bx, stripBottom - px(WidgetTokens.RANGE_HEIGHT_DP), bx + px(WidgetTokens.RANGE_SEGMENT_WIDTH_DP), stripBottom),
                        px(WidgetTokens.RANGE_SEGMENT_WIDTH_DP) / 2f, px(WidgetTokens.RANGE_SEGMENT_WIDTH_DP) / 2f,
                        pillPaint,
                    )
                }
            }
        }

        if (tall) {
            canvas.drawText(
                sample.mark, left,
                top + contentH - px(WidgetTokens.RATE_LINE_DP) + px(WidgetTokens.RATE_LINE_DP) - px(3),
                ratePaint,
            )
        }

        // the state mark rides the trailing edge on the 1-row class when it fits
        if (!tall) {
            val fits = WidgetTokens.fitsInline(
                contentWidthDp = wDp - 2 * pad,
                heroSp = rung.sizeSp,
                valueChars = sample.heroValue.length,
                unitChars = sample.heroUnit.length,
                stateChars = sample.stateMark.length,
            )
            if (fits) {
                val shown = tracked(sample.stateMark.uppercase())
                val textW = maxOf(statePaint.measureText(shown), ratePaint.measureText(sample.mark))
                val x = (if (tally) tallyX else w - px(pad)) - px(WidgetTokens.SPACE_4_DP) - textW
                val mid = top + contentH / 2f
                canvas.drawText(shown, x, mid - px(3), statePaint)
                canvas.drawText(sample.mark, x, mid + px(WidgetTokens.RATE_LINE_DP), ratePaint)
            }
        }
        return bitmap
    }

    private fun textPaint(sizeSp: Float, density: Float, colour: Int, bold: Boolean, medium: Boolean = false) =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colour
            textSize = sizeSp * density
            typeface = when {
                bold -> Typeface.create("sans-serif", Typeface.BOLD)
                medium -> Typeface.create("sans-serif-medium", Typeface.NORMAL)
                else -> Typeface.create("sans-serif", Typeface.NORMAL)
            }
        }

    /** The emphasized tracking, emulated the way the widget emulates it: a thin space between letters. */
    fun tracked(text: String): String = text.toCharArray().joinToString("\u2009")

    fun blend(fg: Int, bg: Int, alpha: Float): Int {
        fun c(shift: Int) = ((fg shr shift) and 0xFF) * alpha + ((bg shr shift) and 0xFF) * (1 - alpha)
        return (0xFF shl 24) or (c(16).toInt() shl 16) or (c(8).toInt() shl 8) or c(0).toInt()
    }
}
