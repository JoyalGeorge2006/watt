package com.joyalgeorge.watt.ui.screens

import androidx.compose.foundation.clickable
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
import com.joyalgeorge.watt.ui.SessionRow
import com.joyalgeorge.watt.ui.WattUi
import com.joyalgeorge.watt.ui.components.ChargeAlarmCard
import com.joyalgeorge.watt.ui.components.NotMeasured
import com.joyalgeorge.watt.ui.components.RowDivider
import com.joyalgeorge.watt.ui.components.SectionLabel
import com.joyalgeorge.watt.ui.components.SettingsRow
import com.joyalgeorge.watt.ui.components.SplitAction
import com.joyalgeorge.watt.ui.components.StatBlock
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
    onExportCsv: () -> Unit,
    onExportJson: () -> Unit,
    onOpenHistory: () -> Unit = {},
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
            item {
                WattHeader(
                    title = "Charge",
                    supporting = "Charging well costs you nothing.",
                    onSettings = onSettings,
                )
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
            item {
                WattCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            if (ui.fullCharges != null) {
                                StatBlock("Full charges", ui.fullCharges.toString())
                            } else {
                                StatBlock("Full charges", "—")
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            val ah = ui.energyAddedAh
                            if (ah != null) {
                                StatBlock("Energy added", String.format(Locale.US, "%.1f", ah), "Ah")
                            } else {
                                StatBlock("Energy added", "—")
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            val peak = ui.avgPeakW
                            if (peak != null) {
                                StatBlock("Avg peak", String.format(Locale.US, "%.1f", peak), "W")
                            } else {
                                StatBlock("Avg peak", "—")
                            }
                        }
                    }
                    if (ui.sessions.isEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        NotMeasured("Not measured yet. These totals come from recorded charge sessions.")
                    }
                }
            }
            item {
                WattCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SectionLabel(
                        text = "Recent sessions",
                        trailing = if (ui.sessionsTotal > 0) {
                            History.label(ui.sessions.size, ui.sessionsTotal)
                        } else {
                            null
                        },
                    )
                    Spacer(Modifier.height(4.dp))
                    if (ui.sessions.isEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        NotMeasured("No charge session recorded yet.")
                    } else {
                        ui.sessions.forEachIndexed { index, session ->
                            SessionListRow(session = session, onClick = { onOpenSession(session) })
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
fun SessionListRow(session: SessionRow, onClick: () -> Unit) {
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
                session.addedMah?.let { add(Format.mah(it) ?: "") }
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
