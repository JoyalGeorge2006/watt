package com.joyalgeorge.watt.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.joyalgeorge.watt.domain.AppAttribution
import com.joyalgeorge.watt.domain.AppDrain
import com.joyalgeorge.watt.domain.Format
import com.joyalgeorge.watt.domain.PlatformBatteryState
import com.joyalgeorge.watt.domain.PlatformHealth
import com.joyalgeorge.watt.domain.SessionEnd
import com.joyalgeorge.watt.ui.SessionRow
import com.joyalgeorge.watt.ui.WattUi
import java.util.Locale

/**
 * Where the battery went, app by app.
 *
 * Android does not expose per-app power, so this card never prints one. It prints the drop the phone
 * measured, split by the app that was in front while it happened, and says how much of the drop no
 * app can be held to.
 */
@Composable
fun AppAttributionCard(ui: WattUi, modifier: Modifier = Modifier) {
    val attribution = ui.attribution
    WattCard(modifier) {
        SectionLabel(
            text = "Where the battery went",
            trailing = when {
                attribution == null || !attribution.hasMeasurement -> null
                attribution.sinceUnplug -> "since unplugging"
                else -> "last 24 h"
            },
        )
        Spacer(Modifier.height(12.dp))
        when {
            !ui.usageAccessGranted -> NotMeasured(
                "Not measured: Watt needs usage access to see which app was in front.",
            )

            attribution == null || attribution.apps.isEmpty() -> NotMeasured(
                "Not measured yet. Watt splits the drop it measures across whichever app was in front " +
                    "while it happened.",
            )

            else -> {
                val largest = attribution.apps.maxOf { it.dropPct }.coerceAtLeast(0.001)
                attribution.apps.forEach { app -> AppDrainRow(app, largest) }
                Spacer(Modifier.height(12.dp))
                RowDivider()
                Spacer(Modifier.height(12.dp))
                val measuredMah = attribution.apps.any { it.attributedMah != null }
                NotMeasured(
                    text = String.format(
                        Locale.US,
                        "%.1f%% of the drop happened with no app in front. " +
                            "The rest is the measured drop while each app was in front%s.",
                        attribution.unattributedDropPct,
                        if (measuredMah) ", in mAh from the charge counter" else "",
                    ),
                )
            }
        }
        if (ui.usageAccessGranted) {
            Spacer(Modifier.height(10.dp))
            NotMeasured(
                "These are shares of a measured drop, not an app's power draw. Android does not expose " +
                    "per-app power, so Watt does not show one.",
            )
        }
    }
}

