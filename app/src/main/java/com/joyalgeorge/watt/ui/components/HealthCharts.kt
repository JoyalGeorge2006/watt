package com.joyalgeorge.watt.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.joyalgeorge.watt.domain.DailyWear
import com.joyalgeorge.watt.domain.ScatterPlot
import kotlin.math.max
import kotlin.math.min

/**
 * Every colour the wear charts draw comes from the active [ColorScheme], so the page follows the
 * dynamic scheme and the Amber scheme without a second palette. [contrast] is here so the colours
 * can be checked against the card they sit on in a unit test rather than by eye.
 */
object ChartPalette {

    /** Measured sessions are the accent; rejected ones are grey and smaller. */
    fun dot(scheme: ColorScheme, accepted: Boolean): Color =
        if (accepted) scheme.primary else scheme.onSurfaceVariant

    /** A day with no measurable charge keeps its slot as a short tick. */
    fun emptyTick(scheme: ColorScheme): Color = scheme.outlineVariant

    /** The median hairline behind the scatter. */
    fun medianLine(scheme: ColorScheme): Color = scheme.outline

    /** WCAG relative contrast between two opaque colours. */
    fun contrast(a: Color, b: Color): Double {
        val first = a.luminance().toDouble()
        val second = b.luminance().toDouble()
        val lighter = max(first, second)
        val darker = min(first, second)
        return (lighter + 0.05) / (darker + 0.05)
    }
}

/**
 * One dot per charge session: capacity the session implies against the time it happened. Rejected
 * sessions are drawn grey instead of being dropped, so a month of short top-ups looks like a month
 * of short top-ups rather than an empty chart.
 */
@Composable
fun SessionScatter(
    plot: ScatterPlot,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val accent = ChartPalette.dot(scheme, accepted = true)
    val rejected = ChartPalette.dot(scheme, accepted = false)
    val median = ChartPalette.medianLine(scheme)
    val dots = plot.points.filter { it.mah != null }
    val label = "Capacity per charge: ${plot.measured} measured, ${plot.rejected} rejected"
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(150.dp)
            .semantics { contentDescription = label },
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(150.dp)) {
            if (dots.isEmpty()) return@Canvas
            // The scale comes from the sessions the page trusts, so one wild rejected session cannot
            // flatten the measured ones; every dot is still drawn, clamped to the band if it falls out.
            val accepted = dots.filter { it.accepted }.map { it.mah!!.toFloat() }
            val basis = accepted.ifEmpty { dots.map { it.mah!!.toFloat() } }
            val low = basis.min()
            val high = basis.max()
            val span = (high - low).takeIf { it > 1f } ?: (high * 0.04f).coerceAtLeast(1f)
            val padY = 16.dp.toPx()
            val usable = size.height - padY * 2
            fun y(value: Float): Float =
                if (basis.size == 1) size.height / 2f
                else (padY + usable * (1f - (value - low) / span)).coerceIn(padY, padY + usable)
            val firstTs = dots.first().ts
            val lastTs = dots.last().ts
            val timeSpan = (lastTs - firstTs).coerceAtLeast(1L)
            fun x(ts: Long): Float =
                if (dots.size == 1) size.width / 2f
                else size.width * ((ts - firstTs).toFloat() / timeSpan)

            plot.medianMah?.let { centre ->
                val lineY = y(centre.toFloat())
                drawLine(
                    color = median,
                    start = Offset(0f, lineY),
                    end = Offset(size.width, lineY),
                    strokeWidth = 1.dp.toPx(),
                )
            }
            dots.forEach { point ->
                drawCircle(
                    color = if (point.accepted) accent else rejected,
                    radius = if (point.accepted) 4.5.dp.toPx() else 3.dp.toPx(),
                    center = Offset(x(point.ts), y(point.mah!!.toFloat())),
                )
            }
        }
    }
}

/** Wear summed per day: one rounded bar per day, quiet days drawn as a baseline tick. */
@Composable
fun DailyWearBars(
    days: List<DailyWear>,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val accent = scheme.primary
    val empty = ChartPalette.emptyTick(scheme)
    val top = days.mapNotNull { it.cycles }.maxOrNull()?.takeIf { it > 0 } ?: 1.0
    val measured = days.count { it.cycles != null }
    val label = "Wear by day: $measured of ${days.size} days measured"
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(130.dp)
            .semantics { contentDescription = label },
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(130.dp)) {
            if (days.isEmpty()) return@Canvas
            val slot = size.width / days.size
            val barWidth = slot * 0.52f
            val radius = CornerRadius(barWidth / 2f, barWidth / 2f)
            val baseline = size.height - 6.dp.toPx()
            days.forEachIndexed { index, day ->
                val x = index * slot + (slot - barWidth) / 2f
                val value = day.cycles
                if (value == null || value <= 0.0) {
                    drawRoundRect(
                        color = empty,
                        topLeft = Offset(x, baseline - 4.dp.toPx()),
                        size = Size(barWidth, 4.dp.toPx()),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                    )
                } else {
                    val h = (value / top).toFloat().coerceIn(0.06f, 1f) * (size.height - 10.dp.toPx())
                    drawRoundRect(
                        color = accent,
                        topLeft = Offset(x, baseline - h),
                        size = Size(barWidth, h),
                        cornerRadius = radius,
                    )
                }
            }
        }
    }
}

/** Legend for the scatter: the two dot kinds named, so grey never has to be guessed at. */
@Composable
fun ScatterLegend(
    measuredLabel: String,
    rejectedLabel: String,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LegendDot(color = ChartPalette.dot(scheme, accepted = true), size = 9, label = measuredLabel)
        LegendDot(color = ChartPalette.dot(scheme, accepted = false), size = 6, label = rejectedLabel)
    }
}

@Composable
private fun LegendDot(color: Color, size: Int, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(size.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
