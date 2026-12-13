package com.joyalgeorge.watt.domain

/** The four sizes Watt's widget is laid out for. */
enum class WidgetSize { SMALL, WIDE, LARGE, SQUARE }

/** How old the widget's figure is, and whether it may still be called live. */
enum class WidgetStaleness { LIVE, AS_OF, NOT_UPDATING, NOTHING }

/**
 * What a widget shows, decided from the same numbers the app shows, so a widget can be tested at
 * every size and every state without a phone or a launcher.
 */
data class WidgetFace(
    val headline: String?,
    val state: String?,
    /** 0 to 1, or null when there is nothing measured to draw. */
    val fraction: Float?,
    val staleness: WidgetStaleness,
    val secondaryLabel: String? = null,
    val secondaryValue: String? = null,
    /** "100% left", for the sizes that show the level beside the title rather than under it. */
    val levelLabel: String? = null,
) {
    val measured: Boolean get() = headline != null
}

object WidgetFaces {

    /**
     * The headline, rounded so every size of the widget says the same thing. The estimate moves by
     * the minute between reads, so an unrounded figure showed "16 hr" on one size and "15 hr 59 min"
     * on another. Past an hour the face speaks in whole hours, which stays put as the estimate drifts.
     */
    fun headline(minutes: Double?): String? {
        if (minutes == null || !minutes.isFinite()) return null
        val rounded = if (minutes >= 60) (kotlin.math.floor(minutes / 60.0) * 60) else minutes
        return Format.duration(rounded)
    }

    /** A figure older than this is no longer live: it says when it was read. */
    const val FRESH_MS = 15L * 60_000L

    /** A figure older than this is not being updated at all. */
    const val STALE_MS = 6L * 3_600_000L

    fun face(
        size: WidgetSize,
        level: Int?,
        pluggedLabel: String?,
        charging: Boolean,
        timeLeftMin: Double?,
        minutesToFull: Double?,
        drainOverall: Double?,
        lastSampleTs: Long?,
        now: Long,
    ): WidgetFace {
        val headline = headline(timeLeftMin)
        val age = if (lastSampleTs == null) null else now - lastSampleTs
        val staleness = when {
            level == null || lastSampleTs == null -> WidgetStaleness.NOTHING
            age != null && age > STALE_MS -> WidgetStaleness.NOT_UPDATING
            age != null && age > FRESH_MS -> WidgetStaleness.AS_OF
            else -> WidgetStaleness.LIVE
        }

        if (headline == null) {
            // Nothing measured: the face says so, and says what it is waiting for. A widget has no
            // page behind it, so the reason has to be here or nowhere.
            return WidgetFace(
                headline = null,
                state = "Waiting for one full discharge",
                fraction = null,
                staleness = WidgetStaleness.NOTHING,
            )
        }

        val state = when (staleness) {
            WidgetStaleness.NOT_UPDATING ->
                "Not updating since ${Format.clock(lastSampleTs ?: now)}"

            WidgetStaleness.AS_OF ->
                "as of ${Format.clock(lastSampleTs ?: now)}"

            else -> when {
                level == null -> "Level not reported"
                size == WidgetSize.SMALL -> "$level% left"
                else -> "$level% left \u00b7 ${pluggedLabel ?: "on battery"}"
            }
        }

        val secondaryLabel: String?
        val secondaryValue: String?
        if (size == WidgetSize.SQUARE) {
            // Time to full only while charging: beside "discharging" it reads as a contradiction.
            val toFull = if (charging) Format.duration(minutesToFull) else null
            val drain = Format.rate(drainOverall)?.let { "$it %/h" }
            if (toFull != null) {
                secondaryLabel = "to full"
                secondaryValue = toFull
            } else {
                secondaryLabel = "drain"
                secondaryValue = drain ?: "not measured"
            }
        } else {
            secondaryLabel = null
            secondaryValue = null
        }

        return WidgetFace(
            headline = headline,
            state = state,
            fraction = level?.let { (it / 100f).coerceIn(0f, 1f) },
            staleness = staleness,
            secondaryLabel = secondaryLabel,
            secondaryValue = secondaryValue,
            levelLabel = level?.let { "$it% left" },
        )
    }
}
