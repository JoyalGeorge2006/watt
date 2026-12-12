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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import com.joyalgeorge.watt.data.Appearance
import com.joyalgeorge.watt.data.ThemeChoice
import com.joyalgeorge.watt.domain.Format
import com.joyalgeorge.watt.domain.Units
import com.joyalgeorge.watt.service.PowerPolicy
import com.joyalgeorge.watt.ui.WattUi
import com.joyalgeorge.watt.ui.components.BackHeader
import com.joyalgeorge.watt.ui.components.NotMeasured
import com.joyalgeorge.watt.ui.components.RowDivider
import com.joyalgeorge.watt.ui.components.SectionLabel
import com.joyalgeorge.watt.ui.components.SegmentedGroup
import com.joyalgeorge.watt.ui.components.SettingsRow
import com.joyalgeorge.watt.ui.components.WattCard
import com.joyalgeorge.watt.ui.components.WattSlider
import java.util.Locale

@Composable
fun SettingsScreen(
    ui: WattUi,
    onBack: () -> Unit,
    onThemeChange: (ThemeChoice) -> Unit,
    onAppearanceChange: (Appearance) -> Unit,
    onUnitsChange: (Units) -> Unit,
    onThresholdChange: (Int) -> Unit,
    onQuietHoursChange: (Int, Int) -> Unit,
    onDesignCapacityChange: (Double?) -> Unit,
    onCalibrate: () -> Unit,
    onExportCsv: () -> Unit,
    onExportJson: () -> Unit,
    onReset: () -> Unit,
    onHideNotificationChange: (Boolean) -> Unit,
    notificationsEnabled: Boolean = true,
    onEnableNotifications: () -> Unit = {},
    onAskBatteryExemption: () -> Unit,
    onBatteryPromptDismiss: () -> Unit,
    onOpenDndAccess: () -> Unit,
) {
    var showAlarm by remember { mutableStateOf(false) }
    var showQuiet by remember { mutableStateOf(false) }
    var showDesign by remember { mutableStateOf(false) }
    var showReset by remember { mutableStateOf(false) }
    var showCalibration by remember { mutableStateOf(false) }
    var showBattery by remember { mutableStateOf(false) }
    var showNotification by remember { mutableStateOf(false) }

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
                    title = "Settings",
                    supporting = "Local only · no internet permission",
                    onBack = onBack,
                )
            }
            item {
                WattCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SectionLabel("Measurement")
                    SettingsRow(
                        title = "Calibration",
                        value = ui.lastCalibrationTs?.let { "Last run ${Format.dayMonth(it)}" } ?: "Never run",
                        onClick = { showCalibration = true },
                    )
                    RowDivider()
                    SettingsRow(
                        title = "Design capacity",
                        value = ui.designMah?.let { Format.mah(it) } ?: "Not measured",
                        onClick = { showDesign = true },
                    )
                }
            }
            item {
                WattCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SectionLabel("Alerts")
                    if (!notificationsEnabled) {
                        SettingsRow(
                            title = "Notifications",
                            value = "Off, tap to allow",
                            onClick = onEnableNotifications,
                        )
                        RowDivider()
                    }
                    SettingsRow(
                        title = "Charge alarm",
                        value = "${ui.alarmThreshold}%",
                        onClick = { showAlarm = true },
                    )
                    RowDivider()
                    SettingsRow(
                        title = "Quiet hours",
                        value = Format.hourMinuteRange(ui.quietStart, ui.quietEnd),
                        onClick = { showQuiet = true },
                    )
                }
            }
            item {
                WattCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SectionLabel("Reliability")
                    SettingsRow(
                        title = "Battery optimisation",
                        value = PowerPolicy.batteryRowValue(ui.batteryExempt),
                        onClick = { showBattery = true },
                    )
                    if (PowerPolicy.shouldOfferExemption(ui.batteryExempt, ui.batteryExemptionAsked)) {
                        NotMeasured(
                            "Not exempt yet. Android can pause recording while the screen is off, and the " +
                                "drain rates, time left and charge estimates are built from those samples."
                        )
                    }
                    RowDivider()
                    SettingsRow(
                        title = "Do Not Disturb access",
                        value = PowerPolicy.dndRowValue(ui.dndAccessGranted),
                        onClick = onOpenDndAccess,
                    )
                    RowDivider()
                    SettingsRow(
                        title = "Measurement notification",
                        value = PowerPolicy.notificationRowValue(ui.hideMonitorNotification),
                        onClick = { showNotification = true },
                    )
                }
            }
            item {
                WattCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SectionLabel("Appearance")
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Theme",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(10.dp))
                    SegmentedGroup(
                        options = listOf("System", "Dark", "Light", "AMOLED"),
                        selectedIndex = when (ui.theme) {
                            ThemeChoice.SYSTEM -> 0
                            ThemeChoice.DARK -> 1
                            ThemeChoice.LIGHT -> 2
                            ThemeChoice.AMOLED -> 3
                        },
                        onSelect = { index ->
                            onThemeChange(
                                when (index) {
                                    0 -> ThemeChoice.SYSTEM
                                    1 -> ThemeChoice.DARK
                                    2 -> ThemeChoice.LIGHT
                                    else -> ThemeChoice.AMOLED
                                }
                            )
                        },
                    )
                    Spacer(Modifier.height(6.dp))
                    RowDivider()
                    SettingsRow(
                        title = "Appearance",
                        value = when (ui.appearance) {
                            Appearance.DYNAMIC -> if (dynamicAvailable()) "Dynamic" else "Amber (Android 11)"
                            Appearance.AMBER -> "Amber"
                        },
                        onClick = {
                            onAppearanceChange(
                                if (ui.appearance == Appearance.DYNAMIC) Appearance.AMBER else Appearance.DYNAMIC,
                            )
                        },
                    )
                    Spacer(Modifier.height(6.dp))
                    RowDivider()
                    SettingsRow(
                        title = "Units",
                        value = "${ui.units.label}, ${ui.units.temperatureLabel}",
                        onClick = { onUnitsChange(if (ui.units == Units.MILLIAMP) Units.PERCENT else Units.MILLIAMP) },
                    )
                }
            }
            item {
                WattCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SectionLabel("Data")
                    SettingsRow(title = "Export history", value = "CSV", onClick = onExportCsv)
                    RowDivider()
                    SettingsRow(title = "Export summary", value = "JSON", onClick = onExportJson)
                    RowDivider()
                    NotMeasured("${ui.sampleCount} samples recorded since Watt was installed.")
                }
            }
            item {
                WattCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SettingsRow(
                        title = "Reset history",
                        value = null,
                        onClick = { showReset = true },
                        destructive = true,
                    )
                }
            }
        }
    }

    if (showAlarm) {
        AlertDialog(
            onDismissRequest = { showAlarm = false },
            title = { Text("Charge alarm") },
            text = {
                Column {
                    Text("Watt tells you when the battery reaches this level while charging.")
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "${ui.alarmThreshold}%",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.height(8.dp))
                    WattSlider(
                        value = ui.alarmThreshold,
                        valueRange = 50..100,
                        onValueChange = onThresholdChange,
                    )
                }
            },
            confirmButton = { TextButton(onClick = { showAlarm = false }) { Text("Done") } },
        )
    }

    if (showQuiet) {
        AlertDialog(
            onDismissRequest = { showQuiet = false },
            title = { Text("Quiet hours") },
            text = {
                Column {
                    Text("The charge alarm stays silent inside this window.")
                    Spacer(Modifier.height(16.dp))
                    MinuteStepper(
                        label = "From",
                        minutes = ui.quietStart,
                        onChange = { onQuietHoursChange(it, ui.quietEnd) },
                    )
                    Spacer(Modifier.height(10.dp))
                    MinuteStepper(
                        label = "To",
                        minutes = ui.quietEnd,
                        onChange = { onQuietHoursChange(ui.quietStart, it) },
                    )
                }
            },
            confirmButton = { TextButton(onClick = { showQuiet = false }) { Text("Done") } },
        )
    }

    if (showBattery) {
        AlertDialog(
            onDismissRequest = { showBattery = false },
            title = { Text("Battery optimisation") },
            text = {
                Column {
                    Text(
                        "Watt records level, current and temperature from a background service. Android " +
                            "may pause that service while the screen is off, and those paused hours leave a " +
                            "gap in the drain rates, time left and charge estimates. Exempting Watt keeps the " +
                            "samples coming. Watt asks here, once, and does not ask again."
                    )
                    Spacer(Modifier.height(12.dp))
                    NotMeasured(
                        when {
                            ui.batteryExempt -> "Watt is exempt from battery optimisation."
                            ui.batteryExemptionAsked ->
                                "You have asked Android already. If recording still stops, the setting is " +
                                    "in Android's battery settings for Watt."
                            else -> "Watt is not exempt yet."
                        }
                    )
                }
            },
            confirmButton = {
                if (ui.batteryExempt) {
                    TextButton(onClick = { showBattery = false }) { Text("Close") }
                } else {
                    TextButton(onClick = {
                        showBattery = false
                        onAskBatteryExemption()
                    }) { Text("Ask Android") }
                }
            },
            dismissButton = {
                if (!ui.batteryExempt) {
                    TextButton(onClick = {
                        showBattery = false
                        onBatteryPromptDismiss()
                    }) { Text("Not now") }
                }
            },
        )
    }

    if (showNotification) {
        AlertDialog(
            onDismissRequest = { showNotification = false },
            title = { Text("Measurement notification") },
            text = {
                Column {
                    Text(
                        "Android shows a notification while Watt records, so you can see it is running. " +
                            "Hiding it moves that notice off the status bar and out of the shade. The charge " +
                            "alarm is on its own channels, so it still arrives. Android may still list Watt as " +
                            "a running app in its own settings."
                    )
                    Spacer(Modifier.height(12.dp))
                    NotMeasured(
                        "${PowerPolicy.notificationRowValue(ui.hideMonitorNotification)} right now."
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onHideNotificationChange(!ui.hideMonitorNotification)
                    showNotification = false
                }) { Text(if (ui.hideMonitorNotification) "Show it" else "Hide it") }
            },
            dismissButton = { TextButton(onClick = { showNotification = false }) { Text("Cancel") } },
        )
    }

    if (showDesign) {
        DesignCapacityDialog(
            current = ui.designOverrideMah,
            phoneValue = if (ui.designFromPhone) ui.designMah else null,
            onDismiss = { showDesign = false },
            onSave = { value ->
                onDesignCapacityChange(value)
                showDesign = false
            },
        )
    }

    if (showCalibration) {
        AlertDialog(
            onDismissRequest = { showCalibration = false },
            title = { Text("Calibration") },
            text = {
                Column {
                    Text(
                        "Calibration re-reads every recorded charge and recomputes the capacity estimate. " +
                            "It uses only charges where the charge counter moved at least 15%."
                    )
                    Spacer(Modifier.height(10.dp))
                    NotMeasured(
                        ui.capacityMah?.let {
                            "Current estimate: " +
                                (Format.capacityAgainstDesign(it, ui.designMah, ui.units) ?: Format.mah(it) ?: "not measured") +
                                " from ${ui.learnedCharges} " + (if (ui.learnedCharges == 1) "charge" else "charges") + "."
                        } ?: "No charge has been usable for an estimate yet.",
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onCalibrate()
                    showCalibration = false
                }) { Text("Run now") }
            },
            dismissButton = { TextButton(onClick = { showCalibration = false }) { Text("Close") } },
        )
    }

    if (showReset) {
        AlertDialog(
            onDismissRequest = { showReset = false },
            title = { Text("Reset history?") },
            text = { Text("This deletes every recorded sample on this phone. It cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    onReset()
                    showReset = false
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { showReset = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun MinuteStepper(label: String, minutes: Int, onChange: (Int) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(64.dp),
        )
        TextButton(onClick = { onChange((minutes - 30 + 1440) % 1440) }) { Text("−30") }
        Text(
            text = Format.hourMinute(minutes),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.width(72.dp),
        )
        TextButton(onClick = { onChange((minutes + 30) % 1440) }) { Text("+30") }
    }
}

@Composable
private fun DesignCapacityDialog(
    current: Double?,
    phoneValue: Double?,
    onDismiss: () -> Unit,
    onSave: (Double?) -> Unit,
) {
    var text by remember { mutableStateOf(current?.let { String.format(Locale.US, "%.0f", it) } ?: "") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Design capacity") },
        text = {
            Column {
                Text(
                    if (phoneValue != null) {
                        "This phone reports ${Format.mah(phoneValue)}. You can override it."
                    } else {
                        "This phone does not report a design capacity. Enter the figure from your phone's " +
                            "specification sheet if you want wear stated as a percentage."
                    }
                )
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.filter { ch -> ch.isDigit() } },
                    label = { Text("mAh") },
                    singleLine = true,
                    textStyle = TextStyle(color = MaterialTheme.colorScheme.onSurface),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done,
                    ),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(text.toDoubleOrNull()?.takeIf { it > 0 }) }) { Text("Save") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { onSave(null) }) { Text("Use phone") }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}

/** Material You needs Android 12, so below it the row says what is actually in use. */
private fun dynamicAvailable(): Boolean = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S
