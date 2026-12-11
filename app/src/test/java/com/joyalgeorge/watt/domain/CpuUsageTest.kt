package com.joyalgeorge.watt.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CpuUsageTest {

    private val stat = listOf(
        "cpu  100 0 100 800 0 0 0 0 0 0",
        "cpu0 40 0 50 400 0 0 0 0 0 0",
        "cpu1 60 0 50 400 0 0 0 0 0 0",
        "intr 12345 0 0",
        "ctxt 99",
    ).joinToString("\n")

    @Test
    fun parsesOneEntryPerCoreAndSkipsTheAggregateLine() {
        val cores = CpuUsage.parseProcStat(stat)
        assertEquals(2, cores.size)
        assertEquals(490L, cores[0].totalJiffies)
        assertEquals(400L, cores[0].idleJiffies)
        assertEquals(510L, cores[1].totalJiffies)
    }

    @Test
    fun dropsLinesItCannotReadInsteadOfCountingThemAsZero() {
        val text = "cpu0 not numbers here\ncpu1 10 0 10 80 0 0 0 0 0 0\ncpu2 0 0 0 0 0 0 0 0 0 0"
        val cores = CpuUsage.parseProcStat(text)
        assertEquals(1, cores.size)
        assertEquals(100L, cores[0].totalJiffies)
    }

    @Test
    fun countsIowaitAsIdle() {
        val cores = CpuUsage.parseProcStat("cpu0 10 0 10 70 10 0 0 0 0 0")
        assertEquals(100L, cores[0].totalJiffies)
        assertEquals(80L, cores[0].idleJiffies)
    }

    @Test
    fun emptyTextHasNoCores() {
        assertTrue(CpuUsage.parseProcStat("").isEmpty())
    }

    @Test
    fun usageIsTheBusyShareOfTheDelta() {
        val before = listOf(CoreTimes(totalJiffies = 490L, idleJiffies = 400L))
        val after = listOf(CoreTimes(totalJiffies = 1000L, idleJiffies = 850L))
        val usage = CpuUsage.usage(before, after)
        assertEquals(1, usage.size)
        assertEquals(60.0 / 510.0 * 100.0, usage[0]!!, 0.0001)
    }

    @Test
    fun usageIsNullWhenTheCountersCannotBeCompared() {
        val flat = listOf(CoreTimes(500L, 400L))
        assertNull(CpuUsage.usage(flat, flat)[0])
        assertNull(CpuUsage.usage(listOf(CoreTimes(500L, 400L)), listOf(CoreTimes(400L, 300L)))[0])
    }

    @Test
    fun usageStopsAtTheShorterReading() {
        val before = listOf(CoreTimes(100L, 50L), CoreTimes(100L, 50L))
        val after = listOf(CoreTimes(200L, 100L))
        assertEquals(1, CpuUsage.usage(before, after).size)
    }

    @Test
    fun averageIgnoresCoresItCouldNotRead() {
        assertEquals(25.0, CpuUsage.average(listOf(20.0, null, 30.0))!!, 0.0001)
        assertNull(CpuUsage.average(listOf(null, null)))
        assertNull(CpuUsage.average(emptyList()))
    }

    @Test
    fun readsUtimeAndStimeFromAProcessStat() {
        val line = "1234 (watt worker) S 1 2 3 4 5 6 7 8 9 10 300 200 0 0 20 0"
        assertEquals(500L, CpuUsage.parseProcessJiffies(line))
    }

    @Test
    fun survivesACommandNameWithBracketsInIt() {
        val line = "42 (a) b) S 1 2 3 4 5 6 7 8 9 10 7 3 0 0"
        assertEquals(10L, CpuUsage.parseProcessJiffies(line))
    }

    @Test
    fun unreadableProcessStatIsNull() {
        assertNull(CpuUsage.parseProcessJiffies(""))
        assertNull(CpuUsage.parseProcessJiffies("1234 (no close"))
        assertNull(CpuUsage.parseProcessJiffies("1234 (comm) S 1 2"))
    }

    @Test
    fun processShareIsJiffiesUsedOverJiffiesAvailable() {
        assertEquals(30.0, CpuUsage.processShare(100L, 130L, 1000L, 100L)!!, 0.0001)
        assertEquals(15.0, CpuUsage.processShare(100L, 115L, 2000L, 50L)!!, 0.0001)
    }

    @Test
    fun processShareRefusesWindowsItCannotUse() {
        assertNull(CpuUsage.processShare(100L, 130L, 0L, 100L))
        assertNull(CpuUsage.processShare(100L, 130L, 1000L, 0L))
        assertNull(CpuUsage.processShare(130L, 100L, 1000L, 100L))
    }
}
