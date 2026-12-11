package com.joyalgeorge.watt.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The learned curve: per-band rates, the taper near full, and the honest fallbacks when a band or a
 * charger has never been measured.
 */
class ChargeCurveTest {

    private val minute = 60_000L

    /** A curve point at [minutes] into the session, with a measured 4 V and the given watts. */
    private fun point(minutes: Double, level: Int, watts: Double = 10.0, kind: Int = 1): Sample {
        val currentUa = if (watts <= 0.0) 0 else -(watts * 1_000_000 / 4.0).toInt()
        val voltageMv = if (watts <= 0.0) 0 else 4_000
        return Sample((minutes * 60_000).toLong(), level, -1, currentUa, voltageMv, 30.0, kind, false, 0, 0)
    }

    private fun session(curve: List<Sample>, startTs: Long = 0): ChargeSession {
        val first = curve.first()
        val last = curve.last()
        return ChargeSession(
            startTs = startTs + first.ts,
            endTs = startTs + last.ts,
            startLevel = first.level,
            endLevel = last.level,
            addedUah = 0,
            peakW = curve.mapNotNull { it.powerW }.maxOrNull(),
            curve = curve,
        )
    }

    /** A session climbing at [pctPerMin] from [fromLevel] to [toLevel]. */
    private fun climb(fromLevel: Int, toLevel: Int, pctPerMin: Double, startMinutes: Double = 0.0, watts: Double = 10.0): ChargeSession {
        val curve = mutableListOf<Sample>()
        var level = fromLevel
        var minutes = startMinutes
        while (level <= toLevel) {
            curve += point(minutes, level, watts)
            level += 1
            minutes += 1.0 / pctPerMin
        }
        return session(curve)
    }

    @Test
    fun `a steady charge gives one rate in every band it covered`() {
        val sessions = listOf(climb(0, 100, 1.0))
        val rates = ChargeCurve.bandRates(sessions)
        assertEquals(10, rates.size)
        rates.forEach { assertEquals(1.0, it!!, 0.001) }
    }

    @Test
    fun `bands above the measured range are null`() {
        val rates = ChargeCurve.bandRates(listOf(climb(0, 35, 1.0)))
        assertTrue(rates[0] != null)
        assertTrue(rates[3] != null)
        assertNull(rates[4])
        assertNull(rates[9])
    }

    @Test
    fun `time to full integrates the measured bands`() {
        val estimate = ChargeCurve.minutesToFull(listOf(climb(0, 100, 1.0)), 0)!!
        assertEquals(100.0, estimate.minutes, 0.5)
        assertEquals(10, estimate.buckets)
        assertEquals(CurveSource.THIS_CHARGER, estimate.source)
    }

    @Test
    fun `the taper near full is not averaged away`() {
        val slowTop = mutableListOf<Sample>()
        var level = 0
        var minutes = 0.0
        while (level <= 80) {
            slowTop += point(minutes, level, 18.0)
            level += 1
            minutes += 1.0
        }
        while (level <= 100) {
            slowTop += point(minutes, level, 6.0)
            level += 1
            minutes += 2.0
        }
        val estimate = ChargeCurve.minutesToFull(listOf(session(slowTop)), 50)!!
        // 30 minutes to 80%, then 40 minutes for the tapered 20%.
        assertEquals(70.0, estimate.minutes, 0.5)
    }

    @Test
    fun `a band with no measurement falls back to the measured overall rate`() {
        val estimate = ChargeCurve.minutesToFull(listOf(climb(0, 30, 1.0)), 0)!!
        assertEquals(100.0, estimate.minutes, 0.5)
        assertEquals(CurveSource.OVERALL_RATE, estimate.source)
    }

