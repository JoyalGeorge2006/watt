package com.joyalgeorge.watt.widget

import android.content.Context
import com.joyalgeorge.watt.WattApp

/**
 * What a widget needs to draw itself, read without assuming the app has ever been opened.
 *
 * [history] and [levelAnHourAgo] are the check on the rate: a rate with no reading behind it is a
 * claim nobody can verify, so the widget shows the level the rate was measured from.
 */
data class WidgetData(
    val level: Int?,
    val pluggedLabel: String?,
    val charging: Boolean,
    val timeLeftMin: Double?,
    val minutesToFull: Double?,
    val drainOverall: Double?,
    val lastSampleTs: Long?,
    /** The level at the last reading at or before an hour ago, and when that reading was taken. */
    val levelAnHourAgo: Int? = null,
    val levelAnHourAgoTs: Long? = null,
    /** The level over the last hour, oldest first, at most [HISTORY_POINTS] points. */
    val history: List<Int> = emptyList(),
) {
    companion object {

        /** Twelve points is what the sparkline draws, so that is what is read. */
        const val HISTORY_POINTS = 12

        private const val HOUR_MS = 3_600_000L

        /**
         * The same snapshot the app draws from, and a fallback that still knows the level when the
         * full read cannot run (a cold process, a database mid-migration). A widget must never go
         * blank because the expensive path failed.
         */
        suspend fun read(context: Context, now: Long = System.currentTimeMillis()): WidgetData {
            val app = WattApp.from(context)
            val full = runCatching { app.repository.ui() }.getOrNull()
            val base = if (full != null) {
                WidgetData(
                    level = full.level,
                    pluggedLabel = full.pluggedLabel,
                    charging = full.charging,
                    timeLeftMin = full.timeLeftMin,
                    minutesToFull = full.minutesToFull,
                    drainOverall = full.drainOverall,
                    lastSampleTs = full.lastSampleTs,
                )
            } else {
                val sample = runCatching { app.db.lastSample() }.getOrNull()
                WidgetData(
                    level = sample?.level,
                    charging = sample != null && sample.plugged != 0,
                    pluggedLabel = when {
                        sample == null -> null
                        sample.plugged != 0 -> "charging"
                        else -> "discharging"
                    },
                    timeLeftMin = null,
                    minutesToFull = null,
                    drainOverall = null,
                    lastSampleTs = sample?.ts,
                )
            }

            // The hour behind the rate. Read defensively: a widget that cannot read history still
            // shows the figure, and the rate simply loses its check.
            val recent = runCatching { app.db.samplesSince(now - 3 * HOUR_MS) }.getOrDefault(emptyList())
            val cutoff = now - HOUR_MS
            val anHourAgo = recent.lastOrNull { it.ts <= cutoff }
            val lastHour = recent.filter { it.ts > cutoff }
            return base.copy(
                levelAnHourAgo = anHourAgo?.level,
                levelAnHourAgoTs = anHourAgo?.ts,
                history = downsample(lastHour.map { it.level }, HISTORY_POINTS),
            )
        }

        /**
         * Twelve points from whatever the last hour holds, keeping the newest reading in each
         * bucket so the line ends on the figure the widget leads with.
         */
        fun downsample(levels: List<Int>, points: Int): List<Int> {
            if (levels.isEmpty() || points <= 0) return emptyList()
            if (levels.size <= points) return levels
            val out = mutableListOf<Int>()
            for (i in 0 until points) {
                val from = i * levels.size / points
                val to = ((i + 1) * levels.size / points).coerceAtLeast(from + 1)
                out += levels.subList(from, to.coerceAtMost(levels.size)).last()
            }
            return out
        }
    }
}
