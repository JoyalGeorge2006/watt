package com.joyalgeorge.watt.overlay

import com.joyalgeorge.watt.domain.OverlayId
import com.joyalgeorge.watt.domain.OverlaySize
import com.joyalgeorge.watt.domain.OverlayText

/** The last measurements the overlays drew. Every field is a reading or null. */
data class OverlayReadings(
    val currentMilliamps: Double?,
    val coresAveragePct: Double?,
    val coreCount: Int,
    val processPct: Double?,
    val ts: Long,
) {
    companion object {
        val NONE = OverlayReadings(
            currentMilliamps = null,
            coresAveragePct = null,
            coreCount = 0,
            processPct = null,
            ts = 0L,
        )
    }
}

/** What one overlay says for a set of readings. Pure, so the wording is unit tested. */
fun chipState(
    id: OverlayId,
    readings: OverlayReadings,
    size: OverlaySize,
    showLabel: Boolean,
): OverlayChipState = when (id) {
    OverlayId.CURRENT -> OverlayChipState(
        label = id.title,
        value = OverlayText.current(readings.currentMilliamps),
        detail = null,
        measured = readings.currentMilliamps != null,
        size = size,
        showLabel = showLabel,
    )

    OverlayId.CORES -> OverlayChipState(
        label = id.title,
        value = OverlayText.percent(readings.coresAveragePct),
        detail = OverlayText.coreCount(readings.coreCount),
        measured = readings.coresAveragePct != null,
        size = size,
        showLabel = showLabel,
    )

    OverlayId.PROCESS -> OverlayChipState(
        label = id.title,
        value = OverlayText.percent(readings.processPct),
        detail = null,
        measured = readings.processPct != null,
        size = size,
        showLabel = showLabel,
    )
}
