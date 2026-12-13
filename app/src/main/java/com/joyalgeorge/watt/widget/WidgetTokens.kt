package com.joyalgeorge.watt.widget

import android.content.res.Resources
import android.graphics.Paint

/**
 * The expressive tokens the widget is built from, in one place.
 *
 * Every dimension the widget draws is either a token here or derived from the measured box by a
 * rule here. Nothing is chosen per size, which is what stops one size drifting from another: a
 * launcher can hand the widget any box, and the same rules produce the same composition in it.
 *
 * Material 3 values, emphasized set:
 *  shape  extra-large corner 28dp (the block) · full corner (the level pills)
 *  type   Display Large 57/64 · Display Medium 45/52 · Display Small 36/44 · Title Large 22/28,
 *         all weight 500 with the display tracking; Title Medium 16/24 w700 for the unit;
 *         Label Small 11/16 w700 for the state; Body Small 12/16 w500 for the rate
 *  space  4 / 8 / 12 / 16
 *
 * The level is ten deciles in every size. It is never five: the same charge has to look the same
 * whatever size it is drawn at, or the two pictures disagree about the same fact.
 */
object WidgetTokens {

    // ---- shape scale
    /** extra-large. The block's corner, in every size. */
    const val BLOCK_CORNER_DP = 28

    /** full. Any radius at or above half the pill's height renders as a capsule. */
    const val PILL_CORNER_DP = 100

    // ---- space scale
    const val SPACE_1_DP = 4
    const val SPACE_2_DP = 8
    const val SPACE_3_DP = 12
    const val SPACE_4_DP = 16

    // ---- type scale: size in sp, line height in dp
    const val UNIT_SIZE_SP = 16f          // Emphasized Title Medium
    const val UNIT_LINE_DP = 24
    const val STATE_SIZE_SP = 11f         // Emphasized Label Small
    const val STATE_LINE_DP = 16
    const val RATE_SIZE_SP = 12f          // Emphasized Body Small
    const val RATE_LINE_DP = 16

    /** The emphasized display ladder, largest first. The hero takes the first rung that fits. */
    val LADDER: List<Rung> = listOf(
        Rung("Display Large", 57f, 64),
        Rung("Display Medium", 45f, 52),
        Rung("Display Small", 36f, 44),
        Rung("Title Large", 22f, 28),
    )

    // ---- the level: a column of ten pills on the trailing edge
    const val TALLY_WIDTH_DP = 8
    const val TALLY_COUNT = 10

    /** The gap between pills. The 1-row class has less height to spend, so it takes the tight gap. */
    const val TALLY_GAP_DP = 2
    const val TALLY_GAP_TIGHT_DP = 1

    /** A pill thinner than this stops reading as a shape; [tallyIsLegible] says so rather than hiding it. */
    const val MIN_PILL_DP = 6

    // ---- the level over time: a sparkline on a fixed 0..100 scale
    const val SPARK_BARS = 12
    const val SPARK_BAR_WIDTH_DP = 6
    const val SPARK_GAP_DP = 2
    const val SPARK_HEIGHT_DP = 24

    /** The sparkline needs this much content width before it earns a place. */
    const val SPARK_MIN_WIDTH_DP = 200

    data class Rung(val name: String, val sizeSp: Float, val lineDp: Int)

    /** The 1-row class is the short one; the 2-row class is tall enough for the marks. */
    fun isTall(heightDp: Int): Boolean = heightDp > 100

    /** space-3 on the 1-row class, space-4 on the 2-row class. */
    fun paddingDp(heightDp: Int): Int = if (isTall(heightDp)) SPACE_4_DP else SPACE_3_DP

    /** Content height, which is what every other rule is measured against. */
    fun contentHeightDp(heightDp: Int): Int = heightDp - 2 * paddingDp(heightDp)

    fun tallyGapDp(contentHeightDp: Int): Int =
        if (contentHeightDp >= 100) TALLY_GAP_DP else TALLY_GAP_TIGHT_DP

    /** Ten deciles, always. The count does not change with the size. */
    fun pillCount(): Int = TALLY_COUNT

    /** Pill height so that the ten pills and their gaps fill the content height exactly. */
    fun pillHeightDp(contentHeightDp: Int): Int {
        val gap = tallyGapDp(contentHeightDp)
        return ((contentHeightDp - (TALLY_COUNT - 1) * gap) / TALLY_COUNT).coerceAtLeast(1)
    }

    /**
     * Whether a pill is thick enough to read as a shape at this box. Reported rather than worked
     * around: at the smallest box the ten-decile column is fine-lined, and the honest answer is to
     * say so instead of quietly drawing five fat pills and calling it the same fact.
     */
    fun tallyIsLegible(contentHeightDp: Int): Boolean = pillHeightDp(contentHeightDp) >= MIN_PILL_DP

