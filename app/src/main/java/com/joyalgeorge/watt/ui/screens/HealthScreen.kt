package com.joyalgeorge.watt.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowRight
import com.joyalgeorge.watt.ui.components.BackHeader
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.joyalgeorge.watt.domain.AdviceState
import com.joyalgeorge.watt.domain.Confidence
import com.joyalgeorge.watt.domain.EstimateConfidence
import com.joyalgeorge.watt.domain.Format
import com.joyalgeorge.watt.domain.FullChargeAdvice
import com.joyalgeorge.watt.domain.HealthReport
import com.joyalgeorge.watt.domain.TopOffReport
import com.joyalgeorge.watt.domain.TopOffState
import com.joyalgeorge.watt.domain.TipPage
import com.joyalgeorge.watt.ui.WattUi
import com.joyalgeorge.watt.ui.components.Caption
import com.joyalgeorge.watt.ui.components.DailyWearBars
import com.joyalgeorge.watt.ui.components.EmptyChartPlaceholder
import com.joyalgeorge.watt.ui.components.NotMeasured
import com.joyalgeorge.watt.ui.components.PillChip
import com.joyalgeorge.watt.ui.components.ScatterLegend
import com.joyalgeorge.watt.ui.components.SectionLabel
import com.joyalgeorge.watt.ui.components.SessionScatter
import com.joyalgeorge.watt.ui.components.ConfidenceLine
import com.joyalgeorge.watt.ui.components.PlatformHealthCard
import com.joyalgeorge.watt.ui.components.TipHost
import com.joyalgeorge.watt.ui.components.TrendChart
import com.joyalgeorge.watt.ui.components.UnmeasuredValue
import com.joyalgeorge.watt.ui.components.WattCard
import com.joyalgeorge.watt.ui.components.WattDestination
import com.joyalgeorge.watt.ui.components.WattHeader
import com.joyalgeorge.watt.ui.components.WattNavBar
import com.joyalgeorge.watt.ui.components.WavyBar
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import com.joyalgeorge.watt.ui.components.QuietCard
import com.joyalgeorge.watt.domain.PlatformHealth

