package com.joyalgeorge.watt.domain.rollup

import com.joyalgeorge.watt.ui.CurvePoint
import java.util.Locale

/**
 * Stores a session's measured curve as one text column, so a session keeps its real curve after the
 * samples behind it are pruned. "minutes,level,watts" per point, points separated by ';'. An empty
 * watts cell means the phone reported no current for that point.
 */
object CurveCodec {

    fun encode(points: List<CurvePoint>): String = points.joinToString(";") { point ->
        val watts = point.watts?.let { String.format(Locale.US, "%.3f", it) } ?: ""
        String.format(Locale.US, "%.2f", point.minutes) + "," + point.level + "," + watts
    }

    fun decode(text: String?): List<CurvePoint> {
        if (text.isNullOrEmpty()) return emptyList()
        return text.split(";").mapNotNull { cell ->
            val parts = cell.split(",")
            if (parts.size != 3) return@mapNotNull null
            val minutes = parts[0].toDoubleOrNull() ?: return@mapNotNull null
            val level = parts[1].toIntOrNull() ?: return@mapNotNull null
            val watts = if (parts[2].isEmpty()) null else parts[2].toDoubleOrNull()
            CurvePoint(minutes = minutes, level = level, watts = watts)
        }
    }
}
