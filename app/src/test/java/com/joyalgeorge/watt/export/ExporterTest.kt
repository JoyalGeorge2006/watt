package com.joyalgeorge.watt.export

import com.joyalgeorge.watt.domain.Sample
import com.joyalgeorge.watt.ui.CurvePoint
import com.joyalgeorge.watt.ui.SessionRow
import com.joyalgeorge.watt.ui.WattUi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExporterTest {

    private val samples = listOf(
        Sample(1_700_000_000_000, 40, 1_000_000, -500_000, 4_000, 30.0, 1, false, 1000, 1000),
        Sample(1_700_000_060_000, 41, 1_041_000, -600_000, 4_010, 30.5, 1, false, 601_000, 601_000),
    )

    private val session = SessionRow(
        id = 1,
        startTs = 1_700_000_000_000,
        endTs = 1_700_000_060_000,
        startLevel = 40,
        endLevel = 41,
        addedMah = 41.0,
        durationMin = 1,
        cycles = 0.01,
        peakW = 2.4,
        curve = listOf(CurvePoint(0.0, 40, 2.0), CurvePoint(1.0, 41, 2.4)),
        taperStartPct = 55,
    )

    @Test
    fun `csv has both sections and one row per sample`() {
        val csv = Exporter.csv(samples, listOf(session))
        assertTrue(csv.contains("start,end,start_level,end_level"))
        assertTrue(csv.contains("timestamp,level_pct,charge_counter_uah"))
        val sampleRows = csv.lines().filter { it.startsWith("20") }
        assertEquals(3, sampleRows.size)
    }

    @Test
    fun `csv leaves unsupported counter blank`() {
        val csv = Exporter.csv(listOf(samples.first().copy(counterUah = -1)), emptyList())
        val row = csv.lines().last { it.startsWith("20") }
        val cells = row.split(",")
        assertEquals("", cells[2])
    }

    @Test
    fun `json declares null for unmeasured figures`() {
        val json = Exporter.json(WattUi(), emptyList())
        assertTrue(json.contains("\"measured_capacity_mah\": null"))
        assertTrue(json.contains("\"level_pct\": null"))
        assertTrue(json.contains("\"sessions\": ["))
    }

    @Test
    fun `json carries measured values`() {
        val ui = WattUi(level = 68, counterMah = 2844.0, capacityMah = 4182.0, cyclesUsed = 2.14)
        val json = Exporter.json(ui, listOf(session))
        assertTrue(json.contains("\"level_pct\": 68"))
        assertTrue(json.contains("\"measured_capacity_mah\": 4182"))
        assertTrue(json.contains("\"cycles_used\": 2.14"))
    }
}
