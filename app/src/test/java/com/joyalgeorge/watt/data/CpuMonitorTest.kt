package com.joyalgeorge.watt.data

import com.joyalgeorge.watt.domain.CoreTimes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CpuMonitorTest {

    private class FakeSource(var cores: List<CoreTimes>?, var process: Long?) : CpuTimeSource {
        override fun readCores(): List<CoreTimes>? = cores
        override fun readProcessJiffies(): Long? = process
        override val clockTicks: Long = 100L
    }

    @Test
    fun theFirstReadingReportsNothingBecauseThereIsNothingToCompare() {
        val source = FakeSource(listOf(CoreTimes(1000L, 800L), CoreTimes(1000L, 800L)), 50L)
        val monitor = CpuMonitor(source)
        val first = monitor.sample(now = 1_000L)
        assertNull(first.averagePct)
        assertNull(first.processPct)
        assertEquals(2, first.coreCount)
    }

    @Test
    fun theSecondReadingIsTheDifferenceBetweenTwoRealReadings() {
        val source = FakeSource(listOf(CoreTimes(1000L, 800L)), 50L)
        val monitor = CpuMonitor(source)
        monitor.sample(now = 1_000L)

        source.cores = listOf(CoreTimes(1200L, 900L))
        source.process = 70L
        val second = monitor.sample(now = 2_000L)

        assertEquals(50.0, second.averagePct!!, 0.0001)
        assertEquals(20.0, second.processPct!!, 0.0001)
    }

    @Test
    fun aRefusedProcFileLeavesTheOverlayWithNothingToSay() {
        val source = FakeSource(null, null)
        val monitor = CpuMonitor(source)
        monitor.sample(now = 1_000L)
        val reading = monitor.sample(now = 2_000L)
        assertNull(reading.averagePct)
        assertNull(reading.processPct)
        assertTrue(reading.cores == null)
        assertEquals(0, reading.coreCount)
    }

    @Test
    fun aProcessThatDidNotUseTheCpuReportsZero() {
        val source = FakeSource(listOf(CoreTimes(1000L, 800L)), 50L)
        val monitor = CpuMonitor(source)
        monitor.sample(now = 1_000L)
        source.process = 50L
        val flat = monitor.sample(now = 2_000L)
        assertEquals(0.0, flat.processPct!!, 0.0001)
    }
}
