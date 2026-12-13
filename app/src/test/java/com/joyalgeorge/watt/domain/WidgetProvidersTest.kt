package com.joyalgeorge.watt.domain

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * What the launcher is actually offered. One responsive provider shows a single entry in the picker,
 * which is why he could not find four widgets; there must be four providers, each declaring its own
 * cell size and its own refresh floor.
 */
class WidgetProvidersTest {

    private val xmlDir = File("src/main/res/xml")
    private val sizes = listOf("2x1" to (2 to 1), "4x1" to (4 to 1), "4x2" to (4 to 2), "2x2" to (2 to 2))

    @Test
    fun `each size has its own provider`() {
        for ((name, _) in sizes) {
            assertTrue("missing $name", File(xmlDir, "watt_widget_$name.xml").exists())
        }
    }

    @Test
    fun `each provider declares its own cells, not the same two by one`() {
        for ((name, cells) in sizes) {
            val xml = File(xmlDir, "watt_widget_$name.xml").readText()
            assertTrue("$name width", xml.contains("android:targetCellWidth=\"${cells.first}\""))
            assertTrue("$name height", xml.contains("android:targetCellHeight=\"${cells.second}\""))
        }
    }

    @Test
    fun `every provider has an operating-system refresh floor`() {
        for ((name, _) in sizes) {
            val xml = File(xmlDir, "watt_widget_$name.xml").readText()
            assertTrue("$name refresh", xml.contains("android:updatePeriodMillis=\"1800000\""))
        }
    }

    @Test
    fun `the manifest registers four receivers, one per provider`() {
        val manifest = File("src/main/AndroidManifest.xml").readText()
        for (receiver in listOf(
            "WattWidgetSmallReceiver",
            "WattWidgetWideReceiver",
            "WattWidgetLargeReceiver",
            "WattWidgetSquareReceiver",
        )) {
            assertTrue("missing $receiver", manifest.contains(receiver))
        }
        assertEquals(4, Regex("android.appwidget.provider").findAll(manifest).count())
    }

    @Test
    fun `no provider ships a static preview layout`() {
        // A previewLayout is a placeholder the picker draws instead of the widget: with the library's
        // loading layout the picker showed a spinner that never resolved.
        for ((name, _) in sizes) {
            val xml = File(xmlDir, "watt_widget_$name.xml").readText()
            assertTrue("$name has a static preview", !xml.contains("previewLayout"))
            assertTrue("$name loading layout", !xml.contains("glance_default_loading_layout"))
        }
    }

    @Test
    fun `the throttle lets the first push through and holds the next within a minute`() {
        val now = 1_000_000L
        assertTrue(com.joyalgeorge.watt.widget.WidgetRefresh.shouldPush(now, 0L, force = false))
        assertTrue(!com.joyalgeorge.watt.widget.WidgetRefresh.shouldPush(now, now - 30_000L, force = false))
        assertTrue(com.joyalgeorge.watt.widget.WidgetRefresh.shouldPush(now, now - 60_000L, force = false))
        assertTrue(com.joyalgeorge.watt.widget.WidgetRefresh.shouldPush(now, now - 1_000L, force = true))
    }
}
