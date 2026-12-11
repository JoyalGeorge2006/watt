package com.joyalgeorge.watt.domain

import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Every figure the Health page's wear cards show is a pure function in [WearModel]; these tests
 * pin each one to a hand-worked number so a wrong coefficient or a wrong sign cannot reach a screen.
 */
class WearModelTest {

    private val zone = ZoneId.of("Asia/Kolkata")
    private val day0 = LocalDate.of(2026, 12, 11).atStartOfDay(zone).toInstant().toEpochMilli()
    private val minute = 60_000L

    private fun sample(
        ts: Long,
        level: Int,
        counterUah: Long = 1_000_000,
        currentUa: Int = 1_500_000,
        voltageMv: Int = 4050,
        tempC: Double = 25.0,
        plugged: Int = 1,
    ) = Sample(
        ts = ts,
        level = level,
        counterUah = counterUah,
        currentUa = currentUa,
        voltageMv = voltageMv,
        tempC = tempC,
        plugged = plugged,
        screenOn = false,
        uptimeMs = ts,
        elapsedMs = ts,
    )

    /** A charge from [startLevel] to [endLevel], one sample a minute, counter tracking the level. */
    private fun session(
        startTs: Long,
        startLevel: Int,
        endLevel: Int,
        mahPerPct: Double = 41.0,
        counterKnown: Boolean = true,
        tempC: Double = 25.0,
        topVoltageMv: Int = 4050,
    ): ChargeSession {
        val steps = (endLevel - startLevel).coerceAtLeast(1)
        val curve = (0..(endLevel - startLevel)).map { i ->
            val counter = if (counterKnown) 1_000_000L + (i * mahPerPct * 1000).toLong() else -1L
            val voltage = if (topVoltageMv <= 0) 0 else 3700 + (topVoltageMv - 3700) * i / steps
            sample(
                ts = startTs + i * minute,
                level = startLevel + i,
                counterUah = counter,
                voltageMv = voltage,
                tempC = tempC,
            )
        }
        val added = if (counterKnown) curve.last().counterUah - curve.first().counterUah else 0L
        return ChargeSession(
            startTs = startTs,
            endTs = curve.last().ts,
            startLevel = startLevel,
            endLevel = endLevel,
            addedUah = added.coerceAtLeast(0L),
            peakW = 6.0,
            curve = curve,
        )
    }

    // --- temperature term -------------------------------------------------------------

    @Test
    fun `temperature acceleration is one at the reference temperature`() {
        assertEquals(1.0, WearModel.temperatureAcceleration(25.0)!!, 1e-9)
    }

    @Test
    fun `temperature acceleration follows the arrhenius curve`() {
        // 30 kJ/mol: 35 C ages about 1.48x as fast as 25 C, 15 C about 0.66x.
        assertEquals(1.481, WearModel.temperatureAcceleration(35.0)!!, 0.005)
        assertEquals(0.657, WearModel.temperatureAcceleration(15.0)!!, 0.005)
        assertTrue(WearModel.temperatureAcceleration(45.0)!! > WearModel.temperatureAcceleration(35.0)!!)
    }

    @Test
    fun `temperature acceleration is null when the phone reported no temperature`() {
        assertNull(WearModel.temperatureAcceleration(null))
        assertNull(WearModel.temperatureAcceleration(Double.NaN))
        assertNull(WearModel.temperatureAcceleration(Double.POSITIVE_INFINITY))
    }

    @Test
    fun `temperatures outside a pack range are clamped to the model's limits`() {
        assertEquals(
            WearModel.temperatureAcceleration(60.0)!!,
            WearModel.temperatureAcceleration(85.0)!!,
            1e-9,
        )
        assertEquals(
            WearModel.temperatureAcceleration(5.0)!!,
            WearModel.temperatureAcceleration(-20.0)!!,
            1e-9,
        )
    }

    // --- voltage term -----------------------------------------------------------------

    @Test
    fun `voltage below the knee adds no stress`() {
        assertEquals(1.0, WearModel.voltageStress(4050.0)!!, 1e-9)
        assertEquals(1.0, WearModel.voltageStress(3900.0)!!, 1e-9)
    }

