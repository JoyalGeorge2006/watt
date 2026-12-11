package com.joyalgeorge.watt.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.joyalgeorge.watt.domain.Format
import com.joyalgeorge.watt.domain.Units
import com.joyalgeorge.watt.domain.PartialSet
import com.joyalgeorge.watt.ui.SessionRow
import com.joyalgeorge.watt.ui.WattUi
import com.joyalgeorge.watt.ui.components.BackHeader
import com.joyalgeorge.watt.ui.components.ChartCaption
import com.joyalgeorge.watt.ui.components.CurveChart
import com.joyalgeorge.watt.ui.components.NotMeasured
import com.joyalgeorge.watt.ui.components.PartialNote
import com.joyalgeorge.watt.ui.components.SectionLabel
import com.joyalgeorge.watt.ui.components.StatBlock
import com.joyalgeorge.watt.ui.components.SessionFlagsCard
import com.joyalgeorge.watt.ui.components.StatValue
import com.joyalgeorge.watt.ui.components.WattCard
import java.util.Locale

@Composable
fun SessionScreen(
    session: SessionRow?,
    ui: WattUi,
    onBack: () -> Unit,
    onExportCsv: () -> Unit,
    onExportJson: () -> Unit,
) {
    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = padding.calculateTopPadding(),
                bottom = padding.calculateBottomPadding() + 28.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                BackHeader(
                    title = session?.let { Format.dayClock(it.startTs) } ?: "Session",
                    supporting = session?.let { "${it.startLevel}–${it.endLevel}% in ${Format.durationShort(it.durationMin)}" },
                    onBack = onBack,
                )
            }
            if (session == null) {
                item {
                    WattCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                        NotMeasured("This session is no longer in the history.")
                    }
                }
            } else {
                item {
                    WattCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                        SectionLabel("Charge curve")
                        Spacer(Modifier.height(10.dp))
                        if (session.curve.size >= 2) {
                            CurveChart(points = session.curve)
                            ChartCaption(
                                startLabel = Format.clock(session.startTs),
                                endLabel = Format.clock(session.endTs),
                            )
                        } else {
                            NotMeasured("Not measured: this session has too few samples for a curve.")
                        }
                    }
                }
                item {
                    WattCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                        val measured = PartialSet.of(listOf(session.addedMah, session.peakW))
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                val added = session.addedMah
                                if (added != null) {
                                    val text = Format.charge(added, session.capacityMah ?: ui.capacityMah, ui.units)
                                    if (text != null && ui.units == Units.PERCENT) {
                                        StatBlock("Added", "${session.endLevel - session.startLevel}", "%")
                                    } else {
                                        StatBlock("Added", Format.mahValue(added) ?: "—", "mAh")
                                    }
                                } else {
                                    StatBlock("Added", "—")
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                StatValue("Time", session.durationMin.toString(), "min")
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                StatValue(
                                    label = "Peak",
                                    value = session.peakW?.let { String.format(Locale.US, "%.1f", it) },
                                    unit = "W",
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                val speed = session.chargeSpeedPctPerHour
                                if (speed != null) {
                                    StatBlock("Speed", String.format(Locale.US, "%.1f", speed), "%/h")
                                } else {
                                    StatBlock("Speed", "—")
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                val mahPerHour = session.chargeSpeedMaPerHour
                                val pack = session.capacityMah ?: ui.capacityMah ?: ui.designMah
                                if (mahPerHour != null && ui.units == Units.PERCENT && pack != null && pack > 0) {
                                    // The same measured rate, expressed the way the Units setting asks for.
                                    StatBlock("Speed", String.format(Locale.US, "%.2f", mahPerHour / pack), "packs/h")
                                } else if (mahPerHour != null) {
                                    StatBlock("Speed", String.format(Locale.US, "%.0f", mahPerHour), "mAh/h")
                                } else {
                                    StatBlock("Speed", "—")
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                val capacity = session.capacityMah
                                if (capacity != null) {
                                    val design = ui.designMah
                                    if (ui.units == Units.PERCENT && design != null && design > 0) {
                                        StatBlock("Capacity", String.format(Locale.US, "%.0f", capacity / design * 100.0), "% design")
                                    } else {
                                        StatBlock("Capacity", Format.mahValue(capacity) ?: "—", "mAh")
                                    }
                                } else {
                                    StatBlock("Capacity", "—")
                                }
                            }
                        }
                        if (session.addedMah == null || session.peakW == null) {
                            Spacer(Modifier.height(10.dp))
                            PartialNote(
                                partial = measured,
                                missing = "This phone did not report a charge counter or a current for this " +
                                    "charge, so there is no mAh or peak to show.",
                            )
                        }
                    }
                }
                item {
                    SessionFlagsCard(session = session, modifier = Modifier.padding(horizontal = 16.dp))
                }
                item {
                    WattCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                        SectionLabel("Screen on and off", trailing = "this session")
                        Spacer(Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Screen on",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = listOfNotNull(
                                        session.addedMahOn?.let { Format.charge(it, session.capacityMah ?: ui.capacityMah, ui.units) },
                                        if (session.minutesOn > 0) Format.durationShort(session.minutesOn.toLong()) else null,
                                    ).joinToString(" · ").ifEmpty { "not measured" },
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = session.ratePctPerHourOn?.let { String.format(Locale.US, "%.1f %%/h", it) }
                                        ?: "no rate",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Screen off",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = listOfNotNull(
                                        session.addedMahOff?.let { Format.charge(it, session.capacityMah ?: ui.capacityMah, ui.units) },
                                        if (session.minutesOff > 0) Format.durationShort(session.minutesOff.toLong()) else null,
                                    ).joinToString(" · ").ifEmpty { "not measured" },
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = session.ratePctPerHourOff?.let { String.format(Locale.US, "%.1f %%/h", it) }
                                        ?: "no rate",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (session.minutesOn <= 0 || session.minutesOff <= 0) {
                            Spacer(Modifier.height(8.dp))
                            NotMeasured("This session never changed screen state, so there is nothing to split.")
                        }
                    }
                }
                item {
                    WattCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                        SectionLabel("What it cost")
                        Spacer(Modifier.height(6.dp))
                        val cycles = session.cycles
                        if (cycles != null) {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = String.format(Locale.US, "%.2f", cycles),
                                    style = MaterialTheme.typography.displayLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "of a cycle",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(bottom = 8.dp),
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            val share = (session.endLevel - session.startLevel) / 100.0
                            NotMeasured(
                                text = String.format(
                                    Locale.US,
                                    "%.2f of a charge went in. Stopping at %d%% is why it cost %.2f of a cycle.",
                                    share,
                                    session.endLevel,
                                    cycles,
                                ),
                            )
                        } else {
                            NotMeasured("Not measured: this needs a measured capacity and a charge counter.")
                        }
                    }
                }
                item {
                    SessionExportAction(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        onExportCsv = onExportCsv,
                        onExportJson = onExportJson,
                    )
                }
                item {
                    Text(
                        text = taperNote(session),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                }
            }
        }
    }
}

private fun taperNote(session: SessionRow): String {
    val taper = session.taperStartPct
    val peak = session.peakW
    return if (taper != null && peak != null) {
        String.format(
            Locale.US,
            "Measured on this charger: it held close to %.1f W up to about %d%% and tapered after that.",
            peak,
            taper,
        )
    } else {
        "The curve above is this session's own samples. Watt does not model a charger it has not measured."
    }
}