    @Test
    fun `another charger is used only when this one has no measurement, and says so`() {
        val fast = climb(0, 100, 1.0, watts = 20.0)
        val key = ChargerKey(kind = 1, powerBucket = ChargerKey.bucketOf(4.0))
        val estimate = ChargeCurve.minutesToFull(listOf(fast), 0, key)!!
        assertEquals(CurveSource.ANY_CHARGER, estimate.source)
        assertEquals(100.0, estimate.minutes, 0.5)
    }

    @Test
    fun `this charger is preferred when it has been measured`() {
        val slow = climb(0, 100, 0.5, watts = 5.0)
        val fast = climb(0, 100, 1.0, startMinutes = 1000.0, watts = 20.0)
        val key = ChargerKey(kind = 1, powerBucket = ChargerKey.bucketOf(5.0))
        val estimate = ChargeCurve.minutesToFull(listOf(slow, fast), 0, key)!!
        assertEquals(CurveSource.THIS_CHARGER, estimate.source)
        assertEquals(200.0, estimate.minutes, 1.0)
    }

    @Test
    fun `nothing measured means no estimate`() {
        assertNull(ChargeCurve.minutesToFull(emptyList(), 50))
        assertNull(ChargeCurve.bandRates(emptyList()).first())
        assertNull(ChargeCurve.overallRate(emptyList()))
    }

    @Test
    fun `a full battery needs no time`() {
        val estimate = ChargeCurve.minutesToFull(listOf(climb(0, 100, 1.0)), 100)!!
        assertEquals(0.0, estimate.minutes, 0.0)
        assertEquals(0, estimate.buckets)
    }

    @Test
    fun `a level below zero is refused`() {
        assertNull(ChargeCurve.minutesToFull(listOf(climb(0, 100, 1.0)), -1))
    }

    @Test
    fun `the last band alone is enough near full`() {
        val estimate = ChargeCurve.minutesToFull(listOf(climb(0, 100, 1.0)), 97)!!
        assertEquals(1, estimate.buckets)
        assertEquals(3.0, estimate.minutes, 0.5)
    }

    @Test
    fun `flat and falling samples are not rates`() {
        val curve = listOf(point(0.0, 60, 10.0), point(10.0, 60, 10.0), point(20.0, 58, 10.0), point(30.0, 57, 10.0))
        assertNull(ChargeCurve.overallRate(listOf(session(curve))))
    }

    @Test
    fun `intervals longer than an hour are not rates`() {
        val curve = listOf(point(0.0, 40, 10.0), point(90.0, 60, 10.0))
        assertNull(ChargeCurve.overallRate(listOf(session(curve))))
    }

    @Test
    fun `a charger key buckets measured power in five watt steps`() {
        assertEquals(0, ChargerKey.bucketOf(null))
        assertEquals(0, ChargerKey.bucketOf(0.0))
        assertEquals(1, ChargerKey.bucketOf(4.0))
        assertEquals(2, ChargerKey.bucketOf(9.0))
        assertEquals(4, ChargerKey.bucketOf(20.0))
    }

    @Test
    fun `a charger key allows one bucket of slack`() {
        val key = ChargerKey(kind = 1, powerBucket = 3)
        assertTrue(key.matches(ChargerKey(1, 3)))
        assertTrue(key.matches(ChargerKey(1, 4)))
        assertTrue(key.matches(ChargerKey(1, 2)))
        assertTrue(!key.matches(ChargerKey(1, 5)))
        assertTrue(!key.matches(ChargerKey(2, 3)))
        assertTrue(!key.matches(null))
    }

    @Test
    fun `a session's charger comes from its own peak`() {
        val key = climb(0, 20, 1.0, watts = 18.0).charger!!
        assertEquals(1, key.kind)
        assertEquals(ChargerKey.bucketOf(18.0), key.powerBucket)
    }

    @Test
    fun `a session with no measured power has no charger`() {
        val curve = listOf(
            Sample(0, 40, -1, 0, 0, 30.0, 1, false, 0, 0),
            Sample(minute, 41, -1, 0, 0, 30.0, 1, false, 0, 0),
        )
        assertNull(session(curve).charger)
    }
}