    @Test
    fun `voltage above the knee adds stress per hundred millivolts`() {
        assertEquals(1.18, WearModel.voltageStress(4150.0)!!, 1e-9)
        assertEquals(1.36, WearModel.voltageStress(4250.0)!!, 1e-9)
    }

    @Test
    fun `voltage stress is null when no voltage was reported`() {
        assertNull(WearModel.voltageStress(null))
        assertNull(WearModel.voltageStress(0.0))
        assertNull(WearModel.voltageStress(Double.NaN))
    }

    // --- session terms ----------------------------------------------------------------

    @Test
    fun `charge temperature is the mean of the samples the phone reported`() {
        val curve = listOf(
            sample(0, 40, tempC = 30.0),
            sample(minute, 45, tempC = 34.0),
            sample(2 * minute, 50, tempC = Double.NaN),
            sample(3 * minute, 55, tempC = 0.0),
        )
        val built = ChargeSession(0, 3 * minute, 40, 55, 4_100_000, null, curve)
        assertEquals(32.0, WearModel.chargeTemperature(built)!!, 1e-9)
    }

    @Test
    fun `charge temperature is null when every sample is missing`() {
        val curve = listOf(sample(0, 40, tempC = Double.NaN), sample(minute, 45, tempC = Double.NaN))
        val built = ChargeSession(0, minute, 40, 45, 0, null, curve)
        assertNull(WearModel.chargeTemperature(built))
    }

    @Test
    fun `top voltage is the highest reading and ignores an unmeasured zero`() {
        val curve = listOf(
            sample(0, 40, voltageMv = 0),
            sample(minute, 45, voltageMv = 3980),
            sample(2 * minute, 50, voltageMv = 4110),
        )
        val built = ChargeSession(0, 2 * minute, 40, 50, 4_100_000, null, curve)
        assertEquals(4110.0, WearModel.topVoltage(built)!!, 1e-9)
        val silent = ChargeSession(0, minute, 40, 45, 0, null, listOf(sample(0, 40, voltageMv = 0)))
        assertNull(WearModel.topVoltage(silent))
    }

    @Test
    fun `wear per session multiplies depth, voltage stress and heat`() {
        val wear = WearModel.wearOf(session(0, 40, 80, tempC = 30.0, topVoltageMv = 4100))!!
        // depth 0.40 x stress 1.09 x heat 1.221 = 0.532 cycles
        assertEquals(0.40, wear.depth, 1e-9)
        assertEquals(4100.0, wear.topVoltageMv, 1e-9)
        assertEquals(30.0, wear.tempC, 1e-9)
        assertEquals(0.532, wear.cycles, 0.001)
    }

    @Test
    fun `wear per session is null when the phone measured no voltage or temperature`() {
        assertNull(WearModel.wearOf(session(0, 40, 80, topVoltageMv = 0)))
        assertNull(WearModel.wearOf(session(0, 40, 80, tempC = Double.NaN)))
    }

    @Test
    fun `wear per session is null when the level did not move`() {
        assertNull(WearModel.wearOf(session(0, 60, 60)))
    }

    // --- the scatter ------------------------------------------------------------------

    @Test
    fun `every session becomes a dot and nothing is dropped`() {
        val sessions = listOf(
            session(0, 40, 80, mahPerPct = 41.0),
            session(10 * minute, 40, 80, mahPerPct = 41.2),
            session(20 * minute, 40, 80, mahPerPct = 40.8),
            session(30 * minute, 40, 80, mahPerPct = 60.0),          // noisy outlier
            session(40 * minute, 40, 45, mahPerPct = 41.0),          // too short
            session(50 * minute, 40, 80, counterKnown = false),      // no counter
        )
        val plot = WearModel.scatter(sessions)
        assertEquals(6, plot.points.size)
        assertEquals(6, plot.total)
        assertEquals(3, plot.measured)
        assertEquals(2, plot.rejected)
        assertEquals(1, plot.unplottable)
        assertEquals(SessionVerdict.NOISY, plot.points[3].verdict)
        assertEquals(SessionVerdict.TOO_SHORT, plot.points[4].verdict)
        assertEquals(SessionVerdict.NO_COUNTER, plot.points[5].verdict)
        assertNull(plot.points[5].mah)
        assertEquals(4110.0, plot.medianMah!!, 1.0)
    }