@Composable
private fun AppDrainRow(app: AppDrain, largestDrop: Double) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1.2f)) {
            Text(
                text = app.label,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${AppAttribution.foregroundLabel(app.foregroundMs)} in front",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((app.dropPct / largestDrop).toFloat().coerceIn(0f, 1f))
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.primary),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = String.format(Locale.US, "%.1f%%", app.dropPct),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            val mah = app.attributedMah
            if (mah != null) {
                Text(
                    text = Format.mah(mah) ?: "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * What the platform itself reports about the pack. Every row can say "not measured", because most
 * phones publish only some of this.
 */
@Composable
fun PlatformHealthCard(ui: WattUi, modifier: Modifier = Modifier) {
    val state = PlatformBatteryState(
        health = ui.platformHealth,
        cycleCount = ui.platformCycleCount,
        cycleSource = ui.platformCycleSource,
        gaugeSohPct = ui.platformSoh,
        pack = ui.pack,
    )
    WattCard(modifier) {
        SectionLabel(text = "What the phone reports", trailing = ui.pack?.sourceLabel)
        Spacer(Modifier.height(12.dp))
        PlatformRow("State of health", PlatformHealth.label(ui.platformHealth) ?: "Not measured")
        PlatformRow(
            label = "Cycle count",
            value = ui.platformCycleCount?.let { "$it cycles" } ?: "Not measured",
        )
        val full = ui.pack?.fullMah
        val design = ui.pack?.designMah
        PlatformRow(
            label = "Gauge capacity",
            value = if (full != null && design != null) {
                "${Format.mah(full)} of ${Format.mah(design)} design"
            } else {
                "Not measured"
            },
        )
        if (ui.pack != null && ui.pack.cells > 1) {
            PlatformRow("Pack", ui.pack.sourceLabel)
        }
        Spacer(Modifier.height(12.dp))
        NotMeasured(PlatformHealth.describe(state))
    }
}

@Composable
private fun PlatformRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/** Time to full from the curve learned on this charger. */
@Composable
fun ChargeCurveCard(ui: WattUi, modifier: Modifier = Modifier) {
    WattCard(modifier) {
        SectionLabel(text = "Time to full", trailing = ui.minutesToFullSource)
        Spacer(Modifier.height(10.dp))
        val minutes = ui.minutesToFull
        if (minutes == null) {
            UnmeasuredValue(
                reason = "Watt learns this from its own recorded charges, so it needs a charge that " +
                    "finished on this charger.",
            )
        } else if (minutes <= 0.0) {
            Text(
                text = "Full",
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(6.dp))
            NotMeasured("The battery is at 100%.")
        } else {
            Text(
                text = Format.duration(minutes) ?: "Not measured",
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (ui.minutesToFullConfidence != null) {
                Spacer(Modifier.height(10.dp))
                ConfidenceLine(ui.minutesToFullConfidence)
            }
            Spacer(Modifier.height(6.dp))
            val charges = ui.chargeSessionsLearned
            NotMeasured(
                if (charges <= 0) {
                    "Learned from this phone's own charging rates, band by band up to full."
                } else {
                    "Learned from $charges measured ${if (charges == 1) "charge" else "charges"} " +
                        "(${ui.minutesToFullSource ?: "this phone"}), band by band up to full."
                },
            )
        }
    }
}

/** How one session ended: a pause, a charge limit, or simply being unplugged. */
@Composable
fun SessionFlagsCard(session: SessionRow, modifier: Modifier = Modifier) {
    WattCard(modifier) {
        SectionLabel(text = "What happened")
        Spacer(Modifier.height(10.dp))
        val chips = buildList {
            if (session.fullCoverage) add("Covered up to 98%")
            if (session.limitHold) add("Stopped at a charge limit")
            if (session.pauseCount > 0) {
                add(if (session.pauseCount == 1) "1 short pause" else "${session.pauseCount} short pauses")
            }
            add(endedLabel(session.endedBy))
        }
        chips.forEach { chip ->
            PillChip(text = chip)
            Spacer(Modifier.height(8.dp))
        }
        Spacer(Modifier.height(4.dp))
        NotMeasured(explanation(session))
    }
}

private fun endedLabel(endedBy: SessionEnd): String = when (endedBy) {
    SessionEnd.UNPLUGGED -> "Unplugged"
    SessionEnd.PAUSE_SPLIT -> "Split by a long pause"
    SessionEnd.LIMIT_HOLD -> "Ended at a limit hold"
    SessionEnd.SAMPLE_GAP -> "Ended at a recording gap"
    SessionEnd.END_OF_DATA -> "Still charging when recording ended"
}

private fun explanation(session: SessionRow): String = when {
    session.limitHold && session.pauseCount > 0 ->
        "The phone held at a charge limit, and the charger paused for under a minute on the way."
    session.limitHold ->
        "The phone stopped charging at a ceiling it is set to, so this session ends where that hold began."
    session.pauseCount > 0 ->
        "The charger came and went in blips of under a minute; this counts as one charge."
    session.endedBy == SessionEnd.PAUSE_SPLIT ->
        "The charger was away for over a minute, so the next charge is its own session."
    session.endedBy == SessionEnd.SAMPLE_GAP ->
        "Watt has no samples across a gap longer than half an hour, so it stops this session at the last one."
    session.endedBy == SessionEnd.END_OF_DATA ->
        "The phone was still charging when the recording stopped."
    else -> "This charge ran start to finish with no pause and no limit hold."
}
