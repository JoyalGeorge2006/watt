package com.joyalgeorge.watt.ui

import android.graphics.Bitmap
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import com.joyalgeorge.watt.data.ThemeChoice
import com.joyalgeorge.watt.domain.Confidence
import com.joyalgeorge.watt.domain.EstimateConfidence
import com.joyalgeorge.watt.ui.screens.ChargeScreen
import com.joyalgeorge.watt.ui.screens.HealthScreen
import com.joyalgeorge.watt.ui.screens.WattDetail
import com.joyalgeorge.watt.ui.screens.NowScreen
import com.joyalgeorge.watt.ui.screens.UseScreen
import com.joyalgeorge.watt.ui.theme.WattTheme
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Render tests for the three rows that were nobody's: the confidence beside every estimate, the one
 * "not measured" pattern, and the partial states where a card holds some measured values and some
 * it could not measure.
 *
 * Every render is written to app/build/reports/renders so the images can be looked at, not just
 * asserted on.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h3600dp-xhdpi")
class MeasureRowsTest {

    @get:Rule
    val compose = createComposeRule()

    private val renderDir = File("build/reports/renders")

    /** True when at least one node carries this text; used where a page says it more than once. */
    private fun shows(text: String): Boolean =
        compose.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()

    private fun shot(name: String) {
        runCatching {
            renderDir.mkdirs()
            val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
            File(renderDir, "$name.png").outputStream().use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
        }
    }

    private fun render(content: @Composable () -> Unit) {
        compose.setContent { WattTheme(ThemeChoice.DARK) { content() } }
    }

    private fun nowScreen(ui: WattUi, detail: WattDetail? = null) = render {
        NowScreen(ui = ui, onSelect = {}, onSettings = {}, onThresholdChange = {}, detail = detail)
    }

    private fun chargeScreen(ui: WattUi, detail: WattDetail? = null) = render {
        ChargeScreen(
            detail = detail,
            ui = ui,
            onSelect = {},
            onSettings = {},
            onThresholdChange = {},
            onOpenSession = {},
            onOpenHistory = {},
            onExportCsv = {},
            onExportJson = {},
        )
    }

    private fun useScreen(ui: WattUi, detail: WattDetail? = null) = render {
        UseScreen(ui = ui, onSelect = {}, onSettings = {}, onGrantUsageAccess = {}, detail = detail)
    }

    private fun healthScreen(ui: WattUi, detail: WattDetail? = null) = render {
        HealthScreen(ui = ui, onSelect = {}, onSettings = {}, detail = detail)
    }

    /** A phone with enough measured history that every estimate exists and carries a level. */
    private fun measured() = WattUi(
        level = 64,
        charging = false,
        pluggedLabel = "discharging",
        counterMah = 2_940.0,
        temperatureC = 31.4,
        timeLeftMin = 412.0,
        timeLeftErrorMin = 31.0,
        timeLeftConfidence = EstimateConfidence(Confidence.MEDIUM, 7.5, "9 readings over 6.0 h"),
        drainScreenOn = 9.4,
        drainScreenOff = 1.2,
        drainOverall = 4.8,
        drainHoursObserved = 6.0,
        drainOnConfidence = EstimateConfidence(Confidence.LOW, null, "2 readings over 1.1 h"),
        drainOffConfidence = EstimateConfidence(Confidence.MEDIUM, 9.0, "6 readings over 4.9 h"),
        learnedCharges = 6,
        capacityMah = 4_120.0,
        capacityErrorPct = 3.2,
        capacityConfidence = Confidence.HIGH,
        capacityBasis = "11 charges moved at least 15%",
        designMah = 4_500.0,
        lostPct = 8.4,
        cyclesUsed = 12.0,
        yearsTo80 = 2.4,
        yearsConfidence = EstimateConfidence(Confidence.HIGH, 3.2, "12 cycles of history"),
        chargesPerMonth = 18.0,
        minutesToFull = 71.0,
        chargeSessionsLearned = 9,
        minutesToFullSource = "this charger",
        minutesToFullConfidence = EstimateConfidence(Confidence.HIGH, null, "9 charges on this charger"),
        fullCharges = 4,
        energyAddedAh = 11.6,
        avgPeakW = 18.2,
        sampleCount = 480,
    )

    /** A phone Watt has just been installed on: nothing measured, so every slot says so. */
    private fun empty() = WattUi(level = 64, pluggedLabel = "discharging", sampleCount = 3)

    @Test
    fun `every estimate on Now carries a confidence figure`() {
        nowScreen(measured(), detail = WattDetail.TIME_LEFT)
        assertTrue(shows("± 8% · medium confidence"))
        assertTrue(shows("9 readings over 6.0 h"))
        shot("now-measured")
    }

    @Test
    fun `Now says not measured in words instead of a number`() {
        nowScreen(empty(), detail = WattDetail.TIME_LEFT)
        assertTrue(shows("Not measured"))
        assertTrue(shows("Time left needs a discharge"))
        shot("now-empty")
    }

    @Test
    fun `charge totals state which values are missing`() {
        chargeScreen(measured().copy(avgPeakW = null), detail = WattDetail.TOTALS)
        assertTrue(shows("2 of 3 measured."))
        assertTrue(shows("Not measured"))
        shot("charge-partial")
    }

    @Test
    fun `charge totals say nothing extra when all three are measured`() {
        chargeScreen(measured(), detail = WattDetail.TOTALS)
        assertTrue(!shows("3 of 3 measured"))
        shot("charge-measured")
    }

    @Test
    fun `use page names the one drain rate it could not measure`() {
        useScreen(measured().copy(drainScreenOff = null, drainOffConfidence = null), detail = WattDetail.DRAIN)
        assertTrue(shows("1 of 2 measured."))
        assertTrue(shows("Not measured"))
        shot("use-partial")
    }

    @Test
    fun `health page puts a confidence beside capacity and years`() {
        healthScreen(measured(), detail = WattDetail.CAPACITY)
        assertTrue(shows("± 3% · high confidence"))
        assertTrue(shows("11 charges moved at least 15%"))
        shot("health-confidence")
    }

    @Test
    fun `health page says not measured rather than showing an estimate it does not have`() {
        healthScreen(WattUi(level = 64, sampleCount = 4))
        assertTrue(shows("Not measured"))
        shot("health-empty")
    }
}
