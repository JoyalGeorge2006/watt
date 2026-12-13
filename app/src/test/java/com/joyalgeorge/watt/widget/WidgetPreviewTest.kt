package com.joyalgeorge.watt.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The picker contract, checked without a launcher.
 *
 * At 0.5.2 the picker showed a white cell with only the app icon, because no provider declared a
 * preview at all. These tests fail if that can happen again: every provider must declare a
 * previewImage, the image it points at must exist, and it must be drawn at the provider's own size.
 */
class WidgetPreviewTest {

    private val res: File = listOf(File("src/main/res"), File("app/src/main/res"))
        .firstOrNull { it.isDirectory }
        ?: error("could not find res from ${File(".").absolutePath}")

    private val providers = listOf(
        Triple("watt_widget_2x1", 171, 80),
        Triple("watt_widget_4x1", 363, 80),
        Triple("watt_widget_2x2", 171, 171),
        Triple("watt_widget_4x2", 363, 171),
    )

    @Test
    fun `every provider declares a preview image`() {
        for ((name, _, _) in providers) {
            val xml = File(res, "xml/$name.xml").readText()
            assertTrue(
                "$name has no previewImage, so the launcher falls back to the app icon",
                xml.contains("android:previewImage="),
            )
        }
    }

    @Test
    fun `the preview image each provider points at exists at the provider's own size`() {
        for ((name, wDp, hDp) in providers) {
            val xml = File(res, "xml/$name.xml").readText()
            val ref = Regex("android:previewImage=\"@drawable/([a-z0-9_]+)\"").find(xml)
                ?: error("$name declares no drawable previewImage")
            val drawable = ref.groupValues[1]
            val file = listOf("drawable-nodpi", "drawable").map { File(res, "$it/$drawable.png") }
                .firstOrNull { it.isFile }
                ?: error("$name points at @drawable/$drawable but no such png exists")
            val (w, h) = pngSize(file)
            val density = WidgetPreviewRenderer.DENSITY
            assertEquals("$drawable width", (wDp * density).toInt(), w)
            assertEquals("$drawable height", (hDp * density).toInt(), h)
        }
    }

    @Test
    fun `every provider still declares the cell size the launcher needs`() {
        for ((name, _, _) in providers) {
            val xml = File(res, "xml/$name.xml").readText()
            assertTrue("$name has no targetCellWidth", xml.contains("android:targetCellWidth="))
            assertTrue("$name has no targetCellHeight", xml.contains("android:targetCellHeight="))
            assertTrue("$name has no description", xml.contains("android:description="))
        }
    }

    private fun pngSize(file: File): Pair<Int, Int> {
        val bytes = file.readBytes()
        require(bytes.size > 24 && bytes[1] == 'P'.code.toByte()) { "${file.name} is not a png" }
        fun int(at: Int) = ((bytes[at].toInt() and 0xFF) shl 24) or
            ((bytes[at + 1].toInt() and 0xFF) shl 16) or
            ((bytes[at + 2].toInt() and 0xFF) shl 8) or
            (bytes[at + 3].toInt() and 0xFF)
        return int(16) to int(20)
    }
}
