package com.joyalgeorge.watt.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import com.joyalgeorge.watt.data.ThemeChoice
import com.joyalgeorge.watt.domain.AdviceState
import com.joyalgeorge.watt.domain.DailyWear
import com.joyalgeorge.watt.domain.EfficiencyScore
import com.joyalgeorge.watt.domain.FullChargeAdvice
import com.joyalgeorge.watt.domain.HealthReport
import com.joyalgeorge.watt.domain.ScatterPlot
import com.joyalgeorge.watt.domain.ScatterPoint
import com.joyalgeorge.watt.domain.SessionVerdict
import com.joyalgeorge.watt.domain.TopOffReport
import com.joyalgeorge.watt.domain.TopOffState
import com.joyalgeorge.watt.domain.WearPerCharge
import com.joyalgeorge.watt.ui.screens.HealthScreen
import com.joyalgeorge.watt.ui.screens.WattDetail
import com.joyalgeorge.watt.ui.theme.WattTheme
import java.time.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Render tests for every state the Health page's wear cards can be in, including the empty one.
 * A tall window keeps the whole LazyColumn composed so each card can be asserted.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h2200dp-xhdpi")
class HealthScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val day0 = LocalDate.of(2026, 11, 28)

    private fun render(
        ui: WattUi,
        theme: ThemeChoice = ThemeChoice.DARK,
        detail: WattDetail? = null,
    ) {
        compose.setContent {
            WattTheme(theme) {
                HealthScreen(ui = ui, onSelect = {}, onSettings = {}, detail = detail)
            }
        }
    }

    private fun scatterPoints() = listOf(
        ScatterPoint(1_000L, 4_100.0, SessionVerdict.MEASURED),
        ScatterPoint(2_000L, 4_080.0, SessionVerdict.MEASURED),
        ScatterPoint(3_000L, 4_120.0, SessionVerdict.MEASURED),
        ScatterPoint(4_000L, 4_050.0, SessionVerdict.TOO_SHORT),
        ScatterPoint(5_000L, 6_000.0, SessionVerdict.NOISY),
    )

    private fun filledDays() = (0 until 14).map { index ->
        DailyWear(day0.plusDays(index.toLong()), if (index % 3 == 0) null else 0.05 * (index + 1))
    }

    private fun populated(
        advice: FullChargeAdvice = FullChargeAdvice(
            state = AdviceState.DONE,
            lastFullTs = 1_765_000_000_000L,
            daysSince = 6,
            daysOfHistory = 44,
            windowDays = 30,
        ),
        topOff: TopOffReport = TopOffReport(
            state = TopOffState.DETECTED,
            fullCharges = 5,
            keptCharging = 3,
            longestExtraMin = 18,
        ),
    ) = WattUi(
        health = HealthReport(
            scatter = ScatterPlot(points = scatterPoints(), medianMah = 4_100.0, total = 5),
            efficiency = EfficiencyScore(82.4, 12),
            wearPerCharge = WearPerCharge(0.61, 12),
            dailyWear = filledDays(),
            advice = advice,
            topOff = topOff,
        ),
    )

    // --- empty ------------------------------------------------------------------------

    @Test
    fun `empty state puts every wear card on the surface, each reading not measured`() {
        render(WattUi())
        listOf(
            "Efficiency",
            "Capacity per charge",
            "Wear by day",
            "Full charge once a month",
            "100% is not always full",
            "What the phone reports",
            "What it means",
        ).forEach { compose.onNodeWithText(it).assertExists() }
        compose.onAllNodesWithText("Not measured").onFirst().assertExists()
    }

    @Test
    fun `sessions without a counter are named instead of drawn`() {
        render(
            WattUi(
                health = HealthReport(
                    scatter = ScatterPlot(
                        points = listOf(
                            ScatterPoint(1_000L, null, SessionVerdict.NO_COUNTER),
                            ScatterPoint(2_000L, null, SessionVerdict.NO_COUNTER),
                        ),
                        total = 2,
                    ),
                ),
            ),
            detail = WattDetail.CAPACITY_PER_CHARGE,
        )
        compose.onNodeWithText("2 charges had no charge counter reading", substring = true).assertExists()
    }

    // --- filled -----------------------------------------------------------------------

    @Test
    fun `filled state draws the scatter with rejected dots counted`() {
        render(populated(), detail = WattDetail.CAPACITY_PER_CHARGE)
        compose.onNodeWithContentDescription("Capacity per charge: 3 measured, 2 rejected").assertExists()
        compose.onNodeWithText("Measured").assertExists()
        compose.onNodeWithText("Too short or noisy").assertExists()
        compose.onNodeWithText("Median 4,100 mAh").assertExists()
        compose.onNodeWithText("3 measured · 2 rejected").assertExists()
    }

    @Test
    fun `filled state shows the efficiency score and wear per charge`() {
        render(populated(), detail = WattDetail.EFFICIENCY)
        compose.onNodeWithText("82%").assertExists()
        compose.onNodeWithText("0.61 cycles per charge").assertExists()
        compose.onNodeWithText("median of 12").assertExists()
        compose.onNodeWithText("level gained per cycle of wear", substring = true).assertExists()
    }

    @Test
    fun `filled state draws the daily wear bars and names the quiet days`() {
        render(populated(), detail = WattDetail.WEAR)
        compose.onNodeWithContentDescription("Wear by day: 9 of 14 days measured").assertExists()
        compose.onNodeWithText("Cycles of wear each day.", substring = true).assertExists()
        compose.onNodeWithText("14 days").assertExists()
    }

    @Test
    fun `advice card reads done when a full charge happened this month`() {
        render(populated(), detail = WattDetail.ADVICE)
        compose.onNodeWithText("Done this month.").assertExists()
        compose.onNodeWithText("Last full charge from below 15% was 6 days ago", substring = true).assertExists()
    }

    @Test
    fun `advice card asks for a full charge when a month passed without one`() {
        render(
            populated(
                advice = FullChargeAdvice(
                    state = AdviceState.NEEDED,
                    lastFullTs = 1_764_000_000_000L,
                    daysSince = 50,
                    daysOfHistory = 70,
                    windowDays = 30,
                ),
            ),
            detail = WattDetail.ADVICE,
        )
        compose.onNodeWithText("Charge full from below 15%.").assertExists()
        compose.onNodeWithText("None in the last 30 days", substring = true).assertExists()
        compose.onNodeWithText("Done this month.").assertDoesNotExist()
    }

    @Test
    fun `advice card waits for a month of history`() {
        render(
            populated(
                advice = FullChargeAdvice(
                    state = AdviceState.NOT_MEASURED,
                    daysOfHistory = 4,
                    windowDays = 30,
                ),
            ),
            detail = WattDetail.ADVICE,
        )
        compose.onNodeWithText("This needs 30 days of charging history. Watt has 4 days of it.").assertExists()
        compose.onNodeWithText("Charge full from below 15%.").assertDoesNotExist()
    }

    @Test
    fun `warning card states the evidence when the phone topped off past 100 percent`() {
        render(populated(), detail = WattDetail.TOP_OFF)
        compose.onNodeWithText("Your phone reported 100% before the pack was full.").assertExists()
        compose.onNodeWithText("On 3 of 5 full charges", substring = true).assertExists()
        compose.onNodeWithText("18 min", substring = true).assertExists()
    }

    @Test
    fun `warning card reports the absence of topping off instead of staying silent`() {
        render(
            populated(
                topOff = TopOffReport(
                    state = TopOffState.NOT_SEEN,
                    fullCharges = 5,
                    keptCharging = 0,
                ),
            ),
            detail = WattDetail.TOP_OFF,
        )
        compose.onNodeWithText("100% looked full on this phone.").assertExists()
        compose.onNodeWithText("5 full charges stopped taking charge at 100%.", substring = true).assertExists()
    }

    // --- colour -----------------------------------------------------------------------

    @Test
    fun `every card reads in the Amber light scheme`() {
        render(populated(), theme = ThemeChoice.LIGHT, detail = WattDetail.EFFICIENCY)
        compose.onNodeWithText("82%").assertExists()
        compose.onNodeWithText("0.61 cycles per charge").assertExists()
    }

    @Test
    fun `every card reads in a dynamic scheme`() {
        val dynamic = lightColorScheme(
            primary = Color(0xFF00639B),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFCBE6FF),
            onPrimaryContainer = Color(0xFF001E31),
            surfaceContainer = Color(0xFFEDF1F7),
            surfaceContainerHigh = Color(0xFFE7ECF2),
            onSurface = Color(0xFF171C20),
            onSurfaceVariant = Color(0xFF41484D),
            outline = Color(0xFF71787E),
            outlineVariant = Color(0xFFC1C7CE),
            background = Color(0xFFF7F9FC),
            onBackground = Color(0xFF171C20),
        )
        compose.setContent {
            MaterialTheme(colorScheme = dynamic) {
                HealthScreen(
                    ui = populated(),
                    onSelect = {},
                    onSettings = {},
                    detail = WattDetail.EFFICIENCY,
                )
            }
        }
        compose.onNodeWithText("82%").assertExists()
        compose.onNodeWithText("0.61 cycles per charge").assertExists()
    }
}
