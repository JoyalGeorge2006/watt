package com.joyalgeorge.watt.data

import com.joyalgeorge.watt.domain.CellReport
import com.joyalgeorge.watt.domain.PackSummary
import com.joyalgeorge.watt.domain.PowerPack
import java.io.File

/**
 * Reads the phone's own power-supply nodes so a dual-cell pack is reported as one pack.
 *
 * A phone with two cells publishes either two supplies (`battery`, `battery2`) or one supply carrying
 * the pack. [PowerPack] decides what the numbers mean from the voltages and the number of supplies.
 * Only supplies that actually report something are counted, and when no `battery*` node publishes
 * anything the first other battery-like node is used, so the same cell is not counted twice.
 *
 * Capacities are read in mAh only. A node that publishes energy in µWh is not converted, because a
 * conversion would need a voltage the phone may not have given.
 */
class PackReader(private val root: File = File("/sys/class/power_supply")) {

    fun cells(): List<CellReport> {
        val dirs = runCatching { root.listFiles() }.getOrNull() ?: return emptyList()
        val named = dirs.filter { it.isDirectory && it.name.startsWith("battery") }
        val fromNamed = named.map { cell(it) }.filter { hasData(it) }.sortedBy { it.name }
        if (fromNamed.isNotEmpty()) return fromNamed
        return dirs
            .filter { it.isDirectory && it.name != "battery" && isBatteryLike(it.name) }
            .map { cell(it) }
            .filter { hasData(it) }
            .sortedBy { it.name }
            .take(1)
    }

    fun summary(): PackSummary? = runCatching { PowerPack.derive(cells()) }.getOrNull()

    private fun isBatteryLike(name: String): Boolean =
        name == "bms" || name == "maxfg" || name == "fuelgauge" || name == "battery"

    private fun hasData(cell: CellReport): Boolean =
        cell.designUah != null || cell.currentUa != null || cell.voltageUv != null

    private fun cell(dir: File): CellReport = CellReport(
        name = dir.name,
        designUah = readLong(dir, "charge_full_design"),
        fullUah = readLong(dir, "charge_full"),
        currentUa = readLong(dir, "current_now")?.toInt(),
        voltageUv = readLong(dir, "voltage_now")?.toInt(),
        cycleCount = readLong(dir, "cycle_count")?.toInt(),
        health = read(dir, "health"),
    )

    private fun read(dir: File, name: String): String? =
        runCatching { File(dir, name).readText().trim() }.getOrNull()?.takeIf { it.isNotEmpty() }

    private fun readLong(dir: File, name: String): Long? =
        read(dir, name)?.toLongOrNull()
}
