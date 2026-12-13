package com.joyalgeorge.watt.widget

import com.joyalgeorge.watt.domain.WidgetSize
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Renders the widget's composition with the platform's own drawing, at the real pixel size of every
 * provider, and writes the images out.
 *
 * These are the picker's `previewImage` assets and the render we look at before shipping. The test
 * fails if a render comes back blank or the wrong size, so a preview can never ship empty the way
 * the picker did at 0.5.2.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class WidgetPreviewRenderTest {

    @Test
    fun `every size renders to a real image at the widget's own pixel size`() {
        val outDir = File("build/preview-render").apply { mkdirs() }
        for (size in WidgetSize.entries) {
            val bitmap = WidgetPreviewRenderer.render(size)
            val (wDp, hDp) = WidgetPreviewRenderer.boxDp(size)
            val expectedW = (wDp * WidgetPreviewRenderer.DENSITY).toInt()
            val expectedH = (hDp * WidgetPreviewRenderer.DENSITY).toInt()
            assertTrue("$size rendered ${bitmap.width}x${bitmap.height}", bitmap.width == expectedW)
            assertTrue("$size rendered ${bitmap.width}x${bitmap.height}", bitmap.height == expectedH)

            // not blank: the block colour fills a pixel well inside the shape, and the level's
            // accent appears in the trailing column
            val insideBlock = bitmap.getPixel(bitmap.width / 2, 4)
            assertTrue("$size block pixel was blank", insideBlock != 0)
            val tallyX = bitmap.width - (16 * WidgetPreviewRenderer.DENSITY).toInt() - 8
            var accentSeen = false
            for (y in 0 until bitmap.height) {
                val p = bitmap.getPixel(tallyX, y)
                if (p != insideBlock && p != 0) { accentSeen = true; break }
            }
            assertTrue("$size drew no level pills", accentSeen)

            val file = File(outDir, "widget_preview_${size.name.lowercase()}.png")
            file.outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
            assertTrue("$size wrote no file", file.length() > 0)
        }
    }
}
