package com.joyalgeorge.watt.data

import android.system.Os
import android.system.OsConstants
import com.joyalgeorge.watt.domain.CoreTimes
import com.joyalgeorge.watt.domain.CpuUsage
import java.io.File

/** Where CPU counters come from. A seam so the arithmetic is testable without a phone. */
interface CpuTimeSource {
    /** Per-core counters, or null when the phone will not let us read them. */
    fun readCores(): List<CoreTimes>?

    /** utime + stime of this process, or null when the phone will not let us read them. */
    fun readProcessJiffies(): Long?

    /** Kernel clock ticks per second, used to turn jiffies into a share of a core. */
    val clockTicks: Long
}

/** Reads the kernel's own counters. A refusal becomes null, never a zero. */
class ProcCpuTimeSource : CpuTimeSource {

    override fun readCores(): List<CoreTimes>? =
        runCatching { File("/proc/stat").readText() }
            .getOrNull()
            ?.let { CpuUsage.parseProcStat(it) }
            ?.takeIf { it.isNotEmpty() }

    override fun readProcessJiffies(): Long? =
        runCatching { File("/proc/self/stat").readText() }
            .getOrNull()
            ?.let { CpuUsage.parseProcessJiffies(it) }

    override val clockTicks: Long
        get() = runCatching { Os.sysconf(OsConstants._SC_CLK_TCK) }.getOrDefault(100L)
}

/** One CPU reading: per-core usage plus Watt's own share. Either half can be absent. */
data class CpuReading(
    val cores: List<Double?>?,
    val coreCount: Int,
    val averagePct: Double?,
    val processPct: Double?,
) {
    companion object {
        val NONE = CpuReading(cores = null, coreCount = 0, averagePct = null, processPct = null)
    }
}

/**
 * Keeps the previous counters so every figure is the difference between two real readings. The
 * first sample has nothing to compare and reports nothing rather than a made-up rate.
 */
class CpuMonitor(private val source: CpuTimeSource = ProcCpuTimeSource()) {

    private var previousCores: List<CoreTimes>? = null
    private var previousProcess: Long? = null
    private var previousTs: Long = 0L

    fun sample(now: Long): CpuReading {
        val cores = source.readCores()
        val process = source.readProcessJiffies()
        val before = previousCores
        val beforeProcess = previousProcess

        val perCore = if (cores != null && before != null) CpuUsage.usage(before, cores) else null
        val processPct = if (process != null && beforeProcess != null && previousTs > 0L) {
            CpuUsage.processShare(beforeProcess, process, now - previousTs, source.clockTicks)
        } else {
            null
        }

        if (cores != null) previousCores = cores
        if (process != null) previousProcess = process
        previousTs = now

        return CpuReading(
            cores = perCore,
            coreCount = cores?.size ?: before?.size ?: 0,
            averagePct = perCore?.let { CpuUsage.average(it) },
            processPct = processPct,
        )
    }
}
