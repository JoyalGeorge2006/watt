package com.joyalgeorge.watt.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Dual-cell packs: capacity, current and voltage when a phone reports one cell or two. */
class PowerPackTest {

    @Test
    fun `one cell is its own pack`() {
        val pack = PowerPack.derive(
            listOf(CellReport("battery", designUah = 4_400_000, fullUah = 4_180_000, currentUa = -500_000, voltageUv = 3_850_000)),
        )!!
        assertEquals(1, pack.cells)
        assertEquals(1, pack.series)
        assertTrue(pack.parallel)
        assertEquals(4400.0, pack.designMah!!, 0.01)
        assertEquals(4180.0, pack.fullMah!!, 0.01)
        assertEquals(-500_000, pack.currentUa)
        assertEquals(3850, pack.voltageMv)
        assertEquals("1 cell", pack.sourceLabel)
    }

    @Test
    fun `two cells in parallel add their capacity and their current`() {
        val pack = PowerPack.derive(
            listOf(
                CellReport("battery", designUah = 2_200_000, fullUah = 2_090_000, currentUa = -500_000, voltageUv = 3_860_000),
                CellReport("battery2", designUah = 2_200_000, fullUah = 2_090_000, currentUa = -400_000, voltageUv = 3_850_000),
            ),
        )!!
        assertEquals(2, pack.cells)
        assertEquals(1, pack.series)
        assertEquals(4400.0, pack.designMah!!, 0.01)
        assertEquals(4180.0, pack.fullMah!!, 0.01)
        assertEquals(-900_000, pack.currentUa)
        assertEquals("2 cells in parallel", pack.sourceLabel)
    }

    @Test
    fun `two supplies reporting pack voltage are in series`() {
        val pack = PowerPack.derive(
            listOf(
                CellReport("battery", designUah = 2_200_000, fullUah = 2_100_000, currentUa = -500_000, voltageUv = 7_700_000),
                CellReport("battery2", designUah = 2_200_000, fullUah = 2_100_000, currentUa = -480_000, voltageUv = 7_690_000),
            ),
        )!!
        assertEquals(2, pack.cells)
        assertEquals(2, pack.series)
        assertEquals(2200.0, pack.designMah!!, 0.01)
        assertEquals(-500_000, pack.currentUa)
        assertEquals("2 cells in series", pack.sourceLabel)
    }

    @Test
    fun `one supply at pack voltage is a series pack`() {
        val pack = PowerPack.derive(
            listOf(CellReport("battery", designUah = 4_400_000, currentUa = -600_000, voltageUv = 7_720_000)),
        )!!
        assertEquals(1, pack.cells)
        assertEquals(2, pack.series)
        assertEquals(4400.0, pack.designMah!!, 0.01)
        assertEquals("2 cells in series", pack.sourceLabel)
    }

    @Test
    fun `three cells in parallel add up`() {
        val pack = PowerPack.derive(
            listOf(
                CellReport("battery", designUah = 1_500_000, voltageUv = 3_800_000, currentUa = -100_000),
                CellReport("battery2", designUah = 1_500_000, voltageUv = 3_800_000, currentUa = -100_000),
                CellReport("battery3", designUah = 1_500_000, voltageUv = 3_800_000, currentUa = -100_000),
            ),
        )!!
        assertEquals(3, pack.cells)
        assertEquals(4500.0, pack.designMah!!, 0.01)
        assertEquals(-300_000, pack.currentUa)
        assertEquals("3 cells in parallel", pack.sourceLabel)
    }

    @Test
    fun `no cells is no pack`() {
        assertNull(PowerPack.derive(emptyList()))
    }

    @Test
    fun `a cell with no published capacity still reports current and voltage`() {
        val pack = PowerPack.derive(listOf(CellReport("battery", currentUa = -250_000, voltageUv = 3_900_000)))!!
        assertNull(pack.designMah)
        assertNull(pack.fullMah)
        assertNull(pack.gaugeSohPct)
        assertEquals(-250_000, pack.currentUa)
        assertEquals(3900, pack.voltageMv)
    }

    @Test
    fun `a gauge state of health comes from full over design`() {
        val pack = PowerPack.derive(listOf(CellReport("battery", designUah = 4_400_000, fullUah = 3_960_000)))!!
        assertEquals(90.0, pack.gaugeSohPct!!, 0.01)
    }

    @Test
    fun `an impossible gauge ratio is not a state of health`() {
        val pack = PowerPack.derive(listOf(CellReport("battery", designUah = 4_400_000, fullUah = 6_600_000)))!!
        assertNull(pack.gaugeSohPct)
    }

    @Test
    fun `cycle count is the worst of the cells`() {
        val pack = PowerPack.derive(
            listOf(
                CellReport("battery", cycleCount = 120),
                CellReport("battery2", cycleCount = 187),
            ),
        )!!
        assertEquals(187, pack.cycleCount)
    }

    @Test
    fun `a pack with no current reports none`() {
        val pack = PowerPack.derive(listOf(CellReport("battery", designUah = 4_400_000)))!!
        assertNull(pack.currentUa)
        assertNull(pack.voltageMv)
    }
}
