package com.joyalgeorge.watt.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowRight
import com.joyalgeorge.watt.ui.components.BackHeader
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import com.joyalgeorge.watt.domain.Format
import com.joyalgeorge.watt.domain.Units
import com.joyalgeorge.watt.domain.PartialSet
import com.joyalgeorge.watt.domain.TipPage
import com.joyalgeorge.watt.ui.WattUi
import com.joyalgeorge.watt.ui.components.AppAttributionCard
import com.joyalgeorge.watt.ui.components.ConfidenceChip
import com.joyalgeorge.watt.ui.components.EmptyChartPlaceholder
import com.joyalgeorge.watt.ui.components.HourAxis
import com.joyalgeorge.watt.ui.components.HourlyBars
import com.joyalgeorge.watt.ui.components.NotMeasured
import com.joyalgeorge.watt.ui.components.PartialNote
import com.joyalgeorge.watt.ui.components.RowDivider
import com.joyalgeorge.watt.ui.components.SectionLabel
import com.joyalgeorge.watt.ui.components.UnmeasuredValue
import com.joyalgeorge.watt.ui.components.TipHost
import com.joyalgeorge.watt.ui.components.WattCard
import com.joyalgeorge.watt.ui.components.WattDestination
import com.joyalgeorge.watt.ui.components.WattHeader
import com.joyalgeorge.watt.ui.components.WattNavBar
import com.joyalgeorge.watt.ui.components.WavyBar
import com.joyalgeorge.watt.ui.components.QuietCard
import java.util.Locale

