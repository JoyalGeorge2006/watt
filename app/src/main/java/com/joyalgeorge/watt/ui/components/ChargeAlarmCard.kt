package com.joyalgeorge.watt.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Charge alarm block shared by the Now and Charge pages. */
@Composable
fun ChargeAlarmCard(
    threshold: Int,
    quietStart: Int,
    quietEnd: Int,
    level: Int?,
    onThresholdChange: (Int) -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "Charge alarm",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = "$threshold%",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary,
        )
    }
    Spacer(Modifier.height(14.dp))
    WattSlider(
        value = threshold,
        valueRange = 50..100,
        onValueChange = onThresholdChange,
    )
    Spacer(Modifier.height(16.dp))
    val toTarget = level?.let { com.joyalgeorge.watt.domain.Estimates.wearCost(it, threshold) }
    val toFull = level?.let { com.joyalgeorge.watt.domain.Estimates.wearCostToFull(it) }
    Text(
        text = if (toTarget != null && toFull != null) {
            String.format(
                java.util.Locale.US,
                "Stopping at %d%% from %d%% moves %.2f of a cycle. Going to 100%% moves %.2f.",
                threshold,
                level,
                toTarget,
                toFull,
            )
        } else {
            "Stopping at $threshold% costs less than a full charge. Watt will show the figure once it has read the level."
        },
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(6.dp))
    Text(
        text = "Cycle cost is charge moved as a share of the pack. It does not model the extra wear of sitting at full.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(16.dp))
    QuietHoursChip(startMinutes = quietStart, endMinutes = quietEnd)
}

/**
 * The alarm on a page surface: the threshold and its slider stay, because the slider is a control,
 * and what the threshold costs the pack lives on the card's own page.
 */
@Composable
fun AlarmFaceCard(ui: com.joyalgeorge.watt.ui.WattUi, onThresholdChange: (Int) -> Unit, onClick: () -> Unit) {
    WattCard(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .clickable { onClick() },
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Charge alarm",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${ui.alarmThreshold}%",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            androidx.compose.material3.Icon(
                imageVector = Icons.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(14.dp))
        WattSlider(value = ui.alarmThreshold, valueRange = 50..100, onValueChange = onThresholdChange)
    }
}
