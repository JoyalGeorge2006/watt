package com.joyalgeorge.watt.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.joyalgeorge.watt.domain.Format
import com.joyalgeorge.watt.ui.WattUi
import com.joyalgeorge.watt.ui.components.Caption
import com.joyalgeorge.watt.ui.components.ChargeAlarmCard
import com.joyalgeorge.watt.ui.components.ConfidenceLine
import com.joyalgeorge.watt.ui.components.NotMeasured
import com.joyalgeorge.watt.ui.components.PillChip
import com.joyalgeorge.watt.ui.components.SectionLabel
import com.joyalgeorge.watt.ui.components.UnmeasuredValue
import com.joyalgeorge.watt.ui.components.WattCard
import com.joyalgeorge.watt.ui.components.WattDestination
import com.joyalgeorge.watt.ui.components.WattHeader
import com.joyalgeorge.watt.ui.components.WattNavBar
import com.joyalgeorge.watt.ui.components.WavyBar

@Composable
fun NowScreen(
    ui: WattUi,
    onSelect: (WattDestination) -> Unit,
    onSettings: () -> Unit,
    onThresholdChange: (Int) -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = { WattNavBar(WattDestination.NOW, onSelect) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = padding.calculateTopPadding(),
                bottom = padding.calculateBottomPadding() + 28.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                WattHeader(
                    title = "Now",
                    supporting = supportingLine(ui),
                    onSettings = onSettings,
                )
            }
            item {
                WattCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SectionLabel("Time left")
                    Spacer(Modifier.height(6.dp))
                    val duration = Format.duration(ui.timeLeftMin)
                    if (duration != null) {
                        Text(
                            text = duration,
                            style = MaterialTheme.typography.displayLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    } else {
                        UnmeasuredValue(
                            reason = "Time left needs a discharge it has measured: a rate and the hours " +
                                "it was measured over.",
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    WavyBar(progress = (ui.level ?: 0) / 100f)
                    Spacer(Modifier.height(12.dp))
                    Caption(
                        left = if (ui.level != null) "${ui.level}% left" else "Level not reported",
                        right = Format.mah(ui.counterMah) ?: "Charge counter not reported",
                    )
                    if (ui.timeLeftConfidence != null) {
                        Spacer(Modifier.height(12.dp))
                        ConfidenceLine(ui.timeLeftConfidence)
                    }
                    Spacer(Modifier.height(12.dp))
                    val rate = Format.rate(ui.drainScreenOn)
                    if (rate != null) {
                        NotMeasured(
                            text = "Screen on $rate %/h, learned over ${ui.learnedCharges} full " +
                                (if (ui.learnedCharges == 1) "charge" else "charges") + ".",
                        )
                    } else {
                        NotMeasured(
                            text = "Not measured yet. Watt needs a full discharge window before it can " +
                                "give you a rate rather than a guess.",
                        )
                    }
                }
            }
            item {
                WattCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        com.joyalgeorge.watt.ui.components.NavGlyph(
                            destination = WattDestination.CHARGE,
                            modifier = Modifier.size(30.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.width(16.dp))
                        androidx.compose.foundation.layout.Column {
                            val fullBy = ui.fullByTs
                            if (fullBy != null) {
                                Text(
                                    text = "Full by ${Format.clock(fullBy)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(Modifier.height(4.dp))
                                val minutes = Format.duration(ui.minutesToFull)
                                val level = ui.level
                                Text(
                                    text = if (level != null) {
                                        "$minutes from $level% on ${ui.minutesToFullSource ?: "your charger"}"
                                    } else {
                                        "$minutes on ${ui.minutesToFullSource ?: "your charger"}"
                                    },
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (ui.minutesToFullConfidence != null) {
                                    Spacer(Modifier.height(10.dp))
                                    ConfidenceLine(ui.minutesToFullConfidence)
                                }
                            } else {
                                Text(
                                    text = "Time to full not measured",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(Modifier.height(4.dp))
                                NotMeasured(
                                    text = "This needs one recorded charge that reaches full on your charger.",
                                )
                            }
                        }
                    }
                }
            }
            item {
                WattCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    ChargeAlarmCard(
                        threshold = ui.alarmThreshold,
                        quietStart = ui.quietStart,
                        quietEnd = ui.quietEnd,
                        onThresholdChange = onThresholdChange,
                    )
                }
            }
        }
    }
}

private fun supportingLine(ui: WattUi): String {
    val level = ui.level ?: return "Waiting for the battery service"
    return "$level% · ${ui.pluggedLabel ?: "discharging"}"
}
