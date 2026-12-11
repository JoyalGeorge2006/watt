package com.joyalgeorge.watt.domain.rollup

import com.joyalgeorge.watt.ui.CurvePoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CurveCodecTest {

    @Test
    fun `a curve survives being stored and read back`() {
        val points = listOf(
            CurvePoint(0.0, 40, 18.432),
            CurvePoint(12.5, 55, 9.1),
            CurvePoint(60.0, 100, null),
        )

        val decoded = CurveCodec.decode(CurveCodec.encode(points))

        assertEquals(3, decoded.size)
        assertEquals(0.0, decoded[0].minutes, 0.001)
        assertEquals(40, decoded[0].level)
        assertEquals(18.432, decoded[0].watts!!, 0.001)
        assertEquals(12.5, decoded[1].minutes, 0.001)
        assertEquals(null, decoded[2].watts)
    }

    @Test
    fun `a curve with no measured current keeps the gap`() {
        val text = CurveCodec.encode(listOf(CurvePoint(1.0, 50, null)))

        assertTrue(text.endsWith(","))
        assertEquals(null, CurveCodec.decode(text).single().watts)
    }

    @Test
    fun `nothing stored decodes to no points`() {
        assertEquals(0, CurveCodec.decode(null).size)
        assertEquals(0, CurveCodec.decode("").size)
    }

    @Test
    fun `a damaged cell is skipped instead of breaking the curve`() {
        val decoded = CurveCodec.decode("1.00,40,18.000;rubbish;2.00,41,")

        assertEquals(2, decoded.size)
        assertEquals(40, decoded[0].level)
        assertEquals(41, decoded[1].level)
    }
}
