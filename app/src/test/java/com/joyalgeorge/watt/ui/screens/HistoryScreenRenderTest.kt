package com.joyalgeorge.watt.ui.screens

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.joyalgeorge.watt.data.ThemeChoice
import com.joyalgeorge.watt.domain.rollup.DailyRollup
import com.joyalgeorge.watt.ui.SessionRow
import com.joyalgeorge.watt.ui.theme.WattTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The history page shows stored days and the sessions the Charge page leaves out. */
@RunWith(RobolectricTestRunner::class)
class HistoryScreenRenderTest {

    @get:Rule
    val compose = createComposeRule()

    private val session = SessionRow(
        id = 1_700_000_000_000L,
        startTs = 1_700_000_000_000L,
        endTs = 1_700_000_600_000L,
        startLevel = 40,
        endLevel = 60,
        addedMah = 820.0,
        durationMin = 10L,
        cycles = 0.2,
        peakW = 18.0,
        curve = emptyList(),
        taperStartPct = null,
    )

    private fun day(day: String, energyAddedUah: Long?, peakW: Double?) = DailyRollup(
        day = day,
        firstSampleTs = 0L,
        lastSampleTs = 0L,
        sampleCount = 88,
        minLevel = 12,
        maxLevel = 94,
        chargedMs = 4_320_000L,
        dischargeMs = 20_400_000L,
        energyAddedUah = energyAddedUah,
        peakW = peakW,
        screenOnMs = 7_800_000L,
        screenOffMs = null,
        deepSleepMs = 21_840_000L,
        builtAt = 0L,
    )

    private fun show(
        rows: List<SessionRow>,
        rollups: List<DailyRollup>,
        total: Int,
        loading: Boolean = false,
    ) {
        compose.setContent {
            WattTheme(ThemeChoice.DARK) {
                HistoryScreen(
                    rows = rows,
                    rollups = rollups,
                    total = total,
                    loading = loading,
                    onBack = {},
                    onOpenSession = {},
                )
            }
        }
    }

    @Test
    fun `a stored day prints its measurements and a day without them says not measured`() {
        show(
            rows = listOf(session),
            rollups = listOf(day("2026-12-06", 8_214_000L, 18.04), day("2026-12-05", null, null)),
            total = 152,
        )

        compose.onNodeWithText("Sun 6 Dec").assertExists()
        compose.onNodeWithText("8,214 mAh added · peak 18.0 W").assertExists()
        compose.onNodeWithText("added: not measured · peak: not measured").assertExists()
        compose.onNodeWithText("152 sessions stored, 1 of them older than the Charge page").assertExists()
    }

    @Test
    fun `an empty history reads as not measured`() {
        show(rows = emptyList(), rollups = emptyList(), total = 0)

        compose.onNodeWithText("Nothing stored yet").assertExists()
        compose.onNodeWithText("No day stored yet. The rollup job writes one as soon as a day has samples.")
            .assertExists()
        compose.onNodeWithText("No older sessions. Everything recorded so far fits on the Charge page.")
            .assertExists()
    }

    @Test
    fun `while it is reading it says so`() {
        show(rows = emptyList(), rollups = emptyList(), total = 0, loading = true)

        compose.onNodeWithText("Reading what is stored").assertExists()
        compose.onNodeWithText("Reading the days Watt stored.").assertExists()
        compose.onNodeWithText("Reading the sessions Watt stored.").assertExists()
    }
}
