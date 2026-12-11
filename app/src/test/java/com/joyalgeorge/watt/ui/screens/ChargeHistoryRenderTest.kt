package com.joyalgeorge.watt.ui.screens

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.joyalgeorge.watt.data.ThemeChoice
import com.joyalgeorge.watt.ui.SessionRow
import com.joyalgeorge.watt.ui.WattUi
import com.joyalgeorge.watt.ui.theme.WattTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * The Charge page has to be honest about two different numbers: the cards it is showing and the
 * sessions Watt has stored. Both are on screen whenever they differ.
 */
@RunWith(RobolectricTestRunner::class)
class ChargeHistoryRenderTest {

    @get:Rule
    val compose = createComposeRule()

    private fun row(startTs: Long) = SessionRow(
        id = startTs,
        startTs = startTs,
        endTs = startTs + 600_000L,
        startLevel = 40,
        endLevel = 60,
        addedMah = 820.0,
        durationMin = 10L,
        cycles = 0.2,
        peakW = 18.0,
        curve = emptyList(),
        taperStartPct = null,
    )

    private fun show(ui: WattUi) {
        compose.setContent {
            WattTheme(ThemeChoice.DARK) {
                ChargeScreen(
                    ui = ui,
                    onSelect = {},
                    onSettings = {},
                    onThresholdChange = {},
                    onOpenSession = {},
                    onExportCsv = {},
                    onExportJson = {},
                    onOpenHistory = {},
                )
            }
        }
    }

    @Test
    fun `the page says how many cards it shows and how many sessions are stored`() {
        val rows = (1..150).map { row(1_700_000_000_000L + it * 600_000L) }
        show(WattUi(sessions = rows, sessionsTotal = 412, sessionsOlder = 262))

        compose.onNodeWithText("showing 150 of 412").assertExists()
        compose.onNodeWithText("Older sessions").assertExists()
        compose.onNodeWithText("262 kept").assertExists()
    }

    @Test
    fun `a history that fits says the total and offers no older row`() {
        show(
            WattUi(
                sessions = listOf(row(1_700_000_000_000L), row(1_700_000_600_000L)),
                sessionsTotal = 2,
                sessionsOlder = 0,
            ),
        )

        compose.onNodeWithText("2 stored").assertExists()
        compose.onNodeWithText("Older sessions").assertDoesNotExist()
    }

    @Test
    fun `no sessions yet reads as not measured`() {
        show(WattUi())

        compose.onNodeWithText("No charge session recorded yet.").assertExists()
        compose.onNodeWithText("nothing stored").assertDoesNotExist()
    }
}