    @Test
    fun `rejected dots keep the capacity their own charge implies`() {
        val short = session(0, 40, 45, mahPerPct = 41.0)
        val plot = WearModel.scatter(listOf(short))
        assertEquals(1, plot.points.size)
        assertEquals(SessionVerdict.TOO_SHORT, plot.points.first().verdict)
        assertTrue(plot.points.first().mah!! > 3_000)
        assertTrue(plot.hasDots)
    }

    @Test
    fun `an empty history draws no dots and states no median`() {
        val plot = WearModel.scatter(emptyList())
        assertTrue(plot.points.isEmpty())
        assertEquals(0, plot.total)
        assertEquals(0, plot.measured)
        assertEquals(0, plot.rejected)
        assertNull(plot.medianMah)
        assertTrue(!plot.hasDots)
    }

    @Test
    fun `the scatter keeps the newest sessions up to its cap`() {
        val sessions = (0 until 5).map { session(it * 10 * minute, 40, 80) }
        val plot = WearModel.scatter(sessions, maxPoints = 2)
        assertEquals(2, plot.points.size)
        assertEquals(5, plot.total)
        assertEquals(sessions.last().startTs, plot.points.last().ts)
    }

    // --- efficiency -------------------------------------------------------------------

    @Test
    fun `efficiency is a hundred percent per cycle at the knee and at reference heat`() {
        val score = WearModel.efficiency(listOf(session(0, 40, 80, tempC = 25.0, topVoltageMv = 4050)))!!
        assertEquals(100.0, score.percentPerCycle, 1e-6)
        assertEquals(1, score.sessions)
    }

    @Test
    fun `a hot charge gains less level per cycle of wear`() {
        val cool = WearModel.efficiency(listOf(session(0, 40, 80, tempC = 25.0)))!!
        val hot = WearModel.efficiency(listOf(session(0, 40, 80, tempC = 40.0)))!!
        assertTrue(hot.percentPerCycle < cool.percentPerCycle)
        assertEquals(1.481, cool.percentPerCycle / WearModel.efficiency(
            listOf(session(0, 40, 80, tempC = 35.0)),
        )!!.percentPerCycle, 0.01)
    }

    @Test
    fun `efficiency sums every charge that measured both terms`() {
        val score = WearModel.efficiency(
            listOf(
                session(0, 20, 70, tempC = 25.0),
                session(10 * minute, 30, 90, tempC = 25.0),
                session(20 * minute, 50, 55, tempC = 25.0),      // level moved, still measurable
                session(30 * minute, 40, 80, tempC = Double.NaN), // no temperature: left out
            ),
        )!!
        assertEquals(3, score.sessions)
        assertEquals(100.0, score.percentPerCycle, 1e-6)
    }

    @Test
    fun `efficiency is null when nothing measured both terms`() {
        assertNull(WearModel.efficiency(emptyList()))
        assertNull(WearModel.efficiency(listOf(session(0, 40, 80, tempC = Double.NaN))))
    }

    @Test
    fun `wear per charge is the median of the measured charges`() {
        val wear = WearModel.wearPerCharge(
            listOf(
                session(0, 40, 60, tempC = 25.0),  // 0.20 cycles
                session(10 * minute, 40, 80, tempC = 25.0), // 0.40
                session(20 * minute, 40, 90, tempC = 25.0), // 0.50
            ),
        )!!
        assertEquals(0.40, wear.cycles, 1e-6)
        assertEquals(3, wear.sessions)
    }

    // --- daily wear -------------------------------------------------------------------

    @Test
    fun `daily wear sums each local day and leaves quiet days empty`() {
        val sessions = listOf(
            session(day0 + 9 * 60 * minute, 40, 80, tempC = 25.0),   // today, 0.40
            session(day0 + 14 * 60 * minute, 40, 60, tempC = 25.0),  // today, 0.20
            session(day0 - 2 * 24 * 60 * minute, 40, 80, tempC = 25.0), // two days back, 0.40
            session(day0 - 30 * 24 * 60 * minute, 40, 80, tempC = 25.0), // outside the window
        )
        val days = WearModel.dailyWear(sessions, day0 + 20 * 60 * minute, days = 14, zone = zone)
        assertEquals(14, days.size)
        assertEquals(LocalDate.of(2026, 11, 28), days.first().day)
        assertEquals(LocalDate.of(2026, 12, 11), days.last().day)
        assertEquals(0.60, days.last().cycles!!, 1e-6)
        assertEquals(0.40, days[11].cycles!!, 1e-6)
        assertNull(days[12].cycles)
        assertNull(days[0].cycles)
    }

