package com.joyalgeorge.watt.ui.render

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.joyalgeorge.watt.data.ThemeChoice
import com.joyalgeorge.watt.domain.TipPage
import com.joyalgeorge.watt.domain.Tips
import com.joyalgeorge.watt.ui.WattUi
import com.joyalgeorge.watt.ui.components.LocalTips
import com.joyalgeorge.watt.ui.components.TipCard
import com.joyalgeorge.watt.ui.components.TipHost
import com.joyalgeorge.watt.ui.components.TipsState
import com.joyalgeorge.watt.ui.theme.WattTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xhdpi")
class TipCardRenderTest {

    @get:Rule
    val compose = createComposeRule()

    private val timeLeftTip = Tips.all.first { it.id == Tips.TIME_LEFT }

    @Test
    fun aTipCardIsATipWithATitleABodyAndAWayOut() {
        var dismissed = 0
        compose.setContent {
            WattTheme(ThemeChoice.DARK) {
                TipCard(tip = timeLeftTip, onDismiss = { dismissed += 1 })
            }
        }
        compose.onNodeWithText(timeLeftTip.title).assertIsDisplayed()
        compose.onNodeWithText("Got it").assertIsDisplayed()
        // The explanation is not on the card face: a tip is one line with the action at the end.
        compose.onNodeWithText(timeLeftTip.body).assertDoesNotExist()
        compose.saveScreenshot("tip-1-card")
        compose.onNodeWithText("Got it").performClick()
        assertEquals(1, dismissed)
    }

    @Test
    fun theNowPageCarriesTheTimeLeftTipWhileNothingIsMeasured() {
        compose.setContent {
            WattTheme(ThemeChoice.DARK) {
                CompositionLocalProvider(LocalTips provides TipsState(emptySet(), {}, {})) {
                    TipHost(page = TipPage.NOW, ui = WattUi(timeLeftMin = null))
                }
            }
        }
        compose.onNodeWithText(timeLeftTip.title).assertIsDisplayed()
    }

    @Test
    fun theTipStepsAsideOnceThePageHasTheMeasurement() {
        compose.setContent {
            WattTheme(ThemeChoice.DARK) {
                CompositionLocalProvider(LocalTips provides TipsState(emptySet(), {}, {})) {
                    TipHost(
                        page = TipPage.NOW,
                        ui = WattUi(timeLeftMin = 320.0, drainScreenOn = 9.0),
                    )
                }
            }
        }
        compose.onNodeWithText(timeLeftTip.title).assertDoesNotExist()
    }

    @Test
    fun aTipThatWasPutAwayStaysAway() {
        compose.setContent {
            WattTheme(ThemeChoice.DARK) {
                CompositionLocalProvider(
                    LocalTips provides TipsState(setOf(Tips.TIME_LEFT, Tips.OVERLAY_PERMISSION), {}, {})
                ) {
                    TipHost(page = TipPage.NOW, ui = WattUi(timeLeftMin = null))
                }
            }
        }
        compose.onNodeWithText(timeLeftTip.title).assertDoesNotExist()
    }

    @Test
    fun theCardDrawsInASecondPalette() {
        compose.setContent {
            WattTheme(ThemeChoice.DARK) {
                MaterialTheme(colorScheme = DynamicStandIn) {
                    TipCard(tip = timeLeftTip, onDismiss = {})
                }
            }
        }
        compose.onNodeWithText(timeLeftTip.title).assertIsDisplayed()
        compose.saveScreenshot("tip-2-dynamic-palette")
    }
}
