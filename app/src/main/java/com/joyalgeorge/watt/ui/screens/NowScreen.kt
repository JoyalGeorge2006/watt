package com.joyalgeorge.watt.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowRight
import com.joyalgeorge.watt.ui.components.BackHeader
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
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
import com.joyalgeorge.watt.domain.TipPage
import com.joyalgeorge.watt.ui.WattUi
import com.joyalgeorge.watt.ui.components.Caption
import com.joyalgeorge.watt.ui.components.ChargeAlarmCard
import com.joyalgeorge.watt.ui.components.ConfidenceLine
import com.joyalgeorge.watt.ui.components.NotMeasured
import com.joyalgeorge.watt.ui.components.PillChip
import com.joyalgeorge.watt.ui.components.SectionLabel
import com.joyalgeorge.watt.ui.components.UnmeasuredValue
import com.joyalgeorge.watt.ui.components.TipHost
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
    detail: Boolean = false,
    onBack: (() -> Unit)? = null,
    onOpenDetail: (() -> Unit)? = null,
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
            if (detail && onBack != null) {
                item {
                    BackHeader(
                        title = "Time left",
                        supporting = "What the estimate is built from",
                        onBack = onBack,
                    )
                }
            } else {
                item { TipHost(page = TipPage.NOW, ui = ui) }
            }
            if (!detail) {
                item {
                    WattHeader(
                        title = "Now",
                        supporting = supportingLine(ui),
                        onSettings = onSettings,
                    )
                }
            }
            item {
                if (!detail) {
                    WattCard(
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .clickable { onOpenDetail?.invoke() },
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                SectionLabel("Time left")
                                Spacer(Modifier.height(6.dp))
                                val heroDuration = Format.duration(ui.timeLeftMin)
                                if (heroDuration != null) {
                                    Text(
                                        text = heroDuration,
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
                                    text = if (ui.level != null) {
                                        "${ui.level}% left \u00b7 ${ui.pluggedLabel ?: "on battery"}"
                                    } else {
                                        "Level not reported"
                                    },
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
                } else {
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
                        right = Format.charge(ui.counterMah, ui.capacityMah ?: ui.designMah, ui.units)
                            ?: "Charge counter not reported",
                    )
                    Spacer(Modifier.height(12.dp))
                    EstimateRow(ui)
                    if (ui.timeLeftErrorMin != null) {
                        Spacer(Modifier.height(12.dp))
                        ConfidenceLine(ui.timeLeftConfidence)
                    }
                    Spacer(Modifier.height(12.dp))
                    val rate = Format.rate(ui.drainScreenOn)
                    if (rate != null) {
                        NotMeasured(
                            text = "Estimates use ${Format.rate(ui.estimateRateOn) ?: "—"} %/h screen on and " +
                                "${Format.rate(ui.estimateRateOff) ?: "—"} %/h screen off, averaged over " +
                                (if (ui.estimateFromSevenDays) "seven days" else "the last 24 hours") + ".",
                        )
                    } else {
                        NotMeasured(
                            text = "Not measured yet. Watt needs a full discharge window before it can " +
                                "give you a rate rather than a guess.",
                        )
                    }
                }
                }
            }
            if (!ui.charging && ui.sessions.firstOrNull() != null) {
                val lastSession = ui.sessions.first()
                item {
                    WattCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                        SectionLabel(text = "Cable out", trailing = "last charge")
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "${lastSession.startLevel}% to ${lastSession.endLevel}% in " +
                                Format.durationShort(lastSession.durationMin),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.height(4.dp))
                        val added = Format.charge(lastSession.addedMah, lastSession.capacityMah, ui.units)
                        Text(
                            text = listOfNotNull(
                                added?.let { "$it added" },
                                Format.dayClock(lastSession.startTs),
                            ).joinToString(" \u00b7 "),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            if (ui.charging || ui.sessions.firstOrNull() == null) {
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
            }
            item {
                WattCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    ChargeAlarmCard(
                        threshold = ui.alarmThreshold,
                        quietStart = ui.quietStart,
                        quietEnd = ui.quietEnd,
                        level = ui.level,
                        onThresholdChange = onThresholdChange,
                    )
                }
            }
        }
    }
}

/** The same time-left figure for the three ways a phone gets used. */
@Composable
private fun EstimateRow(ui: WattUi) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        EstimateCell("Mixed", Format.duration(ui.timeLeftMin), Modifier.weight(1f))
        EstimateCell("Screen on", Format.duration(ui.timeLeftScreenOnMin), Modifier.weight(1f))
        EstimateCell("Screen off", Format.duration(ui.timeLeftScreenOffMin), Modifier.weight(1f))
    }
}

@Composable
private fun EstimateCell(label: String, value: String?, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value ?: "not measured",
            style = MaterialTheme.typography.titleMedium,
            color = if (value == null) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.onSurface
            },
        )
    }
}

private fun supportingLine(ui: WattUi): String {
    val level = ui.level ?: return "Waiting for the battery service"
    return "$level% · ${ui.pluggedLabel ?: "discharging"}"
}
