package com.joyalgeorge.watt.ui.screens

import androidx.compose.foundation.clickable
import com.joyalgeorge.watt.ui.components.BackHeader
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.joyalgeorge.watt.data.History
import com.joyalgeorge.watt.domain.Format
import com.joyalgeorge.watt.domain.Units
import com.joyalgeorge.watt.ui.SessionRow
import com.joyalgeorge.watt.domain.TipPage
import com.joyalgeorge.watt.ui.WattUi
import com.joyalgeorge.watt.ui.components.ChargeAlarmCard
import com.joyalgeorge.watt.ui.components.LiveReadingsCard
import com.joyalgeorge.watt.domain.PartialSet
import com.joyalgeorge.watt.ui.components.ChargeCurveCard
import com.joyalgeorge.watt.ui.components.NotMeasured
import com.joyalgeorge.watt.ui.components.PartialNote
import com.joyalgeorge.watt.ui.components.RowDivider
import com.joyalgeorge.watt.ui.components.SectionLabel
import com.joyalgeorge.watt.ui.components.TipHost
import com.joyalgeorge.watt.ui.components.SplitAction
import com.joyalgeorge.watt.ui.components.StatBlock
import com.joyalgeorge.watt.ui.components.Caption
import com.joyalgeorge.watt.ui.components.SettingsRow
import com.joyalgeorge.watt.ui.components.StatValue
import com.joyalgeorge.watt.ui.components.WattCard
import com.joyalgeorge.watt.ui.components.WattDestination
import com.joyalgeorge.watt.ui.components.WattHeader
import com.joyalgeorge.watt.ui.components.WattNavBar
import java.util.Locale

