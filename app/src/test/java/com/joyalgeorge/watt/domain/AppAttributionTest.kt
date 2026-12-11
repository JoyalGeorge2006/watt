package com.joyalgeorge.watt.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The attribution maths: what the measured drop was, and how much of it one app can be held to. */
class AppAttributionTest {

    private val minute = 60_000L
    private val hour = 3_600_000L
    private val now = 100 * hour

    private fun sample(ts: Long, level: Int, plugged: Int = 0, counterUah: Long = -1) =
        Sample(ts, level, counterUah, 0, 0, 30.0, plugged, false, ts, ts)

    /** A foreground span inside the measured hour, which runs from an hour ago to now. */
    private fun span(pkg: String, startMinutes: Int, endMinutes: Int) =
        ForegroundSpan(pkg, now - hour + startMinutes * minute, now - hour + endMinutes * minute)

    /** One measured hour of discharge from 90% to 84%, starting an hour before [now]. */
    private fun hourOfDischarge(counterStart: Long = -1, counterEnd: Long = -1): List<Sample> =
        listOf(
            sample(now - hour, 90, counterUah = counterStart),
            sample(now, 84, counterUah = counterEnd),
        )

    @Test
    fun `nothing measured means nothing attributed`() {
        val result = AppAttribution.attribute(emptyList(), emptyList(), now, 24 * hour)
        assertTrue(result.apps.isEmpty())
        assertEquals(0.0, result.totalDropPct, 0.0)
        assertEquals(0.0, result.attributedDropPct, 0.0)
        assertFalse(result.hasMeasurement)
    }

    @Test
    fun `a drop with no app in front stays unattributed`() {
        val result = AppAttribution.attribute(hourOfDischarge(), emptyList(), now, 24 * hour)
        assertEquals(6.0, result.totalDropPct, 0.001)
        assertEquals(0.0, result.attributedDropPct, 0.001)
        assertEquals(6.0, result.unattributedDropPct, 0.001)
        assertTrue(result.apps.isEmpty())
        assertTrue(result.hasMeasurement)
    }

    @Test
    fun `an app in front for the whole interval gets the whole drop`() {
        val result = AppAttribution.attribute(
            hourOfDischarge(),
            listOf(span("com.alpha", 0, 60)),
            now,
            24 * hour,
            labels = mapOf("com.alpha" to "Alpha"),
        )
        assertEquals(1, result.apps.size)
        val app = result.apps.first()
        assertEquals("Alpha", app.label)
        assertEquals(6.0, app.dropPct, 0.001)
        assertEquals(100.0, app.sharePct, 0.001)
        assertEquals(hour, app.foregroundMs)
        assertEquals(0.0, result.unattributedDropPct, 0.001)
    }

    @Test
    fun `two apps in one interval split the drop by foreground time`() {
        val result = AppAttribution.attribute(
            hourOfDischarge(),
            listOf(span("com.alpha", 0, 30), span("com.beta", 30, 60)),
            now,
            24 * hour,
        )
        assertEquals(2, result.apps.size)
        assertEquals(3.0, result.apps.first { it.packageName == "com.alpha" }.dropPct, 0.001)
        assertEquals(3.0, result.apps.first { it.packageName == "com.beta" }.dropPct, 0.001)
        assertEquals(50.0, result.apps.first().sharePct, 0.001)
        assertEquals(0.0, result.unattributedDropPct, 0.001)
    }

    @Test
    fun `time with no app in front is reported as unattributed`() {
        val result = AppAttribution.attribute(
            hourOfDischarge(),
            listOf(span("com.alpha", 0, 15)),
            now,
            24 * hour,
        )
        assertEquals(1.5, result.apps.first().dropPct, 0.001)
        assertEquals(4.5, result.unattributedDropPct, 0.001)
        assertEquals(15 * minute, result.apps.first().foregroundMs)
    }

    @Test
    fun `charging intervals are not attributed`() {
        val samples = listOf(
            sample(now - hour, 50, plugged = 1),
            sample(now, 70, plugged = 1),
        )
        val result = AppAttribution.attribute(samples, listOf(span("com.alpha", 0, 60)), now, 24 * hour)
        assertEquals(0.0, result.totalDropPct, 0.0)
        assertTrue(result.apps.isEmpty())
    }

    @Test
    fun `a level that rose is not a drain`() {
        val samples = listOf(sample(now - hour, 50), sample(now, 55))
        val result = AppAttribution.attribute(samples, listOf(span("com.alpha", 0, 60)), now, 24 * hour)
        assertEquals(0.0, result.totalDropPct, 0.0)
        assertTrue(result.apps.isEmpty())
    }

    @Test
    fun `a recording gap longer than two hours is not a drain`() {
        val samples = listOf(sample(now - 3 * hour, 90), sample(now, 60))
        val result = AppAttribution.attribute(samples, listOf(span("com.alpha", 0, 60)), now, 24 * hour)
        assertEquals(0.0, result.totalDropPct, 0.0)
        assertTrue(result.apps.isEmpty())
    }

    @Test
    fun `charge moved in mAh is split with the drop`() {
        val result = AppAttribution.attribute(
            hourOfDischarge(counterStart = 1_000_000, counterEnd = 900_000),
            listOf(span("com.alpha", 0, 30), span("com.beta", 30, 60)),
            now,
            24 * hour,
        )
        assertEquals(50.0, result.apps.first { it.packageName == "com.alpha" }.attributedMah!!, 0.01)
        assertEquals(50.0, result.apps.first { it.packageName == "com.beta" }.attributedMah!!, 0.01)
    }