    @Test
    fun `daily wear is all empty when no charge measured voltage and temperature`() {
        val days = WearModel.dailyWear(
            listOf(session(day0, 40, 80, tempC = Double.NaN)),
            day0,
            days = 7,
            zone = zone,
        )
        assertEquals(7, days.size)
        assertTrue(days.all { it.cycles == null })
    }

    // --- monthly advice ---------------------------------------------------------------

    @Test
    fun `advice is done when a full charge started below fifteen percent this month`() {
        val sessions = listOf(
            session(day0 - 6 * 24 * 60 * minute, 9, 100),
            session(day0 - 20 * 24 * 60 * minute, 40, 80),
        )
        val advice = WearModel.advice(sessions, day0)
        assertEquals(AdviceState.DONE, advice.state)
        assertEquals(6L, advice.daysSince)
        assertEquals(day0 - 6 * 24 * 60 * minute, advice.lastFullTs)
    }

    @Test
    fun `advice is needed when a month of history has no full charge from below fifteen`() {
        val sessions = listOf(
            session(day0 - 40 * 24 * 60 * minute, 40, 80),
            session(day0 - 5 * 24 * 60 * minute, 20, 90),   // started too high to count
            session(day0 - 3 * 24 * 60 * minute, 9, 80),    // stopped too early to count
        )
        val advice = WearModel.advice(sessions, day0)
        assertEquals(AdviceState.NEEDED, advice.state)
        assertEquals(40L, advice.daysOfHistory)
        assertNull(advice.lastFullTs)
    }

    @Test
    fun `advice is not measured until a month of history exists`() {
        val sessions = listOf(session(day0 - 4 * 24 * 60 * minute, 40, 80))
        val advice = WearModel.advice(sessions, day0)
        assertEquals(AdviceState.NOT_MEASURED, advice.state)
        assertEquals(4L, advice.daysOfHistory)
        assertNull(WearModel.advice(emptyList(), day0).daysOfHistory)
    }

    @Test
    fun `advice counts the fifteen and ninety five boundaries`() {
        val atBoundary = WearModel.advice(
            listOf(session(day0 - 2 * 24 * 60 * minute, 15, 95)),
            day0,
        )
        assertEquals(AdviceState.DONE, atBoundary.state)
        val justInside = WearModel.advice(
            listOf(session(day0 - 2 * 24 * 60 * minute, 16, 100)),
            day0,
        )
        assertEquals(AdviceState.NOT_MEASURED, justInside.state)
    }

    @Test
    fun `a full charge older than the window still dates the last one`() {
        val sessions = listOf(
            session(day0 - 70 * 24 * 60 * minute, 40, 80),
            session(day0 - 50 * 24 * 60 * minute, 10, 100),
        )
        val advice = WearModel.advice(sessions, day0)
        assertEquals(AdviceState.NEEDED, advice.state)
        assertEquals(50L, advice.daysSince)
        assertEquals(day0 - 50 * 24 * 60 * minute, advice.lastFullTs)
    }

    // --- 100% before full -------------------------------------------------------------

    @Test
    fun `top off is detected when the counter keeps rising after a hundred percent`() {
        val curve = listOf(
            sample(0, 95, counterUah = 3_000_000, currentUa = 0),
            sample(minute, 100, counterUah = 3_100_000, currentUa = 0),
            sample(10 * minute, 100, counterUah = 3_180_000, currentUa = 300_000),
            sample(18 * minute, 100, counterUah = 3_250_000, currentUa = 200_000),
        )
        val report = WearModel.topOff(listOf(ChargeSession(0, 18 * minute, 95, 100, 250_000, null, curve)), 4_100.0)
        assertEquals(TopOffState.DETECTED, report.state)
        assertEquals(1, report.fullCharges)
        assertEquals(1, report.keptCharging)
        assertEquals(17L, report.longestExtraMin)
    }

