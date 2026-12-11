package com.joyalgeorge.watt.ui.render

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.joyalgeorge.watt.domain.OverlayId
import com.joyalgeorge.watt.domain.OverlaySize
import com.joyalgeorge.watt.overlay.OverlayChipView
import com.joyalgeorge.watt.overlay.OverlayReadings
import com.joyalgeorge.watt.overlay.chipState
import com.joyalgeorge.watt.ui.theme.amberPalette
import com.joyalgeorge.watt.ui.theme.overlayPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The chip the service actually adds to the window, drawn here so it can be looked at. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xhdpi")
class OverlayChipViewTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    private val measured = OverlayReadings(
        currentMilliamps = -412.0,
        coresAveragePct = 31.0,
        coreCount = 8,
        processPct = 2.4,
        ts = 1_000L,
    )

    @Test
    fun drawsTheMeasuredCurrentInAmber() {
        val view = OverlayChipView(context)
        view.render(
            chipState(OverlayId.CURRENT, measured, OverlaySize.REGULAR, showLabel = true),
            amberPalette(dark = true),
        )
        render(view, "chip-1-current-amber")
        assertEquals("Battery current \u2212412 mA", view.contentDescription)
        assertEquals("\u2212412 mA", valueText(view))
    }

    @Test
    fun drawsTheCpuCoresChipWithItsCoreCount() {
        val view = OverlayChipView(context)
        view.render(
            chipState(OverlayId.CORES, measured, OverlaySize.REGULAR, showLabel = true),
            amberPalette(dark = true),
        )
        render(view, "chip-2-cores-amber")
        assertEquals("31%", valueText(view))
        assertEquals("8 cores", detailText(view))
    }

    @Test
    fun saysNotMeasuredWhenThePhoneReportedNothing() {
        val view = OverlayChipView(context)
        view.render(
            chipState(OverlayId.PROCESS, OverlayReadings.NONE, OverlaySize.REGULAR, showLabel = true),
            amberPalette(dark = true),
        )
        render(view, "chip-3-not-measured-amber")
        assertEquals("not measured", valueText(view))
        assertTrue(view.contentDescription.contains("not measured"))
    }

    @Test
    fun drawsInASecondPaletteAndASmallerSize() {
        val view = OverlayChipView(context)
        view.render(
            chipState(OverlayId.PROCESS, measured, OverlaySize.COMPACT, showLabel = true),
            overlayPalette(DynamicStandIn),
        )
        render(view, "chip-4-process-dynamic")
        assertEquals("2%", valueText(view))
    }

    @Test
    fun hidesTheLabelWhenLabelsAreOff() {
        val view = OverlayChipView(context)
        view.render(
            chipState(OverlayId.CURRENT, measured, OverlaySize.LARGE, showLabel = false),
            amberPalette(dark = false),
        )
        render(view, "chip-5-no-label-light")
        assertEquals(View.GONE, view.getChildAt(0).visibility)
        assertEquals("\u2212412 mA", view.contentDescription)
    }

    private fun valueText(view: OverlayChipView): String =
        (view.getChildAt(1) as TextView).text.toString()

    private fun detailText(view: OverlayChipView): String =
        (view.getChildAt(2) as TextView).text.toString()

    private fun render(view: View, name: String) {
        view.measure(
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
        )
        view.layout(0, 0, view.measuredWidth, view.measuredHeight)
        assertTrue(view.measuredWidth > 0 && view.measuredHeight > 0)
        val bitmap = Bitmap.createBitmap(
            view.measuredWidth,
            view.measuredHeight,
            Bitmap.Config.ARGB_8888,
        )
        view.draw(Canvas(bitmap))
        saveBitmap(name, bitmap)
    }
}
