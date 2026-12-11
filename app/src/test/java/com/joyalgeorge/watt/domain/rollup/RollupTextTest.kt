package com.joyalgeorge.watt.domain.rollup

import org.junit.Assert.assertEquals
import org.junit.Test

class RollupTextTest {

    private fun rollup(
        chargedMs: Long? = null,
        dischargeMs: Long? = null,
        energyAddedUah: Long? = null,
        peakW: Double? = null,
        screenOnMs: Long? = null,
        deepSleepMs: Long? = null,
        sampleCount: Int = 3,
        minLevel: Int? = 12,
        maxLevel: Int? = 94,
    ) = DailyRollup(
        day = "2026-12-06",
        firstSampleTs = 0L,
        lastSampleTs = 0L,
        sampleCount = sampleCount,
        minLevel = minLevel,
        maxLevel = maxLevel,
        chargedMs = chargedMs,
        dischargeMs = dischargeMs,
        energyAddedUah = energyAddedUah,
        peakW = peakW,
        screenOnMs = screenOnMs,
        screenOffMs = null,
        deepSleepMs = deepSleepMs,
        builtAt = 0L,
    )

    @Test
    fun `a measured day prints its own numbers`() {
        val text = RollupText.durations(rollup(chargedMs = 4_320_000L, dischargeMs = 20_400_000L))

        assertEquals("Charged 1h 12m · discharging 5h 40m", text)
    }

    @Test
    fun `a day with no measured interval says so instead of printing zero`() {
        val text = RollupText.durations(rollup())

        assertEquals("Charged: not measured · discharging: not measured", text)
    }

    @Test
    fun `energy prints the counter delta and the peak, or says it was not measured`() {
        assertEquals(
            "8,214 mAh added · peak 18.0 W",
            RollupText.energy(rollup(energyAddedUah = 8_214_000L, peakW = 18.04)),
        )
        assertEquals(
            "added: not measured · peak: not measured",
            RollupText.energy(rollup()),
        )
    }

    @Test
    fun `screen and deep sleep print only what the day measured`() {
        assertEquals(
            "screen on 2h 10m · deep sleep 6h 4m · 88 samples",
            RollupText.use(rollup(screenOnMs = 7_800_000L, deepSleepMs = 21_840_000L, sampleCount = 88)),
        )
        assertEquals(
            "screen on: not measured · deep sleep: not measured · 3 samples",
            RollupText.use(rollup()),
        )
    }

    @Test
    fun `the day label is the stored date in words`() {
        assertEquals("Sun 6 Dec", RollupText.dayLabel("2026-12-06"))
    }

    @Test
    fun `levels come from the samples the day holds`() {
        assertEquals("12–94%", RollupText.levels(rollup()))
        assertEquals("levels: not measured", RollupText.levels(rollup(minLevel = null, maxLevel = null)))
    }
}
