package com.joyalgeorge.watt.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The confidence rule and the partial-set count, tested without a device: these two decide what
 * every page is allowed to claim about its own figures.
 */
class ConfidenceTest {

    @Test
    fun `no measurement means no confidence to show`() {
        assertNull(EstimateConfidence.of(samples = 0, spreadPct = null, basis = "nothing"))
    }

    @Test
    fun `one reading is low confidence`() {
        val confidence = EstimateConfidence.of(samples = 1, spreadPct = null, basis = "1 charge")!!
        assertEquals(Confidence.LOW, confidence.level)
        assertEquals("low confidence", confidence.label)
    }

    @Test
    fun `three readings are medium confidence`() {
        val confidence = EstimateConfidence.of(samples = 3, spreadPct = null, basis = "3 charges")!!
        assertEquals(Confidence.MEDIUM, confidence.level)
    }

    @Test
    fun `eight tight readings are high confidence`() {
        val confidence = EstimateConfidence.of(samples = 8, spreadPct = 6.0, basis = "8 charges")!!
        assertEquals(Confidence.HIGH, confidence.level)
    }

    @Test
    fun `a wide spread keeps a long history out of high`() {
        val confidence = EstimateConfidence.of(samples = 20, spreadPct = 41.0, basis = "20 charges")!!
        assertEquals(Confidence.MEDIUM, confidence.level)
        assertEquals(41.0, confidence.spreadPct!!, 0.001)
    }

    @Test
    fun `demoting drops one level and stops at low`() {
        assertEquals(
            Confidence.MEDIUM,
            EstimateConfidence(Confidence.HIGH, null, "b").demoted().level,
        )
        assertEquals(Confidence.LOW, EstimateConfidence(Confidence.MEDIUM, null, "b").demoted().level)
        assertEquals(Confidence.LOW, EstimateConfidence(Confidence.LOW, null, "b").demoted().level)
    }

    @Test
    fun `time left confidence counts the readings behind the rate`() {
        val rates = DrainRates(
            screenOn = 10.0,
            screenOff = 1.0,
            overall = 8.0,
            hoursObserved = 6.0,
            relativeSpread = 0.08,
            intervals = 9,
        )
        val confidence = Estimates.timeLeftConfidence(rates)!!
        assertEquals(Confidence.HIGH, confidence.level)
        assertEquals(8.0, confidence.spreadPct!!, 0.001)
        assertEquals("9 readings over 6.0 h", confidence.basis)
    }

    @Test
    fun `time left has no confidence without a rate`() {
        val rates = DrainRates(null, null, null, 0.0, null)
        assertNull(Estimates.timeLeftConfidence(rates))
    }

    @Test
    fun `a drain rate carries its own intervals`() {
        val on = Estimates.drainConfidence(rate = 9.4, intervals = 1, spread = null, hours = 0.4)!!
        assertEquals(Confidence.LOW, on.level)
        assertEquals("1 readings over 24 min", on.basis)
        assertNull(Estimates.drainConfidence(rate = null, intervals = 0, spread = null, hours = 0.0))
    }

    @Test
    fun `years to eighty needs five cycles of history`() {
        assertNull(Estimates.yearsConfidence(cyclesUsed = 4.9, capacityErrorPct = 3.0))
        val confidence = Estimates.yearsConfidence(cyclesUsed = 12.0, capacityErrorPct = 4.0)!!
        assertEquals(Confidence.HIGH, confidence.level)
        assertEquals("12 cycles of history", confidence.basis)
    }

    @Test
    fun `time to full is high only from charges on this charger`() {
        val own = CurveEstimate(60.0, buckets = 4, sessions = 9, source = CurveSource.THIS_CHARGER)
        val borrowed = own.copy(source = CurveSource.ANY_CHARGER)
        val single = own.copy(sessions = 1, source = CurveSource.OVERALL_RATE)

        assertEquals(Confidence.HIGH, ChargeCurve.confidence(own)!!.level)
        assertEquals(Confidence.MEDIUM, ChargeCurve.confidence(borrowed)!!.level)
        assertEquals(Confidence.LOW, ChargeCurve.confidence(single)!!.level)
        assertTrue(ChargeCurve.confidence(borrowed)!!.basis.contains("other chargers"))
    }

    @Test
    fun `partial set counts what a card actually measured`() {
        val partial = PartialSet.of(listOf(12, null, 3.4))
        assertEquals(2, partial.measured)
        assertEquals(3, partial.total)
        assertTrue(partial.isPartial)
        assertEquals("2 of 3 measured", partial.count)

        assertTrue(PartialSet.of(listOf(1, 2)).isComplete)
        assertTrue(PartialSet.of(listOf(null, null)).isEmpty)
        assertTrue(PartialSet.of(emptyList()).isEmpty)
    }
}
