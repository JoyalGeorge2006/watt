package com.joyalgeorge.watt.domain.rollup

import com.joyalgeorge.watt.domain.ChargeSession
import com.joyalgeorge.watt.domain.Sample
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class RollupMathTest {

    private val zone: ZoneId = ZoneId.of("Asia/Kolkata")

    private fun at(local: String): Long =
        LocalDateTime.parse(local).atZone(zone).toInstant().toEpochMilli()

    private fun sample(
        ts: Long,
        level: Int,
        plugged: Int = 0,
        screenOn: Boolean = false,
        counterUah: Long = -1,
        currentUa: Int = 0,
        voltageMv: Int = 0,
        uptimeMs: Long = ts,
        elapsedMs: Long = ts,
    ) = Sample(ts, level, counterUah, currentUa, voltageMv, 30.0, plugged, screenOn, uptimeMs, elapsedMs)

    @Test
    fun `a charge that runs past midnight gives each day its own half`() {
        val a = sample(at("2026-12-05T23:50"), 50, plugged = 1, counterUah = 1_000_000)
        val b = sample(at("2026-12-06T00:10"), 52, plugged = 1, counterUah = 1_041_000)
        val days = RollupMath.rollups(listOf(a, b), zone, builtAt = 0L).associateBy { it.day }

        assertEquals(2, days.size)
        assertEquals(600_000L, days.getValue("2026-12-05").chargedMs)
        assertEquals(600_000L, days.getValue("2026-12-06").chargedMs)
        assertEquals(20_500L, days.getValue("2026-12-05").energyAddedUah)
        assertEquals(20_500L, days.getValue("2026-12-06").energyAddedUah)
        assertEquals(1, days.getValue("2026-12-05").sampleCount)
        assertEquals(1, days.getValue("2026-12-06").sampleCount)
    }

    @Test
    fun `a gap longer than the measured window adds no time`() {
        val a = sample(at("2026-12-06T10:00"), 80, plugged = 1)
        val b = sample(at("2026-12-06T11:00"), 82, plugged = 1)
        val day = RollupMath.rollups(listOf(a, b), zone, 0L).single()

        assertNull(day.chargedMs)
        assertNull(day.dischargeMs)
        assertEquals(2, day.sampleCount)
    }

    @Test
    fun `screen on and off are measured separately`() {
        val a = sample(at("2026-12-06T10:00"), 90, screenOn = true)
        val b = sample(at("2026-12-06T10:10"), 89, screenOn = true)
        val c = sample(at("2026-12-06T10:20"), 88, screenOn = false)
        val d = sample(at("2026-12-06T10:30"), 87, screenOn = false)
        val day = RollupMath.rollups(listOf(a, b, c, d), zone, 0L).single()

        assertEquals(1_200_000L, day.screenOnMs)
        assertEquals(600_000L, day.screenOffMs)
        assertEquals(1_800_000L, day.dischargeMs)
        assertNull(day.chargedMs)
    }

    @Test
    fun `deep sleep is the elapsed time the cpu was not awake`() {
        val a = sample(at("2026-12-06T02:00"), 70, uptimeMs = 1_000_000, elapsedMs = 1_000_000)
        val b = sample(at("2026-12-06T02:20"), 70, uptimeMs = 1_300_000, elapsedMs = 2_200_000)
        val day = RollupMath.rollups(listOf(a, b), zone, 0L).single()

        // 20 minutes of elapsed time, 5 of them awake.
        assertEquals(900_000L, day.deepSleepMs)
    }

    @Test
    fun `peak power is the highest measured reading`() {
        val a = sample(at("2026-12-06T10:00"), 50, plugged = 1, currentUa = -2_000_000, voltageMv = 5_000)
        val b = sample(at("2026-12-06T10:10"), 52, plugged = 1, currentUa = -3_000_000, voltageMv = 5_000)
        val day = RollupMath.rollups(listOf(a, b), zone, 0L).single()

        assertEquals(15.0, day.peakW!!, 0.001)
    }

    @Test
    fun `energy is not measured when the phone reports no charge counter`() {
        val a = sample(at("2026-12-06T10:00"), 50, plugged = 1)
        val b = sample(at("2026-12-06T10:10"), 52, plugged = 1)
        val day = RollupMath.rollups(listOf(a, b), zone, 0L).single()

        assertNull(day.energyAddedUah)
        assertEquals(600_000L, day.chargedMs)
        assertNull(day.peakW)
    }

    @Test
    fun `a day with one sample has no measured durations`() {
        val day = RollupMath.rollups(listOf(sample(at("2026-12-06T10:00"), 64)), zone, 0L).single()

        assertEquals(1, day.sampleCount)
        assertEquals(64, day.minLevel!!)
        assertEquals(64, day.maxLevel!!)
        assertNull(day.chargedMs)
        assertNull(day.dischargeMs)
        assertNull(day.screenOnMs)
        assertNull(day.deepSleepMs)
    }

    @Test
    fun `days come back newest first`() {
        val days = RollupMath.rollups(
            listOf(
                sample(at("2026-12-04T10:00"), 50),
                sample(at("2026-12-06T10:00"), 50),
                sample(at("2026-12-05T10:00"), 50),
            ),
            zone,
            0L,
        )

        assertEquals(listOf("2026-12-06", "2026-12-05", "2026-12-04"), days.map { it.day })
    }

    @Test
    fun `the day key follows the phone zone`() {
        val ts = at("2026-12-06T00:10")

        assertEquals("2026-12-06", RollupMath.dayKey(ts, zone))
        assertEquals("2026-12-05", RollupMath.dayKey(ts, ZoneId.of("UTC")))
    }

    @Test
    fun `a stored segment keeps the measured curve and its cost in cycles`() {
        val start = at("2026-12-06T10:00")
        val points = listOf(
            sample(start, 40, plugged = 1, counterUah = 1_000_000, currentUa = -2_000_000, voltageMv = 5_000),
            sample(start + 600_000, 60, plugged = 1, counterUah = 1_820_000, currentUa = -2_000_000, voltageMv = 5_000),
        )
        val session = ChargeSession(start, start + 600_000, 40, 60, 820_000, 10.0, points)
        val segment = RollupMath.segments(listOf(session), capacityMah = 4_100.0, zone = zone).single()

        assertEquals(start, segment.sessionId)
        assertEquals(820_000L, segment.addedUah)
        assertEquals(10L, segment.durationMin)
        assertEquals(820_000 / 1000.0 / 4100.0, segment.cycles!!, 0.0001)
        assertEquals(2, segment.curve.size)
        assertEquals(0.0, segment.curve.first().minutes, 0.001)
        assertEquals(10.0, segment.curve.last().minutes, 0.001)
        assertEquals(10.0, segment.curve.first().watts!!, 0.001)
        assertEquals("2026-12-06", segment.day)
    }

    @Test
    fun `a segment without a measured counter says so instead of zero`() {
        val start = at("2026-12-06T10:00")
        val points = listOf(sample(start, 40, plugged = 1), sample(start + 600_000, 41, plugged = 1))
        val session = ChargeSession(start, start + 600_000, 40, 41, 0L, null, points)
        val segment = RollupMath.segments(listOf(session), capacityMah = 4_100.0, zone = zone).single()

        assertNull(segment.addedUah)
        assertNull(segment.cycles)
        assertNull(segment.peakW)
    }
}
