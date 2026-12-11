package com.joyalgeorge.watt.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.joyalgeorge.watt.ui.theme.LocalWattColors
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.joyalgeorge.watt.domain.Format
import com.joyalgeorge.watt.domain.Units
import com.joyalgeorge.watt.ui.WattUi
import java.util.Locale
import kotlin.math.abs

/** Where a reading sits against the thresholds the reading is judged by. */
enum class ReadingBand { GOOD, WARM, HOT }

@Composable
fun bandColor(band: ReadingBand): Color {
    val colors = LocalWattColors.current
    return when (band) {
        ReadingBand.GOOD -> colors.good
        ReadingBand.WARM -> colors.warn
        ReadingBand.HOT -> colors.hot
    }
}

object ReadingThresholds {
    /** Current in mA: 1.5 A is a normal charge, 2.5 A and up is fast charging. */
    fun currentBand(ma: Double): ReadingBand = when {
        abs(ma) < 1_500 -> ReadingBand.GOOD
        abs(ma) < 2_500 -> ReadingBand.WARM
        else -> ReadingBand.HOT
    }

    fun currentFraction(ma: Double): Float = (abs(ma) / 3_000.0).toFloat().coerceIn(0.02f, 1f)

    /** Pack voltage in volts. */
    fun voltageBand(v: Double): ReadingBand = when {
        v < 3.3 || v > 4.35 -> ReadingBand.HOT
        v < 3.6 || v > 4.25 -> ReadingBand.WARM
        else -> ReadingBand.GOOD
    }

    fun voltageFraction(v: Double): Float = ((v - 3.0) / 1.5).toFloat().coerceIn(0.02f, 1f)

    /** Battery temperature in °C. */
    fun temperatureBand(c: Double): ReadingBand = when {
        c >= 42.0 -> ReadingBand.HOT
        c >= 38.0 -> ReadingBand.WARM
        c < 10.0 -> ReadingBand.WARM
        else -> ReadingBand.GOOD
    }

    fun temperatureFraction(c: Double): Float = ((c - 15.0) / 30.0).toFloat().coerceIn(0.02f, 1f)
}

/**
 * The three live readings from the phone, each with a bar that turns from green to red as the
 * reading climbs. Every figure is the raw property the phone reported; the current is only shown
 * once its scale and sign have been learned from the charge counter.
 */
@Composable
fun LiveReadingsCard(ui: WattUi, modifier: Modifier = Modifier) {
    WattCard(modifier = modifier) {
        SectionLabel(
            text = "Live",
            trailing = if (ui.charging) "charging" else "discharging",
        )
        Spacer(Modifier.height(10.dp))

        val current = ui.currentMa
        if (current != null) {
            ReadingRow(
                label = "Current",
                value = String.format(Locale.US, "%+.0f mA", current),
                caption = if (current >= 0) "into the battery" else "out of the battery",
                fraction = ReadingThresholds.currentFraction(current),
                band = ReadingThresholds.currentBand(current),
            )
        } else {
            ReadingRow(
                label = "Current",
                value = "not measured",
                caption = if (ui.currentCalibrated) {
                    "This phone did not report current."
                } else {
                    "Learning this phone's unit and sign from the charge counter " +
                        "(${ui.currentCalibrationPairs} of 4 comparisons)."
                },
                fraction = 0f,
                band = null,
            )
        }
        Spacer(Modifier.height(14.dp))

        val voltage = ui.voltageV
        if (voltage != null) {
            ReadingRow(
                label = "Voltage",
                value = String.format(Locale.US, "%.2f V", voltage),
                caption = "pack voltage",
                fraction = ReadingThresholds.voltageFraction(voltage),
                band = ReadingThresholds.voltageBand(voltage),
            )
        } else {
            ReadingRow(
                label = "Voltage",
                value = "not measured",
                caption = "This phone did not report voltage.",
                fraction = 0f,
                band = null,
            )
        }
        Spacer(Modifier.height(14.dp))

        val temperature = ui.temperatureC
        if (temperature != null) {
            ReadingRow(
                label = "Temperature",
                value = Format.temperature(temperature, ui.units) ?: "",
                caption = "battery sensor",
                fraction = ReadingThresholds.temperatureFraction(temperature),
                band = ReadingThresholds.temperatureBand(temperature),
            )
        } else {
            ReadingRow(
                label = "Temperature",
                value = "not measured",
                caption = "This phone did not report a battery temperature.",
                fraction = 0f,
                band = null,
            )
        }
    }
}

@Composable
private fun ReadingRow(
    label: String,
    value: String,
    caption: String,
    fraction: Float,
    band: ReadingBand?,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = if (band == null) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )
        }
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        ) {
            if (band != null && fraction > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(bandColor(band)),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = caption,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun UnitsNote(units: Units, modifier: Modifier = Modifier) {
    Text(
        text = "Units: ${units.label}, ${units.temperatureLabel}",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(top = 4.dp).width(0.dp),
    )
}
