package com.joyalgeorge.watt.domain

/** Busy and idle time for one CPU core, in kernel jiffies, exactly as /proc/stat reports them. */
data class CoreTimes(val totalJiffies: Long, val idleJiffies: Long)

/**
 * Turns the kernel's own counters into usage. Nothing here estimates: when two readings cannot be
 * compared, the answer is null and the overlay says "not measured".
 */
object CpuUsage {

    /**
     * The per-core lines of /proc/stat. The aggregate "cpu" line is skipped because it repeats the
     * cores, and any line this cannot parse is dropped rather than counted as zero.
     */
    fun parseProcStat(text: String): List<CoreTimes> =
        text.lineSequence()
            .filter { line -> line.length > 3 && line.startsWith("cpu") && line[3].isDigit() }
            .mapNotNull { parseCoreLine(it) }
            .toList()

    private fun parseCoreLine(line: String): CoreTimes? {
        val parts = line.trim().split(WHITESPACE)
        if (parts.size < 5) return null
        val values = parts.drop(1).mapNotNull { it.toLongOrNull() }
        if (values.size < 4) return null
        val idle = values[3] + values.getOrElse(4) { 0L }
        val total = values.take(8).sum()
        if (total <= 0L) return null
        return CoreTimes(totalJiffies = total, idleJiffies = idle)
    }

    /** Busy fraction per core between two readings, 0..100. Null where the pair cannot be compared. */
    fun usage(previous: List<CoreTimes>, next: List<CoreTimes>): List<Double?> {
        val pairs = minOf(previous.size, next.size)
        return (0 until pairs).map { index ->
            val before = previous[index]
            val after = next[index]
            val totalDelta = after.totalJiffies - before.totalJiffies
            val idleDelta = after.idleJiffies - before.idleJiffies
            if (totalDelta <= 0L || idleDelta < 0L) {
                null
            } else {
                val busy = (totalDelta - idleDelta).coerceAtLeast(0L)
                busy.toDouble() / totalDelta.toDouble() * 100.0
            }
        }
    }

    fun average(values: List<Double?>): Double? {
        val known = values.filterNotNull()
        if (known.isEmpty()) return null
        return known.average()
    }

    /** utime + stime of one process, in jiffies, from /proc/<pid>/stat. */
    fun parseProcessJiffies(stat: String): Long? {
        val close = stat.lastIndexOf(')')
        if (close < 0 || close >= stat.length - 1) return null
        val fields = stat.substring(close + 1).trim().split(WHITESPACE)
        // After the command name, field 3 of stat is fields[0]; utime is field 14, stime field 15.
        val utime = fields.getOrNull(11)?.toLongOrNull() ?: return null
        val stime = fields.getOrNull(12)?.toLongOrNull() ?: return null
        return utime + stime
    }

    /**
     * One process's share of one core, in percent, across [elapsedMs]. The kernel counts in jiffies
     * of [clockTicks] per second, so a whole core for that window is elapsedMs/1000*clockTicks.
     */
    fun processShare(jiffiesBefore: Long, jiffiesAfter: Long, elapsedMs: Long, clockTicks: Long): Double? {
        if (elapsedMs <= 0L || clockTicks <= 0L) return null
        val used = jiffiesAfter - jiffiesBefore
        if (used < 0L) return null
        val capacity = elapsedMs / 1000.0 * clockTicks
        if (capacity <= 0.0) return null
        return used / capacity * 100.0
    }

    private val WHITESPACE = Regex("\\s+")
}