    @Test
    fun `mAh falls back to the measured capacity`() {
        val result = AppAttribution.attribute(
            hourOfDischarge(),
            listOf(span("com.alpha", 0, 60)),
            now,
            24 * hour,
            capacityMah = 4000.0,
        )
        assertEquals(240.0, result.apps.first().attributedMah!!, 0.01)
    }

    @Test
    fun `no charge counter and no capacity means no mAh`() {
        val result = AppAttribution.attribute(
            hourOfDischarge(),
            listOf(span("com.alpha", 0, 60)),
            now,
            24 * hour,
        )
        assertNull(result.apps.first().attributedMah)
    }

    @Test
    fun `a span that starts before the window is clipped to it`() {
        val result = AppAttribution.attribute(
            hourOfDischarge(),
            listOf(ForegroundSpan("com.alpha", now - 30 * hour, now - 23 * hour)),
            now,
            24 * hour,
        )
        // The span covers the hour before the window opens, not the measured hour.
        assertEquals(0.0, result.attributedDropPct, 0.001)
        assertEquals(6.0, result.unattributedDropPct, 0.001)
    }

    @Test
    fun `a span running past now is clipped at now`() {
        val result = AppAttribution.attribute(
            hourOfDischarge(),
            listOf(ForegroundSpan("com.alpha", now - hour, now + 5 * hour)),
            now,
            24 * hour,
        )
        assertEquals(6.0, result.apps.first().dropPct, 0.001)
        assertEquals(hour, result.apps.first().foregroundMs)
    }

    @Test
    fun `overlapping spans cannot attribute more than was measured`() {
        val result = AppAttribution.attribute(
            hourOfDischarge(),
            listOf(span("com.alpha", 0, 60), span("com.beta", 0, 60)),
            now,
            24 * hour,
        )
        assertEquals(3.0, result.apps.first { it.packageName == "com.alpha" }.dropPct, 0.001)
        assertEquals(3.0, result.apps.first { it.packageName == "com.beta" }.dropPct, 0.001)
        assertEquals(6.0, result.attributedDropPct, 0.001)
    }

    @Test
    fun `shares add up across attributed apps`() {
        val result = AppAttribution.attribute(
            hourOfDischarge(),
            listOf(span("com.alpha", 0, 20), span("com.beta", 20, 40), span("com.gamma", 40, 60)),
            now,
            24 * hour,
        )
        assertEquals(3, result.apps.size)
        assertEquals(100.0, result.apps.sumOf { it.sharePct }, 0.001)
    }

    @Test
    fun `apps are ranked by measured drop`() {
        val result = AppAttribution.attribute(
            hourOfDischarge(),
            listOf(span("com.small", 0, 5), span("com.big", 5, 60)),
            now,
            24 * hour,
        )
        assertEquals("com.big", result.apps.first().packageName)
        assertTrue(result.apps.first().dropPct > result.apps.last().dropPct)
    }

    @Test
    fun `the list is capped`() {
        val spans = (0 until 5).map { span("com.app$it", it * 12, (it + 1) * 12) }
        val result = AppAttribution.attribute(hourOfDischarge(), spans, now, 24 * hour, limit = 2)
        assertEquals(2, result.apps.size)
    }

    @Test
    fun `an unknown package keeps its package name as the label`() {
        val result = AppAttribution.attribute(hourOfDischarge(), listOf(span("com.mystery", 0, 60)), now, 24 * hour)
        assertEquals("com.mystery", result.apps.first().label)
    }

    @Test
    fun `hours observed counts only measured intervals`() {
        val samples = listOf(
            sample(now - 2 * hour, 95),
            sample(now - hour, 92),
            sample(now, 90),
        )
        val result = AppAttribution.attribute(samples, emptyList(), now, 24 * hour)
        assertEquals(2.0, result.hoursObserved, 0.001)
        assertEquals(5.0, result.totalDropPct, 0.001)
    }

    @Test
    fun `measurable interval rejects charging and gaps`() {
        assertTrue(AppAttribution.measurableInterval(sample(now - hour, 90), sample(now, 88)))
        assertFalse(AppAttribution.measurableInterval(sample(now - hour, 90, plugged = 1), sample(now, 88)))
        assertFalse(AppAttribution.measurableInterval(sample(now - 3 * hour, 90), sample(now, 88)))
        assertFalse(AppAttribution.measurableInterval(sample(now, 88), sample(now - hour, 90)))
    }

    @Test
    fun `the window start is reported with the result`() {
        val result = AppAttribution.attribute(hourOfDischarge(), emptyList(), now, 24 * hour)
        assertEquals(now - 24 * hour, result.windowStartTs)
        assertFalse(result.sinceUnplug)
        assertTrue(result.copy(sinceUnplug = true).sinceUnplug)
    }

    @Test
    fun `foreground time reads like the rest of the app`() {
        assertEquals("45 min", AppAttribution.foregroundLabel(45 * minute))
        assertEquals("2 hr", AppAttribution.foregroundLabel(2 * hour))
        assertEquals("2 hr 5 min", AppAttribution.foregroundLabel(2 * hour + 5 * minute))
    }
}
