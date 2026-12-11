package com.joyalgeorge.watt.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The three defects from the audit: full-charge counting, the unread Units setting, and sampling. */
class DefectsTest {

    private fun session(startTs: Long, startLevel: Int, endLevel: Int, addedMah: Long = 2_000) = ChargeSession(
        startTs = startTs,
        endTs = startTs + 3_600_000L,
        startLevel = startLevel,
        endLevel = endLevel,
        addedUah = addedMah * 1000,
        peakW = 18.0,
        curve = emptyList(),
    )

    private val now = 1_000L * 24 * 3_600_000L
    private val day = 24L * 3_600_000L

    @Test
    fun aSeventyPercentGainThatStopsAtEightyFiveIsNotAFullCharge() {
        // The old rule was `gainedPct >= 70`, so this 10 to 85 top-up counted as a full charge.
        val topUp = session(now - day, 10, 85)
        assertTrue(topUp.gainedPct >= 70)
        assertFalse(topUp.reachedFull)
        assertEquals(0, Estimates.fullCharges(listOf(topUp), now - 30 * day))
    }

    @Test
    fun aChargeThatReachesTheTopCountsOnce() {
        val full = session(now - day, 20, 97)
        val other = session(now - 2 * day, 5, 100)
        assertEquals(2, Estimates.fullCharges(listOf(full, other), now - 30 * day))
    }

    @Test
    fun chargesOlderThanTheWindowAreExcluded() {
        val old = session(now - 40 * day, 10, 100)
        val recent = session(now - day, 10, 100)
        assertEquals(1, Estimates.fullCharges(listOf(old, recent), now - 30 * day))
    }

    @Test
    fun onlySessionsWithAMeasuredDeltaCountAsCapacitySessions() {
        val measured = session(now - day, 20, 80, addedMah = 2_400)
        val noCounter = session(now - 2 * day, 20, 80, addedMah = 0)
        assertEquals(1, Estimates.capacitySessions(listOf(measured, noCounter)))
    }

    @Test
    fun chargeFiguresFollowTheUnitsSetting() {
        assertEquals("2,760 mAh", Format.charge(2_760.0, 4_182.0, Units.MILLIAMP))
        assertEquals("66% of pack", Format.charge(2_760.0, 4_182.0, Units.PERCENT))
        assertNull(Format.charge(2_760.0, null, Units.PERCENT))
    }

    @Test
    fun capacityAgainstDesignFollowsTheUnitsSetting() {
        assertEquals("4,182 mAh of 4,355 mAh design", Format.capacityAgainstDesign(4_182.0, 4_355.0, Units.MILLIAMP))
        assertEquals("96% of design", Format.capacityAgainstDesign(4_182.0, 4_355.0, Units.PERCENT))
    }

    @Test
    fun energyTotalFollowsTheUnitsSetting() {
        assertEquals("61.2" to "Ah", Format.energyTotal(61.2, 1_490, Units.MILLIAMP))
        assertEquals("1,490" to "%", Format.energyTotal(61.2, 1_490, Units.PERCENT))
    }

    private fun sample(ts: Long, level: Int = 50, plugged: Int = 0, screenOn: Boolean = false) =
        Sample(ts, level, 0, 0, 0, 30.0, plugged, screenOn, ts, ts)

    @Test
    fun theFirstSampleIsAlwaysStored() {
        assertTrue(SamplingPolicy.shouldPersist(null, sample(0), 0))
    }

    @Test
    fun anUnchangedReadingWaitsForTheCadence() {
        val previous = sample(0)
        assertFalse(SamplingPolicy.shouldPersist(previous, sample(10_000), 0))
        assertTrue(SamplingPolicy.shouldPersist(previous, sample(SamplingPolicy.DISCHARGING_INTERVAL_MS), 0))
    }

    @Test
    fun aPlugOrScreenOrLevelChangeIsStoredImmediately() {
        val previous = sample(0, plugged = 0, screenOn = false)
        assertTrue(SamplingPolicy.shouldPersist(previous, sample(1_000, plugged = 1, screenOn = false), 0))
        assertTrue(SamplingPolicy.shouldPersist(previous, sample(1_000, plugged = 0, screenOn = true), 0))
        assertTrue(SamplingPolicy.shouldPersist(previous, sample(1_000, level = 51), 0))
    }