    @Test
    fun `top off is not seen when the pack stops taking charge at a hundred percent`() {
        val curve = listOf(
            sample(0, 95, counterUah = 3_000_000, currentUa = 0),
            sample(minute, 100, counterUah = 3_100_000, currentUa = 0),
            sample(6 * minute, 100, counterUah = 3_100_000, currentUa = 0),
            sample(12 * minute, 100, counterUah = 3_100_000, currentUa = 0),
        )
        val report = WearModel.topOff(listOf(ChargeSession(0, 12 * minute, 95, 100, 100_000, null, curve)), 4_100.0)
        assertEquals(TopOffState.NOT_SEEN, report.state)
        assertEquals(1, report.fullCharges)
        assertEquals(0, report.keptCharging)
        assertNull(report.longestExtraMin)
    }

    @Test
    fun `top off counts a counter rise even without a current reading`() {
        val curve = listOf(
            sample(0, 100, counterUah = 3_100_000, currentUa = 0),
            sample(9 * minute, 100, counterUah = 3_160_000, currentUa = 0),
        )
        val report = WearModel.topOff(listOf(ChargeSession(0, 9 * minute, 100, 100, 60_000, null, curve)), 4_100.0)
        assertEquals(TopOffState.DETECTED, report.state)
        assertEquals(9L, report.longestExtraMin)
    }

    @Test
    fun `top off is not measured without a charge that reached a hundred percent`() {
        val sessions = listOf(session(0, 20, 80), session(10 * minute, 30, 90))
        assertEquals(TopOffState.NOT_MEASURED, WearModel.topOff(sessions, 4_100.0).state)
        assertEquals(TopOffState.NOT_MEASURED, WearModel.topOff(emptyList(), null).state)
    }

    @Test
    fun `top off is not measured when the samples carried neither counter nor current`() {
        val curve = listOf(
            sample(0, 95, counterUah = -1, currentUa = 0),
            sample(minute, 100, counterUah = -1, currentUa = 0),
            sample(9 * minute, 100, counterUah = -1, currentUa = 0),
        )
        val report = WearModel.topOff(listOf(ChargeSession(0, 9 * minute, 95, 100, 0, null, curve)), null)
        assertEquals(TopOffState.NOT_MEASURED, report.state)
        assertEquals(1, report.fullCharges)
    }

    // --- the assembled report ---------------------------------------------------------

    @Test
    fun `the report assembles every card from the same sessions`() {
        val samples = mutableListOf<Sample>()
        var ts = day0 - 3 * 24 * 60 * minute
        var level = 10
        while (level <= 100) {
            samples += sample(ts, level, counterUah = 1_000_000L + ((level - 10) * 41_000L), tempC = 28.0)
            ts += minute
            level++
        }
        ts += 30 * minute
        level = 100
        while (level >= 20) {
            samples += sample(ts, level, counterUah = -1, currentUa = -400_000, plugged = 0, tempC = 28.0)
            ts += minute
            level--
        }
        val sessions = Estimates.sessions(samples)
        val report = WearModel.report(sessions, day0, zone)
        assertNotNull(report.scatter.points)
        assertNotNull(report.efficiency)
        assertNotNull(report.wearPerCharge)
        assertEquals(14, report.dailyWear.size)
        assertEquals(AdviceState.DONE, report.advice.state)
        assertTrue(report.efficiency!!.percentPerCycle > 50)
        assertTrue(report.wearPerCharge!!.cycles > 0.5)
    }

    @Test
    fun `an empty history reports nothing measured rather than a zero`() {
        val report = WearModel.report(emptyList(), day0, zone)
        assertTrue(report.scatter.points.isEmpty())
        assertNull(report.efficiency)
        assertNull(report.wearPerCharge)
        assertTrue(report.dailyWear.all { it.cycles == null })
        assertEquals(AdviceState.NOT_MEASURED, report.advice.state)
        assertEquals(TopOffState.NOT_MEASURED, report.topOff.state)
    }
}
