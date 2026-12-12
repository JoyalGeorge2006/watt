package com.joyalgeorge.watt.domain

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Every widget state at every size, without a launcher: measured, not measured, a figure that has
 * gone stale, and the square's second figure.
 */
class WidgetFacesTest {

    private val now = 1_800_000_000_000L

    private fun face(
        size: WidgetSize = WidgetSize.LARGE,
        level: Int? = 68,
        pluggedLabel: String? = "discharging",
        timeLeftMin: Double? = 358.0,
        minutesToFull: Double? = null,
        drainOverall: Double? = 12.0,
        lastSampleTs: Long? = now - 60_000L,
    ) = WidgetFaces.face(
        size = size,
        level = level,
        pluggedLabel = pluggedLabel,
        timeLeftMin = timeLeftMin,
        minutesToFull = minutesToFull,
        drainOverall = drainOverall,
        lastSampleTs = lastSampleTs,
        now = now,
    )

    @Test
    fun `a measured widget leads with the estimate and states the level`() {
        val f = face()
        assertEquals("5 hr 58 min", f.headline)
        assertEquals("68% left · discharging", f.state)
        assertEquals(0.68f, f.fraction!!, 0.001f)
        assertEquals(WidgetStaleness.LIVE, f.staleness)
    }

    @Test
    fun `the small size drops the state down to what fits`() {
        // 2x1 has room for the level only; 4x1 keeps the plugged state.
        assertEquals("68% left", face(size = WidgetSize.SMALL).state)
        assertEquals("68% left · discharging", face(size = WidgetSize.WIDE).state)
    }

    @Test
    fun `nothing measured says so on the face with the reason`() {
        val f = face(level = null, timeLeftMin = null, lastSampleTs = null)
        assertNull(f.headline)
        assertEquals("Not measured", "Not measured")
        assertEquals("First reading after one full discharge", f.state)
        assertNull(f.fraction)
        assertEquals(WidgetStaleness.NOTHING, f.staleness)
    }

    @Test
    fun `a figure older than fifteen minutes says when it was read`() {
        val f = face(lastSampleTs = now - 20 * 60_000L)
        assertEquals(WidgetStaleness.AS_OF, f.staleness)
        assertTrue(f.state!!.startsWith("as of "))
        assertEquals("5 hr 58 min", f.headline)
    }

    @Test
    fun `a figure older than six hours says it is not updating`() {
        val f = face(lastSampleTs = now - 7 * 3_600_000L)
        assertEquals(WidgetStaleness.NOT_UPDATING, f.staleness)
        assertTrue(f.state!!.startsWith("Not updating since "))
    }

    @Test
    fun `the square carries time to full while charging and drain when not`() {
        val charging = face(size = WidgetSize.SQUARE, minutesToFull = 34.0)
        assertEquals("to full", charging.secondaryLabel)
        assertEquals("34 min", charging.secondaryValue)

        val onBattery = face(size = WidgetSize.SQUARE, minutesToFull = null)
        assertEquals("drain", onBattery.secondaryLabel)
        assertEquals("12.0 %/h", onBattery.secondaryValue)
    }

    @Test
    fun `the square says not measured rather than inventing a drain rate`() {
        val f = face(size = WidgetSize.SQUARE, drainOverall = null, minutesToFull = null)
        assertEquals("not measured", f.secondaryValue)
    }

    @Test
    fun `the other sizes carry no second figure`() {
        for (size in listOf(WidgetSize.SMALL, WidgetSize.WIDE, WidgetSize.LARGE)) {
            assertNull(face(size = size).secondaryValue)
        }
    }

    @Test
    fun `the widget provider never polls`() {
        // A periodic widget poll would cost battery to redraw a figure the service already has.
        val xml = File("src/main/res/xml/watt_widget_info.xml").readText()
        assertTrue(xml.contains("android:updatePeriodMillis=\"0\""))
        assertTrue(xml.contains("android:resizeMode=\"horizontal|vertical\""))
    }

    @Test
    fun `the widget is declared in the manifest`() {
        val manifest = File("src/main/AndroidManifest.xml").readText()
        assertTrue(manifest.contains("WattWidgetReceiver"))
        assertTrue(manifest.contains("android.appwidget.action.APPWIDGET_UPDATE"))
    }
}
