package com.joyalgeorge.watt.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EstimatesTest {

    private fun sample(
        ts: Long,
        level: Int,
        counterUah: Long = -1,
        plugged: Int = 0,
        screenOn: Boolean = false,
        currentUa: Int = 0,
        voltageMv: Int = 0,
        uptimeMs: Long = ts,
        elapsedMs: Long = ts,
    ) = Sample(ts, level, counterUah, currentUa, voltageMv, 30.0, plugged, screenOn, uptimeMs, elapsedMs)

    private fun chargeSamples(
        startTs: Long,
        startLevel: Int,
        endLevel: Int,
        stepPct: Int = 1,
        counterStartUah: Long = 1_000_000,
        mahPerPct: Double = 41.0,
    ): List<Sample> {
        val out = mutableListOf<Sample>()
        var ts = startTs
        var level = startLevel
        while (level <= endLevel) {
            val counter = counterStartUah + ((level - startLevel) * mahPerPct * 1000).toLong()
            out += sample(ts, level, counterUah = counter, plugged = 1)
            ts += 60_000
            level += stepPct
        }
        return out
    }

    @Test
    fun `capacity comes from charge counter delta over level delta`() {
        val session = Estimates.sessions(chargeSamples(0, 40, 80, counterStartUah = 1_000_000)).first()
        val capacity = Estimates.capacityFrom(session)
        assertEquals(4100.0, capacity!!, 1.0)
    }

    @Test
    fun `small charges are not used for capacity`() {
        val session = Estimates.sessions(chargeSamples(0, 40, 45)).first()
        assertNull(Estimates.capacityFrom(session))
    }

    @Test
    fun `capacity estimate reports median and confidence`() {
        val sessions = listOf(
            Estimates.sessions(chargeSamples(0, 20, 60, mahPerPct = 40.0)).first(),
            Estimates.sessions(chargeSamples(100_000, 20, 60, mahPerPct = 41.0)).first(),
            Estimates.sessions(chargeSamples(200_000, 20, 60, mahPerPct = 42.0)).first(),
        )
        val estimate = Estimates.capacityEstimate(sessions)!!
        assertEquals(4100.0, estimate.mah, 1.0)
        assertEquals(Confidence.MEDIUM, estimate.confidence)
        assertEquals(3, estimate.sampleCount)
        assertTrue(estimate.errorPct > 0)
    }

    @Test
    fun `sessions split on unplug`() {
        val samples = chargeSamples(0, 50, 60) + sample(10_000_000, 60, plugged = 0) +
            chargeSamples(20_000_000, 40, 50)
        val sessions = Estimates.sessions(samples)
        assertEquals(2, sessions.size)
    }

    @Test
    fun `drain rates separate screen on and off`() {
        val now = 100L * 3_600_000
        val samples = listOf(
            sample(now - 100 * 60_000, 90, screenOn = true),
            sample(now - 80 * 60_000, 88, screenOn = true),
            sample(now - 60 * 60_000, 86, screenOn = true),
            sample(now - 40 * 60_000, 85, screenOn = false),
            sample(now - 20 * 60_000, 84, screenOn = false),
            sample(now, 84, screenOn = false),
        )
        val rates = Estimates.drainRates(samples, now, 24 * 3_600_000L)
        // screen-on: 2 + 2 + 1 = 5% over one hour; screen-off: 1% over 40 minutes.
        assertEquals(5.0, rates.screenOn!!, 0.01)
        assertEquals(1.5, rates.screenOff!!, 0.01)
        assertEquals(3.6, rates.overall!!, 0.05)
    }

    @Test
    fun `time left uses measured rate`() {
        val rates = DrainRates(screenOn = 10.0, screenOff = 1.0, overall = 8.0, hoursObserved = 4.0, relativeSpread = 0.1)
        val left = Estimates.timeLeft(80, rates)!!
        assertEquals(600.0, left.minutes, 0.5)
        assertEquals(60.0, left.errorMinutes!!, 0.5)
    }

    @Test
    fun `time left is null without a rate`() {
        val rates = DrainRates(null, null, null, 0.0, null)
        assertNull(Estimates.timeLeft(80, rates))
    }

    @Test
    fun `deep sleep is elapsed minus awake`() {
        val samples = listOf(
            sample(0, 100, uptimeMs = 1_000, elapsedMs = 1_000),
            sample(3_600_000, 90, uptimeMs = 901_000, elapsedMs = 3_601_000),
        )
        val sleep = Estimates.deepSleep(samples)!!
        assertEquals(3_600_000 - 900_000, sleep.asleepMs)
        assertEquals(3_600_000, sleep.windowMs)
        assertEquals(0.75, sleep.fraction!!, 0.001)
    }

    @Test
    fun `charge remaining is learned from finished sessions`() {
        val session = Estimates.sessions(chargeSamples(0, 20, 100, stepPct = 4)).first()
        val estimate = Estimates.chargeRemaining(listOf(session), 50)!!
        assertTrue(estimate.minutes > 0)
        assertEquals(1, estimate.sessionCount)
    }

    @Test
    fun `years to eighty needs history`() {
        assertNull(Estimates.yearsTo80(4100.0, 4355.0, 2.0, 18.0))
        val years = Estimates.yearsTo80(4100.0, 4355.0, 100.0, 18.0)!!
        assertTrue(years > 0)
    }

    @Test
    fun `hourly drain buckets by hour`() {
        val now = 24L * 3_600_000
        val samples = listOf(
            sample(now - 3 * 3_600_000, 90),
            sample(now - 2 * 3_600_000, 85),
        )
        val buckets = Estimates.hourlyDrain(samples, now)
        assertEquals(24, buckets.size)
        assertTrue(buckets.filterNotNull().isNotEmpty())
        assertEquals(5.0, buckets.filterNotNull().first(), 0.01)
    }

    @Test
    fun `quiet hours wrap past midnight`() {
        assertTrue(QuietHours.contains(23 * 60, 22 * 60, 7 * 60))
        assertTrue(QuietHours.contains(6 * 60, 22 * 60, 7 * 60))
        assertTrue(!QuietHours.contains(12 * 60, 22 * 60, 7 * 60))
        assertTrue(QuietHours.contains(10 * 60, 9 * 60, 17 * 60))
        assertTrue(!QuietHours.contains(18 * 60, 9 * 60, 17 * 60))
    }

    @Test
    fun `power comes from measured voltage and current`() {
        val s = sample(0, 50, currentUa = -3_000_000, voltageMv = 5_000)
        assertEquals(15.0, s.powerW!!, 0.001)
    }

    @Test
    fun `taper start is where power drops off peak`() {
        val points = (0..20).map { i ->
            val level = 40 + i * 3
            val watts = if (level <= 55) 18_000 else 8_000
            Sample(i * 60_000L, level, -1, -watts, 1_000_000, 30.0, 1, false, 0, 0)
        }
        val session = com.joyalgeorge.watt.domain.ChargeSession(
            startTs = 0,
            endTs = 20 * 60_000L,
            startLevel = 40,
            endLevel = 100,
            addedUah = 0,
            peakW = 18.0,
            curve = points,
        )
        assertEquals(58, Estimates.taperStartPct(session))
    }
}
