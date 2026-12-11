package com.joyalgeorge.watt.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.joyalgeorge.watt.WattApp
import com.joyalgeorge.watt.data.Appearance
import com.joyalgeorge.watt.data.ThemeChoice
import com.joyalgeorge.watt.domain.Units
import com.joyalgeorge.watt.export.Exporter
import com.joyalgeorge.watt.ui.components.WattDestination
import com.joyalgeorge.watt.ui.screens.ChargeScreen
import com.joyalgeorge.watt.ui.screens.HealthScreen
import com.joyalgeorge.watt.ui.screens.HistoryScreen
import com.joyalgeorge.watt.ui.screens.NowScreen
import com.joyalgeorge.watt.ui.screens.SessionScreen
import com.joyalgeorge.watt.ui.screens.SettingsScreen
import com.joyalgeorge.watt.ui.screens.UseScreen
import com.joyalgeorge.watt.ui.theme.WattTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

@Composable
fun WattRoot(app: WattApp) {
    var ui by remember { mutableStateOf(WattUi()) }
    var destination by remember { mutableStateOf(WattDestination.NOW) }
    var openSession by remember { mutableStateOf<SessionRow?>(null) }
    var settingsOpen by remember { mutableStateOf(false) }
    var historyOpen by remember { mutableStateOf(false) }
    var historyRows by remember { mutableStateOf<List<SessionRow>>(emptyList()) }
    var historyRollups by remember { mutableStateOf<List<com.joyalgeorge.watt.domain.rollup.DailyRollup>>(emptyList()) }
    var historyTotal by remember { mutableStateOf(0) }
    var historyLoading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        while (true) {
            ui = app.repository.ui()
            delay(15_000)
        }
    }

    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
            if (!granted) notificationPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    var pendingSession by remember { mutableStateOf<SessionRow?>(null) }

    val csvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri != null) {
            val session = pendingSession
            scope.launch {
                val text = if (session == null) {
                    app.repository.csvText()
                } else {
                    withContext(Dispatchers.IO) {
                        val samples = app.db.samplesSince(session.startTs).filter { it.ts <= session.endTs }
                        Exporter.csv(samples, listOf(session))
                    }
                }
                writeText(context, uri, text)
            }
        }
        pendingSession = null
    }

    val jsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            val session = pendingSession
            scope.launch {
                val text = if (session == null) {
                    app.repository.jsonText()
                } else {
                    withContext(Dispatchers.IO) {
                        val samples = app.db.samplesSince(session.startTs).filter { it.ts <= session.endTs }
                        Exporter.json(ui, listOf(session))
                    }
                }
                writeText(context, uri, text)
            }
        }
        pendingSession = null
    }

    fun startCsvExport(session: SessionRow?) {
        pendingSession = session
        csvLauncher.launch(fileName("csv"))
    }

    fun startJsonExport(session: SessionRow?) {
        pendingSession = session
        jsonLauncher.launch(fileName("json"))
    }

    fun refresh() {
        scope.launch { ui = app.repository.ui() }
    }

    fun openHistory() {
        historyOpen = true
        historyLoading = true
        scope.launch {
            val page = app.repository.history()
            historyRows = page.rows
            historyRollups = page.rollups
            historyTotal = page.total
            historyLoading = false
        }
    }

    WattTheme(theme = ui.theme, appearance = ui.appearance) {
        Surface(modifier = Modifier.fillMaxSize(), color = androidx.compose.material3.MaterialTheme.colorScheme.background) {
            val session = openSession
            when {
                session != null -> SessionScreen(
                    session = session,
                    ui = ui,
                    onBack = { openSession = null },
                    onExportCsv = { startCsvExport(session) },
                    onExportJson = { startJsonExport(session) },
                )

                historyOpen -> HistoryScreen(
                    rows = historyRows,
                    rollups = historyRollups,
                    total = historyTotal,
                    loading = historyLoading,
                    units = ui.units,
                    onBack = { historyOpen = false },
                    onOpenSession = { openSession = it },
                )

                settingsOpen -> SettingsScreen(
                    ui = ui,
                    onBack = { settingsOpen = false },
                    onThemeChange = { choice ->
                        app.prefs.theme = choice
                        ui = ui.copy(theme = choice)
                    },
                    onAppearanceChange = { appearance ->
                        app.prefs.appearance = appearance
                        ui = ui.copy(appearance = appearance)
                    },
                    onUnitsChange = { units ->
                        app.prefs.units = units
                        ui = ui.copy(units = units)
                    },
                    onThresholdChange = { value ->
                        app.prefs.alarmThreshold = value
                        ui = ui.copy(alarmThreshold = value)
                    },
                    onQuietHoursChange = { start, end ->
                        app.prefs.quietStart = start
                        app.prefs.quietEnd = end
                        ui = ui.copy(quietStart = start, quietEnd = end)
                    },
                    onDesignCapacityChange = { value ->
                        app.prefs.designCapacityOverride = value
                        refresh()
                    },
                    onCalibrate = {
                        scope.launch {
                            app.repository.recalibrate()
                            refresh()
                        }
                    },
                    onExportCsv = { startCsvExport(null) },
                    onExportJson = { startJsonExport(null) },
                    onReset = {
                        scope.launch {
                            app.repository.clearHistory()
                            app.prefs.lastCalibrationTs = null
                            refresh()
                        }
                    },
                )

                else -> when (destination) {
                    WattDestination.NOW -> NowScreen(
                        ui = ui,
                        onSelect = { destination = it },
                        onSettings = { settingsOpen = true },
                        onThresholdChange = { value ->
                            app.prefs.alarmThreshold = value
                            ui = ui.copy(alarmThreshold = value)
                        },
                    )

                    WattDestination.HEALTH -> HealthScreen(
                        ui = ui,
                        onSelect = { destination = it },
                        onSettings = { settingsOpen = true },
                    )

                    WattDestination.USE -> UseScreen(
                        ui = ui,
                        onSelect = { destination = it },
                        onSettings = { settingsOpen = true },
                        onGrantUsageAccess = {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                            }
                        },
                    )

                    WattDestination.CHARGE -> ChargeScreen(
                        ui = ui,
                        onSelect = { destination = it },
                        onSettings = { settingsOpen = true },
                        onThresholdChange = { value ->
                            app.prefs.alarmThreshold = value
                            ui = ui.copy(alarmThreshold = value)
                        },
                        onOpenSession = { openSession = it },
                        onOpenHistory = { openHistory() },
                        onExportCsv = { startCsvExport(null) },
                        onExportJson = { startJsonExport(null) },
                    )
                }
            }
        }
    }
}

private fun fileName(extension: String): String =
    "watt-${LocalDate.now()}.$extension"

private fun writeText(context: Context, uri: Uri, text: String) {
    runCatching {
        context.contentResolver.openOutputStream(uri)?.use { stream ->
            stream.write(text.toByteArray(Charsets.UTF_8))
        }
    }
}

@Suppress("unused")
private val unusedTheme = ThemeChoice.SYSTEM
