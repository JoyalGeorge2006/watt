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
import com.joyalgeorge.watt.ui.components.QuietCard
import com.joyalgeorge.watt.ui.components.WattSlider
import com.joyalgeorge.watt.ui.components.WavyBar
import com.joyalgeorge.watt.ui.components.SectionLabel
import com.joyalgeorge.watt.ui.components.UnmeasuredValue
import com.joyalgeorge.watt.ui.components.TipHost
import com.joyalgeorge.watt.ui.components.WattCard
import com.joyalgeorge.watt.ui.components.WattDestination
import com.joyalgeorge.watt.ui.components.WattHeader
import com.joyalgeorge.watt.ui.components.WattNavBar
import com.joyalgeorge.watt.ui.components.WavyBar
import com.joyalgeorge.watt.ui.components.PermissionCard

@Composable
fun NowScreen(
    ui: WattUi,
    onSelect: (WattDestination) -> Unit,
    onSettings: () -> Unit,
    onThresholdChange: (Int) -> Unit,
    detail: WattDetail? = null,
    onBack: (() -> Unit)? = null,
    onOpenDetail: (WattDetail) -> Unit = {},
    notificationsEnabled: Boolean = true,
    onEnableNotifications: () -> Unit = {},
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
            if (detail != null && onBack != null) {
                item {
                    BackHeader(
                        title = detail.title,
                        supporting = detail.supporting,
                        onBack = onBack,
                    )
                }
            } else {
                item { TipHost(page = TipPage.NOW, ui = ui) }
            }
            if (detail == null) {
                item {
                    WattHeader(
                        title = "Now",
                        supporting = supportingLine(ui),
                        onSettings = onSettings,
                    )
                }
            }
            if (detail == null && !notificationsEnabled) {
                item {
                    PermissionCard(
                        text = "Notifications are off, so the charge alarm cannot reach you.",
                        action = "Allow",
                        onAction = onEnableNotifications,
                    )
                }
            }
            if (detail == null || detail == WattDetail.TIME_LEFT) {
                item {
                    TimeLeftCard(
                        ui = ui,
                        collapsed = detail == null,
                        onClick = { onOpenDetail(WattDetail.TIME_LEFT) },
                    )
                }
            }
            if (!ui.charging && ui.sessions.firstOrNull() != null &&
                (detail == null || detail == WattDetail.CABLE_OUT)
            ) {
                item {
                    CableOutCard(
                        ui = ui,
                        session = ui.sessions.first(),
                        collapsed = detail == null,
                        onClick = { onOpenDetail(WattDetail.CABLE_OUT) },
                    )
                }
            }
            if ((ui.charging || ui.sessions.firstOrNull() == null) &&
                (detail == null || detail == WattDetail.FULL_BY)
            ) {
                item {
                    FullByCard(
                        ui = ui,
                        collapsed = detail == null,
                        onClick = { onOpenDetail(WattDetail.FULL_BY) },
                    )
                }
            }
            if (detail == null || detail == WattDetail.ALARM) {
                item {
                    AlarmCard(
                        ui = ui,
                        collapsed = detail == null,
                        onThresholdChange = onThresholdChange,
                        onClick = { onOpenDetail(WattDetail.ALARM) },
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

/** Time left: the figure on the face, the whole account one tap away. */
@Composable
private fun TimeLeftCard(
    ui: WattUi,
    collapsed: Boolean,
    onClick: () -> Unit,
) {
    val duration = Format.duration(ui.timeLeftMin)
    if (collapsed) {
        QuietCard(
            title = "Time left",
            headline = duration,
            state = if (ui.level != null) {
                "${ui.level}% left \u00b7 ${ui.pluggedLabel ?: "on battery"}"
            } else {
                "Level not reported"
            },
            onClick = onClick,
        )
        return
    }
    WattCard(modifier = Modifier.padding(horizontal = 16.dp)) {
        SectionLabel("Time left")
        Spacer(Modifier.height(6.dp))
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
                text = "Estimates use ${Format.rate(ui.estimateRateOn) ?: "\u2014"} %/h screen on and " +
                    "${Format.rate(ui.estimateRateOff) ?: "\u2014"} %/h screen off, averaged over " +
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

/** The last charge that ended, and what it put in. */
@Composable
private fun CableOutCard(
    ui: WattUi,
    session: com.joyalgeorge.watt.ui.SessionRow,
    collapsed: Boolean,
    onClick: () -> Unit,
) {
    val span = "${session.startLevel}% to ${session.endLevel}%"
    if (collapsed) {
        QuietCard(
            title = "Cable out",
            headline = Format.durationShort(session.durationMin),
            state = span,
            trailing = "last charge",
            onClick = onClick,
        )
        return
    }
    WattCard(modifier = Modifier.padding(horizontal = 16.dp)) {
        SectionLabel(text = "Cable out", trailing = "last charge")
        Spacer(Modifier.height(10.dp))
        Text(
            text = "$span in " + Format.durationShort(session.durationMin),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(4.dp))
        val added = Format.charge(session.addedMah, session.capacityMah, ui.units)
        Text(
            text = listOfNotNull(
                added?.let { "$it added" },
                Format.dayClock(session.startTs),
            ).joinToString(" \u00b7 "),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** When the charge will reach full, with the charger and the confidence behind it. */
@Composable
private fun FullByCard(
    ui: WattUi,
    collapsed: Boolean,
    onClick: () -> Unit,
) {
    val fullBy = ui.fullByTs
    val minutes = Format.duration(ui.minutesToFull)
    val level = ui.level
    if (collapsed) {
        QuietCard(
            title = "Time to full",
            headline = fullBy?.let { "Full by ${Format.clock(it)}" },
            state = if (level != null) "$minutes from $level%" else minutes,
            onClick = onClick,
        )
        return
    }
    WattCard(modifier = Modifier.padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            com.joyalgeorge.watt.ui.components.NavGlyph(
                destination = WattDestination.CHARGE,
                modifier = Modifier.size(30.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(16.dp))
            Column {
                if (fullBy != null) {
                    Text(
                        text = "Full by ${Format.clock(fullBy)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(4.dp))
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

/** The alarm threshold is a control, so it stays on the face; what it costs lives behind it. */
@Composable
private fun AlarmCard(
    ui: WattUi,
    collapsed: Boolean,
    onThresholdChange: (Int) -> Unit,
    onClick: () -> Unit,
) {
    WattCard(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .then(if (collapsed) Modifier.clickable { onClick() } else Modifier),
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
            if (collapsed) {
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        WattSlider(
            value = ui.alarmThreshold,
            valueRange = 50..100,
            onValueChange = onThresholdChange,
        )
        if (!collapsed) {
            Spacer(Modifier.height(16.dp))
            val toTarget = ui.level?.let { com.joyalgeorge.watt.domain.Estimates.wearCost(it, ui.alarmThreshold) }
            val toFull = ui.level?.let { com.joyalgeorge.watt.domain.Estimates.wearCostToFull(it) }
            Text(
                text = if (toTarget != null && toFull != null) {
                    String.format(
                        java.util.Locale.US,
                        "Stopping at %d%% from %d%% moves %.2f of a cycle. Going to 100%% moves %.2f.",
                        ui.alarmThreshold,
                        ui.level,
                        toTarget,
                        toFull,
                    )
                } else {
                    "Stopping at ${ui.alarmThreshold}% costs less than a full charge. Watt will show the " +
                        "figure once it has read the level."
                },
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Cycle cost is charge moved as a share of the pack. It does not model the extra " +
                    "wear of sitting at full.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
            com.joyalgeorge.watt.ui.components.QuietHoursChip(
                startMinutes = ui.quietStart,
                endMinutes = ui.quietEnd,
            )
        }
    }
}