    @Test
    fun chargingIsSampledMoreOftenThanDischarging() {
        assertTrue(SamplingPolicy.intervalFor(true) < SamplingPolicy.intervalFor(false))
        assertTrue(SamplingPolicy.CHARGING_INTERVAL_MS in 15_000..30_000)
        assertTrue(SamplingPolicy.DISCHARGING_INTERVAL_MS in 15_000..30_000)
    }

    @Test
    fun aSpikeIsNotStoredAsCurrent() {
        val spike = SamplingPolicy.sanitizedCurrentUa(rawUa = 30_000_000, plugged = true, factor = 1.0, sign = 1)
        assertEquals(0, spike)
    }

    @Test
    fun anUncalibratedPhoneStoresNoCurrentRatherThanAGuess() {
        assertEquals(0, SamplingPolicy.sanitizedCurrentUa(1_500_000, true, factor = 0.0, sign = 0))
    }

    @Test
    fun aCalibratedReadingIsStoredWithItsSign() {
        // A phone reporting milliamps with the discharging sign flipped.
        val stored = SamplingPolicy.sanitizedCurrentUa(rawUa = -1_860, plugged = false, factor = 1_000.0, sign = -1)
        assertEquals(1_860_000, stored)
    }

    private fun capacitySession(ts: Long, startLevel: Int, endLevel: Int, addedMah: Long) = ChargeSession(
        startTs = ts,
        endTs = ts + 3_600_000L,
        startLevel = startLevel,
        endLevel = endLevel,
        addedUah = addedMah * 1000,
        peakW = 18.0,
        curve = emptyList(),
    )

    @Test
    fun everySessionGetsADotAndShortOnesAreGrey() {
        val good = capacitySession(now - day, 20, 80, 2_400)
        val short = capacitySession(now - 2 * day, 60, 65, 200)
        val points = Estimates.capacityPoints(listOf(good, short))
        assertEquals(2, points.size)
        // Oldest first, so the short session from two days ago comes first.
        assertTrue(points[0].rejected)
        assertNull(points[0].mah)
        assertFalse(points[1].rejected)
        assertEquals(4_000.0, points[1].mah!!, 1.0)
    }

    @Test
    fun efficiencyIsPercentChargedOverWearPaid() {
        val capacity = 4_000.0
        // Half a pack in for half a cycle: nothing lost, 100%.
        val clean = listOf(capacitySession(now - day, 25, 75, 2_000))
        assertEquals(100.0, Estimates.efficiencyPct(clean, now - 30 * day, capacity)!!, 0.5)
        // A quarter of a pack in for half a cycle: half the charge went elsewhere, 50%.
        val lossy = listOf(capacitySession(now - day, 50, 75, 2_000))
        assertEquals(50.0, Estimates.efficiencyPct(lossy, now - 30 * day, capacity)!!, 0.5)
    }

    @Test
    fun theMonthlyAdviceAsksOnlyWhenNothingWentLowToFull() {
        val lowToFull = capacitySession(now - 2 * day, 10, 100, 3_600)
        assertFalse(Estimates.wantsFullChargeFromLow(listOf(lowToFull), now - 30 * day))
        val midRange = capacitySession(now - 2 * day, 40, 90, 2_000)
        assertTrue(Estimates.wantsFullChargeFromLow(listOf(midRange), now - 30 * day))
        assertTrue(Estimates.wantsFullChargeFromLow(emptyList(), now - 30 * day))
    }

    @Test
    fun theEarlyHundredWarningNeedsCurrentStillFlowing() {
        assertTrue(Estimates.topOffInProgress(100, 420.0, plugged = true))
        assertFalse(Estimates.topOffInProgress(99, 420.0, plugged = true))
        assertFalse(Estimates.topOffInProgress(100, 420.0, plugged = false))
        assertFalse(Estimates.topOffInProgress(100, 120.0, plugged = true))
        assertFalse(Estimates.topOffInProgress(null, 420.0, plugged = true))
    }
}