@Composable
fun ChargeScreen(
    ui: WattUi,
    onSelect: (WattDestination) -> Unit,
    onSettings: () -> Unit,
    onThresholdChange: (Int) -> Unit,
    onOpenSession: (SessionRow) -> Unit,
    onOpenHistory: () -> Unit,
    onExportCsv: () -> Unit,
    onExportJson: () -> Unit,
    detail: Boolean = false,
    onBack: (() -> Unit)? = null,
    onOpenDetail: (() -> Unit)? = null,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = { WattNavBar(WattDestination.CHARGE, onSelect) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = padding.calculateTopPadding(),
                bottom = padding.calculateBottomPadding() + 28.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item { TipHost(page = TipPage.CHARGE, ui = ui) }
            if (!detail) {
                item {
                    WattHeader(
                        title = "Charge",
                        supporting = "Charging well costs you nothing.",
                        onSettings = onSettings,
                    )
                }
            }
            if (detail && onBack != null) {
                item {
                    BackHeader(
                        title = "Time to full",
                        supporting = "What the estimate is built from",
                        onBack = onBack,
                    )
                }
            } else {
                item {
                    WattCard(
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .clickable { onOpenDetail?.invoke() },
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                SectionLabel("Time to full")
                                Spacer(Modifier.height(6.dp))
                                val hero = Format.duration(ui.minutesToFull)
                                if (hero != null) {
                                    Text(
                                        text = hero,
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
                                    text = if (ui.charging) "charging now" else "not charging",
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
            item {
                LiveReadingsCard(ui = ui, modifier = Modifier.padding(horizontal = 16.dp))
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
            item {
                WattCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    val totals = PartialSet.of(listOf(ui.fullCharges, ui.energyAddedAh, ui.avgPeakW))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            StatValue("Full charges", ui.fullCharges?.toString())
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            val energy = Format.energyTotal(ui.energyAddedAh, ui.energyAddedPct, ui.units)
                            if (energy != null) {
                                StatBlock("Energy added", energy.first, energy.second)
                            } else {
                                StatBlock("Energy added", "—")
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            StatValue(
                                label = "Avg peak",
                                value = ui.avgPeakW?.let { String.format(Locale.US, "%.1f", it) },
                                unit = "W",
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Caption(
                        left = "Full charges counts charges that reached 95% or more, in the last 30 days.",
                        right = "",
                    )
                    if (ui.sessions.isEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        NotMeasured("Not measured yet. These totals come from recorded charge sessions.")
                    }
                    PartialNote(
                        partial = totals,
                        missing = "These come from recorded charge sessions: a full charge counts above 70%, " +
                            "energy needs a charge counter, and the peak needs a measured power.",
                    )
                }
            }
            item {
                ChargeCurveCard(ui = ui, modifier = Modifier.padding(horizontal = 16.dp))
            }
            item {
                WattCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SectionLabel(
                        text = "Recent sessions",
                        trailing = if (ui.sessionsTotal > 0) "${ui.sessionsTotal} total" else null,
                    )
                    Spacer(Modifier.height(4.dp))
                    if (ui.sessions.isEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        NotMeasured("No charge session recorded yet.")
                    } else {
                        ui.sessions.forEachIndexed { index, session ->
                            SessionListRow(session = session, units = ui.units, onClick = { onOpenSession(session) })
                            if (index < ui.sessions.lastIndex) RowDivider()
                        }
                        if (ui.sessionsOlder > 0) {
                            RowDivider()
                            SettingsRow(
                                title = "Older sessions",
                                value = "${ui.sessionsOlder} kept",
                                onClick = onOpenHistory,
                            )
                            NotMeasured(
                                "Every session is kept. This page shows the newest ${History.CARDS} " +
                                    "and the older ones open from the row above.",
                            )
                        }
                    }
                }
            }
            if (ui.dischargeSessions.isNotEmpty()) {
                item {
                    WattCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                        SectionLabel(
                            text = "Discharged",
                            trailing = "${ui.dischargeSessions.size} session" +
                                (if (ui.dischargeSessions.size == 1) "" else "s"),
                        )
                        Spacer(Modifier.height(4.dp))
                        ui.dischargeSessions.forEachIndexed { index, row ->
                            DischargeListRow(row = row, units = ui.units)
                            if (index < ui.dischargeSessions.lastIndex) RowDivider()
                        }
                    }
                }
            }
            item {
                ExportButtons(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    onExportCsv = onExportCsv,
                    onExportJson = onExportJson,
                    label = "Export CSV",
                )
            }
        }
    }
}

@Composable
private fun ExportButtons(
    modifier: Modifier = Modifier,
    onExportCsv: () -> Unit,
    onExportJson: () -> Unit,
    label: String,
) {
    var expanded by remember { mutableStateOf(false) }
    androidx.compose.foundation.layout.Box(modifier = modifier.fillMaxWidth()) {
        SplitAction(
            label = label,
            onPrimary = onExportCsv,
            onSecondary = { expanded = true },
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text("Export CSV") },
                onClick = {
                    expanded = false
                    onExportCsv()
                },
            )
            DropdownMenuItem(
                text = { Text("Export JSON") },
                onClick = {
                    expanded = false
                    onExportJson()
                },
            )
        }
    }
}

@Composable
fun SessionListRow(session: SessionRow, units: Units, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = Format.dayClock(session.startTs),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(4.dp))
            val parts = buildList {
                Format.charge(session.addedMah, session.capacityMah, units)?.let { add(it) }
                add(Format.durationShort(session.durationMin))
                session.cycles?.let { add("${String.format(Locale.US, "%.2f", it)} cycles") }
            }
            Text(
                text = parts.joinToString(" · "),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            imageVector = Icons.Filled.KeyboardArrowRight,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun SessionExportAction(
    onExportCsv: () -> Unit,
    onExportJson: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ExportButtons(
        modifier = modifier,
        onExportCsv = onExportCsv,
        onExportJson = onExportJson,
        label = "Export this session",
    )
}

@Composable
fun Spacer8() = Spacer(Modifier.width(8.dp))

/** One stretch off the charger: when, how far it fell, what it cost, and the split by screen state. */
@Composable
fun DischargeListRow(row: com.joyalgeorge.watt.ui.DischargeRow, units: Units) {
    Column(modifier = Modifier.padding(vertical = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = Format.dayClock(row.startTs),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${row.startLevel}% to ${row.endLevel}%",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = listOfNotNull(
                "${row.droppedPct}% used",
                Format.durationShort(row.durationMin),
                row.usedMah?.let { Format.charge(it, null, units) ?: Format.mah(it) },
            ).joinToString(" \u00b7 "),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (row.minutesOn > 0.0 || row.minutesOff > 0.0) {
            Text(
                text = "Screen on ${Format.durationCompact(row.minutesOn.toLong())} \u00b7 " +
                    "off ${Format.durationCompact(row.minutesOff.toLong())}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
