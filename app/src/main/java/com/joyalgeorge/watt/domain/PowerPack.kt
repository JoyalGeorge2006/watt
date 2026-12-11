package com.joyalgeorge.watt.domain

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * What one power supply reports about one cell. Phones with two cells publish either two supplies or
 * one supply carrying the pack, so nothing here is assumed: every field is a value the phone gave.
 */
data class CellReport(
    val name: String,
    /** Design charge of this cell in µAh, when the phone publishes it. */
    val designUah: Long? = null,
    /** Charge the cell holds at full, in µAh, when the phone publishes it. */
    val fullUah: Long? = null,
    /** Current in µA as reported for this supply. */
    val currentUa: Int? = null,
    /** Voltage in µV as reported for this supply. */
    val voltageUv: Int? = null,
    val cycleCount: Int? = null,
    val health: String? = null,
)

/**
 * The pack as a whole: how many cells it has, whether they are in series, and the capacity and
 * current that follow from that.
 *
 * A phone that reports two cells in parallel carries twice the charge of one cell at one cell's
 * voltage, so its capacity is the sum and its current is the sum. A phone whose cells are in series
 * carries one cell's charge at twice the voltage, so its capacity is one cell's and its current is
 * the same through both. Reading the raw per-cell number and calling it the pack is the bug this
 * type exists to prevent.
 */
data class PackSummary(
    val cells: Int,
    val series: Int,
    val designMah: Double?,
    val fullMah: Double?,
    val currentUa: Int?,
    val voltageMv: Int?,
    val cycleCount: Int?,
    /** Full charge over design, both from the phone's own gauge. Null when either is missing. */
    val gaugeSohPct: Double?,
    val sourceLabel: String,
) {
    val parallel: Boolean get() = series <= 1
}

object PowerPack {

    /** A single lithium cell sits near this voltage; anything near a multiple is a series pack. */
    const val NOMINAL_CELL_MV = 3850

    /** Below this a reported voltage cannot be a pack of two or more cells in series. */
    private const val SERIES_FLOOR_MV = 5000

    /** A gauge reading outside this range is not a state of health, so it is not reported as one. */
    private const val SOH_MIN = 30.0
    private const val SOH_MAX = 130.0

    fun derive(cells: List<CellReport>): PackSummary? {
        if (cells.isEmpty()) return null
        val voltages = cells.mapNotNull { it.voltageUv }.filter { it > 0 }
        val perSupplyMv = if (voltages.isEmpty()) null else (voltages.average() / 1000.0).roundToInt()
        val series = when {
            perSupplyMv == null -> 1
            perSupplyMv > SERIES_FLOOR_MV -> (perSupplyMv.toDouble() / NOMINAL_CELL_MV).roundToInt().coerceAtLeast(2)
            else -> 1
        }
        val designs = cells.mapNotNull { it.designUah }.filter { it > 0 }
        val fulls = cells.mapNotNull { it.fullUah }.filter { it > 0 }

        val designMah = when {
            designs.isEmpty() -> null
            series > 1 -> designs.max() / 1000.0
            else -> designs.sum() / 1000.0
        }
        val fullMah = when {
            fulls.isEmpty() -> null
            series > 1 -> fulls.max() / 1000.0
            else -> fulls.sum() / 1000.0
        }
        val currentUa = when {
            cells.all { it.currentUa == null } -> null
            series > 1 -> cells.mapNotNull { it.currentUa }.maxByOrNull { abs(it) }
            else -> cells.mapNotNull { it.currentUa }.sum()
        }
        val cycles = cells.mapNotNull { it.cycleCount }.maxOrNull()
        val soh = if (designMah != null && fullMah != null && designMah > 0.0) {
            val ratio = fullMah / designMah * 100.0
            if (ratio in SOH_MIN..SOH_MAX) ratio else null
        } else {
            null
        }
        return PackSummary(
            cells = cells.size,
            series = series,
            designMah = designMah,
            fullMah = fullMah,
            currentUa = currentUa,
            voltageMv = perSupplyMv,
            cycleCount = cycles,
            gaugeSohPct = soh,
            sourceLabel = label(cells.size, series),
        )
    }

    private fun label(cells: Int, series: Int): String = when {
        series > 1 && cells > 1 -> "$cells cells in series"
        series > 1 -> "$series cells in series"
        cells > 1 -> "$cells cells in parallel"
        else -> "1 cell"
    }
}