@Composable
fun HealthScreen(
    ui: WattUi,
    onSelect: (WattDestination) -> Unit,
    onSettings: () -> Unit,
    detail: WattDetail? = null,
    onBack: (() -> Unit)? = null,
    onOpenDetail: (WattDetail) -> Unit = {},
) {
    val health = ui.health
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
            if (detail == null) item { TipHost(page = TipPage.HEALTH, ui = ui) }
            if (detail != null && onBack != null) {
                item {
                    BackHeader(
                        title = detail.title,
                        supporting = detail.supporting,
                        onBack = onBack,
                    )
                }
            }
            item {
                if (detail == null) WattHeader(title = "Health", supporting = verdict(ui), onSettings = onSettings)
            }
            if (detail == null) {
                item {
                    WattCard(
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .clickable { onOpenDetail(WattDetail.CAPACITY) },
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                SectionLabel("Capacity")
                                Spacer(Modifier.height(6.dp))
                                if (ui.capacityMah != null && ui.designMah != null) {
                                    Text(
                                        text = "${(100.0 - (ui.lostPct ?: 0.0)).toInt()}%",
                                        style = MaterialTheme.typography.displayLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                } else {
                                    Text(
                                        text = "Not measured",
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = verdict(ui),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            if (detail == WattDetail.CAPACITY) {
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
                                left = Format.capacityAgainstDesign(ui.capacityMah, ui.designMah, ui.units) ?: "",
                                right = "",
                            )
                            Spacer(Modifier.height(12.dp))
                            val capacityConfidence = ui.capacityConfidence?.let {
                                EstimateConfidence(
                                    level = it,
                                    spreadPct = ui.capacityErrorPct,
                                    basis = ui.capacityBasis ?: "",
                                )
                            }
                            ConfidenceLine(capacityConfidence)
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
                            UnmeasuredValue(
                                reason = if (ui.designMah == null) {
                                    "This phone does not report a design capacity, so health cannot be stated as a " +
                                        "percentage. Set it in Settings and Watt will compare its own measurements to it."
                                } else {
                                    "No charge has moved enough charge yet. Watt measures capacity from the charge " +
                                        "counter across a charge that adds at least 15%."
                                },
                            )
                            Spacer(Modifier.height(14.dp))
                            WavyBar(progress = 0f)
                        }
                    }
                }
            }
            if (detail == null) {
                item {
                    QuietCard(
                        title = "Efficiency",
                        headline = health.efficiency?.let { String.format(Locale.US, "%.0f%%", it.percentPerCycle) },
                        state = health.efficiency?.let { "${it.sessions} charges" },
                        onClick = { onOpenDetail(WattDetail.EFFICIENCY) },
                    )
                }
                item {
                    val plot = health.scatter
                    QuietCard(
                        title = "Capacity per charge",
                        headline = if (plot.hasDots) Format.mah(plot.medianMah) else null,
                        state = if (plot.hasDots) "${plot.measured} measured" else null,
                        onClick = { onOpenDetail(WattDetail.CAPACITY_PER_CHARGE) },
                    )
                }
                item {
                    val days = health.dailyWear
                    QuietCard(
                        title = "Wear by day",
                        headline = if (days.any { it.cycles != null }) days.size.toString() else null,
                        state = if (days.any { it.cycles != null }) "days measured" else null,
                        onClick = { onOpenDetail(WattDetail.WEAR) },
                    )
                }
                item {
                    val advice = health.advice
                    QuietCard(
                        title = "Full charge once a month",
                        headline = when (advice.state) {
                            AdviceState.DONE -> "Done this month"
                            AdviceState.NEEDED -> "Charge full"
                            AdviceState.NOT_MEASURED -> null
                        },
                        state = when (advice.state) {
                            AdviceState.DONE -> advice.lastFullTs?.let { Format.dayMonth(it) }
                            AdviceState.NEEDED -> "none in ${advice.windowDays} days"
                            AdviceState.NOT_MEASURED -> null
                        },
                        onClick = { onOpenDetail(WattDetail.ADVICE) },
                    )
                }
                item {
                    val report = health.topOff
                    QuietCard(
                        title = "100% is not always full",
                        headline = when (report.state) {
                            TopOffState.DETECTED -> "Not full at 100%"
                            TopOffState.NOT_SEEN -> "Full at 100%"
                            TopOffState.NOT_MEASURED -> null
                        },
                        state = if (report.state == TopOffState.DETECTED) {
                            "${report.keptCharging} of ${report.fullCharges} charges"
                        } else {
                            null
                        },
                        onClick = { onOpenDetail(WattDetail.TOP_OFF) },
                    )
                }
                item {
                    QuietCard(
                        title = "What the phone reports",
                        headline = PlatformHealth.label(ui.platformHealth),
                        state = ui.platformCycleCount?.let { "$it cycles" },
                        onClick = { onOpenDetail(WattDetail.PLATFORM_HEALTH) },
                    )
                }
                item {
                    QuietCard(
                        title = "What it means",
                        headline = Format.years(ui.yearsTo80),
                        state = ui.chargesPerMonth?.let { "${it.toInt()} charges a month" },
                        onClick = { onOpenDetail(WattDetail.WHAT_IT_MEANS) },
                    )
                }
            }
            if (detail == WattDetail.EFFICIENCY) item { EfficiencyCard(health) }
            if (detail == WattDetail.CAPACITY_PER_CHARGE) item { CapacityScatterCard(health) }
            if (detail == WattDetail.WEAR) item { DailyWearCard(health) }
            if (detail == WattDetail.ADVICE) item { MonthlyAdviceCard(health.advice) }
            if (detail == WattDetail.TOP_OFF) item { TopOffCard(health.topOff) }
            if (detail == WattDetail.PLATFORM_HEALTH) {
                item {
                    PlatformHealthCard(ui = ui, modifier = Modifier.padding(horizontal = 16.dp))
                }
            }
            if (detail == WattDetail.WHAT_IT_MEANS) {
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
                        if (ui.yearsConfidence != null) {
                            Spacer(Modifier.height(10.dp))
                            ConfidenceLine(ui.yearsConfidence)
                        }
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
}

/** Percent of the pack gained per cycle of wear, with the wear of one charge beside it. */
@Composable
private fun EfficiencyCard(health: HealthReport) {
    val score = health.efficiency
    val perCharge = health.wearPerCharge
    WattCard(modifier = Modifier.padding(horizontal = 16.dp)) {
        SectionLabel(
            text = "Efficiency",
            trailing = score?.let { "${it.sessions} charges" },
        )
        Spacer(Modifier.height(6.dp))
        if (score != null) {
            Text(
                text = String.format(Locale.US, "%.0f%%", score.percentPerCycle),
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(6.dp))
            NotMeasured("level gained per cycle of wear, over ${score.sessions} measured charges")
            if (perCharge != null) {
                Spacer(Modifier.height(14.dp))
                Caption(
                    left = "${Format.cycles(perCharge.cycles)} cycles per charge",
                    right = "median of ${perCharge.sessions}",
                )
            }
            Spacer(Modifier.height(12.dp))
            NotMeasured("Wear model: level moved, times voltage above 4.05 V, times pack temperature.")
        } else {
            Text(
                text = "Not measured",
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            NotMeasured(
                "Efficiency needs a charge that moved level with a measured voltage and a measured " +
                    "temperature. No charge has both yet.",
            )
        }
    }
}

/** One dot per charge session, rejected sessions grey rather than dropped. */
@Composable
private fun CapacityScatterCard(health: HealthReport) {
    val plot = health.scatter
    WattCard(modifier = Modifier.padding(horizontal = 16.dp)) {
        SectionLabel(
            text = "Capacity per charge",
            trailing = when {
                !plot.hasDots -> null
                plot.rejected > 0 -> "${plot.measured} measured · ${plot.rejected} rejected"
                else -> "${plot.measured} measured"
            },
        )
        Spacer(Modifier.height(10.dp))
        if (plot.hasDots) {
            SessionScatter(plot)
            Spacer(Modifier.height(10.dp))
            ScatterLegend(
                measuredLabel = "Measured",
                rejectedLabel = if (plot.rejected > 0) "Too short or noisy" else "None rejected",
            )
            Spacer(Modifier.height(10.dp))
            val median = Format.mah(plot.medianMah)
            if (median != null) {
                Caption(
                    left = "Median $median",
                    right = if (plot.unplottable > 0) "${plot.unplottable} with no counter" else "",
                )
            }
        } else if (plot.total > 0) {
            EmptyChartPlaceholder(
                "Not measured yet. ${plot.unplottable} charges had no charge counter reading, so none can be placed.",
            )
        } else {
            EmptyChartPlaceholder("Not measured yet. One measured charge draws a dot.")
        }
    }
}

/** Wear summed per day, from the same voltage and temperature model as the efficiency score. */
@Composable
private fun DailyWearCard(health: HealthReport) {
    val days = health.dailyWear
    val filled = days.any { it.cycles != null }
    WattCard(modifier = Modifier.padding(horizontal = 16.dp)) {
        SectionLabel(
            text = "Wear by day",
            trailing = if (days.isEmpty()) null else "${days.size} days",
        )
        Spacer(Modifier.height(10.dp))
        if (filled) {
            DailyWearBars(days)
            Spacer(Modifier.height(8.dp))
            Caption(
                left = Format.dayMonth(startOfDay(days.first().day)),
                right = Format.dayMonth(startOfDay(days.last().day)),
            )
            Spacer(Modifier.height(8.dp))
            NotMeasured("Cycles of wear each day. A quiet day keeps its tick instead of a bar.")
        } else {
            EmptyChartPlaceholder(
                "Not measured yet. A charge with measured voltage and temperature fills a day.",
            )
        }
    }
}

/** The once-a-month full charge, stated from this phone's own sessions. */
@Composable
private fun MonthlyAdviceCard(advice: FullChargeAdvice) {
    WattCard(modifier = Modifier.padding(horizontal = 16.dp)) {
        SectionLabel("Full charge once a month")
        Spacer(Modifier.height(8.dp))
        when (advice.state) {
            AdviceState.DONE -> {
                Text(
                    text = "Done this month.",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(8.dp))
                val day = advice.lastFullTs?.let { Format.dayMonth(it) }
                NotMeasured(
                    if (day != null && advice.daysSince != null) {
                        "Last full charge from below 15% was ${ago(advice.daysSince)}, on $day."
                    } else {
                        "A full charge from below 15% has been recorded this month."
                    },
                )
            }

            AdviceState.NEEDED -> {
                Text(
                    text = "Charge full from below 15%.",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(8.dp))
                NotMeasured(
                    if (advice.lastFullTs != null && advice.daysSince != null) {
                        "None in the last ${advice.windowDays} days. The last was ${ago(advice.daysSince)}, " +
                            "on ${Format.dayMonth(advice.lastFullTs)}."
                    } else {
                        "None in the last ${advice.windowDays} days of charging on this phone."
                    },
                )
            }

            AdviceState.NOT_MEASURED -> {
                Text(
                    text = "Not measured yet",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                NotMeasured(
                    if (advice.daysOfHistory != null) {
                        "This needs ${advice.windowDays} days of charging history. Watt has " +
                            "${dayCount(advice.daysOfHistory)} of it."
                    } else {
                        "This needs ${advice.windowDays} days of charging history. No charge is recorded yet."
                    },
                )
            }
        }
    }
}

/** Whether this phone said 100% while the pack was still taking charge. */
@Composable
private fun TopOffCard(report: TopOffReport) {
    WattCard(modifier = Modifier.padding(horizontal = 16.dp)) {
        SectionLabel("100% is not always full")
        Spacer(Modifier.height(8.dp))
        when (report.state) {
            TopOffState.DETECTED -> {
                Text(
                    text = "Your phone reported 100% before the pack was full.",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(8.dp))
                val extra = report.longestExtraMin
                NotMeasured(
                    if (extra != null && extra > 0) {
                        "On ${report.keptCharging} of ${report.fullCharges} full charges the pack kept taking " +
                            "charge for up to ${Format.duration(extra.toDouble())} after the phone said 100%."
                    } else {
                        "On ${report.keptCharging} of ${report.fullCharges} full charges the pack kept taking " +
                            "charge after the phone said 100%."
                    },
                )
            }

            TopOffState.NOT_SEEN -> {
                Text(
                    text = "100% looked full on this phone.",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(8.dp))
                NotMeasured(
                    "${report.fullCharges} full charges stopped taking charge at 100%. Some phones report " +
                        "100% early; this one has not shown that.",
                )
            }

            TopOffState.NOT_MEASURED -> {
                Text(
                    text = "Not measured yet",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                NotMeasured(
                    "This needs a charge that reaches 100% with a current or charge counter reading.",
                )
            }
        }
    }
}

private fun startOfDay(day: LocalDate): Long =
    day.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

private fun ago(count: Long): String = if (count == 1L) "1 day ago" else "$count days ago"

private fun dayCount(count: Long): String = if (count == 1L) "1 day" else "$count days"

private fun trimCycles(value: String): String =
    if (value.endsWith(".00")) value.dropLast(3) else value


private fun verdict(ui: WattUi): String {
    val lost = ui.lostPct
    return when {
        lost == null -> "Nothing measured yet."
        lost < 10 -> "Your battery is fine."
        lost < 20 -> "Your battery has lost some capacity."
        else -> "Your battery is worn."
    }
}
