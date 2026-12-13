package com.joyalgeorge.watt.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.joyalgeorge.watt.MainActivity
import com.joyalgeorge.watt.domain.WidgetFace
import com.joyalgeorge.watt.domain.WidgetFaces
import com.joyalgeorge.watt.domain.WidgetSize

/**
 * Watt's widget, built from the expressive system rather than a layout per size.
 *
 * One composition: a block with an extra-large corner, the figure and its unit set on one baseline
 * as the only large object, a tracked mark for the state, the rate with the reading it was measured
 * from, and the level as ten pills on the trailing edge. The wide 2-row size earns its width with
 * the level over the last hour on a fixed 0 to 100 scale. Every dimension comes from [WidgetTokens]
 * or from a rule there applied to the measured box, so no size can drift from another.
 *
 * A home-screen widget cannot animate, so nothing here relies on motion: the expression is carried
 * by shape, weight, colour role and composition alone.
 */
abstract class WattWidgetBase(private val size: WidgetSize) : GlanceAppWidget() {

    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = WidgetData.read(context)
        val face = WidgetFaces.face(
            size = size,
            level = data.level,
            pluggedLabel = data.pluggedLabel,
            charging = data.charging,
            timeLeftMin = data.timeLeftMin,
            minutesToFull = data.minutesToFull,
            drainOverall = data.drainOverall,
            lastSampleTs = data.lastSampleTs,
            now = System.currentTimeMillis(),
            levelAnHourAgo = data.levelAnHourAgo,
            history = data.history,
        )
        val palette = WidgetColors.palette(context)
        val theme = WidgetColors.forContext(context)
        provideContent {
            GlanceTheme(colors = theme) {
                Box(
                    modifier = GlanceModifier.fillMaxSize()
                        .clickable(actionStartActivity<MainActivity>()),
                ) {
                    Block(face, palette)
                }
            }
        }
    }

    @Composable
    private fun Block(face: WidgetFace, palette: WidgetColors.Palette) {
        val box = LocalSize.current
        val widthDp = box.width.value.toInt()
        val heightDp = box.height.value.toInt()
        val tall = WidgetTokens.isTall(heightDp)
        val pad = WidgetTokens.paddingDp(heightDp)
        val content = WidgetTokens.contentHeightDp(heightDp)
        val pillHeight = WidgetTokens.pillHeightDp(content)
        val gap = WidgetTokens.tallyGapDp(content)
        val range = WidgetTokens.showsRange(widthDp, heightDp)
        val tally = WidgetTokens.showsTally(heightDp)
        // Nothing measured is a sentence, not a figure, so it takes the smallest rung rather than
        // overflowing the block at display size.
        val rung = if (face.heroUnit == null) {
            WidgetTokens.LADDER.last()
        } else {
            WidgetTokens.heroRung(content, tall, range)
        }

        // The state mark rides the trailing edge beside the level on the 1-row class, and above the
        // figure on the tall class. On the narrowest size it does not fit and is dropped: the level
        // and the figure are the two facts that size can hold.
        val inlineState = !tall && face.stateMark != null && WidgetTokens.fitsInline(
            contentWidthDp = widthDp - 2 * pad,
            heroSp = rung.sizeSp,
            valueChars = (face.heroValue ?: "").length,
            unitChars = (face.heroUnit ?: "").length,
            stateChars = (face.mark ?: "").length.coerceAtLeast(face.stateMark!!.length),
        )

        Row(
            modifier = GlanceModifier.fillMaxSize()
                .background(palette.block)
                .cornerRadius(WidgetTokens.BLOCK_CORNER_DP.dp)
                .padding(horizontal = pad.dp, vertical = pad.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = GlanceModifier.defaultWeight().fillMaxHeight(),
                verticalAlignment = Alignment.Top,
            ) {
                if (tall) {
                    Mark(face.stateMark, palette.stateMark, WidgetTokens.STATE_SIZE_SP, tracked = true)
                    Spacer(GlanceModifier.defaultWeight())
                    Hero(face, rung, palette.on)
                    Spacer(GlanceModifier.defaultWeight())
                    if (range) {
                        RangeStrip(face.history, palette)
                        Spacer(GlanceModifier.height(WidgetTokens.SPACE_1_DP.dp))
                    }
                    Mark(face.mark, palette.rateMark, WidgetTokens.RATE_SIZE_SP, tracked = false)
                } else {
                    Spacer(GlanceModifier.defaultWeight())
                    Hero(face, rung, palette.on)
                    Spacer(GlanceModifier.defaultWeight())
                }
            }
            if (inlineState) {
                Spacer(GlanceModifier.width(WidgetTokens.SPACE_4_DP.dp))
                Column(verticalAlignment = Alignment.CenterVertically) {
                    Mark(face.stateMark, palette.stateMark, WidgetTokens.STATE_SIZE_SP, tracked = true)
                    Mark(face.mark, palette.rateMark, WidgetTokens.RATE_SIZE_SP, tracked = false)
                }
            }
            if (tally) {
                Spacer(GlanceModifier.width(WidgetTokens.SPACE_4_DP.dp))
                Tally(face.fraction, pillHeight, gap, palette)
            }
        }
    }

    /** The figure and its unit on one baseline: the only large object in the composition. */
    @Composable
    private fun Hero(face: WidgetFace, rung: WidgetTokens.Rung, on: ColorProvider) {
        val density = LocalContext.current.resources.displayMetrics.density
        val value = face.heroValue ?: "—"
        val unit = face.heroUnit
        // A widget lays text out in boxes whose bottoms are the font's descent, so a small unit
        // bottom-aligned with a large figure rides high. This puts its baseline back on the figure's.
        val correction = if (unit == null) 0 else {
            WidgetTokens.baselineCorrectionDp(rung.sizeSp, WidgetTokens.UNIT_SIZE_SP, density)
        }
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                style = TextStyle(color = on, fontSize = rung.sizeSp.sp, fontWeight = FontWeight.Medium),
                maxLines = 1,
            )
            if (unit != null) {
                Spacer(GlanceModifier.width(WidgetTokens.SPACE_1_DP.dp))
                Text(
                    text = unit,
                    modifier = GlanceModifier.padding(bottom = correction.dp),
                    style = TextStyle(
                        color = on,
                        fontSize = WidgetTokens.UNIT_SIZE_SP.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                )
            }
        }
    }

    /**
     * A small mark: the state above the figure, or the rate below it.
     *
     * Glance's TextStyle has no letter spacing, so the emphasized tracking on the state is emulated
     * with thin spaces between the characters, and the mark carries its own content description so
     * a screen reader gets the sentence rather than the spaced letters. The rate is a measurement,
     * not a label, so it is set plain: spaced digits read as a broken number.
     */
    @Composable
    private fun Mark(text: String?, colour: ColorProvider, sizeSp: Float, tracked: Boolean) {
        if (text.isNullOrBlank()) return
        val shown = if (tracked) {
            text.uppercase().toCharArray().joinToString("\u2009")
        } else {
            text
        }
        Text(
            text = shown,
            modifier = GlanceModifier.semantics { contentDescription = text },
            style = TextStyle(
                color = colour,
                fontSize = sizeSp.sp,
                fontWeight = if (tracked) FontWeight.Bold else FontWeight.Medium,
            ),
            maxLines = 1,
        )
    }

    /**
     * The level over the last hour, as the span it actually covered on a fixed 0 to 100 scale.
     *
     * Not one bar per reading: an ordinary hour of drain is a handful of points, so every bar comes
     * out the same height and the element reads as broken. A short accent run near the top of the
     * scale says the truth at a glance: it moved a little, and it is still high. With no hour of
     * history it says so rather than drawing a flat line.
     */
    @Composable
    private fun RangeStrip(history: List<Int>, palette: WidgetColors.Palette) {
        val segments = WidgetTokens.rangeSegments(history)
        if (segments.isEmpty()) {
            Text(
                text = "no 1h history",
                style = TextStyle(
                    color = palette.rateMark,
                    fontSize = WidgetTokens.RATE_SIZE_SP.sp,
                    fontWeight = FontWeight.Medium,
                ),
                maxLines = 1,
            )
            return
        }
        Row(
            modifier = GlanceModifier.height(WidgetTokens.RANGE_HEIGHT_DP.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            segments.forEachIndexed { index, on ->
                Box(
                    modifier = GlanceModifier
                        .width(WidgetTokens.RANGE_SEGMENT_WIDTH_DP.dp)
                        .height(WidgetTokens.RANGE_HEIGHT_DP.dp)
                        .background(if (on) palette.accent else palette.emptyPill)
                        .cornerRadius(WidgetTokens.PILL_CORNER_DP.dp),
                ) {}
                if (index < segments.size - 1) {
                    Spacer(GlanceModifier.width(WidgetTokens.RANGE_GAP_DP.dp))
                }
            }
        }
    }

    /**
     * The level as ten pills on the trailing edge, filled from the bottom. Same width and same
     * height for every pill: an unfilled pill is the same shape unfilled, never a smaller one, and
     * ten deciles at every size so the same charge draws the same picture wherever it appears.
     */
    @Composable
    private fun Tally(
        fraction: Float?,
        pillHeightDp: Int,
        gapDp: Int,
        palette: WidgetColors.Palette,
    ) {
        val count = WidgetTokens.pillCount()
        val filled = WidgetTokens.filledPills(fraction)
        Column(
            modifier = GlanceModifier.width(WidgetTokens.TALLY_WIDTH_DP.dp).fillMaxHeight(),
            verticalAlignment = Alignment.Bottom,
        ) {
            repeat(count) { index ->
                // index 0 is the top pill, so the filled ones are the last `filled`.
                val on = index >= count - filled
                Box(
                    modifier = GlanceModifier
                        .width(WidgetTokens.TALLY_WIDTH_DP.dp)
                        .height(pillHeightDp.dp)
                        .background(if (on) palette.accent else palette.emptyPill)
                        .cornerRadius(WidgetTokens.PILL_CORNER_DP.dp),
                ) {}
                if (index < count - 1) {
                    Spacer(GlanceModifier.height(gapDp.dp))
                }
            }
        }
    }
}

/** 2x1: the figure and the level. */
class WattWidgetSmall : WattWidgetBase(WidgetSize.SMALL)

/** 4x1: the figure, the state and the level. */
class WattWidgetWide : WattWidgetBase(WidgetSize.WIDE)

/** 4x2: the figure, the state, the level over the last hour and the rate with its reading. */
class WattWidgetLarge : WattWidgetBase(WidgetSize.LARGE)

/** 2x2: the figure, the state, the rate with its reading and the level. */
class WattWidgetSquare : WattWidgetBase(WidgetSize.SQUARE)