@Composable
fun UseScreen(
    ui: WattUi,
    onSelect: (WattDestination) -> Unit,
    onSettings: () -> Unit,
    onGrantUsageAccess: () -> Unit,
    detail: WattDetail? = null,
    onBack: (() -> Unit)? = null,
    onOpenDetail: (WattDetail) -> Unit = {},
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = { WattNavBar(WattDestination.USE, onSelect) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = padding.calculateTopPadding(),
                bottom = padding.calculateBottomPadding() + 28.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (detail == null) item { TipHost(page = TipPage.USE, ui = ui) }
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
                if (detail == null) WattHeader(title = "Use", supporting = supporting(ui), onSettings = onSettings)
            }
            if (detail == null) {
                item {
                    WattCard(
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .clickable { onOpenDetail(WattDetail.DRAIN) },
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                SectionLabel(text = "Drain", trailing = "last 24 h")
                                Spacer(Modifier.height(6.dp))
                                val hero = Format.rate(ui.drainOverall)
                                if (hero != null) {
                                    Text(
                                        text = "$hero %/h",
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
                                    text = if (ui.drainHoursObserved > 0.0) {
                                        "over ${Format.durationCompact((ui.drainHoursObserved * 60).toLong())} measured"
                                    } else {
                                        "nothing measured yet"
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
                }
            }

            if (detail == null) {
                item {
                    QuietCard(
                        title = "Drain by hour",
                        headline = ui.hourlyDrain.filterNotNull().maxOrNull()
                            ?.let { String.format(Locale.US, "%.1f %%/h", it) },
                        state = "busiest hour",
                        onClick = { onOpenDetail(WattDetail.DRAIN_BY_HOUR) },
                    )
                }
                item {
                    val moved = ui.screenOnPctUsed + ui.screenOffPctUsed
                    QuietCard(
                        title = "Used by screen state",
                        headline = if (moved > 0.0) "${moved.toInt()}%" else null,
                        state = if (moved > 0.0) "charge moved, last 24 h" else null,
                        onClick = { onOpenDetail(WattDetail.USED_BY_SCREEN_STATE) },
                    )
                }
                item {
                    QuietCard(
                        title = "Screen on time",
                        headline = if (ui.screenOnMinutes > 0.0) {
                            Format.durationCompact(ui.screenOnMinutes.toLong())
                        } else {
                            null
                        },
                        state = if (ui.screenOnMinutes > 0.0) "last 24 h" else null,
                        onClick = { onOpenDetail(WattDetail.SCREEN_ON_TIME) },
                    )
                }
                item {
                    val week = ui.sevenDay
                    QuietCard(
                        title = "Seven days",
                        headline = week?.overallPctPerHour
                            ?.let { String.format(Locale.US, "%.1f %%/h", it) },
                        state = "overall average",
                        onClick = { onOpenDetail(WattDetail.SEVEN_DAYS) },
                    )
                }
                item {
                    QuietCard(
                        title = "Deep sleep",
                        headline = ui.deepSleep?.fraction?.let { "${(it * 100).toInt()}%" },
                        state = if (ui.deepSleep?.fraction != null) "asleep" else null,
                        onClick = { onOpenDetail(WattDetail.DEEP_SLEEP) },
                    )
                }
                item {
                    QuietCard(
                        title = "Apps",
                        headline = if (ui.usageAccessGranted && ui.apps.isNotEmpty()) {
                            ui.apps.size.toString()
                        } else {
                            null
                        },
                        state = if (ui.usageAccessGranted && ui.apps.isNotEmpty()) "used the screen" else null,
                        onClick = { onOpenDetail(WattDetail.APPS) },
                    )
                }
            }
            if (detail == WattDetail.DRAIN) {
                item {
                    WattCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                        SectionLabel(text = "Drain", trailing = "last 24 h")
                        Spacer(Modifier.height(6.dp))
                        val rate = Format.rate(ui.drainOverall)
                        if (rate != null) {
                            Text(
                                text = "$rate %/h",
                                style = MaterialTheme.typography.displayLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "over ${Format.durationCompact((ui.drainHoursObserved * 60).toLong())} measured",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            UnmeasuredValue(
                                reason = "Drain needs unplugged time with samples across it before Watt can " +
                                    "give you a rate rather than a guess.",
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Screen on",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = Format.rate(ui.drainScreenOn)?.let { "$it %/h" } ?: "not measured",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                ConfidenceChip(ui.drainOnConfidence)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Screen off",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = Format.rate(ui.drainScreenOff)?.let { "$it %/h" } ?: "not measured",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                ConfidenceChip(ui.drainOffConfidence)
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        PartialNote(
                            partial = PartialSet.of(listOf(ui.drainScreenOn, ui.drainScreenOff)),
                            missing = "Screen-on and screen-off are measured separately, each from its own " +
                                "intervals, so one can be measured while the other is not.",
                        )
                    }
                }
            }
            if (detail == WattDetail.DRAIN_BY_HOUR) {
            item {
                WattCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SectionLabel(text = "Drain by hour", trailing = "last 24 h")
                    Spacer(Modifier.height(12.dp))
                    if (ui.hourlyDrain.any { it != null }) {
                        HourlyBars(values = ui.hourlyDrain)
                        Spacer(Modifier.height(6.dp))
                        HourAxis()
                    } else {
                        EmptyChartPlaceholder("Not measured yet. Watt records drain while it has samples.")
                    }
                    Spacer(Modifier.height(14.dp))
                    RowDivider()
                    Spacer(Modifier.height(14.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Screen on",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(2.dp))
                            val on = Format.rate(ui.drainScreenOn)
                            if (on != null) {
                                Row(verticalAlignment = Alignment.Bottom) {
                                    Text(
                                        text = on,
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "%/h",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(bottom = 3.dp),
                                    )
                                }
                                ui.drainMahOn?.let { mah ->
                                    Text(
                                        text = "${Format.thousands(mah)} mAh/h",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                ConfidenceChip(ui.drainOnConfidence)
                            } else {
                                UnmeasuredValue(compact = true)
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Screen off",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(2.dp))
                            val off = Format.rate(ui.drainScreenOff)
                            if (off != null) {
                                Row(verticalAlignment = Alignment.Bottom) {
                                    Text(
                                        text = off,
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "%/h",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(bottom = 3.dp),
                                    )
                                }
                                ui.drainMahOff?.let { mah ->
                                    Text(
                                        text = "${Format.thousands(mah)} mAh/h",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                ConfidenceChip(ui.drainOffConfidence)
                            } else {
                                UnmeasuredValue(compact = true)
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    PartialNote(
                        partial = PartialSet.of(listOf(ui.drainScreenOn, ui.drainScreenOff)),
                        missing = "Screen-on and screen-off are measured separately, each from its own " +
                            "intervals, so one can be measured while the other is not.",
                    )
                }
            }
            }
            if (detail == WattDetail.USED_BY_SCREEN_STATE) {
            item {
                WattCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SectionLabel(text = "Used by screen state", trailing = "last 24 h")
                    Spacer(Modifier.height(12.dp))
                    val onUsed = ui.screenOnPctUsed
                    val offUsed = ui.screenOffPctUsed
                    if (onUsed > 0.0 || offUsed > 0.0) {
                        ScreenStateUsedRow(
                            label = "Screen on",
                            pct = onUsed,
                            mah = ui.screenOnMahUsed,
                            minutes = ui.screenOnMinutes,
                            units = ui.units,
                        )
                        Spacer(Modifier.height(10.dp))
                        ScreenStateUsedRow(
                            label = "Screen off",
                            pct = offUsed,
                            mah = ui.screenOffMahUsed,
                            minutes = ui.screenOffMinutes,
                            units = ui.units,
                        )
                        Spacer(Modifier.height(10.dp))
                        NotMeasured(
                            "Charge moved in each state over the last 24 h, with the time spent in it. " +
                                "mAh comes from the charge counter.",
                        )
                    } else {
                        NotMeasured("Not measured yet. This needs unplugged time in the last 24 h.")
                    }
                }
            }
            }
            if (detail == WattDetail.SCREEN_ON_TIME) {
            item {
                WattCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SectionLabel(text = "Screen on time", trailing = "last 24 h")
                    Spacer(Modifier.height(8.dp))
                    if (ui.screenOnMinutes > 0.0) {
                        Text(
                            text = Format.durationCompact(ui.screenOnMinutes.toLong()),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.height(6.dp))
                        NotMeasured(
                            "From samples taken with the screen on. Android reports the screen as on from the " +
                                "moment it wakes, so time on the lock screen is counted too.",
                        )
                    } else {
                        NotMeasured("Not measured yet. Watt counts screen-on time from its own samples.")
                    }
                }
            }
            }
            if (detail == WattDetail.SEVEN_DAYS) {
            item {
                WattCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SectionLabel(text = "Seven days", trailing = "average")
                    Spacer(Modifier.height(12.dp))
                    val week = ui.sevenDay
                    if (week != null && week.hoursObserved > 0.0) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Screen on",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = Format.rate(week.onPctPerHour)?.let { "$it %/h" } ?: "—",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Screen off",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = Format.rate(week.offPctPerHour)?.let { "$it %/h" } ?: "—",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Overall",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = Format.rate(week.overallPctPerHour)?.let { "$it %/h" } ?: "—",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        NotMeasured(
                            "Averaged over ${Format.durationCompact((week.hoursObserved * 60).toLong())} of unplugged " +
                                "time in the last seven days" +
                                (week.overallMahPerHour?.let { ", at ${Format.thousands(it)} mAh/h overall" } ?: "") +
                                ". The time-left estimates use these figures once a week of history backs them.",
                        )
                    } else {
                        NotMeasured("Not measured yet. Seven-day averages need unplugged time across the week.")
                    }
                }
            }
            }
            if (detail == WattDetail.DEEP_SLEEP) {
            item {
                WattCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Deep sleep",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        val fraction = ui.deepSleep?.fraction
                        if (fraction != null) {
                            Text(
                                text = "${(fraction * 100).toInt()}%",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    if (ui.deepSleep != null) {
                        WavyBar(progress = (ui.deepSleep.fraction ?: 0.0).toFloat())
                        Spacer(Modifier.height(12.dp))
                        val asleep = Format.durationCompact(ui.deepSleep.asleepMs / 60_000)
                        val window = Format.durationCompact(ui.deepSleep.windowMs / 60_000)
                        NotMeasured("$asleep asleep of $window measured ${ui.deepSleepLabel ?: ""}".trim())
                    } else {
                        NotMeasured("Not measured yet. Deep sleep is elapsed realtime minus awake time.")
                    }
                }
            }
            }
            if (detail == WattDetail.APPS) {
            item {
                WattCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SectionLabel(text = "Apps", trailing = "foreground time")
                    Spacer(Modifier.height(12.dp))
                    when {
                        !ui.usageAccessGranted -> {
                            NotMeasured("Not measured: Watt needs usage access to read app foreground time.")
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "Allow usage access",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f))
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                            )
                            Spacer(Modifier.height(2.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(androidx.compose.ui.graphics.Color.Transparent),
                            ) {
                                androidx.compose.material3.TextButton(
                                    onClick = onGrantUsageAccess,
                                    modifier = Modifier.fillMaxSize(),
                                ) {
                                    Text("Open usage access settings")
                                }
                            }
                        }
                        ui.apps.isEmpty() -> NotMeasured("No app used the screen in the last 24 h.")
                        else -> {
                            val maxMs = ui.apps.maxOf { it.foregroundMs }.coerceAtLeast(1)
                            ui.apps.forEach { app ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.width(110.dp),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(app.foregroundMs.toFloat() / maxMs)
                                                .height(8.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(MaterialTheme.colorScheme.primary),
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        text = Format.durationCompact(app.foregroundMs / 60_000),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            }
            item {
                AppAttributionCard(ui = ui, modifier = Modifier.padding(horizontal = 16.dp))
            }
            item {
                Text(
                    text = "Per-app figures are foreground time from the phone. Android does not expose " +
                        "real per-app power draw, so Watt does not show one.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }
        }
    }
}

private fun supporting(ui: WattUi): String = when {
    ui.drainOverall == null -> "Measuring. Not enough history to judge yet."
    ui.hourlyDrain.none { it != null } -> "Nothing measured in the last 24 hours."
    else -> "Measured on this phone, last 24 hours."
}

@Composable
private fun ScreenStateUsedRow(
    label: String,
    pct: Double,
    mah: Double?,
    minutes: Double,
    units: Units,
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = listOfNotNull(
                String.format(java.util.Locale.US, "%.0f%%", pct),
                mah?.let { if (units == Units.MILLIAMP) "${Format.thousands(it)} mAh" else null },
                Format.durationCompact(minutes.toLong()),
            ).joinToString(" \u00b7 "),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
