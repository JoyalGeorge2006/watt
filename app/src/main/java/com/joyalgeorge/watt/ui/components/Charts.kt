package com.joyalgeorge.watt.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.joyalgeorge.watt.domain.TrendPoint
import com.joyalgeorge.watt.ui.CurvePoint

/** Drain by hour: one rounded bar per hour, empty hours drawn as a baseline tick. */
@Composable
fun HourlyBars(
    values: List<Double?>,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    val empty = MaterialTheme.colorScheme.outlineVariant
    val max = values.filterNotNull().maxOrNull()?.takeIf { it > 0 } ?: 1.0
    Box(modifier = modifier.fillMaxWidth().height(150.dp)) {
        Canvas(modifier = Modifier.fillMaxWidth().height(150.dp)) {
            if (values.isEmpty()) return@Canvas
            val count = values.size
            val slot = size.width / count
            val barWidth = slot * 0.52f
            val radius = CornerRadius(barWidth / 2f, barWidth / 2f)
            val baseline = size.height - 6.dp.toPx()
            values.forEachIndexed { index, value ->
                val x = index * slot + (slot - barWidth) / 2f
                if (value == null || value <= 0.0) {
                    drawRoundRect(
                        color = empty,
                        topLeft = Offset(x, baseline - 4.dp.toPx()),
                        size = Size(barWidth, 4.dp.toPx()),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                    )
                } else {
                    val h = (value / max).toFloat().coerceIn(0.06f, 1f) * (size.height - 10.dp.toPx())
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

@Composable
fun HourAxis(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        listOf("12a", "6a", "12p", "6p", "12a").forEach { label ->
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Capacity trend: measured capacity per session, drawn as a line with a soft band. */
/**
 * One dot per charge session. Measured sessions are accent coloured, sessions rejected as too short
 * or without a counter are drawn grey so it is visible what was thrown away.
 */
@Composable
fun CapacityScatter(
    points: List<com.joyalgeorge.watt.ui.CapacityPoint>,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    val rejectedColor = MaterialTheme.colorScheme.outline
    val measured = points.mapNotNull { it.mah }
    val low = measured.minOrNull()
    val high = measured.maxOrNull()
    Box(modifier = modifier.fillMaxWidth().height(120.dp)) {
        Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
            if (points.isEmpty()) return@Canvas
            val padX = 6.dp.toPx()
            val padY = 12.dp.toPx()
            val firstTs = points.minOf { it.ts }
            val lastTs = points.maxOf { it.ts }
            val spanX = (size.width - padX * 2).coerceAtLeast(1f)
            val spanY = (size.height - padY * 2).coerceAtLeast(1f)
            val lowValue = low
            val highValue = high
            points.forEach { point ->
                val fx = if (lastTs > firstTs) (point.ts - firstTs).toFloat() / (lastTs - firstTs) else 0.5f
                val mah = point.mah
                val fy = if (mah != null && lowValue != null && highValue != null && highValue > lowValue) {
                    ((mah - lowValue) / (highValue - lowValue)).toFloat()
                } else {
                    0.5f
                }
                val x = padX + fx * spanX
                val y = size.height - padY - fy * spanY
                drawCircle(
                    color = if (point.rejected) rejectedColor else accent,
                    radius = 3.5.dp.toPx(),
                    center = Offset(x, y),
                    alpha = if (point.rejected) 0.7f else 1f,
                )
            }
        }
    }
}

@Composable
fun TrendChart(
    points: List<TrendPoint>,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    val band = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
    Box(modifier = modifier.fillMaxWidth().height(120.dp)) {
        Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
            if (points.size < 2) return@Canvas
            val values = points.map { it.mah.toFloat() }
            val minV = values.min()
            val maxV = values.max()
            val span = (maxV - minV).takeIf { it > 1f } ?: (maxV * 0.02f).coerceAtLeast(1f)
            val padY = 14.dp.toPx()
            val usable = size.height - padY * 2
            fun y(v: Float) = padY + usable * (1f - (v - minV) / span)
            fun x(i: Int) = size.width * (i.toFloat() / (points.size - 1))

            val path = Path()
            points.forEachIndexed { i, _ ->
                if (i == 0) path.moveTo(x(i), y(values[i])) else path.lineTo(x(i), y(values[i]))
            }
            drawPath(path, color = band, style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round))
            drawPath(path, color = accent, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
            drawCircle(accent, radius = 4.dp.toPx(), center = Offset(x(0), y(values.first())))
            drawCircle(accent, radius = 4.dp.toPx(), center = Offset(x(points.lastIndex), y(values.last())))
        }
    }
}

/** One charge session: level over time. */
@Composable
fun CurveChart(
    points: List<CurvePoint>,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    Box(modifier = modifier.fillMaxWidth().height(190.dp)) {
        Canvas(modifier = Modifier.fillMaxWidth().height(190.dp)) {
            if (points.size < 2) return@Canvas
            val maxMinutes = points.maxOf { it.minutes }.takeIf { it > 0 } ?: 1.0
            val padY = 12.dp.toPx()
            val usable = size.height - padY * 2
            fun x(minutes: Double) = (size.width * (minutes / maxMinutes)).toFloat()
            fun y(level: Int) = padY + usable * (1f - level / 100f)
            val path = Path()
            points.forEachIndexed { i, p ->
                if (i == 0) path.moveTo(x(p.minutes), y(p.level)) else path.lineTo(x(p.minutes), y(p.level))
            }
            drawPath(path, color = accent, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
            drawCircle(accent, radius = 4.5.dp.toPx(), center = Offset(x(points.first().minutes), y(points.first().level)))
            drawCircle(accent, radius = 4.5.dp.toPx(), center = Offset(x(points.last().minutes), y(points.last().level)))
        }
    }
}

@Composable
fun ChartCaption(startLabel: String, endLabel: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().padding(top = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(startLabel, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(endLabel, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun Caption(left: String, right: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(left, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(right, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun EmptyChartPlaceholder(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxWidth().height(120.dp),
        contentAlignment = androidx.compose.ui.Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

internal fun Color.unused() = this
