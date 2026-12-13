package com.joyalgeorge.watt.widget

import android.content.Context
import com.joyalgeorge.watt.WattApp

/** What a widget needs to draw itself, read without assuming the app has ever been opened. */
data class WidgetData(
    val level: Int?,
    val pluggedLabel: String?,
    val charging: Boolean,
    val timeLeftMin: Double?,
    val minutesToFull: Double?,
    val drainOverall: Double?,
    val lastSampleTs: Long?,
) {
    companion object {
        /**
         * The same snapshot the app draws from, and a fallback that still knows the level when the
         * full read cannot run (a cold process, a database mid-migration). A widget must never go
         * blank because the expensive path failed.
         */
        suspend fun read(context: Context): WidgetData {
            val app = WattApp.from(context)
            val full = runCatching { app.repository.ui() }.getOrNull()
            if (full != null) {
                return WidgetData(
                    level = full.level,
                    pluggedLabel = full.pluggedLabel,
                    charging = full.charging,
                    timeLeftMin = full.timeLeftMin,
                    minutesToFull = full.minutesToFull,
                    drainOverall = full.drainOverall,
                    lastSampleTs = full.lastSampleTs,
                )
            }
            val sample = runCatching { app.db.lastSample() }.getOrNull()
            return WidgetData(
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
    }
}
