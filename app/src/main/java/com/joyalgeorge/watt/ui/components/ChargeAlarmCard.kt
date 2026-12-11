package com.joyalgeorge.watt.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
    Text(
        text = "Charging to $threshold% instead of 100% roughly halves the wear each charge costs.",
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(16.dp))
    QuietHoursChip(startMinutes = quietStart, endMinutes = quietEnd)
}
