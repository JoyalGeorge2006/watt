package com.joyalgeorge.watt.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.joyalgeorge.watt.domain.Confidence
import com.joyalgeorge.watt.domain.Format
import com.joyalgeorge.watt.ui.WattUi
import com.joyalgeorge.watt.ui.components.Caption
import com.joyalgeorge.watt.ui.components.EmptyChartPlaceholder
import com.joyalgeorge.watt.ui.components.NotMeasured
import com.joyalgeorge.watt.ui.components.PillChip
import com.joyalgeorge.watt.ui.components.PlatformHealthCard
import com.joyalgeorge.watt.ui.components.SectionLabel
import com.joyalgeorge.watt.ui.components.TrendChart
import com.joyalgeorge.watt.ui.components.WattCard
import com.joyalgeorge.watt.ui.components.WattDestination
import com.joyalgeorge.watt.ui.components.WattHeader
import com.joyalgeorge.watt.ui.components.WattNavBar
import com.joyalgeorge.watt.ui.components.WavyBar
import java.util.Locale

@Composable
fun HealthScreen(
    ui: WattUi,
    onSelect: (WattDestination) -> Unit,
    onSettings: () -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = { WattNavBar(WattDestination.HEALTH, onSelect) },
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
                WattHeader(title = "Health", supporting = verdict(ui), onSettings = onSettings)
            }
            item {
                WattCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SectionLabel("Capacity")
                    Spacer(Modifier.height(6.dp))
                    if (ui.capacityMah != null && ui.designMah != null) {
                        val healthPct = 100.0 - (ui.lostPct ?: 0.0)
                        Text(
                            text = "${healthPct.toInt()}%",
                            style = MaterialTheme.typography.displayLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.height(16.dp))
                        WavyBar(progress = (healthPct / 100.0).toFloat())
                        Spacer(Modifier.height(12.dp))
                        Caption(
                            left = "${Format.mah(ui.capacityMah)} of ${Format.mah(ui.designMah)} design",
                            right = "",
                        )
                        Spacer(Modifier.height(12.dp))
                        val error = ui.capacityErrorPct
                        val confidence = confidenceLabel(ui.capacityConfidence)
                        if (error != null && confidence != null) {
                            PillChip(
                                text = String.format(Locale.US, "± %.1f%% · %s", error, confidence),
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        val cycles = Format.cycles(ui.cyclesUsed)
                        if (ui.lostPct != null && cycles != null) {
                            NotMeasured(
                                text = String.format(Locale.US, "%.1f%% lost over %s cycles.", ui.lostPct, trimCycles(cycles)),
                            )
                        } else {
                            NotMeasured("Capacity is measured from charges that moved at least 15%.")
                        }
                    } else {
                        Text(
                            text = "Not measured",
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(14.dp))
                        WavyBar(progress = 0f)
                        Spacer(Modifier.height(14.dp))
                        NotMeasured(
                            text = if (ui.designMah == null) {
                                "This phone does not report a design capacity, so health cannot be stated as a " +
                                    "percentage. Set it in Settings and Watt will compare its own measurements to it."
                            } else {
                                "No charge has moved enough charge yet. Watt measures capacity from the charge " +
                                    "counter across a charge that adds at least 15%."
                            },
                        )
                    }
                }
            }
            item {
                PlatformHealthCard(ui = ui, modifier = Modifier.padding(horizontal = 16.dp))
            }
            item {
                WattCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SectionLabel(
                        text = "Capacity trend",
                        trailing = if (ui.trend.isNotEmpty()) "${ui.trend.size} charges" else null,
                    )
                    Spacer(Modifier.height(10.dp))
                    if (ui.trend.size >= 2) {
                        TrendChart(points = ui.trend)
                        Spacer(Modifier.height(8.dp))
                        Caption(
                            left = "First charge ${Format.mah(ui.trend.first().mah)}",
                            right = "Latest ${Format.mah(ui.trend.last().mah)}",
                        )
                    } else {
                        EmptyChartPlaceholder("Not measured yet. Two measured charges draw the trend.")
                    }
                }
            }
            item {
                WattCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SectionLabel("What it means")
                    Spacer(Modifier.height(8.dp))
                    val years = Format.years(ui.yearsTo80)
                    if (years != null && ui.chargesPerMonth != null) {
                        Text(
                            text = "$years to 80% at ${ui.chargesPerMonth.toInt()} charges a month.",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.height(8.dp))
                        val cycles = Format.cycles(ui.cyclesUsed)
                        NotMeasured(
                            text = if (cycles != null) {
                                "${trimCycles(cycles)} of ${ui.ratedCycles} cycles used."
                            } else {
                                "${ui.ratedCycles} rated cycles."
                            },
                        )
                    } else {
                        NotMeasured(
                            text = "Not measured yet. This needs a measured capacity, a design capacity and at " +
                                "least five cycles of history.",
                        )
                    }
                }
            }
        }
    }
}

private fun trimCycles(value: String): String =
    if (value.endsWith(".00")) value.dropLast(3) else value

private fun confidenceLabel(confidence: Confidence?): String? = when (confidence) {
    Confidence.HIGH -> "high confidence"
    Confidence.MEDIUM -> "medium confidence"
    Confidence.LOW -> "low confidence"
    null -> null
}

private fun verdict(ui: WattUi): String {
    val lost = ui.lostPct
    return when {
        lost == null -> "Nothing measured yet."
        lost < 10 -> "Your battery is fine."
        lost < 20 -> "Your battery has lost some capacity."
        else -> "Your battery is worn."
    }
}
