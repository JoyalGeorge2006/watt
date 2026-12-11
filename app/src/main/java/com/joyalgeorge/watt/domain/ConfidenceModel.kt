package com.joyalgeorge.watt.domain

/**
 * How much of this phone's own history stands behind one estimate.
 *
 * Every derived figure the app shows carries one of these, so a number learned from a single charge
 * is never dressed up as a settled one. The level is decided in one place ([of]) from two things:
 * how many independent measurements stand behind the figure, and how far apart they were.
 */
data class EstimateConfidence(
    val level: Confidence,
    val spreadPct: Double? = null,
    /** The history it was decided from, in the app's own words: "6 charges on this charger". */
    val basis: String,
) {
    /** "medium confidence" */
    val label: String get() = "${level.label} confidence"

    /**
     * One level down. Used when an estimate had to borrow measurements from somewhere other than
     * this charger, so the same number of charges no longer means the same certainty.
     */
    fun demoted(): EstimateConfidence = copy(level = level.demoted())

    companion object {
        /** Charges or readings behind a high-confidence figure. */
        const val HIGH_SAMPLES = 8

        /** Below this a figure is one measurement wearing a confident voice. */
        const val MEDIUM_SAMPLES = 3

        /** Spread above which even a long history cannot call itself high. */
        const val WIDE_SPREAD_PCT = 20.0

        /** Null when there is no measurement at all: with no figure there is nothing to label. */
        fun of(samples: Int, spreadPct: Double?, basis: String): EstimateConfidence? {
            if (samples <= 0) return null
            val wide = spreadPct != null && spreadPct > WIDE_SPREAD_PCT
            val level = when {
                samples >= HIGH_SAMPLES && !wide -> Confidence.HIGH
                samples >= MEDIUM_SAMPLES -> Confidence.MEDIUM
                else -> Confidence.LOW
            }
            return EstimateConfidence(level, spreadPct, basis)
        }
    }
}

/** "low", "medium", "high": the word shown beside the level in the chip. */
val Confidence.label: String
    get() = when (this) {
        Confidence.LOW -> "low"
        Confidence.MEDIUM -> "medium"
        Confidence.HIGH -> "high"
    }

fun Confidence.demoted(): Confidence = when (this) {
    Confidence.HIGH -> Confidence.MEDIUM
    Confidence.MEDIUM -> Confidence.LOW
    Confidence.LOW -> Confidence.LOW
}

/**
 * How much of a card's set of figures is measured.
 *
 * A page with three values where two are measured says so, and says which one is missing and why,
 * instead of showing a blank in its place or one blanket line that reads as if none of them landed.
 */
data class PartialSet(val measured: Int, val total: Int) {
    val isComplete: Boolean get() = total > 0 && measured == total

    val isPartial: Boolean get() = measured in 1 until total

    val isEmpty: Boolean get() = measured == 0

    /** "2 of 3 measured", the phrase every partially measured card uses. */
    val count: String get() = "$measured of $total measured"

    companion object {
        /** Counts the non-null values of one card's figures. */
        fun of(values: List<Any?>): PartialSet = PartialSet(values.count { it != null }, values.size)
    }
}