    /**
     * How many pills the level fills. The tally quantises by design, so 89% shows as nine of ten:
     * the exact figure is in the app, and the widget shows a shape you can read at a glance.
     */
    fun filledPills(fraction: Float?): Int {
        if (fraction == null || fraction <= 0f) return 0
        val f = fraction.coerceIn(0f, 1f)
        return kotlin.math.round(f * TALLY_COUNT).toInt().coerceIn(1, TALLY_COUNT)
    }

    /**
     * The largest rung of the display ladder whose line height fits the content box, leaving room
     * for the state mark, the rate mark and, where it appears, the sparkline. Height decides; width
     * is left to the text itself, because a widget cannot measure text before it is laid out.
     */
    fun heroRung(contentHeightDp: Int, tall: Boolean, sparkline: Boolean = false): Rung {
        val marks = if (tall) {
            (STATE_LINE_DP + SPACE_1_DP) + (RATE_LINE_DP + SPACE_1_DP)
        } else {
            0
        }
        val spark = if (sparkline) SPARK_HEIGHT_DP + SPACE_1_DP else 0
        return LADDER.firstOrNull { it.lineDp + marks + spark <= contentHeightDp } ?: LADDER.last()
    }

    /**
     * The sparkline appears only where the width can carry twelve bars beside the level column.
     * That is what the wide 2-row size earns its width with; the square has the height but not the
     * room, and shows the same facts without it.
     */
    fun showsSparkline(widthDp: Int, heightDp: Int): Boolean =
        isTall(heightDp) && (widthDp - 2 * paddingDp(heightDp)) >= SPARK_MIN_WIDTH_DP

    /**
     * Bar heights in dp for a level history, on a fixed 0 to 100 scale.
     *
     * Fixed, never normalised to the window: a battery that wobbled two points must not draw the
     * same cliff as one that fell forty. An empty reading maps to the smallest drawable bar so the
     * line stays continuous, and a missing history returns nothing at all rather than a flat line.
     */
    fun sparkHeights(history: List<Int>): List<Int> {
        if (history.isEmpty()) return emptyList()
        return history.map { level ->
            val clamped = level.coerceIn(0, 100)
            ((clamped / 100f) * SPARK_HEIGHT_DP).toInt().coerceAtLeast(1)
        }
    }

    /**
     * How far the unit's baseline sits above the number's when both boxes are bottom-aligned, in dp.
     *
     * A widget lays text out in boxes whose bottoms are the font's descent, not the baseline, so a
     * 16sp unit bottom-aligned with a 57sp number rides about 8dp high. This is the correction,
     * measured from the real font metrics rather than guessed.
     */
    fun baselineCorrectionDp(heroSp: Float, unitSp: Float, density: Float): Int {
        val scaled = Resources.getSystem().displayMetrics.scaledDensity
        val hero = Paint().apply { textSize = heroSp * scaled }
        val unit = Paint().apply { textSize = unitSp * scaled }
        val delta = hero.fontMetrics.descent - unit.fontMetrics.descent
        return (delta / density).toInt().coerceAtLeast(0)
    }

    // ---- width estimates
    //
    // A widget cannot measure text before it is laid out, so the one decision that needs a width
    // (does the state mark fit beside the figure?) is taken from per-character advances that err
    // wide. The four real sizes are pinned in WidgetTokensTest, so a change here cannot quietly
    // start dropping or squeezing the mark.

    /** Digits in Roboto Medium, as a fraction of the font size. */
    const val ADVANCE_DIGIT = 0.62f

    /** Tracked uppercase, as a fraction of the font size. */
    const val ADVANCE_UPPER = 0.74f

    /** Lowercase, as a fraction of the font size. */
    const val ADVANCE_LOWER = 0.56f

    fun heroWidthDp(heroSp: Float, valueChars: Int, unitChars: Int): Int =
        (heroSp * ADVANCE_DIGIT * valueChars +
            SPACE_1_DP +
            UNIT_SIZE_SP * ADVANCE_LOWER * unitChars).toInt()

    fun stateWidthDp(stateChars: Int): Int = (STATE_SIZE_SP * ADVANCE_UPPER * stateChars).toInt()

    /** Whether the figure, the state mark and the level all fit across one row. */
    fun fitsInline(
        contentWidthDp: Int,
        heroSp: Float,
        valueChars: Int,
        unitChars: Int,
        stateChars: Int,
    ): Boolean {
        val needed = heroWidthDp(heroSp, valueChars, unitChars) +
            SPACE_4_DP + stateWidthDp(stateChars) + SPACE_4_DP + TALLY_WIDTH_DP
        return needed <= contentWidthDp
    }
}
